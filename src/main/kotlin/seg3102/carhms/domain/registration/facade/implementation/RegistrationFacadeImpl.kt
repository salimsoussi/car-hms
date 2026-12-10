package seg3102.carhms.domain.registration.facade.implementation

import seg3102.carhms.domain.common.DomainEventEmitter
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.events.SignUpCancelled
import seg3102.carhms.domain.registration.events.SignUpConfirmed
import seg3102.carhms.domain.registration.events.SignUpPromoted
import seg3102.carhms.domain.registration.events.SignUpWaitlisted
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.registration.factories.SignUpFactory
import seg3102.carhms.domain.registration.repositories.SignUpRepository
import seg3102.carhms.domain.registration.services.SignUpPolicy
import seg3102.carhms.domain.registration.services.Waitlist
import seg3102.carhms.domain.registration.valueobjects.SignUpCancellation
import seg3102.carhms.domain.registration.valueobjects.SignUpRequest
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.time.LocalDateTime
import java.util.UUID

class RegistrationFacadeImpl(
    private val signUpRepository: SignUpRepository,
    private val signUpFactory: SignUpFactory,
    private val eventEmitter: DomainEventEmitter,
) : RegistrationFacade {

    override fun signUp(request: SignUpRequest, now: LocalDateTime): SignUp {
        val signUpsOfHike = signUpRepository.findByHike(request.hikeId)
        SignUpPolicy.verify(request, signUpsOfHike)

        val confirmed = signUpsOfHike.count { it.status == SignUpStatus.CONFIRMEE }
        val status = if (confirmed < request.hikeCapacity) SignUpStatus.CONFIRMEE else SignUpStatus.EN_ATTENTE
        val signUp = signUpFactory.createSignUp(request.hikeId, request.hikerEmail, now, status)
        signUpRepository.save(signUp)

        if (status == SignUpStatus.CONFIRMEE) {
            eventEmitter.emit(SignUpConfirmed(signUp.id, signUp.hikeId, signUp.hikerEmail, now))
        } else {
            val position = Waitlist.positionOf(signUp, signUpsOfHike + signUp)!!
            eventEmitter.emit(SignUpWaitlisted(signUp.id, signUp.hikeId, signUp.hikerEmail, position, now))
        }
        return signUp
    }

    override fun findSignUp(signUpId: UUID): SignUp? = signUpRepository.find(signUpId)

    override fun waitlistPosition(signUpId: UUID): Int? {
        val signUp = signUpRepository.find(signUpId) ?: return null
        return Waitlist.positionOf(signUp, signUpRepository.findByHike(signUp.hikeId))
    }

    override fun confirmedCount(hikeId: UUID): Int = confirmedSignUps(hikeId).size

    override fun confirmedSignUps(hikeId: UUID): List<SignUp> =
        signUpRepository.findByHike(hikeId).filter { it.status == SignUpStatus.CONFIRMEE }

    override fun signUpsOfHiker(hikerEmail: String): List<SignUp> = signUpRepository.findByHiker(hikerEmail)

    override fun cancelSignUp(
        signUpId: UUID,
        requesterEmail: String,
        hikeAcceptsChanges: Boolean,
        now: LocalDateTime,
    ): SignUpCancellation {
        val signUp = signUpRepository.find(signUpId) ?: throw DomainException("inscription inconnue")
        if (signUp.hikerEmail != requesterEmail) throw DomainException("inscription d'un autre randonneur")
        if (!hikeAcceptsChanges) throw DomainException("date limite passée")

        val wasConfirmed = signUp.status == SignUpStatus.CONFIRMEE
        signUp.cancel(now)
        signUpRepository.save(signUp)
        eventEmitter.emit(SignUpCancelled(signUp.id, signUp.hikeId, signUp.hikerEmail, now))

        var promoted: SignUp? = null
        if (wasConfirmed) {
            promoted = Waitlist.ordered(signUpRepository.findByHike(signUp.hikeId)).firstOrNull()
            if (promoted != null) {
                promoted.promote(now)
                signUpRepository.save(promoted)
                eventEmitter.emit(SignUpPromoted(promoted.id, promoted.hikeId, promoted.hikerEmail, now))
            }
        }
        return SignUpCancellation(signUp, wasConfirmed, promoted)
    }

    override fun cancelAllSignUps(hikeId: UUID, now: LocalDateTime): List<SignUp> {
        val active = signUpRepository.findByHike(hikeId).filter { it.isActive }
        for (signUp in active) {
            signUp.cancel(now)
            signUpRepository.save(signUp)
            eventEmitter.emit(SignUpCancelled(signUp.id, signUp.hikeId, signUp.hikerEmail, now))
        }
        return active
    }
}
