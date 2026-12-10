package seg3102.carhms.domain.hiker.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.hiker.valueobjects.Waiver
import java.time.LocalDate
import java.time.Period

/** Randonneur (racine de l'agrégat Randonneur), identifié par son courriel. */
class Hiker(
    val email: String,
    firstName: String,
    lastName: String,
    phoneNumber: String,
    address: Address,
    val dateOfBirth: LocalDate,
    emergencyContact: EmergencyContact,
    val skillLevel: SkillLevel,
    val waiver: Waiver,
    membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    certification: LeaderCertification? = null,
) {
    var firstName = firstName; private set
    var lastName = lastName; private set
    var phoneNumber = phoneNumber; private set
    var address = address; private set
    var emergencyContact = emergencyContact; private set
    var membershipStatus = membershipStatus; private set
    var certification = certification; private set

    init {
        if (!email.contains("@")) throw DomainException("courriel invalide")
        checkNames(firstName, lastName, phoneNumber)
        if (ageOn(waiver.acceptedAt.toLocalDate()) < 18 && waiver.legalGuardianName.isNullOrBlank()) {
            throw DomainException("tuteur légal obligatoire pour un mineur")
        }
    }

    val fullName: String get() = "$firstName $lastName"

    val isOrganizer: Boolean get() = certification != null

    fun ageOn(date: LocalDate): Int = Period.between(dateOfBirth, date).years

    fun hasActiveMembership(): Boolean = membershipStatus == MembershipStatus.ACTIVE

    /** CU-07 : le randonneur met à jour ses informations (pas son courriel ni son niveau, H7). */
    fun updateContactInfo(
        firstName: String,
        lastName: String,
        phoneNumber: String,
        address: Address,
        emergencyContact: EmergencyContact,
    ) {
        checkNames(firstName, lastName, phoneNumber)
        this.firstName = firstName
        this.lastName = lastName
        this.phoneNumber = phoneNumber
        this.address = address
        this.emergencyContact = emergencyContact
    }

    /** CU-07 ext. 3a (administrateur). */
    fun changeMembershipStatus(status: MembershipStatus) {
        membershipStatus = status
    }

    /** CU-07 ext. 3b (administrateur) : le randonneur devient organisateur. */
    fun recordCertification(newCertification: LeaderCertification) {
        certification = newCertification
    }

    private fun checkNames(firstName: String, lastName: String, phoneNumber: String) {
        if (firstName.isBlank() || lastName.isBlank()) throw DomainException("nom obligatoire")
        if (phoneNumber.isBlank()) throw DomainException("téléphone obligatoire")
    }
}
