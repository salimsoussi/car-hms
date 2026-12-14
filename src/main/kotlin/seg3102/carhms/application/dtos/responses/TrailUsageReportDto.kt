package seg3102.carhms.application.dtos.responses

import java.time.LocalDate

data class TrailUsageReportDto(
    val trailId: String,
    val trailName: String,
    val from: LocalDate,
    val to: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int,
)
