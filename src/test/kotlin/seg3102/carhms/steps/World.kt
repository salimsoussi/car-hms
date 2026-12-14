package seg3102.carhms.steps

import seg3102.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3102.carhms.application.usecases.implementation.CancelHikeImpl
import seg3102.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3102.carhms.application.usecases.implementation.CloseHikeImpl
import seg3102.carhms.application.usecases.implementation.CreateHikeImpl
import seg3102.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3102.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3102.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3102.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.facade.implementation.HikeFacadeImpl
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.facade.implementation.HikerFacadeImpl
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.hiker.valueobjects.Waiver
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.facade.implementation.RegistrationFacadeImpl
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.facade.implementation.TrailFacadeImpl
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailData
import seg3102.carhms.domain.trail.valueobjects.TrailRoute
import seg3102.carhms.stubs.StubDateTimeService
import seg3102.carhms.stubs.StubDomainEventEmitter
import seg3102.carhms.stubs.StubEmailService
import seg3102.carhms.stubs.StubHikeFactory
import seg3102.carhms.stubs.StubHikeRepository
import seg3102.carhms.stubs.StubHikerFactory
import seg3102.carhms.stubs.StubHikerRepository
import seg3102.carhms.stubs.StubIdentityService
import seg3102.carhms.stubs.StubInvitationCodeRepository
import seg3102.carhms.stubs.StubNccTrailService
import seg3102.carhms.stubs.StubSignUpFactory
import seg3102.carhms.stubs.StubSignUpRepository
import seg3102.carhms.stubs.StubTrailFactory
import seg3102.carhms.stubs.StubTrailRepository
import seg3102.carhms.stubs.StubWeatherService
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * État partagé par les définitions d'étapes d'un scénario (injecté par PicoContainer,
 * une nouvelle instance par scénario). Assemble les stubs, les façades et les cas d'utilisation.
 */
class World {
    // --- stubs -------------------------------------------------------------------------------
    val clock = StubDateTimeService(LocalDateTime.of(2026, 11, 1, 8, 0))
    val events = StubDomainEventEmitter()
    val emails = StubEmailService()
    val weather = StubWeatherService()
    val ncc = StubNccTrailService()
    val identity = StubIdentityService()
    val hikeRepository = StubHikeRepository()
    val hikerRepository = StubHikerRepository()
    val invitationCodeRepository = StubInvitationCodeRepository()
    val trailRepository = StubTrailRepository()
    val signUpRepository = StubSignUpRepository()

    // --- façades du domaine ------------------------------------------------------------------
    val hikeFacade = HikeFacadeImpl(hikeRepository, StubHikeFactory(), events)
    val hikerFacade = HikerFacadeImpl(hikerRepository, invitationCodeRepository, StubHikerFactory(), events)
    val registrationFacade = RegistrationFacadeImpl(signUpRepository, StubSignUpFactory(), events)
    val trailFacade = TrailFacadeImpl(trailRepository, StubTrailFactory())

    // --- commandes de l'application ----------------------------------------------------------
    val browseHikes = BrowseHikesImpl(hikeFacade, registrationFacade, trailFacade, hikerFacade)
    val registerHiker = RegisterHikerImpl(hikerFacade, identity, clock)
    val signUpForHike = SignUpForHikeImpl(registrationFacade, hikeFacade, hikerFacade, emails, clock)
    val cancelSignUp = CancelSignUpImpl(registrationFacade, hikeFacade, emails, clock)
    val updateHiker = UpdateHikerImpl(hikerFacade, identity, clock)
    val closeHike = CloseHikeImpl(hikeFacade, clock)
    val sendHikeReminder = SendHikeReminderImpl(hikeFacade, registrationFacade, trailFacade, weather, emails, clock)
    val createHike = CreateHikeImpl(hikeFacade, trailFacade, hikerFacade, ncc, clock)
    val cancelHike = CancelHikeImpl(hikeFacade, registrationFacade, trailFacade, hikerFacade, identity, emails, clock)

    // --- état du scénario --------------------------------------------------------------------
    var currentHikeId: UUID? = null
    var currentHikerEmail: String? = null
    var currentUserEmail: String? = null
    var currentSignUpId: UUID? = null
    var result: Any? = null
    var resultList: List<Any> = emptyList()
    var statusBefore: HikeStatus? = null
    private var sequence = 0L

    val currentHike: Hike get() = hikeRepository.find(currentHikeId!!)!!

    val now: LocalDateTime get() = clock.current

    // --- données de départ (écrites directement dans les dépôts stubs) -----------------------

    fun trail(
        name: String,
        difficulty: Difficulty = Difficulty.MODERE,
        season: Season = Season.TOUTE_L_ANNEE,
        hikingAllowed: Boolean = true,
    ): Trail {
        val trail = Trail(
            id = trailIdOf(name), name = name, type = "Sentier", surface = "Terre battue",
            difficulty = difficulty, season = season, sector = "Gatineau", zone = "Parc de la Gatineau",
            parkingAvailable = true, hikingAllowed = hikingAllowed,
            startPoint = GeoPoint(45.5, -75.9, "Stationnement P-$name"),
            route = TrailRoute(listOf(listOf(GeoPoint(45.5, -75.9, ""), GeoPoint(45.51, -75.91, "")))),
        )
        trailRepository.save(trail)
        return trail
    }

    fun trailData(name: String, difficulty: Difficulty, season: Season, hikingAllowed: Boolean) = TrailData(
        trailId = trailIdOf(name), name = name, type = "Sentier", surface = "Terre battue",
        difficulty = difficulty, season = season, sector = "Gatineau", zone = "Parc de la Gatineau",
        parkingAvailable = true, hikingAllowed = hikingAllowed,
        startPoint = GeoPoint(45.5, -75.9, "Stationnement P-$name"),
    )

    fun trailIdOf(name: String) = "CCN-" + name.uppercase().replace(' ', '-')

    fun hiker(
        email: String,
        skillLevel: SkillLevel = SkillLevel.INTERMEDIAIRE,
        membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
        certification: LeaderCertification? = null,
    ): Hiker {
        val name = email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val hiker = Hiker(
            email = email, firstName = name, lastName = "Tremblay", phoneNumber = "613-555-0100",
            address = Address("1 rue Principale", "Ottawa", "K1N 6N5"),
            dateOfBirth = LocalDate.of(1995, 5, 5),
            emergencyContact = EmergencyContact("Paul Tremblay", "613-555-0199"),
            skillLevel = skillLevel,
            waiver = Waiver(now.minusMonths(6), null),
            membershipStatus = membershipStatus,
            certification = certification,
        )
        hikerRepository.save(hiker)
        return hiker
    }

    fun ensureHiker(email: String): Hiker = hikerRepository.find(email) ?: hiker(email)

    fun organizer(
        email: String = ORGANIZER,
        level: Difficulty = Difficulty.DIFFICILE,
        expiry: LocalDate = LocalDate.of(2027, 6, 30),
    ): Hiker = hiker(
        email, SkillLevel.AVANCE,
        certification = LeaderCertification("CH-${email.length}", LocalDate.of(2025, 1, 1), expiry, level),
    )

    fun administrator(email: String = ADMIN): String {
        identity.administrators.add(email)
        currentUserEmail = email
        return email
    }

    fun hike(
        difficulty: Difficulty = Difficulty.MODERE,
        trailName: String? = null,
        start: LocalDateTime = now.toLocalDate().plusDays(20).atTime(9, 0),
        deadline: LocalDateTime = start.minusDays(2),
        capacity: Int = 10,
        status: HikeStatus = HikeStatus.OUVERTE,
        organizerEmail: String = ORGANIZER,
        reminderSent: Boolean = false,
    ): Hike {
        if (hikerRepository.find(organizerEmail) == null) organizer(organizerEmail)
        val trail = trailRepository.find(trailIdOf(trailName ?: "Sentier $difficulty"))
            ?: trail(trailName ?: "Sentier $difficulty", difficulty)
        val hike = Hike(
            id = UUID.randomUUID(), organizerEmail = organizerEmail, trailId = trail.id,
            difficulty = trail.difficulty, title = "Randonnée ${trail.name} ${start.toLocalDate()}",
            description = "Sortie du club", startDateTime = start, expectedDuration = Duration.ofHours(3),
            registrationDeadline = deadline, capacity = capacity, createdAt = now.minusDays(30),
            status = status, reminderSent = reminderSent,
        )
        hikeRepository.save(hike)
        currentHikeId = hike.id
        return hike
    }

    fun signUp(hikeId: UUID, email: String, status: SignUpStatus): SignUp {
        ensureHiker(email)
        sequence++
        val signUp = SignUp(UUID.randomUUID(), hikeId, email, now.minusDays(10).plusMinutes(sequence), status)
        signUpRepository.save(signUp)
        return signUp
    }

    /** Ajoute des inscriptions confirmées et en attente de randonneurs génériques. */
    fun fill(hikeId: UUID, confirmed: Int, waitlisted: Int = 0, prefix: String = "r") {
        repeat(confirmed) { signUp(hikeId, "$prefix${sequence + 1}c@mail.com", SignUpStatus.CONFIRMEE) }
        repeat(waitlisted) { signUp(hikeId, "$prefix${sequence + 1}w@mail.com", SignUpStatus.EN_ATTENTE) }
    }

    fun signUpOf(email: String, hikeId: UUID = currentHikeId!!): SignUp? =
        signUpRepository.findByHike(hikeId).lastOrNull { it.hikerEmail == email }

    fun signUpsOfCurrentHike(): List<SignUp> = signUpRepository.findByHike(currentHikeId!!)

    companion object {
        const val ORGANIZER = "max@mail.com"
        const val ADMIN = "admin@cairn.ca"
        private val FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

        fun dateTime(text: String): LocalDateTime = LocalDateTime.parse(text, FORMAT)

        fun date(text: String): LocalDate = LocalDate.parse(text)

        /** « ouverte », « complète », « fermée », « annulée » -> statut. */
        fun hikeStatus(word: String): HikeStatus = when (word.lowercase()) {
            "ouverte" -> HikeStatus.OUVERTE
            "complète", "complete" -> HikeStatus.COMPLETE
            "fermée", "fermee" -> HikeStatus.FERMEE
            "terminée", "terminee" -> HikeStatus.TERMINEE
            "annulée", "annulee" -> HikeStatus.ANNULEE
            else -> throw IllegalArgumentException("statut inconnu : $word")
        }
    }
}
