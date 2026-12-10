package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.HikeCancelDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade

/** CU-11 Annuler une randonnée. */
class CancelHikeImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val identityService: IdentityService,
    private val emailService: EmailService,
    private val dateTimeService: DateTimeService,
) : CancelHike {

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
}
