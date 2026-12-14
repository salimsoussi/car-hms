package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.responses.TrailUsageReportDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.reporting.HikeUsage
import seg3102.carhms.domain.reporting.TrailUsageReportService
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.time.LocalDate

/** CU-12 Générer un rapport d'utilisation (lecture seulement : aucun événement). */
class GenerateTrailUsageReportImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val dateTimeService: DateTimeService,
) : GenerateTrailUsageReport {

    override fun generateReport(trailId: String, from: LocalDate, to: LocalDate): TrailUsageReportDto? =
        refusalAsNull {
            val trail = trailFacade.findTrail(trailId) ?: return null
            val now = dateTimeService.now()
            val usages = hikeFacade.hikesOfTrail(trailId).map { hike ->
                HikeUsage(
                    trailId = hike.trailId,
                    date = hike.startDateTime.toLocalDate(),
                    cancelled = hike.status == HikeStatus.ANNULEE,
                    finished = hike.effectiveStatus(now) == HikeStatus.TERMINEE,
                    confirmedParticipants = registrationFacade.confirmedCount(hike.id),
                )
            }
            val report = TrailUsageReportService.compute(trailId, from, to, usages)
            TrailUsageReportDto(
                trailId = report.trailId,
                trailName = trail.name,
                from = report.from,
                to = report.to,
                hikeCount = report.hikeCount,
                participantCount = report.participantCount,
                cancelledHikeCount = report.cancelledHikeCount,
            )
        }
}
