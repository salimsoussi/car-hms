package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.AddressCreateDto
import seg3102.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3102.carhms.application.dtos.responses.HikerProfileDto
import seg3102.carhms.application.dtos.responses.TrailSummaryDto
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.trail.entities.Trail

/** Conversions entre DTO de l'application et objets du domaine. */

internal fun Trail.toSummaryDto() = TrailSummaryDto(
    trailId = id,
    name = name,
    type = type,
    surface = surface,
    difficulty = difficulty.name,
    season = season.name,
    sector = sector,
    parkingAvailable = parkingAvailable,
    startLatitude = startPoint.latitude,
    startLongitude = startPoint.longitude,
    route = route.segments.map { segment -> segment.map { listOf(it.latitude, it.longitude) } },
)

internal fun AddressCreateDto.toDomain() = Address(street, city, postalCode)

internal fun EmergencyContactCreateDto.toDomain() = EmergencyContact(name, phoneNumber)

internal fun Hiker.toProfileDto() = HikerProfileDto(
    email = email,
    firstName = firstName,
    lastName = lastName,
    phoneNumber = phoneNumber,
    address = AddressCreateDto(address.street, address.city, address.postalCode),
    dateOfBirth = dateOfBirth,
    emergencyContact = EmergencyContactCreateDto(emergencyContact.name, emergencyContact.phoneNumber),
    skillLevel = skillLevel.name,
    membershipStatus = membershipStatus.name,
    organizerLevel = certification?.organizerLevel?.name,
    certificationExpiryDate = certification?.expiryDate,
)

/** Exécute une commande du domaine ; un refus (règle d'affaires ou valeur invalide) donne null. */
internal inline fun <T> refusalAsNull(block: () -> T): T? =
    try {
        block()
    } catch (e: seg3102.carhms.domain.common.DomainException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

/** Un échec d'envoi de courriel n'annule pas l'opération (H14). */
internal inline fun sendQuietly(block: () -> Unit) {
    try {
        block()
    } catch (e: Exception) {
        // journalisé par l'implémentation du service au livrable 3
    }
}
