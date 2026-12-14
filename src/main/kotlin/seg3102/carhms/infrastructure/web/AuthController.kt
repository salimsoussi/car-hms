package seg3102.carhms.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.usecases.UpdateHiker

/** CU-03 Se connecter (CU-04 Se déconnecter est géré par Spring Security sur POST /api/auth/logout). */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authenticationManager: AuthenticationManager,
    private val securityContextRepository: SecurityContextRepository,
    private val updateHiker: UpdateHiker,
) {

    @PostMapping("/login")
    fun login(
        @RequestBody credentials: LoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): ResponseEntity<Any> {
        val authentication = try {
            authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(credentials.email.trim().lowercase(), credentials.password)
            )
        } catch (e: AuthenticationException) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(MessageDto("Courriel ou mot de passe invalide."))
        }
        request.getSession(true)
        request.changeSessionId()
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
        return ResponseEntity.ok(currentUser(authentication))
    }

    @GetMapping("/me")
    fun me(authentication: Authentication?): ResponseEntity<Any> =
        if (authentication == null || !authentication.isAuthenticated || authentication.name == "anonymousUser") {
            ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(MessageDto("Non connecté."))
        } else {
            ResponseEntity.ok(currentUser(authentication))
        }

    private fun currentUser(authentication: Authentication): CurrentUserDto {
        val roles = authentication.authorities.map { it.authority.removePrefix("ROLE_") }
        val profile = updateHiker.getHikerProfile(authentication.name)
        val name = profile?.let { "${it.firstName} ${it.lastName}" } ?: "Administrateur"
        return CurrentUserDto(authentication.name, roles, name)
    }
}
