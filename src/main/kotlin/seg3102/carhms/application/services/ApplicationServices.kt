package seg3102.carhms.application.services

import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailData
import seg3102.carhms.domain.weather.valueobjects.WeatherForecast
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Services extérieurs au domaine, déclarés comme interfaces.
 * Leurs implémentations réelles viendront au livrable 3 ; les contrats utilisent des stubs.
 */

/** Horloge du système (permet de fixer « maintenant » dans les contrats). */
interface DateTimeService {
    fun now(): LocalDateTime
}

/** Contenu d'un courriel de rappel (CU-09). */
data class HikeReminderContent(
    val hikeTitle: String,
    val startDateTime: LocalDateTime,
    val trailName: String,
    val startPoint: String,
    val weatherWarning: String?,
)

/** Service de courriel externe, sous-domaine générique Notifications (H14). */
interface EmailService {
    fun sendSignUpConfirmation(to: String, hikeTitle: String, startDateTime: LocalDateTime)
    fun sendWaitlistNotice(to: String, hikeTitle: String, position: Int)
    fun sendPromotionNotice(to: String, hikeTitle: String, startDateTime: LocalDateTime)
    fun sendHikeCancellationNotice(to: String, hikeTitle: String, reason: String)
    fun sendHikeReminder(to: String, reminder: HikeReminderContent)
}

/** Service météo externe ; lève une exception s'il est indisponible. */
interface WeatherService {
    fun forecast(location: GeoPoint, date: LocalDate): WeatherForecast
}

/** Liste des sentiers publiée par la CCN, traduite par la couche anticorruption ; lève une exception si indisponible. */
interface NccTrailService {
    fun fetchTrails(): List<TrailData>
}

/** Identité et accès, sous-domaine générique (Spring Security au livrable 3). */
interface IdentityService {
    fun isAdministrator(email: String): Boolean
    fun createHikerAccount(email: String, password: String)
}
