package seg3102.carhms.domain.hike.facade.implementation

import seg3102.carhms.domain.common.DomainEventEmitter
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.events.HikeBecameFull
import seg3102.carhms.domain.hike.events.HikeCancelled
import seg3102.carhms.domain.hike.events.HikeClosed
import seg3102.carhms.domain.hike.events.HikeCreated
import seg3102.carhms.domain.hike.events.HikeReminderSent
import seg3102.carhms.domain.hike.events.HikeReopened
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hike.services.HikeCreationPolicy
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.OrganizerCredentials
import seg3102.carhms.domain.hike.valueobjects.TrailConditions
import java.time.LocalDateTime
import java.util.UUID

class HikeFacadeImpl(
    private val hikeRepository: HikeRepository,
    private val hikeFactory: HikeFactory,
    private val eventEmitter: DomainEventEmitter,
) : HikeFacade {

    override fun createHike(
        organizer: OrganizerCredentials,
        trail: TrailConditions,
        plan: HikePlan,
        now: LocalDateTime,
    ): UUID {
        HikeCreationPolicy.verify(organizer, trail, plan, now)
        val hike = hikeFactory.createHike(organizer.email, trail.trailId, trail.difficulty, plan, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeCreated(hike.id, organizer.email, now))
        return hike.id
    }

    override fun findHike(hikeId: UUID): Hike? = hikeRepository.find(hikeId)

    override fun openHikes(): List<Hike> =
        hikeRepository.findAll().filter { it.status == HikeStatus.OUVERTE }.sortedBy { it.startDateTime }

    override fun allHikes(): List<Hike> = hikeRepository.findAll().sortedBy { it.startDateTime }

    override fun hikesOfTrail(trailId: String): List<Hike> = allHikes().filter { it.trailId == trailId }

    override fun hikesDueForClosing(now: LocalDateTime): List<Hike> = allHikes().filter { it.needsClosing(now) }

    override fun hikesDueForReminder(now: LocalDateTime): List<Hike> = allHikes().filter { it.needsReminder(now) }

    override fun markFull(hikeId: UUID, actor: String, now: LocalDateTime) {
        val hike = requireHike(hikeId)
        hike.markFull(actor, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeBecameFull(hikeId, actor, now))
    }

    override fun reopen(hikeId: UUID, actor: String, now: LocalDateTime) {
        val hike = requireHike(hikeId)
        hike.reopen(actor, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeReopened(hikeId, actor, now))
    }

    override fun closeHike(hikeId: UUID, now: LocalDateTime) {
        val hike = requireHike(hikeId)
        hike.close(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeClosed(hikeId, now))
    }

    override fun cancelHike(
        hikeId: UUID,
        requester: String,
        requesterIsAdministrator: Boolean,
        reason: String,
        now: LocalDateTime,
    ) {
        val hike = requireHike(hikeId)
        hike.cancel(requester, requesterIsAdministrator, reason, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeCancelled(hikeId, requester, reason, now))
    }

    override fun markReminderSent(hikeId: UUID, recipientCount: Int, now: LocalDateTime) {
        val hike = requireHike(hikeId)
        hike.markReminderSent(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeReminderSent(hikeId, recipientCount, now))
    }

    private fun requireHike(hikeId: UUID): Hike =
        hikeRepository.find(hikeId) ?: throw DomainException("randonnée inconnue")
}
