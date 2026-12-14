package seg3102.carhms.infrastructure.web

import seg3102.carhms.application.dtos.queries.AddressCreateDto
import seg3102.carhms.application.dtos.queries.EmergencyContactCreateDto
import java.time.LocalDate
import java.time.LocalDateTime

/** Formats d'échange propres à l'API web ; les contrôleurs les traduisent en DTO de l'application. */

data class LoginRequest(val email: String, val password: String)

data class CurrentUserDto(
    val email: String,
    val roles: List<String>,
    val displayName: String,
)

data class MessageDto(val message: String)

data class CreateHikeRequest(
    val trailId: String,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val durationMinutes: Long,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val meetingLatitude: Double? = null,
    val meetingLongitude: Double? = null,
)

data class CancelHikeRequest(val reason: String)

data class ProfileUpdateRequest(
    val firstName: String,
    val lastName: String,
    val phoneNumber: String,
    val address: AddressCreateDto,
    val emergencyContact: EmergencyContactCreateDto,
)

data class MembershipRequest(val membershipStatus: String)

data class CertificationRequest(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: String,
)

data class ClockDto(val now: LocalDateTime, val offsetHours: Double)

data class ClockAdvanceRequest(val hours: Long)

data class TimerResultDto(val closedHikes: Int, val remindersSent: Int)
