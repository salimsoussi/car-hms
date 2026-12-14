package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Cycle de vie d'une randonnée (H11 : TERMINEE ajouté). */
enum class HikeStatus { OUVERTE, COMPLETE, FERMEE, TERMINEE, ANNULEE }

/** Étape du cycle de vie consignée avec son acteur (utilisateur ou « système ») et l'heure. */
data class StatusChange(
    val status: HikeStatus,
    val actor: String,
    val at: LocalDateTime,
    val reason: String? = null,
)

/** Point de rencontre choisi sur la carte par l'organisateur (fonctionnalité Carte de randonnée). */
data class MeetingPoint(val latitude: Double, val longitude: Double) {
    init {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            throw seg3102.carhms.domain.common.DomainException("point de rencontre invalide")
        }
    }
}

/** Informations saisies par l'organisateur (CU-10, étape 3). */
data class HikePlan(
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val expectedDuration: Duration,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val meetingPoint: MeetingPoint? = null,
)

/** Ce que le sous-domaine Randonnées doit savoir de l'organisateur (copie, pas une référence). */
data class OrganizerCredentials(
    val email: String,
    val organizerLevel: Difficulty?,
    val certificationIssueDate: LocalDate?,
    val certificationExpiryDate: LocalDate?,
) {
    fun isCertifiedOn(date: LocalDate): Boolean =
        certificationIssueDate != null && certificationExpiryDate != null &&
            !date.isBefore(certificationIssueDate) && !date.isAfter(certificationExpiryDate)
}

/** Ce que le sous-domaine Randonnées doit savoir du sentier choisi. */
data class TrailConditions(
    val trailId: String,
    val difficulty: Difficulty,
    val season: Season,
    val hikingAllowed: Boolean,
)
