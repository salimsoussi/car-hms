package seg3102.carhms.domain.trail.valueobjects

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season

/** Point de départ d'un sentier (utilisé pour les prévisions météo). */
data class GeoPoint(val latitude: Double, val longitude: Double, val description: String) {
    override fun toString(): String = description
}

/** Données d'un sentier traduites du modèle de la CCN (couche anticorruption). */
data class TrailData(
    val trailId: String,
    val name: String,
    val type: String,
    val surface: String,
    val difficulty: Difficulty,
    val season: Season,
    val sector: String,
    val zone: String,
    val parkingAvailable: Boolean,
    val hikingAllowed: Boolean,
    val startPoint: GeoPoint,
)
