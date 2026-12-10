package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.SignUpCancelDto
import seg3102.carhms.application.dtos.responses.SignUpSummaryDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.registration.facade.RegistrationFacade

/** CU-06 Annuler une inscription. */
class CancelSignUpImpl(
    private val registrationFacade: RegistrationFacade,
    private val hikeFacade: HikeFacade,
    private val emailService: EmailService,
    private val dateTimeService: DateTimeService,
) : CancelSignUp {

    override fun listActiveSignUps(hikerEmail: String): List<SignUpSummaryDto> {
        val now = dateTimeService.now()
        return registrationFacade.signUpsOfHiker(hikerEmail)
            .filter { it.isActive }
            .mapNotNull { signUp ->
                val hike = hikeFacade.findHike(signUp.hikeId)
                if (hike == null || !hike.acceptsRegistrationChanges(now)) {
                    null
                } else {
                    SignUpSummaryDto(
                        signUpId = signUp.id,
                        hikeId = hike.id,
                        hikeTitle = hike.title,
                        hikeStartDateTime = hike.startDateTime,
                        signedUpAt = signUp.signedUpAt,
                        status = signUp.status.name,
                        waitlistPosition = registrationFacade.waitlistPosition(signUp.id),
                    )
                }
            }
            .sortedBy { it.hikeStartDateTime }
    }

    override fun cancelSignUp(cancellation: SignUpCancelDto): Boolean = refusalAsNull {
        val now = dateTimeService.now()
        val signUp = registrationFacade.findSignUp(cancellation.signUpId) ?: return false
        val hike = hikeFacade.findHike(signUp.hikeId) ?: return false

        val outcome = registrationFacade.cancelSignUp(
            signUp.id, cancellation.hikerEmail, hike.acceptsRegistrationChanges(now), now,
        )
        val promoted = outcome.promoted
        if (promoted != null) {
            sendQuietly { emailService.sendPromotionNotice(promoted.hikerEmail, hike.title, hike.startDateTime) }
        } else if (outcome.wasConfirmed && hike.status == HikeStatus.COMPLETE) {
            hikeFacade.reopen(hike.id, cancellation.hikerEmail, now)
        }
        true
    } ?: false
}
