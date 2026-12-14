package seg3102.carhms.domain.trail.entities

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailData
import seg3102.carhms.domain.trail.valueobjects.TrailRoute
import java.time.LocalDate

/** Sentier de la CCN (racine de l'agrégat Sentier), copie locale. */
class Trail(
    val id: String,
    name: String,
    type: String,
    surface: String,
    difficulty: Difficulty,
    season: Season,
    sector: String,
    zone: String,
    parkingAvailable: Boolean,
    hikingAllowed: Boolean,
    startPoint: GeoPoint,
    route: TrailRoute = TrailRoute.EMPTY,
) {
    var name = name; private set
    var type = type; private set
    var surface = surface; private set
    var difficulty = difficulty; private set
    var season = season; private set
    var sector = sector; private set
    var zone = zone; private set
    var parkingAvailable = parkingAvailable; private set
    var hikingAllowed = hikingAllowed; private set
    var startPoint = startPoint; private set
    var route = route; private set

    fun isOpenOn(date: LocalDate): Boolean = season.includes(date)

    /** Met la copie locale à jour à partir des données reçues de la CCN. */
    fun refresh(data: TrailData) {
        require(data.trailId == id)
        name = data.name; type = data.type; surface = data.surface
        difficulty = data.difficulty; season = data.season
        sector = data.sector; zone = data.zone
        parkingAvailable = data.parkingAvailable; hikingAllowed = data.hikingAllowed
        startPoint = data.startPoint
        route = data.route
    }
}
