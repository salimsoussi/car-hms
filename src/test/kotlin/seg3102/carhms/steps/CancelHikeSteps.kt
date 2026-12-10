package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.HikeCancelDto
import seg3102.carhms.domain.hike.events.HikeCancelled
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.registration.events.SignUpCancelled
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.stubs.StubEmailService
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrat de CancelHike.cancelHike. */
class CancelHikeSteps(private val world: World) {

    private var organizerEmail = World.ORGANIZER
    private var reason = ""

    private fun cancel(requester: String, reason: String) {
        this.reason = reason
        world.statusBefore = world.currentHike.status
        world.result = world.cancelHike.cancelHike(HikeCancelDto(requester, world.currentHikeId!!, reason))
    }

    @Given("l'organisateur {string} a créé une randonnée qui n'a pas commencé")
    fun organizerCreatedHike(email: String) {
        organizerEmail = email
        world.organizer(email)
        world.hike(organizerEmail = email)
    }

    @Given("elle a {int} inscriptions confirmées et {int} en liste d'attente")
    fun hikeHasSignUps(confirmed: Int, waitlisted: Int) {
        // La randonnée est complète : capacité = nombre d'inscriptions confirmées.
        val hike = world.hike(capacity = confirmed, status = HikeStatus.COMPLETE, organizerEmail = organizerEmail)
        world.fill(hike.id, confirmed, waitlisted)
    }

    @Given("la randonnée a commencé")
    fun hikeHasStarted() {
        world.clock.current = world.currentHike.startDateTime.plusHours(1)
    }

    @When("{string} annule la randonnée avec le motif {string}")
    fun cancelsWithReason(requester: String, reason: String) = cancel(requester, reason)

    @When("un administrateur annule la randonnée avec un motif")
    fun administratorCancels() = cancel(world.administrator(), "Fermeture du parc par la CCN")

    @When("un autre organisateur tente d'annuler la randonnée")
    fun otherOrganizerTries() {
        world.organizer("zoe@mail.com")
        cancel("zoe@mail.com", "Je ne suis pas disponible")
    }

    @When("{string} annule la randonnée sans motif")
    fun cancelsWithoutReason(requester: String) = cancel(requester, "  ")

    @When("{string} tente de l'annuler")
    fun triesToCancel(requester: String) = cancel(requester, "Imprévu")

    @Then("le motif, l'auteur {string} et l'heure sont consignés")
    fun reasonActorTimeRecorded(actor: String) {
        val last = world.currentHike.history.last()
        assertEquals(HikeStatus.ANNULEE, last.status)
        assertEquals(actor, last.actor)
        assertEquals(world.now, last.at)
        assertEquals(reason, last.reason)
        assertEquals(reason, world.events.eventsOf<HikeCancelled>().single().reason)
    }

    @Then("les {int} inscriptions deviennent annulées")
    fun signUpsCancelled(count: Int) {
        val signUps = world.signUpsOfCurrentHike()
        assertEquals(count, signUps.size)
        assertTrue(signUps.all { it.status == SignUpStatus.ANNULEE })
        assertEquals(count, world.events.eventsOf<SignUpCancelled>().size)
    }

    @Then("un courriel contenant le motif {string} est demandé pour chacun des {int} randonneurs")
    fun cancellationEmails(expectedReason: String, count: Int) {
        val emails = world.emails.of(StubEmailService.CANCELLATION)
        assertEquals(count, emails.map { it.to }.toSet().size)
        assertEquals(world.signUpsOfCurrentHike().map { it.hikerEmail }.toSet(), emails.map { it.to }.toSet())
        assertTrue(emails.all { it.reason == expectedReason })
    }

    @Then("le statut de la randonnée devient annulée et l'administrateur est consigné comme auteur")
    fun cancelledByAdministrator() {
        assertEquals(true, world.result)
        assertEquals(HikeStatus.ANNULEE, world.currentHike.status)
        assertEquals(World.ADMIN, world.currentHike.history.last().actor)
    }

    @Then("l'annulation est refusée et rien ne change")
    fun refusedNothingChanges() {
        assertEquals(false, world.result)
        assertEquals(world.statusBefore, world.currentHike.status)
        assertTrue(world.signUpsOfCurrentHike().none { it.status == SignUpStatus.ANNULEE })
        assertTrue(world.emails.sent.isEmpty())
        assertTrue(world.events.events.isEmpty())
    }
}
