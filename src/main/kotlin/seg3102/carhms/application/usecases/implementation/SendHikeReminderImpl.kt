package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.HikeReminderContent
import seg3102.carhms.application.services.WeatherService
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.util.UUID

/** CU-09 Envoyer un rappel (minuterie, H1 ; service météo facultatif). */
class SendHikeReminderImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val weatherService: WeatherService,
    private val emailService: EmailService,
    private val dateTimeService: DateTimeService,
) : SendHikeReminder {

    override fun sendHikeReminder(hikeId: UUID): Boolean = refusalAsNull {
        val now = dateTimeService.now()
        val hike = hikeFacade.findHike(hikeId) ?: return false
        if (!hike.needsReminder(now)) return false
        val trail = trailFacade.findTrail(hike.trailId) ?: return false

        // Extension 2a : prévisions indisponibles -> rappel sans avertissement.
        val warning = try {
            weatherService.forecast(trail.startPoint, hike.startDateTime.toLocalDate()).warningMessage()
        } catch (e: Exception) {
            null
        }

        val confirmed = registrationFacade.confirmedSignUps(hike.id)
        val content = HikeReminderContent(
            hikeTitle = hike.title,
            startDateTime = hike.startDateTime,
            trailName = trail.name,
            startPoint = trail.startPoint.description,
            weatherWarning = warning,
        )
        confirmed.forEach { signUp -> sendQuietly { emailService.sendHikeReminder(signUp.hikerEmail, content) } }

        hikeFacade.markReminderSent(hike.id, confirmed.size, now)
        true
    } ?: false

    override fun sendDueReminders(): Int =
        hikeFacade.hikesDueForReminder(dateTimeService.now()).count { sendHikeReminder(it.id) }
}
