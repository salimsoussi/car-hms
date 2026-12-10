package seg3102.carhms.domain.hiker.events

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import java.time.LocalDateTime

data class HikerRegistered(
    val hikerEmail: String,
    val legalGuardianName: String?,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class InvitationCodeConsumed(
    val code: String,
    val hikerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class HikerInfoUpdated(
    val hikerEmail: String,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class MembershipStatusChanged(
    val hikerEmail: String,
    val previousStatus: MembershipStatus,
    val newStatus: MembershipStatus,
    override val occurredAt: LocalDateTime,
) : DomainEvent

data class LeaderCertificationRecorded(
    val hikerEmail: String,
    val certificateNumber: String,
    val organizerLevel: Difficulty,
    override val occurredAt: LocalDateTime,
) : DomainEvent
