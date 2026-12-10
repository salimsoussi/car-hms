package seg3102.carhms.domain.hiker.facade.implementation

import seg3102.carhms.domain.common.DomainEventEmitter
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.events.HikerInfoUpdated
import seg3102.carhms.domain.hiker.events.HikerRegistered
import seg3102.carhms.domain.hiker.events.InvitationCodeConsumed
import seg3102.carhms.domain.hiker.events.LeaderCertificationRecorded
import seg3102.carhms.domain.hiker.events.MembershipStatusChanged
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.hiker.factories.HikerFactory
import seg3102.carhms.domain.hiker.repositories.HikerRepository
import seg3102.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.hiker.valueobjects.HikerRegistration
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import java.time.LocalDateTime

class HikerFacadeImpl(
    private val hikerRepository: HikerRepository,
    private val invitationCodeRepository: InvitationCodeRepository,
    private val hikerFactory: HikerFactory,
    private val eventEmitter: DomainEventEmitter,
) : HikerFacade {

    override fun registerHiker(invitationCode: String, registration: HikerRegistration, now: LocalDateTime): Hiker {
        val code = invitationCodeRepository.find(invitationCode)
        if (code == null || code.isUsed) throw DomainException("code d'invitation invalide")
        if (hikerRepository.find(registration.email) != null) throw DomainException("courriel déjà utilisé")
        if (!registration.waiverAccepted) throw DomainException("décharge non acceptée")

        val hiker = hikerFactory.createHiker(registration, now)
        code.consume(hiker.email, now)
        hikerRepository.save(hiker)
        invitationCodeRepository.save(code)

        eventEmitter.emit(HikerRegistered(hiker.email, hiker.waiver.legalGuardianName, now))
        eventEmitter.emit(InvitationCodeConsumed(code.code, hiker.email, now))
        return hiker
    }

    override fun findHiker(email: String): Hiker? = hikerRepository.find(email)

    override fun updateHikerInfo(
        email: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        address: Address,
        emergencyContact: EmergencyContact,
        now: LocalDateTime,
    ) {
        val hiker = requireHiker(email)
        hiker.updateContactInfo(firstName, lastName, phoneNumber, address, emergencyContact)
        hikerRepository.save(hiker)
        eventEmitter.emit(HikerInfoUpdated(email, now))
    }

    override fun changeMembershipStatus(email: String, status: MembershipStatus, now: LocalDateTime) {
        val hiker = requireHiker(email)
        val previous = hiker.membershipStatus
        hiker.changeMembershipStatus(status)
        hikerRepository.save(hiker)
        eventEmitter.emit(MembershipStatusChanged(email, previous, status, now))
    }

    override fun recordLeaderCertification(email: String, certification: LeaderCertification, now: LocalDateTime) {
        val hiker = requireHiker(email)
        hiker.recordCertification(certification)
        hikerRepository.save(hiker)
        eventEmitter.emit(
            LeaderCertificationRecorded(email, certification.certificateNumber, certification.organizerLevel, now)
        )
    }

    private fun requireHiker(email: String): Hiker =
        hikerRepository.find(email) ?: throw DomainException("randonneur inconnu")
}
