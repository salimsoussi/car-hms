package seg3102.carhms.infrastructure.persistence

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.repositories.SignUpRepository
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.sql.ResultSet
import java.time.LocalDateTime
import java.util.UUID

@Repository
class JdbcSignUpRepository(private val jdbc: NamedParameterJdbcTemplate) : SignUpRepository {

    override fun save(signUp: SignUp): SignUp {
        val params = mapOf(
            "id" to signUp.id,
            "hike" to signUp.hikeId,
            "hiker" to signUp.hikerEmail,
            "at" to signUp.signedUpAt,
            "status" to signUp.status.name,
        )
        val updated = jdbc.update("UPDATE sign_ups SET status = :status WHERE id = :id", params)
        if (updated == 0) {
            jdbc.update(
                """INSERT INTO sign_ups (id, hike_id, hiker_email, signed_up_at, status)
                   VALUES (:id, :hike, :hiker, :at, :status)""",
                params,
            )
        }
        return signUp
    }

    override fun find(signUpId: UUID): SignUp? =
        jdbc.query("SELECT * FROM sign_ups WHERE id = :id", mapOf("id" to signUpId)) { rs, _ -> toSignUp(rs) }
            .firstOrNull()

    override fun findByHike(hikeId: UUID): List<SignUp> =
        jdbc.query(
            "SELECT * FROM sign_ups WHERE hike_id = :hike ORDER BY signed_up_at",
            mapOf("hike" to hikeId),
        ) { rs, _ -> toSignUp(rs) }

    override fun findByHiker(hikerEmail: String): List<SignUp> =
        jdbc.query(
            "SELECT * FROM sign_ups WHERE hiker_email = :hiker ORDER BY signed_up_at",
            mapOf("hiker" to hikerEmail),
        ) { rs, _ -> toSignUp(rs) }

    private fun toSignUp(rs: ResultSet) = SignUp(
        id = rs.getObject("id", UUID::class.java),
        hikeId = rs.getObject("hike_id", UUID::class.java),
        hikerEmail = rs.getString("hiker_email"),
        signedUpAt = rs.getObject("signed_up_at", LocalDateTime::class.java),
        status = SignUpStatus.valueOf(rs.getString("status")),
    )
}
