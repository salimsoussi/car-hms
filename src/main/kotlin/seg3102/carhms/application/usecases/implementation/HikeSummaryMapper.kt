package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.responses.HikeSummaryDto
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.trail.facade.TrailFacade

/** Construit le résumé d'une randonnée (partagé par plusieurs cas d'utilisation). */
internal class HikeSummaryMapper(
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val hikerFacade: HikerFacade,
) {
    fun toSummary(hike: Hike) = HikeSummaryDto(
        hikeId = hike.id,
        title = hike.title,
        trailName = trailFacade.findTrail(hike.trailId)?.name ?: hike.trailId,
        startDateTime = hike.startDateTime,
        difficulty = hike.difficulty.name,
        organizerName = organizerName(hike),
        remainingPlaces = remainingPlaces(hike),
        status = hike.status.name,
    )

    fun remainingPlaces(hike: Hike): Int =
        (hike.capacity - registrationFacade.confirmedCount(hike.id)).coerceAtLeast(0)

    fun organizerName(hike: Hike): String =
        hikerFacade.findHiker(hike.organizerEmail)?.fullName ?: hike.organizerEmail
}
