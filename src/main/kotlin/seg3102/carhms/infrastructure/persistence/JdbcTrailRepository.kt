package seg3102.carhms.infrastructure.persistence

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailRoute
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import java.sql.ResultSet

/** Copie locale des sentiers de la CCN (H12). */
@Repository
class JdbcTrailRepository(
    private val jdbc: NamedParameterJdbcTemplate,
    private val objectMapper: ObjectMapper,
) : TrailRepository {

    override fun save(trail: Trail): Trail {
        val params = mapOf(
            "id" to trail.id,
            "name" to trail.name,
            "type" to trail.type,
            "surface" to trail.surface,
            "difficulty" to trail.difficulty.name,
            "season" to trail.season.name,
            "sector" to trail.sector,
            "zone" to trail.zone,
            "parking" to trail.parkingAvailable,
            "hiking" to trail.hikingAllowed,
            "lat" to trail.startPoint.latitude,
            "lon" to trail.startPoint.longitude,
            "startDescription" to trail.startPoint.description,
            "route" to objectMapper.writeValueAsString(
                trail.route.segments.map { segment -> segment.map { listOf(it.latitude, it.longitude) } }
            ),
        )
        val updated = jdbc.update(
            """UPDATE trails SET name = :name, trail_type = :type, surface = :surface, difficulty = :difficulty,
               season = :season, sector = :sector, zone = :zone, parking_available = :parking,
               hiking_allowed = :hiking, start_latitude = :lat, start_longitude = :lon,
               start_description = :startDescription, route_json = :route WHERE id = :id""",
            params,
        )
        if (updated == 0) {
            jdbc.update(
                """INSERT INTO trails (id, name, trail_type, surface, difficulty, season, sector, zone,
                   parking_available, hiking_allowed, start_latitude, start_longitude, start_description, route_json)
                   VALUES (:id, :name, :type, :surface, :difficulty, :season, :sector, :zone, :parking, :hiking,
                   :lat, :lon, :startDescription, :route)""",
                params,
            )
        }
        return trail
    }

    override fun find(trailId: String): Trail? =
        jdbc.query("SELECT * FROM trails WHERE id = :id", mapOf("id" to trailId)) { rs, _ -> toTrail(rs) }.firstOrNull()

    override fun findAll(): List<Trail> =
        jdbc.query("SELECT * FROM trails ORDER BY name", emptyMap<String, Any>()) { rs, _ -> toTrail(rs) }

    private fun toTrail(rs: ResultSet) = Trail(
        id = rs.getString("id"),
        name = rs.getString("name"),
        type = rs.getString("trail_type") ?: "",
        surface = rs.getString("surface") ?: "",
        difficulty = Difficulty.valueOf(rs.getString("difficulty")),
        season = Season.valueOf(rs.getString("season")),
        sector = rs.getString("sector") ?: "",
        zone = rs.getString("zone") ?: "",
        parkingAvailable = rs.getBoolean("parking_available"),
        hikingAllowed = rs.getBoolean("hiking_allowed"),
        startPoint = GeoPoint(
            rs.getDouble("start_latitude"),
            rs.getDouble("start_longitude"),
            rs.getString("start_description") ?: "",
        ),
        route = route(rs.getString("route_json")),
    )

    private fun route(json: String?): TrailRoute {
        if (json.isNullOrBlank()) return TrailRoute.EMPTY
        val segments: List<List<List<Double>>> = objectMapper.readValue(json, object : TypeReference<List<List<List<Double>>>>() {})
        return TrailRoute(segments.map { segment -> segment.map { GeoPoint(it[0], it[1], "") } })
    }
}
