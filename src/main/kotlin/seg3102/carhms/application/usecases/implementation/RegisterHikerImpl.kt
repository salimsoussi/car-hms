package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.HikerCreateDto
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.hiker.valueobjects.HikerRegistration

/** CU-02 Enregistrer un randonneur. */
class RegisterHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityService: IdentityService,
    private val dateTimeService: DateTimeService,
) : RegisterHiker {

    override fun registerHiker(hikerInfo: HikerCreateDto): String? = refusalAsNull {
        if (hikerInfo.password.length < MIN_PASSWORD_LENGTH) return null
        val registration = HikerRegistration(
            email = hikerInfo.email,
            firstName = hikerInfo.firstName,
            lastName = hikerInfo.lastName,
            phoneNumber = hikerInfo.phoneNumber,
            address = hikerInfo.address.toDomain(),
            dateOfBirth = hikerInfo.dateOfBirth,
            emergencyContact = hikerInfo.emergencyContact.toDomain(),
            skillLevel = SkillLevel.valueOf(hikerInfo.skillLevel),
            waiverAccepted = hikerInfo.waiverAccepted,
            legalGuardianName = hikerInfo.legalGuardianName,
        )
        val hiker = hikerFacade.registerHiker(hikerInfo.invitationCode, registration, dateTimeService.now())
        identityService.createHikerAccount(hiker.email, hikerInfo.password)
        hiker.email
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}
