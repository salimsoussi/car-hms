package seg3102.carhms.application.usecases

import java.util.UUID

/** CU-08 Fermer une randonnée (déclenché par la minuterie). */
interface CloseHike {
    /** Étape 2 : statut mis à fermée lorsque la date limite est atteinte. */
    fun closeHike(hikeId: UUID): Boolean

    /** Ferme toutes les randonnées dont la date limite est atteinte (appelé par la minuterie). */
    fun closeDueHikes(): Int
}
