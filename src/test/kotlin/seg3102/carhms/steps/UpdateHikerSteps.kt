package seg3102.carhms.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import seg3102.carhms.application.dtos.queries.AddressCreateDto
import seg3102.carhms.application.dtos.queries.CertificationCreateDto
import seg3102.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3102.carhms.application.dtos.queries.HikerUpdateDto
import seg3102.carhms.application.dtos.queries.MembershipStatusUpdateDto
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.application.dtos.responses.HikerProfileDto
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hiker.events.HikerInfoUpdated
import seg3102.carhms.domain.hiker.events.LeaderCertificationRecorded
import seg3102.carhms.domain.hiker.events.MembershipStatusChanged
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contrats de UpdateHiker : getHikerProfile, updateHikerInfo, updateMembershipStatus, recordLeaderCertification. */
class UpdateHikerSteps(private val world: World) {

    private var phoneBefore: String? = null

    private fun targetEmail(): String =
        world.currentHikerEmail ?: world.ensureHiker("ana@mail.com").email.also { world.currentHikerEmail = it }

    // --- getHikerProfile -----------------------------------------------------------------------

    @Given("un randonneur {string} existe")
    fun hikerExists(email: String) {
        world.hiker(
            email, SkillLevel.AVANCE,
            certification = LeaderCertification("CH-200", LocalDate.of(2026, 1, 1), LocalDate.of(2028, 1, 1), Difficulty.MODERE),
        )
        world.currentHikerEmail = email
    }

    @When("son profil est demandé")
    fun profileRequested() {
        world.result = world.updateHiker.getHikerProfile(world.currentHikerEmail!!)
    }

    @Then("ses informations actuelles sont retournées, y compris son statut d'adhésion et, s'il y a lieu, sa certification")
    fun profileReturned() {
        val profile = assertNotNull(world.result as HikerProfileDto?)
        val hiker = world.hikerRepository.find(world.currentHikerEmail!!)!!
        assertEquals(hiker.email, profile.email)
        assertEquals(hiker.firstName, profile.firstName)
        assertEquals(hiker.phoneNumber, profile.phoneNumber)
        assertEquals(hiker.address.postalCode, profile.address.postalCode)
        assertEquals("AVANCE", profile.skillLevel)
        assertEquals("ACTIVE", profile.membershipStatus)
        assertEquals("MODERE", profile.organizerLevel)
        assertEquals(LocalDate.of(2028, 1, 1), profile.certificationExpiryDate)
    }

    // --- updateHikerInfo -----------------------------------------------------------------------

    @Given("le randonneur {string} est connecté")
    fun hikerSignedIn(email: String) {
        world.hiker(email)
        world.currentHikerEmail = email
    }

    private fun update(postalCode: String) {
        val email = targetEmail()
        phoneBefore = world.hikerRepository.find(email)!!.phoneNumber
        world.result = world.updateHiker.updateHikerInfo(
            HikerUpdateDto(
                hikerEmail = email,
                firstName = "Ana",
                lastName = "Tremblay",
                phoneNumber = "613-555-0777",
                address = AddressCreateDto("75 avenue Laurier Est", "Ottawa", postalCode),
                emergencyContact = EmergencyContactCreateDto("Luc Tremblay", "613-555-0778"),
            )
        )
    }

    @When("il modifie son téléphone, son adresse et sa personne-ressource")
    fun updatesContactInfo() = update("K1N 6N5")

    @When("le randonneur soumet un code postal vide")
    fun submitsEmptyPostalCode() = update("")

    @Then("les nouvelles informations sont enregistrées")
    fun newInfoSaved() {
        assertEquals(true, world.result)
        val hiker = world.hikerRepository.find(world.currentHikerEmail!!)!!
        assertEquals("613-555-0777", hiker.phoneNumber)
        assertEquals("75 avenue Laurier Est", hiker.address.street)
        assertEquals("Luc Tremblay", hiker.emergencyContact.name)
        assertEquals(1, world.events.eventsOf<HikerInfoUpdated>().size)
    }

    @Then("son courriel, son niveau et son adhésion ne changent pas")
    fun identityUnchanged() {
        val hiker = world.hikerRepository.find(world.currentHikerEmail!!)!!
        assertEquals(world.currentHikerEmail, hiker.email)
        assertEquals(SkillLevel.INTERMEDIAIRE, hiker.skillLevel)
        assertEquals(MembershipStatus.ACTIVE, hiker.membershipStatus)
    }

    @Then("la mise à jour est refusée et aucune information ne change")
    fun updateRefused() {
        assertEquals(false, world.result)
        assertEquals(phoneBefore, world.hikerRepository.find(world.currentHikerEmail!!)!!.phoneNumber)
        assertTrue(world.events.events.isEmpty())
    }

    // --- updateMembershipStatus ----------------------------------------------------------------

    @Given("le randonneur {string} a une adhésion active")
    fun hikerHasActiveMembership(email: String) {
        world.hiker(email)
        world.currentHikerEmail = email
        val hike = world.hike()
        world.signUp(hike.id, email, SignUpStatus.CONFIRMEE)
    }

    private fun changeMembership(status: String) {
        world.result = world.updateHiker.updateMembershipStatus(
            MembershipStatusUpdateDto(world.currentUserEmail!!, targetEmail(), status)
        )
    }

    @When("l'administrateur met son adhésion à {string}")
    fun adminSetsMembership(status: String) = changeMembership(status)

    @When("il tente de modifier un statut d'adhésion")
    fun nonAdminTriesToChangeMembership() {
        world.currentHikerEmail = world.ensureHiker("ana@mail.com").email
        changeMembership("SUSPENDUE")
    }

    @When("l'administrateur met une adhésion au statut {string}")
    fun adminSetsUnknownStatus(status: String) {
        world.administrator()
        changeMembership(status)
    }

    @Then("l'adhésion de {string} est suspendue")
    fun membershipSuspended(email: String) {
        assertEquals(true, world.result)
        assertEquals(MembershipStatus.SUSPENDUE, world.hikerRepository.find(email)!!.membershipStatus)
        assertEquals(MembershipStatus.SUSPENDUE, world.events.eventsOf<MembershipStatusChanged>().single().newStatus)
    }

    @Then("ses inscriptions existantes ne changent pas")
    fun existingSignUpsUnchanged() {
        val signUps = world.signUpRepository.findByHiker(world.currentHikerEmail!!)
        assertTrue(signUps.isNotEmpty() && signUps.all { it.status == SignUpStatus.CONFIRMEE })
    }

    @Then("il ne peut plus s'inscrire à une randonnée")
    fun cannotSignUpAnymore() {
        val other = world.hike()
        assertNull(world.signUpForHike.signUpForHike(SignUpCreateDto(world.currentHikerEmail!!, other.id)))
    }

    @Then("la modification est refusée")
    fun changeRefused() {
        assertEquals(false, world.result)
        assertEquals(MembershipStatus.ACTIVE, world.hikerRepository.find(world.currentHikerEmail!!)!!.membershipStatus)
        assertTrue(world.events.events.isEmpty())
    }

    // --- recordLeaderCertification -------------------------------------------------------------

    @Given("{string} est un randonneur")
    fun isAHiker(email: String) {
        world.hiker(email)
        world.currentHikerEmail = email
    }

    private fun recordCertification(admin: String, number: String, issue: LocalDate, expiry: LocalDate, level: String) {
        world.result = world.updateHiker.recordLeaderCertification(
            CertificationCreateDto(admin, targetEmail(), number, issue, expiry, level)
        )
    }

    @When("l'administrateur enregistre le certificat {string} délivré le {string}, expirant le {string}, avec le niveau d'organisateur {string}")
    fun adminRecordsCertificate(number: String, issue: String, expiry: String, level: String) =
        recordCertification(world.currentUserEmail!!, number, World.date(issue), World.date(expiry), level)

    @When("l'administrateur enregistre une certification dont la date d'expiration précède la date de délivrance")
    fun adminRecordsInconsistentDates() {
        val admin = if (world.currentUserEmail in world.identity.administrators) world.currentUserEmail!! else world.administrator()
        recordCertification(admin, "CH-118", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), "MODERE")
    }

    @When("il tente d'enregistrer une certification")
    fun nonAdminTriesToRecordCertification() {
        world.currentHikerEmail = world.ensureHiker("ana@mail.com").email
        recordCertification(world.currentUserEmail!!, "CH-119", LocalDate.of(2026, 5, 1), LocalDate.of(2028, 5, 1), "FACILE")
    }

    @Then("{string} est un organisateur de randonnée de niveau {string}")
    fun isOrganizerOfLevel(email: String, level: String) {
        assertEquals(true, world.result)
        val hiker = world.hikerRepository.find(email)!!
        assertTrue(hiker.isOrganizer)
        assertEquals(Difficulty.valueOf(level), hiker.certification!!.organizerLevel)
    }

    @Then("sa certification {string} est enregistrée avec ses dates")
    fun certificationRecorded(number: String) {
        val certification = world.hikerRepository.find(world.currentHikerEmail!!)!!.certification!!
        assertEquals(number, certification.certificateNumber)
        assertEquals(LocalDate.of(2026, 5, 1), certification.issueDate)
        assertEquals(LocalDate.of(2028, 5, 1), certification.expiryDate)
        assertEquals(number, world.events.eventsOf<LeaderCertificationRecorded>().single().certificateNumber)
    }

    @Then("l'enregistrement est refusé et le randonneur n'est pas organisateur")
    fun refusedNotOrganizer() {
        assertEquals(false, world.result)
        assertFalse(world.hikerRepository.find(world.currentHikerEmail!!)!!.isOrganizer)
        assertTrue(world.events.events.isEmpty())
    }
}
