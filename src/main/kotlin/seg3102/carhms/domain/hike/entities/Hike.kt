package seg3102.carhms.domain.hike.entities

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.StatusChange
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

/** Randonnée (racine de l'agrégat Randonnée). */
class Hike(
    val id: UUID,
    val organizerEmail: String,
    val trailId: String,
    val difficulty: Difficulty,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val expectedDuration: Duration,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    createdAt: LocalDateTime,
    status: HikeStatus = HikeStatus.OUVERTE,
    reminderSent: Boolean = false,
    history: List<StatusChange> = emptyList(),
    val meetingPoint: MeetingPoint? = null,
) {
    var status = status; private set
    var reminderSent = reminderSent; private set

    private val statusChanges = history.ifEmpty { listOf(StatusChange(HikeStatus.OUVERTE, organizerEmail, createdAt)) }
        .toMutableList()

    /** Étapes du cycle de vie (la première consigne le créateur). */
    val history: List<StatusChange> get() = statusChanges.toList()

    init {
        if (title.isBlank()) throw DomainException("titre obligatoire")
        if (capacity <= 0) throw DomainException("capacité invalide")
        if (expectedDuration.isNegative || expectedDuration.isZero) throw DomainException("durée invalide")
        if (registrationDeadline.isAfter(startDateTime) ||
            registrationDeadline.isBefore(startDateTime.minusDays(14))
        ) throw DomainException("date limite invalide")
    }

    /** Statut au moment [now] : une randonnée non annulée dont le début est passé est terminée (H11). */
    fun effectiveStatus(now: LocalDateTime): HikeStatus =
        if (status != HikeStatus.ANNULEE && !now.isBefore(startDateTime)) HikeStatus.TERMINEE else status

    /** Inscriptions et annulations d'inscription permises (ouverte ou complète, date limite non atteinte). */
    fun acceptsRegistrationChanges(now: LocalDateTime): Boolean =
        (status == HikeStatus.OUVERTE || status == HikeStatus.COMPLETE) && now.isBefore(registrationDeadline)

    fun markFull(actor: String, at: LocalDateTime) {
        if (status != HikeStatus.OUVERTE) throw DomainException("la randonnée n'est pas ouverte")
        changeStatus(HikeStatus.COMPLETE, actor, at)
    }

    fun reopen(actor: String, at: LocalDateTime) {
        if (status != HikeStatus.COMPLETE) throw DomainException("la randonnée n'est pas complète")
        changeStatus(HikeStatus.OUVERTE, actor, at)
    }

    /** CU-08 : déclenché par la minuterie (H1). */
    fun close(at: LocalDateTime) {
        if (status != HikeStatus.OUVERTE && status != HikeStatus.COMPLETE) {
            throw DomainException("la randonnée n'est ni ouverte ni complète")
        }
        if (at.isBefore(registrationDeadline)) throw DomainException("date limite non atteinte")
        changeStatus(HikeStatus.FERMEE, SYSTEM_ACTOR, at)
    }

    /** CU-11 : par l'organisateur de la randonnée ou un administrateur. */
    fun cancel(requester: String, requesterIsAdministrator: Boolean, reason: String, at: LocalDateTime) {
        if (!requesterIsAdministrator && requester != organizerEmail) throw DomainException("demandeur non autorisé")
        if (reason.isBlank()) throw DomainException("motif obligatoire")
        if (status == HikeStatus.ANNULEE) throw DomainException("randonnée déjà annulée")
        if (!at.isBefore(startDateTime)) throw DomainException("randonnée commencée ou terminée")
        changeStatus(HikeStatus.ANNULEE, requester, at, reason)
    }

    /** Date limite atteinte et randonnée encore ouverte ou complète : la minuterie doit la fermer. */
    fun needsClosing(now: LocalDateTime): Boolean =
        (status == HikeStatus.OUVERTE || status == HikeStatus.COMPLETE) && !now.isBefore(registrationDeadline)

    /** CU-09 : rappel dû dans les 24 h avant le début, une seule fois (H15). */
    fun needsReminder(now: LocalDateTime): Boolean =
        status != HikeStatus.ANNULEE && !reminderSent &&
            !now.isBefore(startDateTime.minusHours(24)) && now.isBefore(startDateTime)

    fun markReminderSent(at: LocalDateTime) {
        if (!needsReminder(at)) throw DomainException("rappel non dû")
        reminderSent = true
    }

    private fun changeStatus(newStatus: HikeStatus, actor: String, at: LocalDateTime, reason: String? = null) {
        status = newStatus
        statusChanges.add(StatusChange(newStatus, actor, at, reason))
    }

    companion object {
        const val SYSTEM_ACTOR = "système"
    }
}
