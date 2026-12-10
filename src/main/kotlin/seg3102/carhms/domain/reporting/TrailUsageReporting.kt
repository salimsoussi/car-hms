package seg3102.carhms.domain.reporting

import seg3102.carhms.domain.common.DomainException
import java.time.LocalDate

/** Données d'une randonnée nécessaires au rapport (copie, pas une référence). */
data class HikeUsage(
    val trailId: String,
    val date: LocalDate,
    val cancelled: Boolean,
    val finished: Boolean,
    val confirmedParticipants: Int,
)

/** Rapport d'utilisation d'un sentier pour une période (objet-valeur). */
data class TrailUsageReport(
    val trailId: String,
    val from: LocalDate,
    val to: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
)

/** Service de domaine : calcul du rapport (H16 : participants = confirmés des randonnées terminées). */
object TrailUsageReportService {
    fun compute(trailId: String, from: LocalDate, to: LocalDate, hikes: List<HikeUsage>): TrailUsageReport {
        if (to.isBefore(from)) throw DomainException("date de fin avant la date de début")
        val inPeriod = hikes.filter { it.trailId == trailId && !it.date.isBefore(from) && !it.date.isAfter(to) }
        return TrailUsageReport(
            trailId = trailId,
            from = from,
            to = to,
            hikeCount = inPeriod.count { !it.cancelled },
            participantCount = inPeriod.filter { it.finished }.sumOf { it.confirmedParticipants },
            cancelledHikeCount = inPeriod.count { it.cancelled },
        )
    }
}
