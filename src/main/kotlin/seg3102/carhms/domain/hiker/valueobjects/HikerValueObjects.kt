package seg3102.carhms.domain.hiker.valueobjects

import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.SkillLevel
import java.time.LocalDate
import java.time.LocalDateTime

data class Address(val street: String, val city: String, val postalCode: String) {
    init {
        if (street.isBlank()) throw DomainException("rue obligatoire")
        if (city.isBlank()) throw DomainException("ville obligatoire")
        if (postalCode.isBlank()) throw DomainException("code postal obligatoire")
    }
}

data class EmergencyContact(val name: String, val phoneNumber: String) {
    init {
        if (name.isBlank() || phoneNumber.isBlank()) throw DomainException("personne-ressource incomplète")
    }
}

/** Acceptation de la décharge ; le tuteur légal est consigné si le randonneur est mineur (H6). */
data class Waiver(val acceptedAt: LocalDateTime, val legalGuardianName: String?)

enum class MembershipStatus { ACTIVE, EXPIREE, SUSPENDUE }

/** Certification de chef de randonnée ; le niveau d'organisateur utilise l'échelle des difficultés (H5). */
data class LeaderCertification(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: Difficulty,
) {
    init {
        if (certificateNumber.isBlank()) throw DomainException("numéro de certificat obligatoire")
        if (!expiryDate.isAfter(issueDate)) throw DomainException("date d'expiration avant la date de délivrance")
    }

    fun isValidOn(date: LocalDate): Boolean = !date.isBefore(issueDate) && !date.isAfter(expiryDate)
}

/** Informations saisies à l'enregistrement (CU-02). */
data class HikerRegistration(
    val email: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String,
    val address: Address,
    val dateOfBirth: LocalDate,
    val emergencyContact: EmergencyContact,
    val skillLevel: SkillLevel,
    val waiverAccepted: Boolean,
    val legalGuardianName: String?,
)
