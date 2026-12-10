package seg3102.carhms.domain.registration.events

import seg3102.carhms.domain.common.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class SignUpConfirmed(
    val signUpId: UUID,
    val hikeId: UUID,
    val hikerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class SignUpWaitlisted(
    val signUpId: UUID,
    val hikeId: UUID,
    val hikerEmail: String,
    val position: Int,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class SignUpCancelled(
    val signUpId: UUID,
    val hikeId: UUID,
    val hikerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class SignUpPromoted(
    val signUpId: UUID,
    val hikeId: UUID,
    val hikerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent
