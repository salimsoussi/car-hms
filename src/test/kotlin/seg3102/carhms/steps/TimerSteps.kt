package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.SignUpCancelDto
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.events.HikeClosed
import seg3102.carhms.domain.hike.events.HikeReminderSent
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.domain.weather.valueobjects.Precipitation
import seg3102.carhms.stubs.StubEmailService
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrats des commandes déclenchées par la minuterie : closeHike et sendHikeReminder. */
class TimerSteps(private val world: World) {

    // --- closeHike -----------------------------------------------------------------------------

    @Given("une randonnée ouverte a une date limite d'inscription au {string}")
    fun openHikeWithDeadline(deadline: String) {
        val limit = World.dateTime(deadline)
        world.hike(start = limit.toLocalDate().plusDays(2).atTime(9, 0), deadline = limit)
    }

    @Given("il est {string}")
    fun itIs(dateTime: String) {
        world.clock.current = World.dateTime(dateTime)
    }

    @Given("une randonnée complète a atteint sa date limite")
    fun fullHikeReachedDeadline() {
        val hike = world.hike(capacity = 2, status = HikeStatus.COMPLETE)
        world.fill(hike.id, confirmed = 2)
        world.clock.current = hike.registrationDeadline
    }

    @Given("la date limite de la randonnée n'est pas atteinte")
    fun deadlineNotReached() {
        world.hike()
    }

    @Given("la randonnée est annulée")
    fun hikeIsCancelled() {
        val hike = world.hike(status = HikeStatus.ANNULEE)
        world.clock.current = hike.registrationDeadline
    }

    @When("la minuterie demande la fermeture de la randonnée")
    fun timerRequestsClosing() {
        world.result = world.closeHike.closeHike(world.currentHikeId!!)
    }

    @When("la fermeture est demandée")
    fun closingRequested() = timerRequestsClosing()

    @Then("l'étape est consignée avec l'acteur {string} et l'heure")
    fun stepRecorded(actor: String) {
        val last = world.currentHike.history.last()
        assertEquals(HikeStatus.FERMEE, last.status)
        assertEquals(actor, last.actor)
        assertEquals(world.now, last.at)
        assertEquals(world.currentHikeId, world.events.eventsOf<HikeClosed>().single().hikeId)
    }

    @Then("aucune nouvelle inscription ni annulation n'est acceptée")
    fun noMoreSignUpOrCancellation() {
        val hikeId = world.currentHikeId!!
        val newcomer = world.hiker("nina@mail.com")
        assertNull(world.signUpForHike.signUpForHike(SignUpCreateDto(newcomer.email, hikeId)))
        val existing = world.signUp(hikeId, "olga@mail.com", SignUpStatus.CONFIRMEE)
        assertEquals(false, world.cancelSignUp.cancelSignUp(SignUpCancelDto("olga@mail.com", existing.id)))
    }

    @Then("la randonnée n'est pas fermée")
    fun hikeNotClosed() {
        assertEquals(false, world.result)
        assertEquals(HikeStatus.OUVERTE, world.currentHike.status)
        assertTrue(world.events.events.isEmpty())
    }

    // --- sendHikeReminder ----------------------------------------------------------------------

    @Given("une randonnée fermée débute dans {int} heures")
    fun closedHikeStartsIn(hours: Int) {
        val hike = world.hike(trailName = "Lac Pink", capacity = 3, status = HikeStatus.FERMEE)
        world.clock.current = hike.startDateTime.minusHours(hours.toLong())
    }

    @Given("elle a {int} inscriptions confirmées et {int} inscription en liste d'attente")
    fun hikeHasConfirmedAndWaitlisted(confirmed: Int, waitlisted: Int) {
        world.fill(world.currentHikeId!!, confirmed, waitlisted)
    }

    @Given("le service météo prévoit du soleil au point de départ")
    fun sunnyForecast() {
        world.weather.precipitation = Precipitation.AUCUNE
    }

    @Given("le service météo prévoit de la pluie au point de départ")
    fun rainyForecast() {
        world.weather.precipitation = Precipitation.PLUIE
    }

    @Given("le service météo ne répond pas")
    fun weatherUnavailable() {
        world.weather.precipitation = null
    }

    @Given("le rappel a déjà été envoyé")
    fun reminderAlreadySent() {
        val hike: Hike = world.currentHike
        hike.markReminderSent(world.now.minusMinutes(5).coerceAtLeast(hike.startDateTime.minusHours(24)))
        world.hikeRepository.save(hike)
    }

    @When("la minuterie demande l'envoi du rappel")
    fun timerRequestsReminder() {
        world.result = world.sendHikeReminder.sendHikeReminder(world.currentHikeId!!)
    }

    private fun reminders() = world.emails.of(StubEmailService.REMINDER)

    private fun confirmedEmails() = world.signUpsOfCurrentHike()
        .filter { it.status == SignUpStatus.CONFIRMEE }.map { it.hikerEmail }.toSet()

    @Then("un courriel de rappel avec la date, l'heure de début, le sentier et le point de départ est demandé pour chacun des {int} randonneurs confirmés")
    fun reminderSentToConfirmed(count: Int) {
        assertEquals(true, world.result)
        assertEquals(count, reminders().size)
        assertEquals(confirmedEmails(), reminders().map { it.to }.toSet())
        val hike = world.currentHike
        for (email in reminders()) {
            val content = assertNotNull(email.reminder)
            assertEquals(hike.startDateTime, content.startDateTime)
            assertEquals("Lac Pink", content.trailName)
            assertEquals("Stationnement P-Lac Pink", content.startPoint)
        }
    }

    @Then("aucun courriel n'est demandé pour l'inscription en liste d'attente")
    fun noReminderForWaitlisted() {
        val waitlisted = world.signUpsOfCurrentHike().filter { it.status == SignUpStatus.EN_ATTENTE }.map { it.hikerEmail }
        assertTrue(waitlisted.isNotEmpty())
        assertTrue(reminders().none { it.to in waitlisted })
    }

    @Then("le courriel ne contient pas d'avertissement météo")
    fun noWeatherWarning() {
        assertTrue(reminders().all { it.reminder!!.weatherWarning == null })
    }

    @Then("le rappel est marqué comme envoyé")
    fun reminderMarkedSent() {
        assertTrue(world.currentHike.reminderSent)
        assertEquals(3, world.events.eventsOf<HikeReminderSent>().single().recipientCount)
    }

    @Then("chaque courriel de rappel contient un avertissement météo")
    fun everyReminderHasWarning() {
        assertEquals(3, reminders().size)
        assertTrue(reminders().all { it.reminder!!.weatherWarning != null })
    }

    @Then("les rappels sont envoyés sans avertissement météo")
    fun remindersWithoutWarning() {
        assertEquals(3, reminders().size)
        noWeatherWarning()
        assertTrue(world.currentHike.reminderSent)
    }

    @Then("aucun courriel n'est demandé")
    fun noEmailRequested() {
        assertEquals(false, world.result)
        assertTrue(world.emails.sent.isEmpty())
    }
}
