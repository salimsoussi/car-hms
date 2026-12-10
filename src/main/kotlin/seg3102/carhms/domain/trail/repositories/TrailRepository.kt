package seg3102.carhms.domain.trail.repositories

import seg3102.carhms.domain.trail.entities.Trail

/** Copie locale (cache) des sentiers de la CCN (H12). */
interface TrailRepository {
    fun save(trail: Trail): Trail
    fun find(trailId: String): Trail?
    fun findAll(): List<Trail>
}
