package seg3102.carhms.infrastructure.services

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.HikeReminderContent
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Envoi des courriels par SMTP (Mailpit dans Docker Compose). Une exception est attrapée par le cas d'utilisation (H14). */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    @Value("\${carhms.mail-from}") private val from: String,
) : EmailService {

    private val log = LoggerFactory.getLogger(javaClass)
    private val format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy 'à' HH'h'mm", Locale.CANADA_FRENCH)

    override fun sendSignUpConfirmation(to: String, hikeTitle: String, startDateTime: LocalDateTime) =
        send(to, "Inscription confirmée : $hikeTitle",
            "Votre inscription à « $hikeTitle » du ${format.format(startDateTime)} est confirmée.\n\nLe club Cairn")

    override fun sendWaitlistNotice(to: String, hikeTitle: String, position: Int) =
        send(to, "Liste d'attente : $hikeTitle",
            "La randonnée « $hikeTitle » est complète. Vous êtes en position $position de la liste d'attente.\n" +
                "Vous serez avisé si une place se libère.\n\nLe club Cairn")

    override fun sendPromotionNotice(to: String, hikeTitle: String, startDateTime: LocalDateTime) =
        send(to, "Une place s'est libérée : $hikeTitle",
            "Une place s'est libérée. Votre inscription à « $hikeTitle » du ${format.format(startDateTime)} " +
                "est maintenant confirmée.\n\nLe club Cairn")

    override fun sendHikeCancellationNotice(to: String, hikeTitle: String, reason: String) =
        send(to, "Randonnée annulée : $hikeTitle",
            "La randonnée « $hikeTitle » est annulée.\nMotif : $reason\n\nLe club Cairn")

    override fun sendHikeReminder(to: String, reminder: HikeReminderContent) {
        val warning = reminder.weatherWarning?.let { "\n\n$it" } ?: ""
        send(to, "Rappel : ${reminder.hikeTitle} demain",
            "Rappel : « ${reminder.hikeTitle} » commence le ${format.format(reminder.startDateTime)}.\n" +
                "Sentier : ${reminder.trailName}\nPoint de départ : ${reminder.startPoint}$warning\n\nLe club Cairn")
    }

    private fun send(to: String, subject: String, text: String) {
        val message = SimpleMailMessage()
        message.from = from
        message.setTo(to)
        message.subject = subject
        message.text = text
        mailSender.send(message)
        log.info("Courriel envoyé à {} : {}", to, subject)
    }
}
