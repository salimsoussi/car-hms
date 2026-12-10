package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.SignUpCancelDto
import seg3102.carhms.application.dtos.responses.SignUpSummaryDto
import seg3102.carhms.domain.hike.events.HikeReopened
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.registration.events.SignUpCancelled
import seg3102.carhms.domain.registration.events.SignUpPromoted
import seg3102.carhms.domain.registration.services.Waitlist
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.stubs.StubEmailService
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrats de CancelSignUp : cancelSignUp et listActiveSignUps. */
class CancelSignUpSteps(private val world: World) {

    private var followerEmail: String? = null
    private val expectedIds = mutableSetOf<UUID>()
    private val excludedIds = mutableSetOf<UUID>()
    private var waitlistedId: UUID? = null

    // --- cancelSignUp --------------------------------------------------------------------------

    @Given("une randonnée complète a {int} inscriptions en liste d'attente, {string} en position 1")
    fun fullHikeWithWaitlist(waitlisted: Int, first: String) {
        val hike = world.hike(capacity = 3, status = HikeStatus.COMPLETE)
        world.fill(hike.id, confirmed = 2)
        world.signUp(hike.id, first, SignUpStatus.EN_ATTENTE)
        world.fill(hike.id, confirmed = 0, waitlisted = waitlisted - 1)
    }

    @Given("une randonnée complète n'a aucune inscription en liste d'attente")
    fun fullHikeWithoutWaitlist() {
        val hike = world.hike(capacity = 3, status = HikeStatus.COMPLETE)
        world.fill(hike.id, confirmed = 2)
    }

    @Given("{string} y a une inscription confirmée")
    fun hasConfirmedSignUp(email: String) {
        world.signUp(world.currentHikeId!!, email, SignUpStatus.CONFIRMEE)
    }

    @Given("{string} est en position {int} de la liste d'attente")
    fun isAtWaitlistPosition(email: String, position: Int) {
        val hike = world.hike(capacity = 2, status = HikeStatus.COMPLETE)
        world.fill(hike.id, confirmed = 2, waitlisted = position - 1)
        world.signUp(hike.id, email, SignUpStatus.EN_ATTENTE)
        followerEmail = "carl@mail.com"
        world.signUp(hike.id, followerEmail!!, SignUpStatus.EN_ATTENTE)
    }

    @Given("{string} a une inscription confirmée à une randonnée fermée")
    fun confirmedSignUpToClosedHike(email: String) {
        val hike = world.hike(status = HikeStatus.FERMEE)
        world.signUp(hike.id, email, SignUpStatus.CONFIRMEE)
    }

    @Given("l'inscription appartient à {string}")
    fun signUpBelongsTo(owner: String) {
        val hike = world.hike()
        world.currentSignUpId = world.signUp(hike.id, owner, SignUpStatus.CONFIRMEE).id
    }

    @When("{string} annule son inscription")
    fun cancelsOwnSignUp(email: String) {
        val signUp = world.signUpOf(email)!!
        world.currentSignUpId = signUp.id
        world.statusBefore = world.currentHike.status
        world.result = world.cancelSignUp.cancelSignUp(SignUpCancelDto(email, signUp.id))
    }

    @When("{string} tente d'annuler cette inscription")
    fun triesToCancelThatSignUp(email: String) {
        world.ensureHiker(email)
        world.result = world.cancelSignUp.cancelSignUp(SignUpCancelDto(email, world.currentSignUpId!!))
    }

    @Then("l'inscription de {string} est annulée")
    fun signUpOfIsCancelled(email: String) {
        assertEquals(true, world.result)
        assertEquals(SignUpStatus.ANNULEE, world.signUpOf(email)!!.status)
        assertTrue(world.events.eventsOf<SignUpCancelled>().any { it.hikerEmail == email })
    }

    @Then("l'inscription de {string} devient confirmée")
    fun signUpOfBecomesConfirmed(email: String) {
        assertEquals(SignUpStatus.CONFIRMEE, world.signUpOf(email)!!.status)
        assertTrue(world.events.eventsOf<SignUpPromoted>().any { it.hikerEmail == email })
    }

    @Then("un courriel de promotion est demandé pour {string}")
    fun promotionEmailRequested(email: String) {
        assertEquals(listOf(email), world.emails.of(StubEmailService.PROMOTION).map { it.to })
    }

    @Then("l'autre inscription en attente passe en position 1")
    fun otherWaitlistedMovesUp() {
        val waiting = Waitlist.ordered(world.signUpsOfCurrentHike())
        assertEquals(1, waiting.size)
        assertEquals(1, world.registrationFacade.waitlistPosition(waiting.single().id))
    }

    @Then("l'inscription est annulée")
    fun signUpIsCancelled() {
        assertEquals(true, world.result)
        assertEquals(SignUpStatus.ANNULEE, world.signUpRepository.find(world.currentSignUpId!!)!!.status)
    }

    @Then("l'inscription est annulée et les positions suivantes avancent d'un rang")
    fun cancelledAndPositionsMoveUp() {
        signUpIsCancelled()
        assertEquals(1, world.registrationFacade.waitlistPosition(world.signUpOf(followerEmail!!)!!.id))
        assertTrue(world.events.eventsOf<SignUpPromoted>().isEmpty())
    }

    @Then("le statut de la randonnée ne change pas")
    fun hikeStatusUnchanged() {
        assertEquals(world.statusBefore, world.currentHike.status)
        assertTrue(world.events.eventsOf<HikeReopened>().isEmpty())
    }

    @Then("l'annulation est refusée et l'inscription ne change pas")
    fun refusedAndUnchanged() {
        assertEquals(false, world.result)
        assertEquals(SignUpStatus.CONFIRMEE, world.signUpRepository.find(world.currentSignUpId!!)!!.status)
        assertTrue(world.events.events.isEmpty())
    }

    // --- listActiveSignUps ---------------------------------------------------------------------

    @Given("le randonneur {string} a une inscription confirmée, une en attente et une annulée à des randonnées à venir")
    fun hikerHasVariousSignUps(email: String) {
        world.hiker(email)
        world.currentHikerEmail = email
        val first = world.hike()
        expectedIds.add(world.signUp(first.id, email, SignUpStatus.CONFIRMEE).id)

        val full = world.hike(capacity = 1, status = HikeStatus.COMPLETE)
        world.fill(full.id, confirmed = 1)
        waitlistedId = world.signUp(full.id, email, SignUpStatus.EN_ATTENTE).id
        expectedIds.add(waitlistedId!!)

        val third = world.hike()
        val cancelled = world.signUp(third.id, email, SignUpStatus.CONFIRMEE)
        cancelled.cancel(world.now.minusDays(1))
        excludedIds.add(cancelled.id)
    }

    @Given("une inscription confirmée à une randonnée fermée")
    fun confirmedSignUpAtClosedHike() {
        val closed = world.hike(status = HikeStatus.FERMEE)
        excludedIds.add(world.signUp(closed.id, world.currentHikerEmail!!, SignUpStatus.CONFIRMEE).id)
    }

    @Given("le randonneur n'a aucune inscription annulable")
    fun hikerHasNoCancellableSignUp() {
        world.hiker("ana@mail.com")
        world.currentHikerEmail = "ana@mail.com"
    }

    @When("il demande ses inscriptions annulables")
    fun asksCancellableSignUps() {
        world.resultList = world.cancelSignUp.listActiveSignUps(world.currentHikerEmail!!)
    }

    @Then("l'inscription confirmée et l'inscription en attente sont retournées, avec la position en liste d'attente")
    fun confirmedAndWaitlistedReturned() {
        @Suppress("UNCHECKED_CAST")
        val dtos = world.resultList as List<SignUpSummaryDto>
        assertEquals(expectedIds, dtos.map { it.signUpId }.toSet())
        val waiting = dtos.single { it.signUpId == waitlistedId }
        assertEquals(SignUpStatus.EN_ATTENTE.name, waiting.status)
        assertEquals(1, waiting.waitlistPosition)
    }

    @Then("l'inscription annulée et celle de la randonnée fermée ne sont pas retournées")
    fun cancelledAndClosedNotReturned() {
        @Suppress("UNCHECKED_CAST")
        val dtos = world.resultList as List<SignUpSummaryDto>
        assertTrue(dtos.none { it.signUpId in excludedIds })
    }
}
