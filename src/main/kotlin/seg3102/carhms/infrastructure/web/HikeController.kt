package seg3102.carhms.infrastructure.web

import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.HikeCancelDto
import seg3102.carhms.application.dtos.queries.HikeCreateDto
import seg3102.carhms.application.dtos.queries.HikeSearchDto
import seg3102.carhms.application.dtos.queries.SignUpCreateDto
import seg3102.carhms.application.dtos.responses.HikeDetailsDto
import seg3102.carhms.application.dtos.responses.HikeSummaryDto
import seg3102.carhms.application.dtos.responses.TrailSummaryDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.infrastructure.config.Transactions
import java.security.Principal
import java.time.Duration
import java.time.LocalDate
import java.util.UUID

/** Adaptateur web des randonnées : CU-01, CU-05, CU-10, CU-11. Les contrôleurs n'appellent que les commandes. */
@RestController
@RequestMapping("/api")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val signUpForHike: SignUpForHike,
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
    private val tx: Transactions,
) {

    @GetMapping("/hikes")
    fun openHikes(): List<HikeSummaryDto> = tx.run { browseHikes.listOpenHikes() }

    @GetMapping("/hikes/search")
    fun search(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: String?,
    ): List<HikeSummaryDto> = tx.run {
        browseHikes.searchOpenHikes(HikeSearchDto(trailName?.ifBlank { null }, date, difficulty?.ifBlank { null }))
    }

    @GetMapping("/hikes/matching")
    fun matching(principal: Principal): List<HikeSummaryDto> =
        tx.run { browseHikes.listHikesMatchingSkillLevel(principal.name) }

    @GetMapping("/hikes/cancellable")
    fun cancellable(principal: Principal): List<HikeSummaryDto> =
        tx.run { cancelHike.listCancellableHikes(principal.name) }

    @GetMapping("/hikes/{id}")
    fun details(@PathVariable id: UUID): ResponseEntity<HikeDetailsDto> {
        val details = tx.run { browseHikes.getHikeDetails(id) }
        return if (details == null) ResponseEntity.notFound().build() else ResponseEntity.ok(details)
    }

    @PostMapping("/hikes/{id}/signups")
    fun signUp(@PathVariable id: UUID, principal: Principal): ResponseEntity<Any> {
        val signUpId = tx.run { signUpForHike.signUpForHike(SignUpCreateDto(principal.name, id)) }
            ?: return refused(
                "Inscription refusée : la randonnée n'accepte plus d'inscriptions, votre adhésion n'est pas active, " +
                    "votre niveau est insuffisant ou vous êtes déjà inscrit."
            )
        return ResponseEntity.status(HttpStatus.CREATED).body(mapOf("signUpId" to signUpId))
    }

    @GetMapping("/trails")
    fun trails(): List<TrailSummaryDto> = tx.run { createHike.listAvailableTrails() }

    @PostMapping("/hikes")
    fun create(@RequestBody request: CreateHikeRequest, principal: Principal): ResponseEntity<Any> {
        val hikeId = tx.run {
            createHike.createHike(
                HikeCreateDto(
                    organizerEmail = principal.name,
                    trailId = request.trailId,
                    title = request.title,
                    description = request.description,
                    startDateTime = request.startDateTime,
                    expectedDuration = Duration.ofMinutes(request.durationMinutes),
                    registrationDeadline = request.registrationDeadline,
                    capacity = request.capacity,
                    meetingLatitude = request.meetingLatitude,
                    meetingLongitude = request.meetingLongitude,
                )
            )
        } ?: return refused(
            "Création refusée : vérifiez la saison du sentier, la date limite (au plus 14 jours avant le début), " +
                "la validité de votre certification à cette date, votre niveau d'organisateur et la capacité."
        )
        return ResponseEntity.status(HttpStatus.CREATED).body(mapOf("hikeId" to hikeId))
    }

    @PostMapping("/hikes/{id}/cancel")
    fun cancel(@PathVariable id: UUID, @RequestBody request: CancelHikeRequest, principal: Principal): ResponseEntity<Any> {
        val cancelled = tx.run { cancelHike.cancelHike(HikeCancelDto(principal.name, id, request.reason)) }
        return if (cancelled) ResponseEntity.ok(MessageDto("Randonnée annulée."))
        else refused("Annulation refusée : motif manquant, randonnée commencée ou vous n'en êtes pas l'organisateur.")
    }
}

internal fun refused(message: String): ResponseEntity<Any> = ResponseEntity.badRequest().body(MessageDto(message))
