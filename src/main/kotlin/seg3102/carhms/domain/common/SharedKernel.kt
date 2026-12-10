package seg3102.carhms.domain.common

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Noyau partagé entre les sous-domaines Sentiers, Randonnées, Randonneurs et Inscriptions.
 */

/** Difficulté d'un sentier ; sert aussi d'échelle au niveau d'organisateur (H5). */
enum class Difficulty {
    FACILE, MODERE, DIFFICILE, TRES_DIFFICILE;

    fun isAtMost(other: Difficulty): Boolean = this.ordinal <= other.ordinal
}

/** Niveau d'habileté d'un randonneur, relié un pour un à une difficulté (H5). */
enum class SkillLevel(val matchingDifficulty: Difficulty) {
    DEBUTANT(Difficulty.FACILE),
    INTERMEDIAIRE(Difficulty.MODERE),
    AVANCE(Difficulty.DIFFICILE),
    EXPERT(Difficulty.TRES_DIFFICILE);

    /** Règle d'inscription : la difficulté est au plus un niveau au-dessus du niveau d'habileté. */
    fun canSignUpFor(difficulty: Difficulty): Boolean =
        difficulty.ordinal <= matchingDifficulty.ordinal + 1

    /** CU-01 ext. 2a : randonnées au niveau du randonneur ou un niveau au-dessus. */
    fun matches(difficulty: Difficulty): Boolean =
        difficulty.ordinal == matchingDifficulty.ordinal || difficulty.ordinal == matchingDifficulty.ordinal + 1
}

/** Saison d'ouverture d'un sentier (D3). */
enum class Season {
    TOUTE_L_ANNEE, HIVER, ETE, HORS_HIVER;

    fun includes(date: LocalDate): Boolean = when (this) {
        TOUTE_L_ANNEE -> true
        HIVER -> date.monthValue in listOf(12, 1, 2, 3)
        ETE -> date.monthValue in 5..10
        HORS_HIVER -> date.monthValue in 4..11
    }
}

/** Violation d'une règle d'affaires ; le message est le motif du refus. */
class DomainException(message: String) : RuntimeException(message)

/** Événement de domaine émis pour chaque changement d'état d'une postcondition. */
interface DomainEvent {
    val occurredAt: LocalDateTime
}

/** Émetteur d'événements de domaine (implémentation fournie par l'infrastructure). */
interface DomainEventEmitter {
    fun emit(event: DomainEvent)
}
