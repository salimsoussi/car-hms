package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hike.events.HikeBecameFull
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.registration.events.SignUpConfirmed
import seg3102.carhms.domain.registration.events.SignUpWaitlisted
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.stubs.StubEmailService
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrat de SignUpForHike.signUpForHike. */
class SignUpForHikeSteps(private val world: World) {

    private val hikerEmail: String get() = world.currentHikerEmail!!

    private fun signUp() {
        world.result = world.signUpForHike.signUpForHike(SignUpCreateDto(hikerEmail, world.currentHikeId!!))
    }

    private fun createdSignUp() = world.signUpRepository.find(assertNotNull(world.result as UUID?))!!

    @Given("un randonneur {string} de niveau {string} a une adhésion active")
    fun hikerWithActiveMembership(email: String, level: String) {
        world.hiker(email, SkillLevel.valueOf(level))
        world.currentHikerEmail = email
    }

    @Given("une randonnée ouverte de difficulté {string} et de capacité {int} existe")
    fun openHikeWithCapacity(difficulty: String, capacity: Int) {
        world.hike(Difficulty.valueOf(difficulty), capacity = capacity)
    }

    @Given("une randonnée ouverte de difficulté {string} existe")
    fun openHikeOfDifficulty(difficulty: String) {
        world.hike(Difficulty.valueOf(difficulty))
    }

    @Given("la randonnée a {int} inscriptions confirmées")
    fun hikeHasConfirmedSignUps(count: Int) {
        world.fill(world.currentHikeId!!, count)
    }

    @Given("la randonnée est complète et a {int} inscriptions en liste d'attente")
    fun hikeIsFullWithWaitlist(waitlisted: Int) {
        val hike = world.currentHike
        world.fill(hike.id, confirmed = hike.capacity)
        hike.markFull(World.ORGANIZER, world.now.minusDays(1))
        world.hikeRepository.save(hike)
        world.fill(hike.id, confirmed = 0, waitlisted = waitlisted)
    }

    @Given("l'adhésion du randonneur est suspendue")
    fun membershipSuspended() {
        val hiker = world.hikerRepository.find(hikerEmail)!!
        hiker.changeMembershipStatus(MembershipStatus.SUSPENDUE)
        world.hikerRepository.save(hiker)
    }

    @Given("le randonneur a déjà une inscription confirmée à cette randonnée")
    fun alreadySignedUp() {
        world.signUp(world.currentHikeId!!, hikerEmail, SignUpStatus.CONFIRMEE)
    }

    @Given("la randonnée est fermée")
    fun hikeIsClosed() {
        world.hike(world.currentHike.difficulty, status = HikeStatus.FERMEE)
    }

    @When("le randonneur s'inscrit à la randonnée")
    fun hikerSignsUp() = signUp()

    @When("il s'inscrit de nouveau")
    fun hikerSignsUpAgain() = signUp()

    @When("le randonneur de niveau {string} s'y inscrit")
    fun hikerOfLevelSignsUp(level: String) {
        assertEquals(SkillLevel.valueOf(level), world.hikerRepository.find(hikerEmail)!!.skillLevel)
        signUp()
    }

    @Then("une inscription confirmée est créée avec l'heure de l'inscription")
    fun confirmedSignUpWithTime() {
        val signUp = createdSignUp()
        assertEquals(SignUpStatus.CONFIRMEE, signUp.status)
        assertEquals(world.now, signUp.signedUpAt)
        assertTrue(world.events.eventsOf<SignUpConfirmed>().any { it.signUpId == signUp.id })
    }

    @Then("une inscription confirmée est créée")
    fun confirmedSignUp() {
        assertEquals(SignUpStatus.CONFIRMEE, createdSignUp().status)
    }

    @Then("un courriel de confirmation est demandé au service de courriel")
    fun confirmationEmailRequested() {
        assertEquals(listOf(hikerEmail), world.emails.of(StubEmailService.CONFIRMATION).map { it.to })
    }

    @Then("l'utilisateur à l'origine de l'étape est consigné")
    fun stepActorRecorded() {
        val last = world.currentHike.history.last()
        assertEquals(HikeStatus.COMPLETE, last.status)
        assertEquals(hikerEmail, last.actor)
        assertEquals(world.now, last.at)
        assertTrue(world.events.eventsOf<HikeBecameFull>().any { it.actor == hikerEmail })
    }

    @Then("une inscription en liste d'attente est créée en position {int}")
    fun waitlistedSignUp(position: Int) {
        val signUp = createdSignUp()
        assertEquals(SignUpStatus.EN_ATTENTE, signUp.status)
        assertEquals(position, world.registrationFacade.waitlistPosition(signUp.id))
        assertEquals(position, world.events.eventsOf<SignUpWaitlisted>().single().position)
    }

    @Then("un courriel indiquant la position {int} est demandé")
    fun waitlistEmailRequested(position: Int) {
        val email = world.emails.of(StubEmailService.WAITLIST).single()
        assertEquals(hikerEmail, email.to)
        assertEquals(position, email.position)
    }

    @Then("l'inscription est {string}")
    fun signUpOutcome(outcome: String) {
        when (outcome) {
            "acceptée" -> assertNotNull(world.result)
            "refusée" -> assertNull(world.result)
            else -> throw IllegalArgumentException(outcome)
        }
    }

    @Then("l'inscription est refusée et aucune inscription n'est créée")
    fun refusedNothingCreated() {
        assertNull(world.result)
        assertNull(world.signUpOf(hikerEmail))
        assertTrue(world.emails.sent.isEmpty())
    }

    @Then("l'inscription est refusée")
    fun refused() {
        assertNull(world.result)
        assertTrue(world.events.events.isEmpty())
    }
}
