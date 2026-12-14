package seg3102.carhms.infrastructure.config

import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

/**
 * Chaque appel d'une commande de l'application par un adaptateur (contrôleur, minuterie) s'exécute dans une
 * transaction. Les classes de l'application restent sans annotation Spring.
 */
@Component
class Transactions(transactionManager: PlatformTransactionManager) {

    private val template = TransactionTemplate(transactionManager)

    fun <T> run(block: () -> T): T {
        @Suppress("UNCHECKED_CAST")
        return template.execute { block() } as T
    }
}
