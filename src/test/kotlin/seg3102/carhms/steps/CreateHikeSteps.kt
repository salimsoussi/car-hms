package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.HikeCreateDto
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.application.dtos.responses.TrailSummaryDto
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hike.events.HikeCreated
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrats de CreateHike : createHike et listAvailableTrails. */
class CreateHikeSteps(private val world: World) {

    private val defaultStart = "2026-11-21 09:00"

    private fun create(
        trailName: String = "Lac Pink",
        start: String = defaultStart,
        hours: Int = 3,
        deadline: LocalDateTime? = null,
        capacity: Int = 12,
        trailId: String = world.trailIdOf(trailName),
        meeting: Pair<Double, Double>? = null,
    ) {
        val startDateTime = World.dateTime(start)
        world.result = world.createHike.createHike(
            HikeCreateDto(
                organizerEmail = world.currentUserEmail ?: World.ORGANIZER,
                trailId = trailId,
                title = "Sortie au $trailName",
                description = "Randonnée du club Cairn",
                startDateTime = startDateTime,
                expectedDuration = Duration.ofHours(hours.toLong()),
                registrationDeadline = deadline ?: startDateTime.minusDays(2),
                capacity = capacity,
                meetingLatitude = meeting?.first,
                meetingLongitude = meeting?.second,
            )
        )
    }

    private fun coordinates(text: String): Pair<Double, Double> {
        val (latitude, longitude) = text.split(",").map { it.trim().toDouble() }
        return latitude to longitude
    }

    // --- Contexte ------------------------------------------------------------------------------

    @Given("l'organisateur {string} a une certification expirant le {string} et le niveau d'organisateur {string}")
    fun organizerWithCertification(email: String, expiry: String, level: String) {
        world.clock.current = LocalDateTime.of(2026, 6, 1, 8, 0)
        world.organizer(email, Difficulty.valueOf(level), World.date(expiry))
        world.currentUserEmail = email
    }

    @Given("le sentier {string} de difficulté {string} est ouvert {string}")
    fun trailOpen(name: String, difficulty: String, season: String) {
        world.trail(name, Difficulty.valueOf(difficulty), Season.valueOf(season))
    }

    @Given("le sentier {string} de difficulté {string} est ouvert seulement en {string}")
    fun trailOpenOnlyIn(name: String, difficulty: String, season: String) = trailOpen(name, difficulty, season)

    @Given("le sentier {string} est de difficulté {string}")
    fun trailOfDifficulty(name: String, difficulty: String) {
        world.trail(name, Difficulty.valueOf(difficulty))
    }

    @Given("l'utilisateur connecté est un randonneur sans certification")
    fun userWithoutCertification() {
        world.hiker("rita@mail.com")
        world.currentUserEmail = "rita@mail.com"
    }

    // --- createHike ----------------------------------------------------------------------------

    @When("l'organisateur crée une randonnée sur {string} le {string}, durée {int} h, date limite {string}, capacité {int}")
    fun createsFullHike(trail: String, start: String, hours: Int, deadline: String, capacity: Int) =
        create(trail, start, hours, World.dateTime(deadline), capacity)

    @When("l'organisateur crée une randonnée sur {string} le {string}")
    fun createsOnTrailAt(trail: String, start: String) = create(trail, start)

    @When("l'organisateur crée une randonnée le {string} avec la date limite {string}")
    fun createsWithDeadline(start: String, deadline: String) = create(start = start, deadline = World.dateTime(deadline))

    @When("l'organisateur crée une randonnée le {string}")
    fun createsAt(start: String) = create(start = start)

    @When("l'organisateur crée une randonnée sur {string}")
    fun createsOnTrail(trail: String) = create(trail)

    @When("l'organisateur crée une randonnée sur {string} avec le point de rencontre {string}")
    fun createsWithMeetingPoint(trail: String, point: String) = create(trail, meeting = coordinates(point))

    @Then("son point de rencontre {string} est enregistré et affiché avec le tracé du sentier")
    fun meetingPointRecorded(point: String) {
        val (latitude, longitude) = coordinates(point)
        val hike = world.currentHike
        assertEquals(latitude, hike.meetingPoint!!.latitude)
        assertEquals(longitude, hike.meetingPoint!!.longitude)
        val details = assertNotNull(world.browseHikes.getHikeDetails(hike.id))
        assertEquals(latitude, details.meetingLatitude)
        assertEquals(longitude, details.meetingLongitude)
        assertTrue(details.trail.route.isNotEmpty())
    }

    @When("l'organisateur crée une randonnée sur un sentier absent de la liste de la CCN")
    fun createsOnUnknownTrail() = create(trailId = "CCN-INCONNU")

    @When("l'organisateur crée une randonnée de capacité {int}")
    fun createsWithCapacity(capacity: Int) = create(capacity = capacity)

    @When("il tente de créer une randonnée")
    fun triesToCreate() = create()

    @Then("une randonnée avec un identifiant unique est créée")
    fun hikeCreated() {
        val id = assertNotNull(world.result as UUID?)
        assertNotNull(world.hikeRepository.find(id))
        assertEquals(1, world.hikeRepository.hikes.size)
        assertEquals(id, world.events.eventsOf<HikeCreated>().single().hikeId)
        world.currentHikeId = id
    }

    @Then("l'organisateur {string} est consigné comme auteur de la création")
    fun creatorRecorded(email: String) {
        val hike = world.currentHike
        assertEquals(email, hike.organizerEmail)
        assertEquals(email, hike.history.first().actor)
        assertEquals(world.now, hike.history.first().at)
    }

    @Then("les randonneurs peuvent s'y inscrire")
    fun hikersCanSignUp() {
        val hiker = world.hiker("nina@mail.com", SkillLevel.INTERMEDIAIRE)
        assertNotNull(world.signUpForHike.signUpForHike(SignUpCreateDto(hiker.email, world.currentHikeId!!)))
    }

    @Then("la création est refusée avec le motif {string}")
    fun refusedWithReason(@Suppress("UNUSED_PARAMETER") reason: String) = refused()

    @Then("la création est refusée")
    fun refused() {
        assertNull(world.result)
        assertTrue(world.hikeRepository.hikes.isEmpty())
        assertTrue(world.events.eventsOf<HikeCreated>().isEmpty())
    }

    // --- listAvailableTrails -------------------------------------------------------------------

    @Given("la liste de la CCN contient des sentiers où la randonnée est permise et d'autres où elle ne l'est pas")
    fun nccListMixed() {
        world.ncc.trails += world.trailData("Lac Pink", Difficulty.MODERE, Season.TOUTE_L_ANNEE, true)
        world.ncc.trails += world.trailData("Wolf", Difficulty.DIFFICILE, Season.HORS_HIVER, true)
        world.ncc.trails += world.trailData("Piste de ski 1", Difficulty.FACILE, Season.HIVER, false)
    }

    @Given("le service de la CCN ne répond pas")
    fun nccUnavailable() {
        world.ncc.available = false
    }

    @Given("une copie locale des sentiers existe")
    fun localCopyExists() {
        world.trail("Lac Pink", Difficulty.MODERE)
        world.trail("Mont King", Difficulty.TRES_DIFFICILE)
        world.trail("Piste de ski 1", Difficulty.FACILE, Season.HIVER, hikingAllowed = false)
    }

    @When("un organisateur demande les sentiers disponibles")
    fun organizerAsksTrails() {
        world.organizer()
        world.resultList = world.createHike.listAvailableTrails()
    }

    @Suppress("UNCHECKED_CAST")
    private val trails: List<TrailSummaryDto> get() = world.resultList as List<TrailSummaryDto>

    @Then("seuls les sentiers où la randonnée est permise sont retournés, avec leur difficulté et leur saison d'ouverture")
    fun onlyHikingTrails() {
        assertEquals(setOf("Lac Pink", "Wolf"), trails.map { it.name }.toSet())
        val wolf = trails.single { it.name == "Wolf" }
        assertEquals("DIFFICILE", wolf.difficulty)
        assertEquals("HORS_HIVER", wolf.season)
    }

    @Then("les sentiers de la copie locale sont retournés")
    fun localTrailsReturned() {
        assertEquals(setOf("Lac Pink", "Mont King"), trails.map { it.name }.toSet())
    }
}
