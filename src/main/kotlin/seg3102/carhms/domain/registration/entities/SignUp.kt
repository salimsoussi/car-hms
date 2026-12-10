package seg3102.carhms.domain.registration.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.time.LocalDateTime
import java.util.UUID

/**
 * Inscription d'un randonneur à une randonnée (racine de l'agrégat Inscription).
 * Référence la randonnée et le randonneur par leur identifiant.
 */
class SignUp(
    val id: UUID,
    val hikeId: UUID,
    val hikerEmail: String,
    val signedUpAt: LocalDateTime,
    status: SignUpStatus,
) {
    var status = status; private set
    var lastStatusChangeAt: LocalDateTime = signedUpAt; private set

    val isActive: Boolean get() = status != SignUpStatus.ANNULEE

    fun cancel(at: LocalDateTime) {
        if (status == SignUpStatus.ANNULEE) throw DomainException("inscription déjà annulée")
        status = SignUpStatus.ANNULEE
        lastStatusChangeAt = at
    }

    /** Promotion automatique du premier de la liste d'attente. */
    fun promote(at: LocalDateTime) {
        if (status != SignUpStatus.EN_ATTENTE) throw DomainException("inscription non en attente")
        status = SignUpStatus.CONFIRMEE
        lastStatusChangeAt = at
    }
}
