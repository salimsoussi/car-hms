# SEG 3502 - Projet de l'automne 2026 - Livrable 2 : Domaine

**Groupe :** 8

**Produit :** CAR-HMS, système de gestion des événements de randonnée du Cairn

**Professeur :** Kalonji Kalala

**Date :** 4 décembre 2026

**Dépôt :** https://github.com/salimsoussi/car-hms

| Membre | Numéro d'étudiant | GitHub |
| --- | --- | --- |
| Mady Kane | 300328381 | [MadyKane](https://github.com/MadyKane) |
| Soussi Salim | 300185840 | [salimsoussi](https://github.com/salimsoussi) |

## 1. Sommaire exécutif

Ce document présente la conception tactique du domaine du CAR-HMS, à la suite du livrable 1. On y trouve nos hypothèses et décisions de conception, un diagramme de classes par sous-domaine et les diagrammes de séquence de niveau 1 et 2 pour chaque cas d'utilisation (sauf Se connecter, Se déconnecter et Générer le rapport). Le code Kotlin du dépôt implémente ce modèle, et les contrats Cucumber du livrable 1 (17 fichiers, 65 scénarios) passent avec `./gradlew test`.

## 2. Équipe et rôles

| Membre | Tâches | Part |
| --- | --- | --- |
| Mady Kanę | Sous-domaines Randonnées et Inscriptions ; réalisations CU-05, CU-06, CU-08, CU-09, CU-10, CU-11 (diagrammes et code) ; étapes Cucumber correspondantes | 50 % |
| Soussi Salim | Sous-domaines Randonneurs, Sentiers, Météo, Rapports et noyau partagé ; réalisations CU-01, CU-02, CU-07 ; stubs, workflow GitHub Actions, document | 50 % |

## 3. Hypothèses et décisions de conception

On garde les hypothèses H1 à H16 du livrable 1. Celles qui influencent le plus la conception : la fermeture et les rappels sont lancés par une minuterie (H1), le rôle administrateur vient de l'extérieur (H2), la correspondance niveau ↔ difficulté (H5), le tuteur pour les mineurs (H6), la copie locale des sentiers de la CCN (H12) et un échec de courriel qui n'annule pas l'opération (H14).

Décisions ajoutées pour ce livrable :

| # | Décision | Pourquoi |
| --- | --- | --- |
| D1 | `Difficulty`, `SkillLevel` et `Season` sont dans un noyau partagé (`domain.common`). | Utilisés par plusieurs sous-domaines. |
| D2 | Agrégats : `Hike`, `SignUp`, `Hiker`, `InvitationCode`, `Trail`. L'inscription est son propre agrégat. | Elle a son propre cycle de vie et on la cherche par randonneur ; ça évite un agrégat `Hike` trop gros. |
| D3 | Entre agrégats, on référence par identifiant (`trailId`, `organizerEmail`, `hikeId`, `hikerEmail`). | Exigence de l'énoncé. Le randonneur est identifié par son courriel. |
| D4 | Les façades ne s'appellent pas entre elles. La réalisation du cas d'utilisation lit les autres agrégats et passe ce qu'il faut dans des objets-valeurs (`OrganizerCredentials`, `TrailConditions`, `SignUpRequest`). | Garde les sous-domaines indépendants. |
| D5 | Les règles qui touchent plusieurs agrégats sont dans des services de domaine : `HikeCreationPolicy`, `SignUpPolicy`, `Waitlist`. | Elles n'appartiennent à aucune entité. |
| D6 | `Hike` garde un historique `StatusChange` (statut, acteur, heure, motif). Le statut « terminée » est calculé à partir de la date (`effectiveStatus`). | Chaque étape doit être consignée ; aucun cas d'utilisation ne passe à « terminée ». |
| D7 | Un refus lève `DomainException` dans le domaine. La réalisation retourne alors `null` ou `false`, comme dans les interfaces du livrable 1. | Les interfaces ne changent pas. Les contrats vérifient le refus et qu'aucun événement n'est émis. |
| D8 | Les façades émettent un événement de domaine par changement d'état des postconditions (tableau 4.7). | Exigence de l'énoncé. |
| D9 | Courriel, météo, CCN, identité et horloge sont des interfaces dans `application.services`. Les fabriques et dépôts sont des interfaces du domaine, avec des stubs en mémoire dans `src/test`. | Exigence de l'énoncé ; l'horloge permet de fixer « maintenant » dans les tests. |
| D10 | Une randonnée devient complète quand la dernière place est prise. Si un confirmé annule, le premier en attente est promu ; sans liste d'attente, la randonnée redevient ouverte. | CU-05 et CU-06. |
| D11 | Saisons : `TOUTE_L_ANNEE`, `HIVER` (déc. à mars), `ETE` (mai à oct.), `HORS_HIVER` (avr. à nov.). On ne peut pas créer une randonnée dans le passé. | Pas précisé dans les exigences. |
| D12 | Dans `cancel_sign_up.feature`, deux étapes ont été réécrites. L'une avait le même texte qu'une étape de `cancel_hike.feature` ; dans l'autre scénario, il n'y avait pas d'inscription à annuler. Les contrats utilisent `cucumber-picocontainer` au lieu de `cucumber-spring`. | Les tests n'ont pas besoin de démarrer Spring. |

## 4. Modèle du domaine

Un `namespace` correspond à un agrégat. Les flèches pointillées vers une classe grise sont des références par identifiant vers un autre agrégat.

### 4.1 Noyau partagé

```mermaid
classDiagram
    direction LR
    class Difficulty {
        <<Objet-valeur>>
        FACILE
        MODERE
        DIFFICILE
        TRES_DIFFICILE
        +isAtMost(other: Difficulty) Boolean
    }
    class SkillLevel {
        <<Objet-valeur>>
        DEBUTANT
        INTERMEDIAIRE
        AVANCE
        EXPERT
        +matchingDifficulty: Difficulty
        +canSignUpFor(d: Difficulty) Boolean
        +matches(d: Difficulty) Boolean
    }
    class Season {
        <<Objet-valeur>>
        TOUTE_L_ANNEE
        HIVER
        ETE
        HORS_HIVER
        +includes(date: LocalDate) Boolean
    }
    class DomainEvent {
        <<interface>>
        +occurredAt: LocalDateTime
    }
    class DomainEventEmitter {
        <<interface>>
        +emit(event: DomainEvent)
    }
    class DomainException {
        +message: String
    }
    SkillLevel "*" --> "1" Difficulty : matchingDifficulty
    DomainEventEmitter ..> DomainEvent : émet
```

### 4.2 Randonnées

```mermaid
classDiagram
    direction LR
    namespace AgregatRandonnee {
        class Hike {
            <<Entité racine>>
            +id: UUID
            +organizerEmail: String
            +trailId: String
            +difficulty: Difficulty
            +title: String
            +description: String
            +startDateTime: LocalDateTime
            +expectedDuration: Duration
            +registrationDeadline: LocalDateTime
            +capacity: Int
            +status: HikeStatus
            +reminderSent: Boolean
            +effectiveStatus(now) HikeStatus
            +acceptsRegistrationChanges(now) Boolean
            +markFull(actor, at)
            +reopen(actor, at)
            +close(at)
            +cancel(requester, isAdmin, reason, at)
            +needsReminder(now) Boolean
            +markReminderSent(at)
        }
        class StatusChange {
            <<Objet-valeur>>
            +status: HikeStatus
            +actor: String
            +at: LocalDateTime
            +reason: String
        }
        class HikeStatus {
            <<Objet-valeur>>
            OUVERTE
            COMPLETE
            FERMEE
            TERMINEE
            ANNULEE
        }
    }
    class HikePlan {
        <<Objet-valeur>>
        +title: String
        +description: String
        +startDateTime: LocalDateTime
        +expectedDuration: Duration
        +registrationDeadline: LocalDateTime
        +capacity: Int
    }
    class OrganizerCredentials {
        <<Objet-valeur>>
        +email: String
        +organizerLevel: Difficulty
        +certificationIssueDate: LocalDate
        +certificationExpiryDate: LocalDate
        +isCertifiedOn(date) Boolean
    }
    class TrailConditions {
        <<Objet-valeur>>
        +trailId: String
        +difficulty: Difficulty
        +season: Season
        +hikingAllowed: Boolean
    }
    class HikeCreationPolicy {
        <<Service de domaine>>
        +verify(organizer, trail, plan, now)
    }
    class Trail {
        <<Entité racine>>
    }
    class Hiker {
        <<Entité racine>>
    }
    Hike "1" o-- "1..*" StatusChange : history
    Hike "*" --> "1" HikeStatus : status
    StatusChange "*" --> "1" HikeStatus
    Hike "*" ..> "1" Trail : trailId
    Hike "*" ..> "1" Hiker : organizerEmail
    HikeCreationPolicy ..> HikePlan
    HikeCreationPolicy ..> OrganizerCredentials
    HikeCreationPolicy ..> TrailConditions
    style Trail fill:#eeeeee,stroke:#999999
    style Hiker fill:#eeeeee,stroke:#999999
```

Invariants de `Hike` : titre non vide, capacité > 0, date limite entre 14 jours avant et le début. `HikeCreationPolicy` vérifie la saison, la date limite, la certification à la date de la randonnée et le niveau d'organisateur.

### 4.3 Inscriptions

```mermaid
classDiagram
    direction LR
    namespace AgregatInscription {
        class SignUp {
            <<Entité racine>>
            +id: UUID
            +hikeId: UUID
            +hikerEmail: String
            +signedUpAt: LocalDateTime
            +status: SignUpStatus
            +lastStatusChangeAt: LocalDateTime
            +isActive() Boolean
            +cancel(at)
            +promote(at)
        }
        class SignUpStatus {
            <<Objet-valeur>>
            CONFIRMEE
            EN_ATTENTE
            ANNULEE
        }
    }
    class SignUpRequest {
        <<Objet-valeur>>
        +hikeId: UUID
        +hikerEmail: String
        +hikerSkillLevel: SkillLevel
        +hikerMembershipActive: Boolean
        +hikeDifficulty: Difficulty
        +hikeCapacity: Int
        +hikeAcceptsSignUps: Boolean
    }
    class SignUpCancellation {
        <<Objet-valeur>>
        +cancelled: SignUp
        +wasConfirmed: Boolean
        +promoted: SignUp
    }
    class SignUpPolicy {
        <<Service de domaine>>
        +verify(request, existingSignUps)
    }
    class Waitlist {
        <<Service de domaine>>
        +ordered(signUpsOfHike) List~SignUp~
        +positionOf(signUp, signUpsOfHike) Int
    }
    class Hike {
        <<Entité racine>>
    }
    class Hiker {
        <<Entité racine>>
    }
    SignUp "*" --> "1" SignUpStatus : status
    SignUp "*" ..> "1" Hike : hikeId
    SignUp "*" ..> "1" Hiker : hikerEmail
    SignUpCancellation "*" --> "1" SignUp : cancelled
    SignUpCancellation "*" --> "0..1" SignUp : promoted
    SignUpPolicy ..> SignUpRequest
    Waitlist ..> SignUp
    style Hike fill:#eeeeee,stroke:#999999
    style Hiker fill:#eeeeee,stroke:#999999
```

`SignUpPolicy` : randonnée ouverte, adhésion active, difficulté ≤ niveau + 1, pas déjà inscrit. La liste d'attente suit l'ordre d'inscription (`Waitlist`).

### 4.4 Randonneurs

```mermaid
classDiagram
    direction LR
    namespace AgregatRandonneur {
        class Hiker {
            <<Entité racine>>
            +email: String
            +firstName: String
            +lastName: String
            +phoneNumber: String
            +dateOfBirth: LocalDate
            +skillLevel: SkillLevel
            +membershipStatus: MembershipStatus
            +isOrganizer() Boolean
            +ageOn(date) Int
            +hasActiveMembership() Boolean
            +updateContactInfo(firstName, lastName, phone, address, contact)
            +changeMembershipStatus(status)
            +recordCertification(certification)
        }
        class Address {
            <<Objet-valeur>>
            +street: String
            +city: String
            +postalCode: String
        }
        class EmergencyContact {
            <<Objet-valeur>>
            +name: String
            +phoneNumber: String
        }
        class Waiver {
            <<Objet-valeur>>
            +acceptedAt: LocalDateTime
            +legalGuardianName: String
        }
        class LeaderCertification {
            <<Objet-valeur>>
            +certificateNumber: String
            +issueDate: LocalDate
            +expiryDate: LocalDate
            +organizerLevel: Difficulty
            +isValidOn(date) Boolean
        }
        class MembershipStatus {
            <<Objet-valeur>>
            ACTIVE
            EXPIREE
            SUSPENDUE
        }
    }
    namespace AgregatCodeInvitation {
        class InvitationCode {
            <<Entité racine>>
            +code: String
            +usedBy: String
            +usedAt: LocalDateTime
            +isUsed() Boolean
            +consume(hikerEmail, at)
        }
    }
    class HikerRegistration {
        <<Objet-valeur>>
        +email: String
        +firstName: String
        +lastName: String
        +phoneNumber: String
        +address: Address
        +dateOfBirth: LocalDate
        +emergencyContact: EmergencyContact
        +skillLevel: SkillLevel
        +waiverAccepted: Boolean
        +legalGuardianName: String
    }
    Hiker "1" o-- "1" Address : address
    Hiker "1" o-- "1" EmergencyContact : emergencyContact
    Hiker "1" o-- "1" Waiver : waiver
    Hiker "1" o-- "0..1" LeaderCertification : certification
    Hiker "*" --> "1" MembershipStatus
    InvitationCode "0..1" ..> "0..1" Hiker : usedBy
```

Un randonneur qui a une certification est organisateur. Le tuteur est obligatoire si le randonneur a moins de 18 ans.

### 4.5 Sentiers

```mermaid
classDiagram
    direction LR
    namespace AgregatSentier {
        class Trail {
            <<Entité racine>>
            +id: String
            +name: String
            +type: String
            +surface: String
            +difficulty: Difficulty
            +season: Season
            +sector: String
            +zone: String
            +parkingAvailable: Boolean
            +hikingAllowed: Boolean
            +isOpenOn(date) Boolean
            +refresh(data: TrailData)
        }
        class GeoPoint {
            <<Objet-valeur>>
            +latitude: Double
            +longitude: Double
            +description: String
        }
    }
    class TrailData {
        <<Objet-valeur>>
        +trailId: String
        +name: String
        +difficulty: Difficulty
        +season: Season
        +hikingAllowed: Boolean
        +startPoint: GeoPoint
    }
    Trail "1" o-- "1" GeoPoint : startPoint
    TrailData "*" --> "1" GeoPoint : startPoint
    Trail ..> TrailData : créé ou mis à jour à partir de
```

`TrailData` est fourni par `NccTrailService`, qui traduit le modèle de la CCN.

### 4.6 Rapports, Météo et services de l'application

```mermaid
classDiagram
    direction LR
    class TrailUsageReport {
        <<Objet-valeur>>
        +trailId: String
        +from: LocalDate
        +to: LocalDate
        +hikeCount: Int
        +participantCount: Int
        +cancelledHikeCount: Int
    }
    class HikeUsage {
        <<Objet-valeur>>
        +trailId: String
        +date: LocalDate
        +cancelled: Boolean
        +finished: Boolean
        +confirmedParticipants: Int
    }
    class TrailUsageReportService {
        <<Service de domaine>>
        +compute(trailId, from, to, hikes) TrailUsageReport
    }
    TrailUsageReportService ..> HikeUsage : lit 0..*
    TrailUsageReportService ..> TrailUsageReport : produit
```

```mermaid
classDiagram
    direction LR
    class WeatherForecast {
        <<Objet-valeur>>
        +date: LocalDate
        +precipitation: Precipitation
        +requiresWarning() Boolean
        +warningMessage() String
    }
    class Precipitation {
        <<Objet-valeur>>
        AUCUNE
        PLUIE
        NEIGE
    }
    WeatherForecast "*" --> "1" Precipitation
```

Notifications et Identité sont des sous-domaines génériques sans modèle propre ; on y accède par des services :

```mermaid
classDiagram
    direction LR
    class EmailService {
        <<interface>>
        +sendSignUpConfirmation(to, hikeTitle, start)
        +sendWaitlistNotice(to, hikeTitle, position)
        +sendPromotionNotice(to, hikeTitle, start)
        +sendHikeCancellationNotice(to, hikeTitle, reason)
        +sendHikeReminder(to, reminder)
    }
    class HikeReminderContent {
        <<Objet-valeur>>
        +hikeTitle: String
        +startDateTime: LocalDateTime
        +trailName: String
        +startPoint: String
        +weatherWarning: String
    }
    class IdentityService {
        <<interface>>
        +isAdministrator(email) Boolean
        +createHikerAccount(email, password)
    }
    class WeatherService {
        <<interface>>
        +forecast(location: GeoPoint, date) WeatherForecast
    }
    class NccTrailService {
        <<interface>>
        +fetchTrails() List~TrailData~
    }
    class DateTimeService {
        <<interface>>
        +now() LocalDateTime
    }
    EmailService ..> HikeReminderContent
```

### 4.7 Fabriques, dépôts, façades et événements

| Sous-domaine | Fabrique | Dépôts | Façade | Événements |
| --- | --- | --- | --- | --- |
| Randonnées | `HikeFactory` | `HikeRepository` | `HikeFacade` | `HikeCreated`, `HikeBecameFull`, `HikeReopened`, `HikeClosed`, `HikeCancelled`, `HikeReminderSent` |
| Inscriptions | `SignUpFactory` | `SignUpRepository` | `RegistrationFacade` | `SignUpConfirmed`, `SignUpWaitlisted`, `SignUpCancelled`, `SignUpPromoted` |
| Randonneurs | `HikerFactory` | `HikerRepository`, `InvitationCodeRepository` | `HikerFacade` | `HikerRegistered`, `InvitationCodeConsumed`, `HikerInfoUpdated`, `MembershipStatusChanged`, `LeaderCertificationRecorded` |
| Sentiers | `TrailFactory` | `TrailRepository` | `TrailFacade` | aucun (copie locale) |

## 5. Réalisations des cas d'utilisation

Le niveau 1 montre la réalisation (`application.usecases.implementation`) avec les façades et les services. Le niveau 2 montre l'intérieur de la façade : dépôts, fabriques, entités et émetteur d'événements. `now` vient toujours de `DateTimeService`.

### 5.1 CU-01 Parcourir les randonnées

Commandes de lecture seulement, donc aucun événement.

**Niveau 1**

```mermaid
sequenceDiagram
    actor U as Visiteur ou randonneur
    participant UC as :BrowseHikesImpl
    participant HF as :HikeFacade
    participant TF as :TrailFacade
    participant RF as :RegistrationFacade
    participant KF as :HikerFacade
    U->>UC: listOpenHikes() ou searchOpenHikes(criteria)
    UC->>HF: openHikes()
    HF-->>UC: hikes triées par date
    opt searchOpenHikes
        UC->>UC: filtrer par nom de sentier, date et difficulté
    end
    loop pour chaque randonnée
        UC->>TF: findTrail(hike.trailId)
        TF-->>UC: trail
        UC->>KF: findHiker(hike.organizerEmail)
        KF-->>UC: organisateur
        UC->>RF: confirmedCount(hike.id)
        RF-->>UC: n
        UC->>UC: HikeSummaryDto, places restantes = capacity - n
    end
    UC-->>U: List of HikeSummaryDto
    U->>UC: listHikesMatchingSkillLevel(email)
    UC->>KF: findHiker(email)
    KF-->>UC: hiker ou null
    alt randonneur inconnu
        UC-->>U: liste vide
    else
        UC->>HF: openHikes()
        HF-->>UC: hikes
        UC->>UC: garder hiker.skillLevel.matches(hike.difficulty)
        UC-->>U: List of HikeSummaryDto
    end
    U->>UC: getHikeDetails(hikeId)
    UC->>HF: findHike(hikeId)
    HF-->>UC: hike ou null
    UC->>TF: findTrail(hike.trailId)
    UC->>RF: confirmedCount(hikeId)
    UC->>KF: findHiker(hike.organizerEmail)
    UC-->>U: HikeDetailsDto ou null
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :BrowseHikesImpl
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant RF as :RegistrationFacadeImpl
    participant SR as :SignUpRepository
    UC->>HF: openHikes()
    HF->>HR: findAll()
    HR-->>HF: hikes
    HF->>HF: filtrer status == OUVERTE, trier par startDateTime
    HF-->>UC: hikes
    UC->>RF: confirmedCount(hikeId)
    RF->>SR: findByHike(hikeId)
    SR-->>RF: signUps
    RF->>RF: compter status == CONFIRMEE
    RF-->>UC: n
```

### 5.2 CU-02 Enregistrer un randonneur

**Niveau 1**

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant UC as :RegisterHikerImpl
    participant DT as :DateTimeService
    participant KF as :HikerFacade
    participant ID as :IdentityService
    V->>UC: registerHiker(HikerCreateDto)
    UC->>UC: créer Address, EmergencyContact, SkillLevel, HikerRegistration
    UC->>DT: now()
    DT-->>UC: now
    UC->>KF: registerHiker(code, registration, now)
    alt règle non respectée
        KF--xUC: DomainException
        UC-->>V: null
    else
        KF-->>UC: hiker
        UC->>ID: createHikerAccount(email, password)
        UC-->>V: email
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :RegisterHikerImpl
    participant KF as :HikerFacadeImpl
    participant CR as :InvitationCodeRepository
    participant KR as :HikerRepository
    participant FA as :HikerFactory
    participant H as hiker:Hiker
    participant C as code:InvitationCode
    participant EM as :DomainEventEmitter
    UC->>KF: registerHiker(codeText, registration, now)
    KF->>CR: find(codeText)
    CR-->>KF: code
    Note over KF: code absent ou utilisé : DomainException code d'invitation invalide
    KF->>KR: find(registration.email)
    KR-->>KF: null
    Note over KF: courriel trouvé : DomainException courriel déjà utilisé
    Note over KF: décharge non acceptée : DomainException
    KF->>FA: createHiker(registration, now)
    FA->>H: create(adhésion ACTIVE, Waiver(now, tuteur))
    Note over H: invariant : mineur sans tuteur : DomainException
    FA-->>KF: hiker
    KF->>C: consume(email, now)
    KF->>KR: save(hiker)
    KF->>CR: save(code)
    KF->>EM: emit(HikerRegistered)
    KF->>EM: emit(InvitationCodeConsumed)
    KF-->>UC: hiker
```

### 5.3 CU-05 S'inscrire à une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant UC as :SignUpForHikeImpl
    participant DT as :DateTimeService
    participant HF as :HikeFacade
    participant KF as :HikerFacade
    participant RF as :RegistrationFacade
    participant ES as :EmailService
    R->>UC: signUpForHike(SignUpCreateDto)
    UC->>DT: now()
    UC->>HF: findHike(hikeId)
    HF-->>UC: hike
    UC->>KF: findHiker(hikerEmail)
    KF-->>UC: hiker
    UC->>UC: SignUpRequest(niveau, adhésion active, difficulté, capacité, hike.acceptsRegistrationChanges(now))
    UC->>RF: signUp(request, now)
    alt refus (niveau, adhésion, déjà inscrit, randonnée fermée)
        RF--xUC: DomainException
        UC-->>R: null
    else inscription CONFIRMEE
        RF-->>UC: signUp
        UC->>RF: confirmedCount(hikeId)
        RF-->>UC: n
        opt n == capacity
            UC->>HF: markFull(hikeId, hikerEmail, now)
        end
        UC->>ES: sendSignUpConfirmation(email, titre, début)
        UC-->>R: signUp.id
    else inscription EN_ATTENTE
        RF-->>UC: signUp
        UC->>RF: waitlistPosition(signUp.id)
        RF-->>UC: position
        UC->>ES: sendWaitlistNotice(email, titre, position)
        UC-->>R: signUp.id
    end
```

**Niveau 2 : inscription**

```mermaid
sequenceDiagram
    participant UC as :SignUpForHikeImpl
    participant RF as :RegistrationFacadeImpl
    participant SR as :SignUpRepository
    participant SP as :SignUpPolicy
    participant FA as :SignUpFactory
    participant WL as :Waitlist
    participant EM as :DomainEventEmitter
    UC->>RF: signUp(request, now)
    RF->>SR: findByHike(hikeId)
    SR-->>RF: signUpsOfHike
    RF->>SP: verify(request, signUpsOfHike)
    Note over SP: DomainException si la randonnée refuse, adhésion non active, difficulté au-delà de niveau + 1 ou déjà inscrit
    RF->>RF: confirmed = nombre de CONFIRMEE
    alt confirmed < capacity
        RF->>FA: createSignUp(hikeId, email, now, CONFIRMEE)
        FA-->>RF: signUp
        RF->>SR: save(signUp)
        RF->>EM: emit(SignUpConfirmed)
    else
        RF->>FA: createSignUp(hikeId, email, now, EN_ATTENTE)
        FA-->>RF: signUp
        RF->>SR: save(signUp)
        RF->>WL: positionOf(signUp, signUpsOfHike + signUp)
        WL-->>RF: position
        RF->>EM: emit(SignUpWaitlisted with position)
    end
    RF-->>UC: signUp
```

**Niveau 2 : randonnée complète**

```mermaid
sequenceDiagram
    participant UC as :SignUpForHikeImpl
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant H as hike:Hike
    participant EM as :DomainEventEmitter
    UC->>HF: markFull(hikeId, actor, now)
    HF->>HR: find(hikeId)
    HR-->>HF: hike
    HF->>H: markFull(actor, now)
    Note over H: status OUVERTE vers COMPLETE, StatusChange(COMPLETE, actor, now) ajouté à history
    HF->>HR: save(hike)
    HF->>EM: emit(HikeBecameFull)
```

### 5.4 CU-06 Annuler une inscription

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant UC as :CancelSignUpImpl
    participant DT as :DateTimeService
    participant RF as :RegistrationFacade
    participant HF as :HikeFacade
    participant ES as :EmailService
    R->>UC: listActiveSignUps(email)
    UC->>DT: now()
    UC->>RF: signUpsOfHiker(email)
    RF-->>UC: signUps
    loop pour chaque inscription active
        UC->>HF: findHike(signUp.hikeId)
        HF-->>UC: hike
        opt hike.acceptsRegistrationChanges(now)
            UC->>RF: waitlistPosition(signUp.id)
            UC->>UC: SignUpSummaryDto
        end
    end
    UC-->>R: List of SignUpSummaryDto
    R->>UC: cancelSignUp(SignUpCancelDto)
    UC->>RF: findSignUp(signUpId)
    RF-->>UC: signUp
    UC->>HF: findHike(signUp.hikeId)
    HF-->>UC: hike
    UC->>RF: cancelSignUp(signUpId, email, hike.acceptsRegistrationChanges(now), now)
    alt refus (autre randonneur, date limite passée)
        RF--xUC: DomainException
        UC-->>R: false
    else
        RF-->>UC: SignUpCancellation(cancelled, wasConfirmed, promoted)
        alt promoted présent
            UC->>ES: sendPromotionNotice(promoted.email, titre, début)
        else wasConfirmed et randonnée COMPLETE
            UC->>HF: reopen(hikeId, email, now)
        end
        UC-->>R: true
    end
```

**Niveau 2** (`reopen` suit la même structure que `markFull` en 5.3)

```mermaid
sequenceDiagram
    participant UC as :CancelSignUpImpl
    participant RF as :RegistrationFacadeImpl
    participant SR as :SignUpRepository
    participant S as signUp:SignUp
    participant WL as :Waitlist
    participant P as first:SignUp
    participant EM as :DomainEventEmitter
    UC->>RF: cancelSignUp(signUpId, email, hikeAcceptsChanges, now)
    RF->>SR: find(signUpId)
    SR-->>RF: signUp
    Note over RF: autre randonneur ou date limite passée : DomainException
    RF->>S: cancel(now)
    RF->>SR: save(signUp)
    RF->>EM: emit(SignUpCancelled)
    opt l'inscription était CONFIRMEE
        RF->>SR: findByHike(hikeId)
        SR-->>RF: signUpsOfHike
        RF->>WL: ordered(signUpsOfHike)
        WL-->>RF: liste d'attente
        opt liste d'attente non vide
            RF->>P: promote(now)
            RF->>SR: save(first)
            RF->>EM: emit(SignUpPromoted)
        end
    end
    RF-->>UC: SignUpCancellation
```

### 5.5 CU-07 Mettre à jour un randonneur

**Niveau 1**

```mermaid
sequenceDiagram
    actor U as Randonneur ou administrateur
    participant UC as :UpdateHikerImpl
    participant ID as :IdentityService
    participant DT as :DateTimeService
    participant KF as :HikerFacade
    U->>UC: getHikerProfile(email)
    UC->>KF: findHiker(email)
    KF-->>UC: hiker ou null
    UC-->>U: HikerProfileDto ou null
    U->>UC: updateHikerInfo(HikerUpdateDto)
    UC->>UC: créer Address et EmergencyContact
    UC->>KF: updateHikerInfo(email, noms, téléphone, adresse, contact, now)
    UC-->>U: true, ou false si DomainException
    U->>UC: updateMembershipStatus(MembershipStatusUpdateDto)
    UC->>ID: isAdministrator(adminEmail)
    alt pas administrateur
        UC-->>U: false
    else
        UC->>UC: MembershipStatus.valueOf(statut)
        UC->>KF: changeMembershipStatus(email, statut, now)
        UC-->>U: true, ou false si statut inconnu
    end
    U->>UC: recordLeaderCertification(CertificationCreateDto)
    UC->>ID: isAdministrator(adminEmail)
    alt pas administrateur
        UC-->>U: false
    else
        UC->>UC: LeaderCertification(numéro, délivrance, expiration, niveau)
        UC->>KF: recordLeaderCertification(email, certification, now)
        UC-->>U: true, ou false si dates incohérentes
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :UpdateHikerImpl
    participant KF as :HikerFacadeImpl
    participant KR as :HikerRepository
    participant H as hiker:Hiker
    participant EM as :DomainEventEmitter
    UC->>KF: updateHikerInfo(email, ..., now)
    KF->>KR: find(email)
    KR-->>KF: hiker
    KF->>H: updateContactInfo(noms, téléphone, adresse, contact)
    KF->>KR: save(hiker)
    KF->>EM: emit(HikerInfoUpdated)
    UC->>KF: changeMembershipStatus(email, status, now)
    KF->>KR: find(email)
    KR-->>KF: hiker
    KF->>H: changeMembershipStatus(status)
    KF->>KR: save(hiker)
    KF->>EM: emit(MembershipStatusChanged)
    UC->>KF: recordLeaderCertification(email, certification, now)
    KF->>KR: find(email)
    KR-->>KF: hiker
    KF->>H: recordCertification(certification)
    Note over H: le randonneur devient organisateur
    KF->>KR: save(hiker)
    KF->>EM: emit(LeaderCertificationRecorded)
```

### 5.6 CU-08 Fermer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor T as Minuterie
    participant UC as :CloseHikeImpl
    participant DT as :DateTimeService
    participant HF as :HikeFacade
    T->>UC: closeHike(hikeId)
    UC->>DT: now()
    DT-->>UC: now
    UC->>HF: closeHike(hikeId, now)
    alt date limite non atteinte, randonnée annulée ou déjà fermée
        HF--xUC: DomainException
        UC-->>T: false
    else
        UC-->>T: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :CloseHikeImpl
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant H as hike:Hike
    participant EM as :DomainEventEmitter
    UC->>HF: closeHike(hikeId, now)
    HF->>HR: find(hikeId)
    HR-->>HF: hike
    HF->>H: close(now)
    Note over H: exige OUVERTE ou COMPLETE et now au moins égal à la date limite, puis FERMEE avec StatusChange(FERMEE, système, now)
    HF->>HR: save(hike)
    HF->>EM: emit(HikeClosed)
```

### 5.7 CU-09 Envoyer un rappel

**Niveau 1**

```mermaid
sequenceDiagram
    actor T as Minuterie
    participant UC as :SendHikeReminderImpl
    participant DT as :DateTimeService
    participant HF as :HikeFacade
    participant TF as :TrailFacade
    participant WS as :WeatherService
    participant RF as :RegistrationFacade
    participant ES as :EmailService
    T->>UC: sendHikeReminder(hikeId)
    UC->>DT: now()
    UC->>HF: findHike(hikeId)
    HF-->>UC: hike
    alt not hike.needsReminder(now)
        UC-->>T: false
    else
        UC->>TF: findTrail(hike.trailId)
        TF-->>UC: trail
        UC->>WS: forecast(trail.startPoint, date)
        alt prévisions disponibles
            WS-->>UC: forecast
            UC->>UC: warning = forecast.warningMessage()
        else service indisponible
            WS--xUC: exception
            UC->>UC: warning = null
        end
        UC->>RF: confirmedSignUps(hikeId)
        RF-->>UC: confirmés
        loop pour chaque inscription confirmée
            UC->>ES: sendHikeReminder(email, HikeReminderContent)
        end
        UC->>HF: markReminderSent(hikeId, nombre, now)
        UC-->>T: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :SendHikeReminderImpl
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant H as hike:Hike
    participant EM as :DomainEventEmitter
    UC->>HF: markReminderSent(hikeId, count, now)
    HF->>HR: find(hikeId)
    HR-->>HF: hike
    HF->>H: markReminderSent(now)
    Note over H: exige needsReminder(now), puis reminderSent = true
    HF->>HR: save(hike)
    HF->>EM: emit(HikeReminderSent)
```

### 5.8 CU-10 Créer une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor O as Organisateur
    participant UC as :CreateHikeImpl
    participant NS as :NccTrailService
    participant TF as :TrailFacade
    participant KF as :HikerFacade
    participant DT as :DateTimeService
    participant HF as :HikeFacade
    O->>UC: listAvailableTrails()
    UC->>NS: fetchTrails()
    alt CCN disponible
        NS-->>UC: List of TrailData
        UC->>TF: refreshTrails(trailData)
    else CCN indisponible
        NS--xUC: exception, on garde la copie locale
    end
    UC->>TF: hikingTrails()
    TF-->>UC: trails
    UC-->>O: List of TrailSummaryDto
    O->>UC: createHike(HikeCreateDto)
    UC->>KF: findHiker(organizerEmail)
    KF-->>UC: organizer
    UC->>TF: findTrail(trailId)
    TF-->>UC: trail ou null
    UC->>UC: OrganizerCredentials, TrailConditions, HikePlan
    UC->>DT: now()
    UC->>HF: createHike(credentials, conditions, plan, now)
    alt règle non respectée
        HF--xUC: DomainException
        UC-->>O: null
    else
        HF-->>UC: hikeId
        UC-->>O: hikeId
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :CreateHikeImpl
    participant HF as :HikeFacadeImpl
    participant PO as :HikeCreationPolicy
    participant FA as :HikeFactory
    participant H as hike:Hike
    participant HR as :HikeRepository
    participant EM as :DomainEventEmitter
    UC->>HF: createHike(organizer, trail, plan, now)
    HF->>PO: verify(organizer, trail, plan, now)
    Note over PO: organisateur certifié, randonnée permise, date future, dans la saison, date limite valide, certification valide à la date, niveau au moins égal à la difficulté
    HF->>FA: createHike(organizerEmail, trailId, difficulty, plan, now)
    FA->>H: create(nouvel UUID, statut OUVERTE)
    Note over H: invariants : titre, capacité, durée, date limite, et history = StatusChange(OUVERTE, créateur, now)
    FA-->>HF: hike
    HF->>HR: save(hike)
    HF->>EM: emit(HikeCreated)
    HF-->>UC: hike.id
```

### 5.9 CU-11 Annuler une randonnée

**Niveau 1**

```mermaid
sequenceDiagram
    actor U as Organisateur ou administrateur
    participant UC as :CancelHikeImpl
    participant DT as :DateTimeService
    participant HF as :HikeFacade
    participant ID as :IdentityService
    participant RF as :RegistrationFacade
    participant ES as :EmailService
    U->>UC: cancelHike(HikeCancelDto)
    UC->>DT: now()
    UC->>HF: findHike(hikeId)
    HF-->>UC: hike
    UC->>ID: isAdministrator(requesterEmail)
    ID-->>UC: isAdmin
    UC->>HF: cancelHike(hikeId, requester, isAdmin, reason, now)
    alt demandeur non autorisé, motif vide, randonnée commencée ou déjà annulée
        HF--xUC: DomainException
        UC-->>U: false
    else
        UC->>RF: cancelAllSignUps(hikeId, now)
        RF-->>UC: inscriptions annulées
        loop pour chaque inscription annulée
            UC->>ES: sendHikeCancellationNotice(email, titre, motif)
        end
        UC-->>U: true
    end
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant UC as :CancelHikeImpl
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant H as hike:Hike
    participant RF as :RegistrationFacadeImpl
    participant SR as :SignUpRepository
    participant S as signUp:SignUp
    participant EM as :DomainEventEmitter
    UC->>HF: cancelHike(hikeId, requester, isAdmin, reason, now)
    HF->>HR: find(hikeId)
    HR-->>HF: hike
    HF->>H: cancel(requester, isAdmin, reason, now)
    Note over H: organisateur ou admin, motif non vide, pas annulée, pas commencée, puis ANNULEE avec StatusChange(ANNULEE, requester, now, reason)
    HF->>HR: save(hike)
    HF->>EM: emit(HikeCancelled)
    UC->>RF: cancelAllSignUps(hikeId, now)
    RF->>SR: findByHike(hikeId)
    SR-->>RF: signUps actives
    loop pour chaque inscription active
        RF->>S: cancel(now)
        RF->>SR: save(signUp)
        RF->>EM: emit(SignUpCancelled)
    end
    RF-->>UC: inscriptions annulées
```

## 6. Code et tests

- `src/main/kotlin/seg3102/carhms/domain/` : un paquetage par sous-domaine (`entities`, `valueobjects`, `events`, `factories`, `repositories`, `services`, `facade`)
- `src/main/kotlin/seg3102/carhms/application/usecases/implementation/` : les 9 réalisations
- `src/main/kotlin/seg3102/carhms/application/services/` : services externes
- `src/test/kotlin/seg3102/carhms/stubs/` : stubs des dépôts, fabriques et services
- `src/test/kotlin/seg3102/carhms/steps/` : définitions d'étapes Cucumber
- `src/test/resources/seg3102/carhms/contracts/` : les contrats

Pour lancer les tests : `./gradlew test`. Le rapport est dans `build/reports/cucumber/contrats.html`.

## 7. Déclaration d'utilisation de l'AI générative

La conception du domaine, les hypothèses, les décisions de conception tactique et les diagrammes de réalisation des cas d'utilisation ont été établis par l'équipe sans utilisation d'outils d'IA générative.

Un outil d'IA générative (Claude) a été utilisé comme assistance à l'implémentation pour rédiger et structurer du code Kotlin (classes du domaine, réalisations de cas d'utilisation, définitions d'étapes Cucumber, stubs de test) ainsi que le workflow GitHub Actions (`.github/workflows/contrats.yml`). Chaque portion générée a été relue, ajustée au modèle du dépôt et validée en exécutant la suite complète de contrats Cucumber via `./gradlew test`.

## 8. Intégration continue

Le workflow `.github/workflows/contrats.yml` se lance à la main (`workflow_dispatch`). Il installe Java 21, exécute `./gradlew test` et publie les rapports. Délai maximal : 15 minutes.

- Exécution de validation (réussite de tous les tests) : [Contrats Cucumber #1](https://github.com/salimsoussi/car-hms/actions/runs/48443090717)

*(Note : le workflow a été intégré au dépôt en même temps que l'implémentation complète du domaine ; il n'y a donc pas d'exécution antérieure.)*

## 9. Références

- CAR-Req-01, exigences initiales du CAR-HMS, SEG 3502, automne 2026
- Énoncé du livrable 2, SEG 3502, automne 2026
- Notes de cours SEG 3502 (DDD, conception tactique)
- E. Evans, *Domain-Driven Design*, Addison-Wesley, 2003
- V. Vernon, *Implementing Domain-Driven Design*, Addison-Wesley, 2013
