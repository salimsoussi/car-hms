package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.registration.valueobjects.SignUpRequest
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.util.UUID

/** CU-05 S'inscrire à une randonnée. */
class SignUpForHikeImpl(
    private val registrationFacade: RegistrationFacade,
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val emailService: EmailService,
    private val dateTimeService: DateTimeService,
) : SignUpForHike {

    override fun signUpForHike(signUp: SignUpCreateDto): UUID? = refusalAsNull {
        val now = dateTimeService.now()
        val hike = hikeFacade.findHike(signUp.hikeId) ?: return null
        val hiker = hikerFacade.findHiker(signUp.hikerEmail) ?: return null

        val created = registrationFacade.signUp(
            SignUpRequest(
                hikeId = hike.id,
                hikerEmail = hiker.email,
                hikerSkillLevel = hiker.skillLevel,
                hikerMembershipActive = hiker.hasActiveMembership(),
                hikeDifficulty = hike.difficulty,
                hikeCapacity = hike.capacity,
                hikeAcceptsSignUps = hike.acceptsRegistrationChanges(now),
            ),
            now,
        )

        if (created.status == SignUpStatus.CONFIRMEE) {
            if (registrationFacade.confirmedCount(hike.id) >= hike.capacity) {
                hikeFacade.markFull(hike.id, hiker.email, now)
            }
            sendQuietly { emailService.sendSignUpConfirmation(hiker.email, hike.title, hike.startDateTime) }
        } else {
            val position = registrationFacade.waitlistPosition(created.id) ?: 0
            sendQuietly { emailService.sendWaitlistNotice(hiker.email, hike.title, position) }
        }
        created.id
    }
}
