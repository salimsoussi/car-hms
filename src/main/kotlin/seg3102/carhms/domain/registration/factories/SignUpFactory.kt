package seg3102.carhms.domain.registration.factories

import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.time.LocalDateTime
import java.util.UUID

interface SignUpFactory {
    fun createSignUp(hikeId: UUID, hikerEmail: String, signedUpAt: LocalDateTime, status: SignUpStatus): SignUp
}
