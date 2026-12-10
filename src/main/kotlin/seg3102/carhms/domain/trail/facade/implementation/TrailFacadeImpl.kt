package seg3102.carhms.domain.trail.facade.implementation

import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.repositories.TrailRepository
import seg3102.carhms.domain.trail.valueobjects.TrailData

class TrailFacadeImpl(
    private val trailRepository: TrailRepository,
    private val trailFactory: TrailFactory,
) : TrailFacade {

    override fun refreshTrails(trails: List<TrailData>) {
        for (data in trails) {
            val existing = trailRepository.find(data.trailId)
            if (existing != null) {
                existing.refresh(data)
                trailRepository.save(existing)
            } else {
                trailRepository.save(trailFactory.createTrail(data))
            }
        }
    }

    override fun hikingTrails(): List<Trail> =
        trailRepository.findAll().filter { it.hikingAllowed }.sortedBy { it.name }

    override fun findTrail(trailId: String): Trail? = trailRepository.find(trailId)
}
