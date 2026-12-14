package seg3102.carhms.infrastructure.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import seg3102.carhms.application.usecases.UpdateHiker

/**
 * Authentification par session (cookie HttpOnly) et autorisation par rôle :
 * ADMIN, HIKER, et ORGANIZER pour un randonneur qui a une certification de chef de randonnée.
 * Seule la consultation des randonnées ouvertes (et l'enregistrement avec un code d'invitation) est publique.
 */
@Configuration
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun userDetailsService(accounts: AccountRepository, updateHiker: UpdateHiker): UserDetailsService =
        UserDetailsService { username ->
            val account = accounts.find(username) ?: throw UsernameNotFoundException("compte inconnu")
            val authorities = mutableListOf(SimpleGrantedAuthority("ROLE_${account.role}"))
            if (account.role == AccountRepository.HIKER && updateHiker.getHikerProfile(account.email)?.organizerLevel != null) {
                authorities += SimpleGrantedAuthority("ROLE_ORGANIZER")
            }
            User(account.email, account.passwordHash, authorities)
        }

    @Bean
    fun authenticationManager(userDetailsService: UserDetailsService, encoder: PasswordEncoder): AuthenticationManager {
        val provider = DaoAuthenticationProvider()
        provider.setUserDetailsService(userDetailsService)
        provider.setPasswordEncoder(encoder)
        return ProviderManager(provider)
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity, contextRepository: SecurityContextRepository): SecurityFilterChain {
        http
            // API consommée seulement par le frontend servi sur la même origine (nginx), cookie SameSite=Lax.
            .csrf { it.disable() }
            .securityContext { it.securityContextRepository(contextRepository) }
            .authorizeHttpRequests {
                it
                    .requestMatchers("/error").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auth/me").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikers").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/hikes/matching").hasRole("HIKER")
                    .requestMatchers(HttpMethod.GET, "/api/hikes/cancellable").hasAnyRole("ORGANIZER", "ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/hikes", "/api/hikes/search", "/api/hikes/*").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasRole("ORGANIZER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/signups").hasRole("HIKER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/cancel").hasAnyRole("ORGANIZER", "ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/trails").hasAnyRole("ORGANIZER", "ADMIN")
                    .requestMatchers("/api/me/**").hasRole("HIKER")
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .anyRequest().denyAll()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout {
                it.logoutUrl("/api/auth/logout")
                    .logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.OK))
                    .invalidateHttpSession(true)
                    .deleteCookies("JSESSIONID")
            }
        return http.build()
    }
}
