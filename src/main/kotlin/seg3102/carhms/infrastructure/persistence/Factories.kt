package seg3102.carhms.infrastructure.persistence

import org.springframework.stereotype.Component
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.valueobjects.HikePlan
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.factories.HikerFactory
import seg3102.carhms.domain.hiker.valueobjects.HikerRegistration
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.hiker.valueobjects.Waiver
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.factories.SignUpFactory
import seg3102.carhms.domain.registration.valueobjects.SignUpStatus
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.valueobjects.TrailData
import java.time.LocalDateTime
import java.util.UUID

/** Fabriques du domaine : les identifiants sont des UUID aléatoires (aussi utilisés comme clés en base). */

@Component
class UuidHikeFactory : HikeFactory {
    override fun createHike(
        organizerEmail: String,
        trailId: String,
        difficulty: Difficulty,
        plan: HikePlan,
        createdAt: LocalDateTime,
    ) = Hike(
        id = UUID.randomUUID(),
        organizerEmail = organizerEmail,
        trailId = trailId,
        difficulty = difficulty,
        title = plan.title,
        description = plan.description,
        startDateTime = plan.startDateTime,
        expectedDuration = plan.expectedDuration,
        registrationDeadline = plan.registrationDeadline,
        capacity = plan.capacity,
        createdAt = createdAt,
        meetingPoint = plan.meetingPoint,
    )
}

@Component
class DefaultHikerFactory : HikerFactory {
    override fun createHiker(registration: HikerRegistration, registeredAt: LocalDateTime) = Hiker(
        email = registration.email.trim().lowercase(),
        firstName = registration.firstName,
        lastName = registration.lastName,
        phoneNumber = registration.phoneNumber,
        address = registration.address,
        dateOfBirth = registration.dateOfBirth,
        emergencyContact = registration.emergencyContact,
        skillLevel = registration.skillLevel,
        waiver = Waiver(registeredAt, registration.legalGuardianName?.takeIf { it.isNotBlank() }),
        membershipStatus = MembershipStatus.ACTIVE,
    )
}

@Component
class UuidSignUpFactory : SignUpFactory {
    override fun createSignUp(hikeId: UUID, hikerEmail: String, signedUpAt: LocalDateTime, status: SignUpStatus) =
        SignUp(UUID.randomUUID(), hikeId, hikerEmail, signedUpAt, status)
}

@Component
class DefaultTrailFactory : TrailFactory {
    override fun createTrail(data: TrailData) = Trail(
        id = data.trailId,
        name = data.name,
        type = data.type,
        surface = data.surface,
        difficulty = data.difficulty,
        season = data.season,
        sector = data.sector,
        zone = data.zone,
        parkingAvailable = data.parkingAvailable,
        hikingAllowed = data.hikingAllowed,
        startPoint = data.startPoint,
        route = data.route,
    )
}
