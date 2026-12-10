package seg3102.carhms.domain.hike.factories

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import java.time.LocalDateTime

interface HikeFactory {
    /** Crée une randonnée ouverte avec un identifiant unique. */
    fun createHike(
        organizerEmail: String,
        trailId: String,
        difficulty: Difficulty,
        plan: HikePlan,
        createdAt: LocalDateTime,
    ): Hike
}
