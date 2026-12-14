package seg3102.carhms.infrastructure.config

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import seg3102.carhms.application.dtos.queries.AddressCreateDto
import seg3102.carhms.application.dtos.queries.CertificationCreateDto
import seg3102.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3102.carhms.application.dtos.queries.HikeCreateDto
import seg3102.carhms.application.dtos.queries.HikerCreateDto
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.application.dtos.responses.TrailSummaryDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.hiker.entities.InvitationCode
import seg3102.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3102.carhms.infrastructure.security.Account
import seg3102.carhms.infrastructure.security.AccountRepository
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Données de démonstration (seulement si la base est vide). L'administrateur et les codes d'invitation sont créés
 * hors du système (H2, H3) ; tout le reste passe par les commandes de l'application.
 */
@Component
class DemoDataLoader(
    @Value("\${carhms.demo-data}") private val enabled: Boolean,
    private val accounts: AccountRepository,
    private val invitationCodes: InvitationCodeRepository,
    private val passwordEncoder: PasswordEncoder,
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val createHike: CreateHike,
    private val signUpForHike: SignUpForHike,
    private val clock: DateTimeService,
    private val tx: Transactions,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!enabled || accounts.count() > 0) return
        log.info("Chargement des données de démonstration")
        tx.run {
            accounts.insert(Account(ADMIN, passwordEncoder.encode(PASSWORD), AccountRepository.ADMIN))
            (1..20).forEach { invitationCodes.save(InvitationCode("CAIRN-%04d".format(it))) }
        }
        register("CAIRN-0001", ORGANIZER, "Max", "Gagnon", "AVANCE")
        register("CAIRN-0002", "ana@cairn.ca", "Ana", "Tremblay", "INTERMEDIAIRE")
        register("CAIRN-0003", "bob@cairn.ca", "Bob", "Roy", "DEBUTANT")
        tx.run {
            updateHiker.recordLeaderCertification(
                CertificationCreateDto(ADMIN, ORGANIZER, "CH-2026-117", LocalDate.of(2026, 1, 15),
                    LocalDate.of(2028, 1, 15), "DIFFICILE")
            )
        }

        val now = clock.now()
        val trails = tx.run { createHike.listAvailableTrails() }
        // Sentiers qui ont un vrai nom d'abord (la CCN numérote certains segments sans les nommer).
        val numbered = Regex("^Sentier \\d+$")
        val named = trails.sortedBy { if (numbered.matches(it.name)) 1 else 0 }
        fun trailFor(date: LocalDateTime, vararg difficulties: String): TrailSummaryDto? = named.firstOrNull { t ->
            t.difficulty in difficulties && Season.valueOf(t.season).includes(date.toLocalDate())
        }

        // Randonnée ouverte dans 10 jours, avec deux inscrits.
        val inTenDays = now.toLocalDate().plusDays(10).atTime(9, 0)
        trailFor(inTenDays, "MODERE", "FACILE")?.let { trail ->
            hike(trail, "Sortie au ${trail.name}", inTenDays, inTenDays.minusDays(2), 12)
                ?.also { signUp("ana@cairn.ca", it); signUp("bob@cairn.ca", it) }
        }
        // Petite randonnée presque complète dans 6 jours.
        val inSixDays = now.toLocalDate().plusDays(6).atTime(13, 0)
        trailFor(inSixDays, "FACILE", "MODERE")?.let { trail ->
            hike(trail, "Balade du samedi : ${trail.name}", inSixDays, inSixDays.minusDays(1), 2)
                ?.also { signUp("bob@cairn.ca", it) }
        }
        // Randonnée qui débute dans 30 h : date limite dans 5 minutes, rappel dû dans 6 h (ou en avançant l'horloge).
        val inThirtyHours = now.plusHours(30).withMinute(0).withSecond(0)
        trailFor(inThirtyHours, "FACILE", "MODERE", "DIFFICILE")?.let { trail ->
            hike(trail, "Rando express : ${trail.name}", inThirtyHours, now.plusMinutes(5), 8)
                ?.also { signUp("ana@cairn.ca", it); signUp("bob@cairn.ca", it) }
        }
        log.info("Données de démonstration prêtes : {} sentiers", trails.size)
    }

    private fun register(code: String, email: String, firstName: String, lastName: String, level: String) {
        tx.run {
            registerHiker.registerHiker(
                HikerCreateDto(
                    invitationCode = code,
                    email = email,
                    password = PASSWORD,
                    firstName = firstName,
                    lastName = lastName,
                    phoneNumber = "613-555-0100",
                    address = AddressCreateDto("75 avenue Laurier Est", "Ottawa", "K1N 6N5"),
                    dateOfBirth = LocalDate.of(1998, 4, 12),
                    emergencyContact = EmergencyContactCreateDto("Contact de $firstName", "613-555-0199"),
                    skillLevel = level,
                    waiverAccepted = true,
                )
            )
        }
    }

    private fun hike(trail: TrailSummaryDto, title: String, start: LocalDateTime, deadline: LocalDateTime, capacity: Int): UUID? =
        tx.run {
            createHike.createHike(
                HikeCreateDto(ORGANIZER, trail.trailId, title, "Sortie du club Cairn au parc de la Gatineau.",
                    start, Duration.ofHours(3), deadline, capacity)
            )
        }

    private fun signUp(email: String, hikeId: UUID) {
        tx.run { signUpForHike.signUpForHike(SignUpCreateDto(email, hikeId)) }
    }

    companion object {
        const val ADMIN = "admin@cairn.ca"
        const val ORGANIZER = "max@cairn.ca"
        const val PASSWORD = "Cairn2026!"
    }
}
