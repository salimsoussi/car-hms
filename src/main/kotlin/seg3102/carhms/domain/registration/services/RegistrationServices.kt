package seg3102.carhms.domain.registration.services

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.valueobjects.SignUpRequest
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus

/** Service de domaine : admissibilité d'un randonneur à une randonnée (CU-05, étape 2). */
object SignUpPolicy {
    fun verify(request: SignUpRequest, existingSignUps: List<SignUp>) {
        if (!request.hikeAcceptsSignUps) throw DomainException("randonnée fermée aux inscriptions")
        if (!request.hikerMembershipActive) throw DomainException("adhésion non active")
        if (!request.hikerSkillLevel.canSignUpFor(request.hikeDifficulty)) {
            throw DomainException("niveau d'habileté insuffisant")
        }
        if (existingSignUps.any { it.hikerEmail == request.hikerEmail && it.isActive }) {
            throw DomainException("déjà inscrit") // H13
        }
    }
}

/** Service de domaine : liste d'attente dans l'ordre d'arrivée. */
object Waitlist {
    fun ordered(signUpsOfHike: List<SignUp>): List<SignUp> =
        signUpsOfHike.filter { it.status == SignUpStatus.EN_ATTENTE }
            .sortedWith(compareBy<SignUp> { it.signedUpAt }.thenBy { it.id })

    /** Position (à partir de 1) ou null si l'inscription n'est pas en attente. */
    fun positionOf(signUp: SignUp, signUpsOfHike: List<SignUp>): Int? {
        val index = ordered(signUpsOfHike).indexOfFirst { it.id == signUp.id }
        return if (index < 0) null else index + 1
    }
}
