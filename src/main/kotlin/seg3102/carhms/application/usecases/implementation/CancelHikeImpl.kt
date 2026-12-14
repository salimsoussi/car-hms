package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.HikeCancelDto
import seg3102.carhms.application.dtos.responses.HikeSummaryDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.trail.facade.TrailFacade

/** CU-11 Annuler une randonnée. */
class CancelHikeImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val hikerFacade: HikerFacade,
    private val identityService: IdentityService,
    private val emailService: EmailService,
    private val dateTimeService: DateTimeService,
) : CancelHike {

    private val summaries = HikeSummaryMapper(registrationFacade, trailFacade, hikerFacade)

    override fun cancelHike(cancellation: HikeCancelDto): Boolean = refusalAsNull {
        val now = dateTimeService.now()
        val hike = hikeFacade.findHike(cancellation.hikeId) ?: return false
        val isAdministrator = identityService.isAdministrator(cancellation.requesterEmail)

        hikeFacade.cancelHike(hike.id, cancellation.requesterEmail, isAdministrator, cancellation.reason, now)
        val cancelledSignUps = registrationFacade.cancelAllSignUps(hike.id, now)
        cancelledSignUps.forEach { signUp ->
            sendQuietly { emailService.sendHikeCancellationNotice(signUp.hikerEmail, hike.title, cancellation.reason) }
        }
        true
    } ?: false

    override fun listCancellableHikes(requesterEmail: String): List<HikeSummaryDto> {
        val now = dateTimeService.now()
        val isAdministrator = identityService.isAdministrator(requesterEmail)
        return hikeFacade.allHikes()
            .filter { it.status != HikeStatus.ANNULEE && now.isBefore(it.startDateTime) }
            .filter { isAdministrator || it.organizerEmail == requesterEmail }
            .map { summaries.toSummary(it) }
    }
}
