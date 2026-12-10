package seg3102.carhms.domain.registration.facade

import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.valueobjects.SignUpCancellation
import seg3102.carhms.domain.registration.valueobjects.SignUpRequest
import java.time.LocalDateTime
import java.util.UUID

/** Façade du sous-domaine Inscriptions. Les commandes lèvent DomainException en cas de refus. */
interface RegistrationFacade {
    /** Crée une inscription confirmée, ou en liste d'attente si la capacité est atteinte. */
    fun signUp(request: SignUpRequest, now: LocalDateTime): SignUp

    fun findSignUp(signUpId: UUID): SignUp?

    fun waitlistPosition(signUpId: UUID): Int?

    fun confirmedCount(hikeId: UUID): Int

    fun confirmedSignUps(hikeId: UUID): List<SignUp>

    fun signUpsOfHiker(hikerEmail: String): List<SignUp>

    /** Annule l'inscription et, si elle était confirmée, promeut le premier en attente. */
    fun cancelSignUp(signUpId: UUID, requesterEmail: String, hikeAcceptsChanges: Boolean, now: LocalDateTime): SignUpCancellation

    /** CU-11 : annule toutes les inscriptions actives d'une randonnée annulée. */
    fun cancelAllSignUps(hikeId: UUID, now: LocalDateTime): List<SignUp>
}
