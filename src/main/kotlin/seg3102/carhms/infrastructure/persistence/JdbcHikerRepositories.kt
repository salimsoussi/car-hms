package seg3102.carhms.infrastructure.persistence

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.SkillLevel
import seg3102.carhms.domain.hiker.entities.Hiker
import seg3102.carhms.domain.hiker.entities.InvitationCode
import seg3102.carhms.domain.hiker.repositories.HikerRepository
import seg3102.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3102.carhms.domain.hiker.valueobjects.Address
import seg3102.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3102.carhms.domain.hiker.valueobjects.LeaderCertification
import seg3102.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3102.carhms.domain.hiker.valueobjects.Waiver
import java.sql.ResultSet
import java.time.LocalDate
import java.time.LocalDateTime

@Repository
class JdbcHikerRepository(private val jdbc: NamedParameterJdbcTemplate) : HikerRepository {

    override fun save(hiker: Hiker): Hiker {
        val certification = hiker.certification
        val params = mapOf(
            "email" to hiker.email,
            "first" to hiker.firstName,
            "last" to hiker.lastName,
            "phone" to hiker.phoneNumber,
            "street" to hiker.address.street,
            "city" to hiker.address.city,
            "postal" to hiker.address.postalCode,
            "birth" to hiker.dateOfBirth,
            "contactName" to hiker.emergencyContact.name,
            "contactPhone" to hiker.emergencyContact.phoneNumber,
            "skill" to hiker.skillLevel.name,
            "membership" to hiker.membershipStatus.name,
            "waiverAt" to hiker.waiver.acceptedAt,
            "guardian" to hiker.waiver.legalGuardianName,
            "certNumber" to certification?.certificateNumber,
            "certIssued" to certification?.issueDate,
            "certExpires" to certification?.expiryDate,
            "organizerLevel" to certification?.organizerLevel?.name,
        )
        val updated = jdbc.update(
            """UPDATE hikers SET first_name = :first, last_name = :last, phone_number = :phone, street = :street,
               city = :city, postal_code = :postal, contact_name = :contactName, contact_phone = :contactPhone,
               membership_status = :membership, certificate_number = :certNumber, certificate_issued = :certIssued,
               certificate_expires = :certExpires, organizer_level = :organizerLevel
               WHERE email = :email""",
            params,
        )
        if (updated == 0) {
            jdbc.update(
                """INSERT INTO hikers (email, first_name, last_name, phone_number, street, city, postal_code,
                   date_of_birth, contact_name, contact_phone, skill_level, membership_status, waiver_accepted_at,
                   legal_guardian_name, certificate_number, certificate_issued, certificate_expires, organizer_level)
                   VALUES (:email, :first, :last, :phone, :street, :city, :postal, :birth, :contactName, :contactPhone,
                   :skill, :membership, :waiverAt, :guardian, :certNumber, :certIssued, :certExpires, :organizerLevel)""",
                params,
            )
        }
        return hiker
    }

    override fun find(email: String): Hiker? =
        jdbc.query("SELECT * FROM hikers WHERE email = :email", mapOf("email" to email)) { rs, _ -> toHiker(rs) }
            .firstOrNull()

    private fun toHiker(rs: ResultSet): Hiker {
        val certificateNumber = rs.getString("certificate_number")
        val certification = if (certificateNumber == null) null else LeaderCertification(
            certificateNumber = certificateNumber,
            issueDate = rs.getObject("certificate_issued", LocalDate::class.java),
            expiryDate = rs.getObject("certificate_expires", LocalDate::class.java),
            organizerLevel = Difficulty.valueOf(rs.getString("organizer_level")),
        )
        return Hiker(
            email = rs.getString("email"),
            firstName = rs.getString("first_name"),
            lastName = rs.getString("last_name"),
            phoneNumber = rs.getString("phone_number"),
            address = Address(rs.getString("street"), rs.getString("city"), rs.getString("postal_code")),
            dateOfBirth = rs.getObject("date_of_birth", LocalDate::class.java),
            emergencyContact = EmergencyContact(rs.getString("contact_name"), rs.getString("contact_phone")),
            skillLevel = SkillLevel.valueOf(rs.getString("skill_level")),
            waiver = Waiver(
                rs.getObject("waiver_accepted_at", LocalDateTime::class.java),
                rs.getString("legal_guardian_name"),
            ),
            membershipStatus = MembershipStatus.valueOf(rs.getString("membership_status")),
            certification = certification,
        )
    }
}

@Repository
class JdbcInvitationCodeRepository(private val jdbc: NamedParameterJdbcTemplate) : InvitationCodeRepository {

    override fun save(code: InvitationCode): InvitationCode {
        val params = mapOf("code" to code.code, "usedBy" to code.usedBy, "usedAt" to code.usedAt)
        val updated = jdbc.update(
            "UPDATE invitation_codes SET used_by = :usedBy, used_at = :usedAt WHERE code = :code",
            params,
        )
        if (updated == 0) {
            jdbc.update("INSERT INTO invitation_codes (code, used_by, used_at) VALUES (:code, :usedBy, :usedAt)", params)
        }
        return code
    }

    override fun find(code: String): InvitationCode? =
        jdbc.query("SELECT * FROM invitation_codes WHERE code = :code", mapOf("code" to code)) { rs, _ ->
            InvitationCode(
                code = rs.getString("code"),
                usedBy = rs.getString("used_by"),
                usedAt = rs.getObject("used_at", LocalDateTime::class.java),
            )
        }.firstOrNull()

    fun findAll(): List<Pair<String, Boolean>> =
        jdbc.query("SELECT code, used_by FROM invitation_codes ORDER BY code", emptyMap<String, Any>()) { rs, _ ->
            rs.getString("code") to (rs.getString("used_by") != null)
        }
}
