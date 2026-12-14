package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import java.util.UUID

/** CU-08 Fermer une randonnée (minuterie, H1). */
class CloseHikeImpl(
    private val hikeFacade: HikeFacade,
    private val dateTimeService: DateTimeService,
) : CloseHike {

    override fun closeHike(hikeId: UUID): Boolean = refusalAsNull {
        hikeFacade.closeHike(hikeId, dateTimeService.now())
        true
    } ?: false

    override fun closeDueHikes(): Int =
        hikeFacade.hikesDueForClosing(dateTimeService.now()).count { closeHike(it.id) }
}
