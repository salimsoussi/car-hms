package seg3102.carhms.domain.trail.facade

import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.valueobjects.TrailData

/** Façade du sous-domaine Sentiers. */
interface TrailFacade {
    /** Remplace la copie locale par les données reçues de la CCN. */
    fun refreshTrails(trails: List<TrailData>)

    /** Sentiers de la copie locale où la randonnée est permise. */
    fun hikingTrails(): List<Trail>

    fun findTrail(trailId: String): Trail?
}
