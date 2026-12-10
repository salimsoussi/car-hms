package seg3102.carhms.stubs

import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.HikeReminderContent
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.services.NccTrailService
import seg3102.carhms.application.services.WeatherService
import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.common.DomainEventEmitter
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailData
import seg3102.carhms.domain.weather.valueobjects.Precipitation
import seg3102.carhms.domain.weather.valueobjects.WeatherForecast
import java.time.LocalDate
import java.time.LocalDateTime

/** Émetteur d'événements qui garde les événements pour les vérifier. */
class StubDomainEventEmitter : DomainEventEmitter {
    val events = mutableListOf<DomainEvent>()
    override fun emit(event: DomainEvent) { events.add(event) }
    inline fun <reified T : DomainEvent> eventsOf(): List<T> = events.filterIsInstance<T>()
}

class StubDateTimeService(var current: LocalDateTime) : DateTimeService {
    override fun now(): LocalDateTime = current
}

/** Courriel demandé au service de courriel. */
data class SentEmail(
    val kind: String,
    val to: String,
    val hikeTitle: String,
    val position: Int? = null,
    val reason: String? = null,
    val reminder: HikeReminderContent? = null,
)

class StubEmailService : EmailService {
    val sent = mutableListOf<SentEmail>()

    override fun sendSignUpConfirmation(to: String, hikeTitle: String, startDateTime: LocalDateTime) {
        sent.add(SentEmail(CONFIRMATION, to, hikeTitle))
    }

    override fun sendWaitlistNotice(to: String, hikeTitle: String, position: Int) {
        sent.add(SentEmail(WAITLIST, to, hikeTitle, position = position))
    }

    override fun sendPromotionNotice(to: String, hikeTitle: String, startDateTime: LocalDateTime) {
        sent.add(SentEmail(PROMOTION, to, hikeTitle))
    }

    override fun sendHikeCancellationNotice(to: String, hikeTitle: String, reason: String) {
        sent.add(SentEmail(CANCELLATION, to, hikeTitle, reason = reason))
    }

    override fun sendHikeReminder(to: String, reminder: HikeReminderContent) {
        sent.add(SentEmail(REMINDER, to, reminder.hikeTitle, reminder = reminder))
    }

    fun of(kind: String) = sent.filter { it.kind == kind }

    companion object {
        const val CONFIRMATION = "confirmation"
        const val WAITLIST = "liste d'attente"
        const val PROMOTION = "promotion"
        const val CANCELLATION = "annulation"
        const val REMINDER = "rappel"
    }
}

class StubWeatherService : WeatherService {
    var precipitation: Precipitation? = Precipitation.AUCUNE // null = service indisponible

    override fun forecast(location: GeoPoint, date: LocalDate): WeatherForecast {
        val p = precipitation ?: throw IllegalStateException("service météo indisponible")
        return WeatherForecast(date, p)
    }
}

class StubNccTrailService : NccTrailService {
    var available = true
    val trails = mutableListOf<TrailData>()

    override fun fetchTrails(): List<TrailData> {
        if (!available) throw IllegalStateException("CCN indisponible")
        return trails.toList()
    }
}

class StubIdentityService : IdentityService {
    val administrators = mutableSetOf<String>()
    val accounts = mutableMapOf<String, String>()

    override fun isAdministrator(email: String): Boolean = email in administrators
    override fun createHikerAccount(email: String, password: String) { accounts[email] = password }
}
