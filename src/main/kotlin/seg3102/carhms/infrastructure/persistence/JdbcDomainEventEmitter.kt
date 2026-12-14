package seg3102.carhms.infrastructure.persistence

import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Component
import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.common.DomainEventEmitter

/** Consigne chaque événement de domaine dans la table domain_events (journal d'audit) et dans les logs. */
@Component
class JdbcDomainEventEmitter(private val jdbc: NamedParameterJdbcTemplate) : DomainEventEmitter {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun emit(event: DomainEvent) {
        log.info("Événement de domaine : {}", event)
        jdbc.update(
            "INSERT INTO domain_events (event_type, payload, occurred_at) VALUES (:type, :payload, :at)",
            mapOf("type" to event.javaClass.simpleName, "payload" to event.toString(), "at" to event.occurredAt),
        )
    }
}
