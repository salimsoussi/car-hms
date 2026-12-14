package seg3102.carhms.infrastructure.services

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.DateTimeService
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicReference

/**
 * Horloge du système. Un décalage peut être ajouté par l'administrateur pour les tests et la démonstration
 * (déclencher la fermeture et les rappels sans attendre une échéance réelle).
 */
@Component
class SimulatedDateTimeService(@Value("\${carhms.zone}") zone: String) : DateTimeService {

    private val zoneId = ZoneId.of(zone)
    private val offset = AtomicReference(Duration.ZERO)

    override fun now(): LocalDateTime = LocalDateTime.now(zoneId).plus(offset.get()).withNano(0)

    fun advance(duration: Duration) {
        offset.updateAndGet { it.plus(duration) }
    }

    fun reset() {
        offset.set(Duration.ZERO)
    }

    fun offset(): Duration = offset.get()
}
