package seg3102.carhms.domain.hiker.factories

import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.valueobjects.HikerRegistration
import java.time.LocalDateTime

interface HikerFactory {
    /** Crée un randonneur avec une adhésion active et la décharge acceptée à [registeredAt]. */
    fun createHiker(registration: HikerRegistration, registeredAt: LocalDateTime): Hiker
}
