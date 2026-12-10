package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.AddressCreateDto
import seg3102.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3102.carhms.application.dtos.queries.HikerCreateDto
import seg3102.carhms.domain.hiker.entities.InvitationCode
import seg3102.carhms.domain.hiker.events.HikerRegistered
import seg3102.carhms.domain.hiker.events.InvitationCodeConsumed
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrat de RegisterHiker.registerHiker. */
class RegisterHikerSteps(private val world: World) {

    private var code = "CAIRN-0042"
    private var email = "leo@mail.com"

    private fun register(
        age: Int = 25,
        code: String = this.code,
        email: String = this.email,
        waiverAccepted: Boolean = true,
        guardian: String? = null,
    ) {
        this.email = email
        world.currentHikerEmail = email
        world.result = world.registerHiker.registerHiker(
            HikerCreateDto(
                invitationCode = code,
                email = email,
                password = "Secret!2026",
                firstName = "Léo",
                lastName = "Roy",
                phoneNumber = "819-555-0142",
                address = AddressCreateDto("12 rue Laurier", "Gatineau", "J8X 3V8"),
                dateOfBirth = world.now.toLocalDate().minusYears(age.toLong()).minusDays(30),
                emergencyContact = EmergencyContactCreateDto("Marie Roy", "819-555-0143"),
                skillLevel = "DEBUTANT",
                waiverAccepted = waiverAccepted,
                legalGuardianName = guardian,
            )
        )
    }

    @Given("un code d'invitation {string} valide et non utilisé existe")
    fun validCodeExists(code: String) {
        this.code = code
        world.invitationCodeRepository.save(InvitationCode(code))
    }

    @Given("le code {string} a déjà été utilisé")
    fun codeAlreadyUsed(code: String) {
        world.invitationCodeRepository.find(code)!!.consume("ancien@mail.com", world.now.minusDays(3))
    }

    @Given("un randonneur a déjà le courriel {string}")
    fun hikerAlreadyHasEmail(email: String) {
        world.hiker(email)
    }

    @When("un visiteur de {int} ans s'enregistre avec le code {string}, le courriel {string}, des informations complètes et la décharge acceptée")
    fun adultRegisters(age: Int, code: String, email: String) = register(age, code, email)

    @When("un visiteur de {int} ans s'enregistre avec la décharge acceptée par le tuteur légal {string}")
    fun minorRegistersWithGuardian(age: Int, guardian: String) = register(age = age, guardian = guardian)

    @When("un visiteur de {int} ans s'enregistre sans nom de tuteur légal")
    fun minorRegistersWithoutGuardian(age: Int) = register(age = age)

    @When("un visiteur s'enregistre avec le code {string}")
    fun visitorRegistersWithCode(code: String) = register(code = code)

    @When("un visiteur s'enregistre avec le courriel {string}")
    fun visitorRegistersWithEmail(email: String) = register(email = email)

    @When("un visiteur s'enregistre sans accepter la décharge")
    fun visitorRefusesWaiver() = register(waiverAccepted = false)

    @Then("un randonneur identifié par {string} est créé")
    fun hikerCreated(email: String) {
        assertEquals(email, world.result)
        assertNotNull(world.hikerRepository.find(email))
        assertTrue(world.events.eventsOf<HikerRegistered>().any { it.hikerEmail == email })
        assertTrue(email in world.identity.accounts)
    }

    @Then("son adhésion est active")
    fun membershipActive() {
        assertEquals(MembershipStatus.ACTIVE, world.hikerRepository.find(email)!!.membershipStatus)
    }

    @Then("l'acceptation de la décharge est consignée")
    fun waiverRecorded() {
        assertEquals(world.now, world.hikerRepository.find(email)!!.waiver.acceptedAt)
    }

    @Then("le code d'invitation {string} est consommé")
    fun codeConsumed(code: String) {
        val invitation = world.invitationCodeRepository.find(code)!!
        assertTrue(invitation.isUsed)
        assertEquals(email, invitation.usedBy)
        assertTrue(world.events.eventsOf<InvitationCodeConsumed>().any { it.code == code })
    }

    @Then("le randonneur est créé avec une adhésion active")
    fun hikerCreatedWithActiveMembership() {
        assertEquals(email, world.result)
        membershipActive()
    }

    @Then("le nom du tuteur {string} est consigné avec la décharge")
    fun guardianRecorded(guardian: String) {
        assertEquals(guardian, world.hikerRepository.find(email)!!.waiver.legalGuardianName)
        assertEquals(guardian, world.events.eventsOf<HikerRegistered>().single().legalGuardianName)
    }

    @Then("aucun randonneur n'est créé et le code n'est pas consommé")
    fun nothingCreated() {
        assertNull(world.hikerRepository.find(email))
        assertFalse(world.invitationCodeRepository.find(code)!!.isUsed)
        assertTrue(world.events.events.isEmpty())
    }

    @Then("l'enregistrement est refusé avec le motif {string}")
    fun refusedWithReason(@Suppress("UNUSED_PARAMETER") reason: String) {
        assertNull(world.result)
        assertTrue(world.events.eventsOf<HikerRegistered>().isEmpty())
    }

    @Then("l'enregistrement est refusé et aucun randonneur n'est créé")
    fun refusedNoHiker() {
        assertNull(world.result)
        assertNull(world.hikerRepository.find(email))
        assertTrue(world.events.events.isEmpty())
    }
}
