package seg3102.carhms.infrastructure.scheduling

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.infrastructure.config.Transactions
import seg3102.carhms.infrastructure.web.TimerResultDto

/** Minuterie (acteur H1) : ferme les randonnées échues (CU-08) et envoie les rappels (CU-09). */
@Component
class HikeTimer(
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val tx: Transactions,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(initialDelay = 15000, fixedDelayString = "\${carhms.timer.delay-ms}")
    fun tick() {
        val result = runOnce()
        if (result.closedHikes > 0 || result.remindersSent > 0) {
            log.info("Minuterie : {} randonnée(s) fermée(s), {} rappel(s) envoyé(s)", result.closedHikes, result.remindersSent)
        }
    }

    fun runOnce(): TimerResultDto {
        val closed = tx.run { closeHike.closeDueHikes() }
        val reminders = tx.run { sendHikeReminder.sendDueReminders() }
        return TimerResultDto(closed, reminders)
    }
}
