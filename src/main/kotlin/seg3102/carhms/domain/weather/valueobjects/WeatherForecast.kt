package seg3102.carhms.domain.weather.valueobjects

import java.time.LocalDate

enum class Precipitation { AUCUNE, PLUIE, NEIGE }

/** Prévision au point de départ d'un sentier pour une date (sous-domaine générique Météo). */
data class WeatherForecast(val date: LocalDate, val precipitation: Precipitation) {

    /** Un avertissement est requis si de la pluie ou de la neige est prévue. */
    fun requiresWarning(): Boolean = precipitation != Precipitation.AUCUNE

    fun warningMessage(): String? = when (precipitation) {
        Precipitation.AUCUNE -> null
        Precipitation.PLUIE -> "Avertissement : de la pluie est prévue au point de départ."
        Precipitation.NEIGE -> "Avertissement : de la neige est prévue au point de départ."
    }
}
