package seg3102.carhms.domain.hiker.repositories

import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.entities.InvitationCode

interface HikerRepository {
    fun save(hiker: Hiker): Hiker
    fun find(email: String): Hiker?
}

interface InvitationCodeRepository {
    fun save(code: InvitationCode): InvitationCode
    fun find(code: String): InvitationCode?
}
