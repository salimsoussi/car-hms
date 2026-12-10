package seg3102.carhms.domain.registration.repositories

import seg3102.carhms.domain.registration.entities.SignUp
import java.util.UUID

interface SignUpRepository {
    fun save(signUp: SignUp): SignUp
    fun find(signUpId: UUID): SignUp?
    fun findByHike(hikeId: UUID): List<SignUp>
    fun findByHiker(hikerEmail: String): List<SignUp>
}
