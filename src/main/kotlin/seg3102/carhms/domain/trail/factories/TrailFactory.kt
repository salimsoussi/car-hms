package seg3102.carhms.domain.trail.factories

import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.valueobjects.TrailData

interface TrailFactory {
    fun createTrail(data: TrailData): Trail
}
