package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.HikeCreateDto
import seg3102.carhms.application.dtos.responses.TrailSummaryDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.NccTrailService
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.OrganizerCredentials
import seg3102.carhms.domain.hike.valueobjects.TrailConditions
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.util.UUID

/** CU-10 Créer une randonnée. */
class CreateHikeImpl(
    private val hikeFacade: HikeFacade,
    private val trailFacade: TrailFacade,
    private val hikerFacade: HikerFacade,
    private val nccTrailService: NccTrailService,
    private val dateTimeService: DateTimeService,
) : CreateHike {

    override fun listAvailableTrails(): List<TrailSummaryDto> {
        try {
            trailFacade.refreshTrails(nccTrailService.fetchTrails())
        } catch (e: Exception) {
            // H12 : CCN indisponible -> on utilise la copie locale.
        }
        return trailFacade.hikingTrails().map { it.toSummaryDto() }
    }

    override fun createHike(hikeInfo: HikeCreateDto): UUID? = refusalAsNull {
        val organizer = hikerFacade.findHiker(hikeInfo.organizerEmail) ?: return null
        val trail = trailFacade.findTrail(hikeInfo.trailId) ?: return null
        val certification = organizer.certification

        hikeFacade.createHike(
            organizer = OrganizerCredentials(
                email = organizer.email,
                organizerLevel = certification?.organizerLevel,
                certificationIssueDate = certification?.issueDate,
                certificationExpiryDate = certification?.expiryDate,
            ),
            trail = TrailConditions(trail.id, trail.difficulty, trail.season, trail.hikingAllowed),
            plan = HikePlan(
                title = hikeInfo.title,
                description = hikeInfo.description,
                startDateTime = hikeInfo.startDateTime,
                expectedDuration = hikeInfo.expectedDuration,
                registrationDeadline = hikeInfo.registrationDeadline,
                capacity = hikeInfo.capacity,
                meetingPoint = meetingPoint(hikeInfo),
            ),
            now = dateTimeService.now(),
        )
    }

    private fun meetingPoint(hikeInfo: HikeCreateDto): MeetingPoint? {
        val latitude = hikeInfo.meetingLatitude ?: return null
        val longitude = hikeInfo.meetingLongitude ?: return null
        return MeetingPoint(latitude, longitude)
    }
}
