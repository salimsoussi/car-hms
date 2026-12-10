package seg3102.carhms.domain.hiker.entities

import seg3102.carhms.domain.common.DomainException
import java.time.LocalDateTime

/** Code d'invitation à usage unique (racine de son propre agrégat, H3). */
class InvitationCode(
    val code: String,
    usedBy: String? = null,
    usedAt: LocalDateTime? = null,
) {
    var usedBy = usedBy; private set
    var usedAt = usedAt; private set

    val isUsed: Boolean get() = usedBy != null

    fun consume(hikerEmail: String, at: LocalDateTime) {
        if (isUsed) throw DomainException("code d'invitation invalide")
        usedBy = hikerEmail
        usedAt = at
    }
}
