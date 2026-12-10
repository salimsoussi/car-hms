package seg3102.carhms.domain.hike.events

import seg3102.carhms.domain.common.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class HikeCreated(
    val hikeId: UUID,
    val organizerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikeBecameFull(
    val hikeId: UUID,
    val actor: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikeReopened(
    val hikeId: UUID,
    val actor: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikeClosed(
    val hikeId: UUID,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikeCancelled(
    val hikeId: UUID,
    val actor: String,
    val reason: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikeReminderSent(
    val hikeId: UUID,
    val recipientCount: Int,
    override val occurredAt: LocalDateTime,
) : DomainEvent
