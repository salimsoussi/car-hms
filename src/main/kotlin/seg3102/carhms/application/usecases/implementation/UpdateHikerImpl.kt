package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CertificationCreateDto
import seg3102.carhms.application.dtos.queries.HikerUpdateDto
import seg3102.carhms.application.dtos.queries.MembershipStatusUpdateDto
import seg3102.carhms.application.dtos.responses.HikerProfileDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus

/** CU-07 Mettre à jour un randonneur. */
class UpdateHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityService: IdentityService,
    private val dateTimeService: DateTimeService,
) : UpdateHiker {

    override fun getHikerProfile(hikerEmail: String): HikerProfileDto? =
        hikerFacade.findHiker(hikerEmail)?.toProfileDto()

    override fun updateHikerInfo(update: HikerUpdateDto): Boolean = refusalAsNull {
        hikerFacade.updateHikerInfo(
            email = update.hikerEmail,
            firstName = update.firstName,
            lastName = update.lastName,
            phoneNumber = update.phoneNumber,
            address = update.address.toDomain(),
            emergencyContact = update.emergencyContact.toDomain(),
            now = dateTimeService.now(),
        )
        true
    } ?: false

    override fun updateMembershipStatus(update: MembershipStatusUpdateDto): Boolean {
        if (!identityService.isAdministrator(update.adminEmail)) return false
        return refusalAsNull {
            val status = MembershipStatus.valueOf(update.membershipStatus)
            hikerFacade.changeMembershipStatus(update.hikerEmail, status, dateTimeService.now())
            true
        } ?: false
    }

    override fun recordLeaderCertification(certification: CertificationCreateDto): Boolean {
        if (!identityService.isAdministrator(certification.adminEmail)) return false
        return refusalAsNull {
            val leaderCertification = LeaderCertification(
                certificateNumber = certification.certificateNumber,
                issueDate = certification.issueDate,
                expiryDate = certification.expiryDate,
                organizerLevel = Difficulty.valueOf(certification.organizerLevel),
            )
            hikerFacade.recordLeaderCertification(certification.hikerEmail, leaderCertification, dateTimeService.now())
            true
        } ?: false
    }
}
