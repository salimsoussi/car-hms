package seg3102.carhms.stubs

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.entities.InvitationCode
import seg3102.carhms.domain.hiker.repositories.HikerRepository
import seg3102.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3102.carhms.domain.registration.entities.SignUp
import seg3102.carhms.domain.registration.repositories.SignUpRepository
import seg3102.carhms.domain.trail.entities.Trail
import seg3102.carhms.domain.trail.repositories.TrailRepository
import java.util.UUID

/** Dépôts en mémoire utilisés par les contrats (les vrais dépôts viendront au livrable 3). */

class StubHikeRepository : HikeRepository {
    val hikes = linkedMapOf<UUID, Hike>()
    override fun save(hike: Hike): Hike { hikes[hike.id] = hike; return hike }
    override fun find(hikeId: UUID): Hike? = hikes[hikeId]
    override fun findAll(): List<Hike> = hikes.values.toList()
}

class StubHikerRepository : HikerRepository {
    val hikers = linkedMapOf<String, Hiker>()
    override fun save(hiker: Hiker): Hiker { hikers[hiker.email] = hiker; return hiker }
    override fun find(email: String): Hiker? = hikers[email]
}

class StubInvitationCodeRepository : InvitationCodeRepository {
    val codes = linkedMapOf<String, InvitationCode>()
    override fun save(code: InvitationCode): InvitationCode { codes[code.code] = code; return code }
    override fun find(code: String): InvitationCode? = codes[code]
}

class StubTrailRepository : TrailRepository {
    val trails = linkedMapOf<String, Trail>()
    override fun save(trail: Trail): Trail { trails[trail.id] = trail; return trail }
    override fun find(trailId: String): Trail? = trails[trailId]
    override fun findAll(): List<Trail> = trails.values.toList()
}

class StubSignUpRepository : SignUpRepository {
    val signUps = linkedMapOf<UUID, SignUp>()
    override fun save(signUp: SignUp): SignUp { signUps[signUp.id] = signUp; return signUp }
    override fun find(signUpId: UUID): SignUp? = signUps[signUpId]
    override fun findByHike(hikeId: UUID): List<SignUp> = signUps.values.filter { it.hikeId == hikeId }
    override fun findByHiker(hikerEmail: String): List<SignUp> = signUps.values.filter { it.hikerEmail == hikerEmail }
}
