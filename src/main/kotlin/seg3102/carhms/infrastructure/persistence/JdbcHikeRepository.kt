package seg3102.carhms.infrastructure.persistence

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.StatusChange
import java.sql.ResultSet
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

@Repository
class JdbcHikeRepository(private val jdbc: NamedParameterJdbcTemplate) : HikeRepository {

    override fun save(hike: Hike): Hike {
        val params = mapOf(
            "id" to hike.id,
            "organizer" to hike.organizerEmail,
            "trail" to hike.trailId,
            "difficulty" to hike.difficulty.name,
            "title" to hike.title,
            "description" to hike.description,
            "start" to hike.startDateTime,
            "duration" to hike.expectedDuration.toMinutes().toInt(),
            "deadline" to hike.registrationDeadline,
            "capacity" to hike.capacity,
            "status" to hike.status.name,
            "reminder" to hike.reminderSent,
            "created" to hike.history.first().at,
            "meetingLat" to hike.meetingPoint?.latitude,
            "meetingLon" to hike.meetingPoint?.longitude,
        )
        val updated = jdbc.update(
            """UPDATE hikes SET organizer_email = :organizer, trail_id = :trail, difficulty = :difficulty,
               title = :title, description = :description, start_date_time = :start, duration_minutes = :duration,
               registration_deadline = :deadline, capacity = :capacity, status = :status, reminder_sent = :reminder,
               meeting_latitude = :meetingLat, meeting_longitude = :meetingLon
               WHERE id = :id""",
            params,
        )
        if (updated == 0) {
            jdbc.update(
                """INSERT INTO hikes (id, organizer_email, trail_id, difficulty, title, description, start_date_time,
                   duration_minutes, registration_deadline, capacity, status, reminder_sent, created_at, meeting_latitude,
                   meeting_longitude)
                   VALUES (:id, :organizer, :trail, :difficulty, :title, :description, :start, :duration, :deadline,
                   :capacity, :status, :reminder, :created, :meetingLat, :meetingLon)""",
                params,
            )
        }
        jdbc.update("DELETE FROM hike_status_changes WHERE hike_id = :id", mapOf("id" to hike.id))
        hike.history.forEachIndexed { index, change ->
            jdbc.update(
                """INSERT INTO hike_status_changes (hike_id, seq, status, actor, changed_at, reason)
                   VALUES (:id, :seq, :status, :actor, :at, :reason)""",
                mapOf(
                    "id" to hike.id, "seq" to index, "status" to change.status.name,
                    "actor" to change.actor, "at" to change.at, "reason" to change.reason,
                ),
            )
        }
        return hike
    }

    /**
     * Verrouille la ligne jusqu'à la fin de la transaction : deux inscriptions simultanées à la même randonnée
     * sont traitées l'une après l'autre, ce qui protège la règle de capacité (dernière place).
     */
    override fun find(hikeId: UUID): Hike? =
        jdbc.query("SELECT * FROM hikes WHERE id = :id FOR UPDATE", mapOf("id" to hikeId)) { rs, _ -> toHike(rs) }
            .firstOrNull()

    override fun findAll(): List<Hike> =
        jdbc.query("SELECT * FROM hikes ORDER BY start_date_time", emptyMap<String, Any>()) { rs, _ -> toHike(rs) }

    private fun history(hikeId: UUID): List<StatusChange> =
        jdbc.query(
            "SELECT * FROM hike_status_changes WHERE hike_id = :id ORDER BY seq",
            mapOf("id" to hikeId),
        ) { rs, _ ->
            StatusChange(
                status = HikeStatus.valueOf(rs.getString("status")),
                actor = rs.getString("actor"),
                at = rs.getObject("changed_at", LocalDateTime::class.java),
                reason = rs.getString("reason"),
            )
        }

    private fun meetingPoint(rs: ResultSet): MeetingPoint? {
        val latitude = rs.getDouble("meeting_latitude")
        if (rs.wasNull()) return null
        return MeetingPoint(latitude, rs.getDouble("meeting_longitude"))
    }

    private fun toHike(rs: ResultSet): Hike {
        val id = rs.getObject("id", UUID::class.java)
        return Hike(
            id = id,
            organizerEmail = rs.getString("organizer_email"),
            trailId = rs.getString("trail_id"),
            difficulty = Difficulty.valueOf(rs.getString("difficulty")),
            title = rs.getString("title"),
            description = rs.getString("description") ?: "",
            startDateTime = rs.getObject("start_date_time", LocalDateTime::class.java),
            expectedDuration = Duration.ofMinutes(rs.getLong("duration_minutes")),
            registrationDeadline = rs.getObject("registration_deadline", LocalDateTime::class.java),
            capacity = rs.getInt("capacity"),
            createdAt = rs.getObject("created_at", LocalDateTime::class.java),
            status = HikeStatus.valueOf(rs.getString("status")),
            reminderSent = rs.getBoolean("reminder_sent"),
            history = history(id),
            meetingPoint = meetingPoint(rs),
        )
    }
}
