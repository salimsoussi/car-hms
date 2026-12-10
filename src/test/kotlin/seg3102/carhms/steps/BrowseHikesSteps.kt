package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.HikeSearchDto
import seg3102.carhms.application.dtos.responses.HikeDetailsDto
import seg3102.carhms.application.dtos.responses.HikeSummaryDto
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Contrats de BrowseHikes : listOpenHikes, searchOpenHikes, listHikesMatchingSkillLevel, getHikeDetails. */
class BrowseHikesSteps(private val world: World) {

    private val openHikeIds = mutableListOf<UUID>()
    private var searchDate: LocalDate? = null
    private var searchDifficulty: String? = null

    @Suppress("UNCHECKED_CAST")
    private val summaries: List<HikeSummaryDto> get() = world.resultList as List<HikeSummaryDto>

    // --- listOpenHikes -------------------------------------------------------------------------

    @Given("des randonnées ouvertes, complètes, fermées et annulées existent")
    fun hikesOfEveryStatusExist() {
        val base = world.now.toLocalDate().plusDays(20)
        val late = world.hike(start = base.plusDays(3).atTime(9, 0))
        val early = world.hike(difficulty = Difficulty.FACILE, start = base.atTime(8, 0))
        world.fill(early.id, confirmed = 3)
        world.hike(status = HikeStatus.COMPLETE)
        world.hike(status = HikeStatus.FERMEE)
        world.hike(status = HikeStatus.ANNULEE)
        openHikeIds.addAll(listOf(early.id, late.id))
    }

    @Given("aucune randonnée n'est au statut ouverte")
    fun noOpenHike() {
        world.hike(status = HikeStatus.FERMEE)
        world.hike(status = HikeStatus.ANNULEE)
    }

    @When("un visiteur demande la liste des randonnées ouvertes")
    fun visitorListsOpenHikes() {
        world.resultList = world.browseHikes.listOpenHikes()
    }

    @Then("seules les randonnées au statut ouverte sont retournées")
    fun onlyOpenHikesReturned() {
        assertEquals(openHikeIds.toSet(), summaries.map { it.hikeId }.toSet())
    }

    @Then("elles sont triées par date et heure de début croissantes")
    fun sortedByStart() {
        assertEquals(summaries.sortedBy { it.startDateTime }, summaries)
    }

    @Then("chaque randonnée indique son titre, son sentier, sa date, sa difficulté, son organisateur et ses places restantes")
    fun eachSummaryIsComplete() {
        for (summary in summaries) {
            val hike = world.hikeRepository.find(summary.hikeId)!!
            assertEquals(hike.title, summary.title)
            assertEquals(world.trailRepository.find(hike.trailId)!!.name, summary.trailName)
            assertEquals(hike.startDateTime, summary.startDateTime)
            assertEquals(hike.difficulty.name, summary.difficulty)
            assertEquals("Max Tremblay", summary.organizerName)
            assertEquals(hike.capacity - world.registrationFacade.confirmedCount(hike.id), summary.remainingPlaces)
        }
        assertEquals(7, summaries.first().remainingPlaces)
    }

    // --- searchOpenHikes -----------------------------------------------------------------------

    @Given("des randonnées ouvertes existent sur les sentiers {string} et {string}")
    fun openHikesOnTrails(first: String, second: String) {
        val base = world.now.toLocalDate().plusDays(20)
        world.hike(trailName = first, start = base.plusDays(5).atTime(9, 0))
        world.hike(trailName = first, start = base.atTime(9, 0))
        world.hike(trailName = second, start = base.plusDays(1).atTime(9, 0))
        world.hike(trailName = first, status = HikeStatus.FERMEE)
    }

    @When("un visiteur recherche les randonnées ouvertes du sentier {string}")
    fun visitorSearchesByTrail(trailName: String) {
        world.resultList = world.browseHikes.searchOpenHikes(HikeSearchDto(trailName = trailName))
    }

    @Then("seules les randonnées ouvertes du sentier {string} sont retournées, triées par date")
    fun onlyOpenHikesOfTrail(trailName: String) {
        assertEquals(2, summaries.size)
        assertTrue(summaries.all { it.trailName == trailName })
        assertEquals(summaries.sortedBy { it.startDateTime }, summaries)
    }

    @Given("des randonnées ouvertes existent à plusieurs dates et difficultés")
    fun openHikesAtSeveralDates() {
        val day = LocalDate.of(2026, 11, 14)
        world.hike(Difficulty.MODERE, start = day.atTime(13, 0))
        world.hike(Difficulty.MODERE, start = day.atTime(9, 0))
        world.hike(Difficulty.DIFFICILE, start = day.atTime(9, 0))
        world.hike(Difficulty.MODERE, start = day.plusDays(1).atTime(9, 0))
        world.hike(Difficulty.MODERE, start = day.atTime(10, 0), status = HikeStatus.COMPLETE)
    }

    @When("un visiteur recherche les randonnées ouvertes du {string} de difficulté {string}")
    fun visitorSearchesByDateAndDifficulty(date: String, difficulty: String) {
        searchDate = World.date(date)
        searchDifficulty = difficulty
        world.resultList = world.browseHikes.searchOpenHikes(HikeSearchDto(date = searchDate, difficulty = difficulty))
    }

    @Then("seules les randonnées ouvertes de cette date et de cette difficulté sont retournées")
    fun onlyHikesOfDateAndDifficulty() {
        assertEquals(2, summaries.size)
        assertTrue(summaries.all { it.startDateTime.toLocalDate() == searchDate && it.difficulty == searchDifficulty })
        assertEquals(summaries.sortedBy { it.startDateTime }, summaries)
    }

    @Given("aucune randonnée ouverte ne correspond aux critères")
    fun noOpenHikeMatches() {
        world.hike(trailName = "Wolf")
        world.hike(trailName = "Lac Pink", status = HikeStatus.FERMEE)
    }

    @When("un visiteur lance la recherche")
    fun visitorSearches() {
        world.resultList = world.browseHikes.searchOpenHikes(HikeSearchDto(trailName = "Lac Pink"))
    }

    // --- listHikesMatchingSkillLevel -----------------------------------------------------------

    @Given("un randonneur {string} de niveau {string} est connecté")
    fun hikerWithLevelSignedIn(email: String, level: String) {
        world.hiker(email, SkillLevel.valueOf(level))
        world.currentHikerEmail = email
    }

    @Given("des randonnées ouvertes de difficulté {string}, {string}, {string} et {string} existent")
    fun openHikesOfDifficulties(d1: String, d2: String, d3: String, d4: String) {
        listOf(d1, d2, d3, d4).forEach { world.hike(Difficulty.valueOf(it)) }
        world.hike(Difficulty.MODERE, status = HikeStatus.FERMEE)
    }

    @When("le randonneur demande les randonnées adaptées à son niveau")
    fun hikerAsksMatchingHikes() {
        world.resultList = world.browseHikes.listHikesMatchingSkillLevel(world.currentHikerEmail!!)
    }

    @Given("le courriel ne correspond à aucun randonneur")
    fun emailMatchesNoHiker() {
        world.currentHikerEmail = "inconnu@mail.com"
    }

    @When("la liste adaptée est demandée")
    fun matchingListRequested() = hikerAsksMatchingHikes()

    @Then("les randonnées ouvertes de difficulté {string} et {string} sont retournées")
    fun hikesOfDifficultiesReturned(d1: String, d2: String) {
        assertEquals(listOf(d1, d2).sorted(), summaries.map { it.difficulty }.sorted())
    }

    @Then("aucune randonnée {string} ni {string} n'est retournée")
    fun noHikeOfDifficulties(d1: String, d2: String) {
        assertTrue(summaries.none { it.difficulty == d1 || it.difficulty == d2 })
    }

    // --- getHikeDetails ------------------------------------------------------------------------

    @Given("une randonnée ouverte de capacité {int} a {int} inscriptions confirmées")
    fun openHikeWithConfirmedSignUps(capacity: Int, confirmed: Int) {
        val hike = world.hike(capacity = capacity)
        world.fill(hike.id, confirmed)
    }

    @When("un visiteur demande le détail de cette randonnée")
    fun visitorAsksDetails() {
        world.result = world.browseHikes.getHikeDetails(world.currentHikeId!!)
    }

    @Given("aucune randonnée n'a l'identifiant demandé")
    fun noHikeWithId() {
        world.hike()
        world.currentHikeId = UUID.randomUUID()
    }

    @When("un visiteur demande son détail")
    fun visitorAsksItsDetails() = visitorAsksDetails()

    @Then("le système retourne le titre, la description, le sentier, la date et l'heure, la durée prévue, la date limite et l'organisateur")
    fun detailsReturned() {
        val details = assertNotNull(world.result as HikeDetailsDto?)
        val hike = world.currentHike
        assertEquals(hike.id, details.hikeId)
        assertEquals(hike.title, details.title)
        assertEquals(hike.description, details.description)
        assertEquals(hike.trailId, details.trail.trailId)
        assertEquals(hike.startDateTime, details.startDateTime)
        assertEquals(hike.expectedDuration, details.expectedDuration)
        assertEquals(hike.registrationDeadline, details.registrationDeadline)
        assertEquals("Max Tremblay", details.organizerName)
    }

    @Then("le nombre de places restantes est {int}")
    fun remainingPlaces(expected: Int) {
        assertEquals(expected, (world.result as HikeDetailsDto).remainingPlaces)
    }
}
