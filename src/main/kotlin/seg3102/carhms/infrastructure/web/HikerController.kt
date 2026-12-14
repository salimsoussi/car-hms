package seg3102.carhms.infrastructure.web

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.HikerCreateDto
import seg3102.carhms.application.dtos.queries.HikerUpdateDto
import seg3102.carhms.application.dtos.queries.SignUpCancelDto
import seg3102.carhms.application.dtos.responses.HikerProfileDto
import seg3102.carhms.application.dtos.responses.SignUpSummaryDto
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.infrastructure.config.Transactions
import java.security.Principal
import java.util.UUID

/** Adaptateur web des randonneurs : CU-02, CU-06, CU-07 (partie randonneur). L'identité vient de la session. */
@RestController
@RequestMapping("/api")
class HikerController(
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val cancelSignUp: CancelSignUp,
    private val tx: Transactions,
) {

    @PostMapping("/hikers")
    fun register(@RequestBody request: HikerCreateDto): ResponseEntity<Any> {
        val email = tx.run { registerHiker.registerHiker(request.copy(email = request.email.trim().lowercase())) }
            ?: return refused(
                "Enregistrement refusé : code d'invitation invalide ou déjà utilisé, courriel déjà utilisé, " +
                    "décharge non acceptée, tuteur manquant pour un mineur ou mot de passe de moins de 8 caractères."
            )
        return ResponseEntity.status(HttpStatus.CREATED).body(mapOf("email" to email))
    }

    @GetMapping("/me/profile")
    fun profile(principal: Principal): ResponseEntity<HikerProfileDto> {
        val profile = tx.run { updateHiker.getHikerProfile(principal.name) }
        return if (profile == null) ResponseEntity.notFound().build() else ResponseEntity.ok(profile)
    }

    @PutMapping("/me/profile")
    fun updateProfile(@RequestBody request: ProfileUpdateRequest, principal: Principal): ResponseEntity<Any> {
        val updated = tx.run {
            updateHiker.updateHikerInfo(
                HikerUpdateDto(
                    hikerEmail = principal.name,
                    firstName = request.firstName,
                    lastName = request.lastName,
                    phoneNumber = request.phoneNumber,
                    address = request.address,
                    emergencyContact = request.emergencyContact,
                )
            )
        }
        return if (updated) ResponseEntity.ok(MessageDto("Informations enregistrées."))
        else refused("Mise à jour refusée : tous les champs sont obligatoires.")
    }

    @GetMapping("/me/signups")
    fun signUps(principal: Principal): List<SignUpSummaryDto> = tx.run { cancelSignUp.listActiveSignUps(principal.name) }

    @DeleteMapping("/me/signups/{id}")
    fun cancel(@PathVariable id: UUID, principal: Principal): ResponseEntity<Any> {
        val cancelled = tx.run { cancelSignUp.cancelSignUp(SignUpCancelDto(principal.name, id)) }
        return if (cancelled) ResponseEntity.ok(MessageDto("Inscription annulée."))
        else refused("Annulation refusée : la date limite d'inscription est passée.")
    }
}
