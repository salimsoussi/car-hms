package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Étapes partagées par plusieurs contrats. */
class CommonSteps(private val world: World) {

    @Given("aucun randonneur n'a le courriel {string}")
    fun noHikerWithEmail(email: String) {
        assertNull(world.hikerRepository.find(email))
        world.currentHikerEmail = email
    }

    @Given("un administrateur est connecté")
    fun anAdministratorIsSignedIn() {
        world.administrator()
    }

    @Given("l'utilisateur connecté est un randonneur")
    fun signedInUserIsAHiker() {
        world.hiker("rita@mail.com")
        world.currentUserEmail = "rita@mail.com"
    }

    @Then("le statut de la randonnée devient {word}")
    fun hikeStatusBecomes(status: String) = assertHikeStatus(status)

    @Then("le statut de la randonnée redevient {word}")
    fun hikeStatusBecomesAgain(status: String) = assertHikeStatus(status)

    @Then("la randonnée reste {word}")
    fun hikeStays(status: String) = assertHikeStatus(status)

    @Then("son statut reste {word}")
    fun itsStatusStays(status: String) = assertHikeStatus(status)

    @Then("son statut est {word}")
    fun itsStatusIs(status: String) = assertHikeStatus(status)

    @Then("l'annulation est refusée")
    fun cancellationRefused() {
        assertEquals(false, world.result)
    }

    @Then("l'enregistrement est refusé")
    fun recordingRefused() {
        assertTrue(world.result == null || world.result == false, "résultat inattendu : ${world.result}")
    }

    @Then("une liste vide est retournée")
    fun emptyListReturned() {
        assertTrue(world.resultList.isEmpty(), "liste non vide : ${world.resultList}")
    }

    @Then("aucun résultat n'est retourné")
    fun noResultReturned() {
        assertNull(world.result)
    }

    private fun assertHikeStatus(word: String) {
        assertEquals(World.hikeStatus(word), world.currentHike.status)
    }
}
