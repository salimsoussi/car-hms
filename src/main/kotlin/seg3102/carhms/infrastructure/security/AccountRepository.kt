package seg3102.carhms.infrastructure.security

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository

/** Comptes de connexion (sous-domaine générique Identité). Les mots de passe sont hachés avec BCrypt. */
data class Account(val email: String, val passwordHash: String, val role: String)

@Repository
class AccountRepository(private val jdbc: NamedParameterJdbcTemplate) {

    fun find(email: String): Account? =
        jdbc.query("SELECT * FROM accounts WHERE email = :email", mapOf("email" to email.trim().lowercase())) { rs, _ ->
            Account(rs.getString("email"), rs.getString("password_hash"), rs.getString("role"))
        }.firstOrNull()

    fun insert(account: Account) {
        jdbc.update(
            "INSERT INTO accounts (email, password_hash, role) VALUES (:email, :hash, :role)",
            mapOf("email" to account.email.trim().lowercase(), "hash" to account.passwordHash, "role" to account.role),
        )
    }

    fun count(): Int =
        jdbc.queryForObject("SELECT COUNT(*) FROM accounts", emptyMap<String, Any>(), Int::class.java) ?: 0

    companion object {
        const val ADMIN = "ADMIN"
        const val HIKER = "HIKER"
    }
}
