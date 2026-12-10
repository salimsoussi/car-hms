package seg3102.carhms.domain.hike.services

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import seg3102.carhms.domain.hike.valueobjects.OrganizerCredentials
import seg3102.carhms.domain.hike.valueobjects.TrailConditions
import java.time.LocalDateTime

/**
 * Service de domaine : règles de création d'une randonnée qui touchent d'autres agrégats
 * (sentier et organisateur). Les règles propres à la randonnée sont dans Hike.
 */
object HikeCreationPolicy {
    fun verify(organizer: OrganizerCredentials, trail: TrailConditions, plan: HikePlan, now: LocalDateTime) {
        val date = plan.startDateTime.toLocalDate()
        if (organizer.organizerLevel == null) throw DomainException("l'utilisateur n'est pas organisateur")
        if (!trail.hikingAllowed) throw DomainException("randonnée non permise sur ce sentier")
        if (!plan.startDateTime.isAfter(now)) throw DomainException("date de la randonnée passée")
        if (!trail.season.includes(date)) throw DomainException("hors de la saison d'ouverture")
        if (plan.registrationDeadline.isAfter(plan.startDateTime) ||
            plan.registrationDeadline.isBefore(plan.startDateTime.minusDays(14))
        ) throw DomainException("date limite invalide")
        if (!organizer.isCertifiedOn(date)) throw DomainException("certification non valide à la date de la randonnée")
        if (!trail.difficulty.isAtMost(organizer.organizerLevel)) throw DomainException("niveau d'organisateur insuffisant")
        if (plan.capacity <= 0) throw DomainException("capacité invalide")
    }
}
