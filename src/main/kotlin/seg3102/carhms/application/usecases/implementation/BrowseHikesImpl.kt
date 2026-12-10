package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.HikeSearchDto
import seg3102.carhms.application.dtos.responses.HikeDetailsDto
import seg3102.carhms.application.dtos.responses.HikeSummaryDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.util.UUID

/** CU-01 Parcourir les randonnées (commandes de lecture : aucun événement émis). */
class BrowseHikesImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val hikerFacade: HikerFacade,
) : BrowseHikes {

    override fun listOpenHikes(): List<HikeSummaryDto> = hikeFacade.openHikes().map { toSummary(it) }

    override fun searchOpenHikes(criteria: HikeSearchDto): List<HikeSummaryDto> =
        hikeFacade.openHikes()
            .filter { hike ->
                criteria.trailName.isNullOrBlank() ||
                    trailFacade.findTrail(hike.trailId)?.name.equals(criteria.trailName, ignoreCase = true)
            }
            .filter { criteria.date == null || it.startDateTime.toLocalDate() == criteria.date }
            .filter { criteria.difficulty.isNullOrBlank() || it.difficulty.name == criteria.difficulty }
            .map { toSummary(it) }

    override fun listHikesMatchingSkillLevel(hikerEmail: String): List<HikeSummaryDto> {
        val hiker = hikerFacade.findHiker(hikerEmail) ?: return emptyList()
        return hikeFacade.openHikes().filter { hiker.skillLevel.matches(it.difficulty) }.map { toSummary(it) }
    }

    override fun getHikeDetails(hikeId: UUID): HikeDetailsDto? {
        val hike = hikeFacade.findHike(hikeId) ?: return null
        val trail = trailFacade.findTrail(hike.trailId) ?: return null
        return HikeDetailsDto(
            hikeId = hike.id,
            title = hike.title,
            description = hike.description,
            trail = trail.toSummaryDto(),
            startDateTime = hike.startDateTime,
            expectedDuration = hike.expectedDuration,
            registrationDeadline = hike.registrationDeadline,
            capacity = hike.capacity,
            remainingPlaces = remainingPlaces(hike),
            status = hike.status.name,
            organizerName = organizerName(hike),
        )
    }

    private fun toSummary(hike: Hike) = HikeSummaryDto(
        hikeId = hike.id,
        title = hike.title,
        trailName = trailFacade.findTrail(hike.trailId)?.name ?: hike.trailId,
        startDateTime = hike.startDateTime,
        difficulty = hike.difficulty.name,
        organizerName = organizerName(hike),
        remainingPlaces = remainingPlaces(hike),
    )

    private fun remainingPlaces(hike: Hike): Int =
        (hike.capacity - registrationFacade.confirmedCount(hike.id)).coerceAtLeast(0)

    private fun organizerName(hike: Hike): String =
        hikerFacade.findHiker(hike.organizerEmail)?.fullName ?: hike.organizerEmail
}
