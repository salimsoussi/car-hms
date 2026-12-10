package seg3102.carhms.domain.hiker.facade

import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.hiker.valueobjects.HikerRegistration
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import java.time.LocalDateTime

/** Façade du sous-domaine Randonneurs. Les méthodes lèvent DomainException en cas de refus. */
interface HikerFacade {
    fun registerHiker(invitationCode: String, registration: HikerRegistration, now: LocalDateTime): Hiker

    fun findHiker(email: String): Hiker?

    fun updateHikerInfo(
        email: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        address: Address,
        emergencyContact: EmergencyContact,
        now: LocalDateTime,
    )

    fun changeMembershipStatus(email: String, status: MembershipStatus, now: LocalDateTime)

    fun recordLeaderCertification(email: String, certification: LeaderCertification, now: LocalDateTime)
}
