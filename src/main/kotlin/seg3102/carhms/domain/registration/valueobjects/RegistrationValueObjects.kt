package seg3102.carhms.domain.registration.valueobjects

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.registration.entities.SignUp
import java.util.UUID

enum class SignUpStatus { CONFIRMEE, EN_ATTENTE, ANNULEE }

/** Demande d'inscription avec les données des autres agrégats nécessaires aux règles (CU-05). */
data class SignUpRequest(
    val hikeId: UUID,
    val hikerEmail: String,
    val hikerSkillLevel: SkillLevel,
    val hikerMembershipActive: Boolean,
    val hikeDifficulty: Difficulty,
    val hikeCapacity: Int,
    val hikeAcceptsSignUps: Boolean,
)

/** Résultat d'une annulation d'inscription (CU-06). */
data class SignUpCancellation(
    val cancelled: SignUp,
    val wasConfirmed: Boolean,
    val promoted: SignUp?,
)
