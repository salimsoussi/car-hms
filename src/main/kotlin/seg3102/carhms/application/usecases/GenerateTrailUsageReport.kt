package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.responses.TrailUsageReportDto
import java.time.LocalDate

/** CU-12 Générer un rapport d'utilisation des sentiers (administrateur). */
interface GenerateTrailUsageReport {
    /** Étape 3 : nombre de randonnées, de participants (H16) et de randonnées annulées ; null si la période est invalide. */
    fun generateReport(trailId: String, from: LocalDate, to: LocalDate): TrailUsageReportDto?
}
