package seg3102.carhms.domain.hike.facade

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import seg3102.carhms.domain.hike.valueobjects.OrganizerCredentials
import seg3102.carhms.domain.hike.valueobjects.TrailConditions
import java.time.LocalDateTime
import java.util.UUID

/** Façade du sous-domaine Randonnées. Les commandes lèvent DomainException en cas de refus. */
interface HikeFacade {
    fun createHike(
        organizer: OrganizerCredentials,
        trail: TrailConditions,
        plan: HikePlan,
        now: LocalDateTime,
    ): UUID

    fun findHike(hikeId: UUID): Hike?

    /** Randonnées au statut OUVERTE, triées par date et heure de début. */
    fun openHikes(): List<Hike>

    /** Toutes les randonnées, triées par date de début. */
    fun allHikes(): List<Hike>

    fun hikesOfTrail(trailId: String): List<Hike>

    fun hikesDueForClosing(now: LocalDateTime): List<Hike>

    fun hikesDueForReminder(now: LocalDateTime): List<Hike>

    fun markFull(hikeId: UUID, actor: String, now: LocalDateTime)

    fun reopen(hikeId: UUID, actor: String, now: LocalDateTime)

    fun closeHike(hikeId: UUID, now: LocalDateTime)

    fun cancelHike(hikeId: UUID, requester: String, requesterIsAdministrator: Boolean, reason: String, now: LocalDateTime)

    fun markReminderSent(hikeId: UUID, recipientCount: Int, now: LocalDateTime)
}
