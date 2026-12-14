package seg3102.carhms.infrastructure.security

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.IdentityService

/** Implémentation du service Identité : comptes en base, mots de passe hachés (BCrypt). */
@Component
class JdbcIdentityService(
    private val accounts: AccountRepository,
    private val passwordEncoder: PasswordEncoder,
) : IdentityService {

    override fun isAdministrator(email: String): Boolean = accounts.find(email)?.role == AccountRepository.ADMIN

    override fun createHikerAccount(email: String, password: String) {
        require(password.length >= 8) { "mot de passe trop court" }
        accounts.insert(Account(email, passwordEncoder.encode(password), AccountRepository.HIKER))
    }
}
