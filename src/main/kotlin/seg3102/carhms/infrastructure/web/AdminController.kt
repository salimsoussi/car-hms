package seg3102.carhms.infrastructure.web

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.CertificationCreateDto
import seg3102.carhms.application.dtos.queries.MembershipStatusUpdateDto
import seg3102.carhms.application.dtos.responses.HikerProfileDto
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.infrastructure.config.Transactions
import seg3102.carhms.infrastructure.scheduling.HikeTimer
import seg3102.carhms.infrastructure.services.SimulatedDateTimeService
import java.security.Principal
import java.time.Duration
import java.time.LocalDate

/** Adaptateur web de l'administrateur : CU-07 (adhésion, certification), CU-12 et outils de test de la minuterie. */
@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val updateHiker: UpdateHiker,
    private val generateReport: GenerateTrailUsageReport,
    private val timer: HikeTimer,
    private val clock: SimulatedDateTimeService,
    private val tx: Transactions,
) {

    @GetMapping("/hikers")
    fun hiker(@RequestParam email: String): ResponseEntity<HikerProfileDto> {
        val profile = tx.run { updateHiker.getHikerProfile(email.trim().lowercase()) }
        return if (profile == null) ResponseEntity.notFound().build() else ResponseEntity.ok(profile)
    }

    @PutMapping("/hikers/membership")
    fun membership(
        @RequestParam email: String,
        @RequestBody request: MembershipRequest,
        principal: Principal,
    ): ResponseEntity<Any> {
        val updated = tx.run {
            updateHiker.updateMembershipStatus(
                MembershipStatusUpdateDto(principal.name, email.trim().lowercase(), request.membershipStatus)
            )
        }
        return if (updated) ResponseEntity.ok(MessageDto("Statut d'adhésion modifié."))
        else refused("Modification refusée : randonneur inconnu ou statut invalide.")
    }

    @PostMapping("/hikers/certification")
    fun certification(
        @RequestParam email: String,
        @RequestBody request: CertificationRequest,
        principal: Principal,
    ): ResponseEntity<Any> {
        val recorded = tx.run {
            updateHiker.recordLeaderCertification(
                CertificationCreateDto(
                    adminEmail = principal.name,
                    hikerEmail = email.trim().lowercase(),
                    certificateNumber = request.certificateNumber,
                    issueDate = request.issueDate,
                    expiryDate = request.expiryDate,
                    organizerLevel = request.organizerLevel,
                )
            )
        }
        return if (recorded) {
            ResponseEntity.ok(MessageDto("Certification enregistrée. Le randonneur doit se reconnecter pour créer des randonnées."))
        } else {
            refused("Enregistrement refusé : randonneur inconnu, numéro manquant ou expiration avant la délivrance.")
        }
    }

    @GetMapping("/report")
    fun report(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    ): ResponseEntity<Any> {
        val report = tx.run { generateReport.generateReport(trailId, from, to) }
            ?: return refused("Rapport impossible : la date de fin précède la date de début ou le sentier est inconnu.")
        return ResponseEntity.ok(report)
    }

    // --- Outils de test : déclencher la minuterie sans attendre une échéance réelle -------------------

    @PostMapping("/timer/run")
    fun runTimer(): TimerResultDto = timer.runOnce()

    @GetMapping("/clock")
    fun clock(): ClockDto = ClockDto(clock.now(), clock.offset().toMinutes() / 60.0)

    @PostMapping("/clock/advance")
    fun advance(@RequestBody request: ClockAdvanceRequest): ClockDto {
        clock.advance(Duration.ofHours(request.hours))
        return clock()
    }

    @PostMapping("/clock/reset")
    fun reset(): ClockDto {
        clock.reset()
        return clock()
    }
}
