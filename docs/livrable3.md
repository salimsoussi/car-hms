# SEG 3502 — Projet de l'automne 2026 — Livrable 3 : Infrastructure et système complet

**Produit :** CAR-HMS, système de gestion des événements de randonnée du Cairn
**Professeur :** Kalonji Kalala
**Date :** 13 décembre 2026
**Dépôt :** https://github.com/salimsoussi/car-hms

| Membre | Numéro d'étudiant | GitHub |
| --- | --- | --- |
| Mady Kane | 300328381 | [MadyKane](https://github.com/MadyKane) |
| Soussi Salim | 300185840 | [salimsoussi](https://github.com/salimsoussi) |

## 1. Résumé

Ce document accompagne la version complète du CAR-HMS. Il s'adresse au professeur et aux assistants. Il présente nos hypothèses et les changements faits au domaine et à l'application, la justification de l'architecture (attributs de qualité, concurrence, déploiement Docker Compose) et la conception de l'interface (maquette filaire et storyboards). La façon de compiler, d'exécuter et de tester l'application est décrite dans le [README](../README.md).

## 2. Équipe et rôles

| Membre | Tâches | Part |
| --- | --- | --- |
| Mady Kane | Frontend Angular (vues, navigation, gardes de route, service d'API) ; maquette filaire et storyboards ; vidéo de démonstration | 50 % |
| Soussi Salim | Backend : persistance JDBC, sécurité, adaptateurs web, services externes (courriel, météo, CCN), minuterie ; Docker Compose, README, workflows GitHub Actions ; document | 50 % |

## 3. Hypothèses

Les hypothèses H1 à H16 et les décisions D1 à D12 des livrables 1 et 2 restent valides. Nouvelles hypothèses :

| # | Hypothèse |
| --- | --- |
| H17 | Le compte administrateur et les codes d'invitation sont chargés au premier démarrage (créés hors du système, H2 et H3). |
| H18 | Un organisateur est un randonneur qui a une certification. Le rôle est calculé à la connexion : après l'enregistrement d'une certification, le randonneur doit se reconnecter. |
| H19 | Un mot de passe a au moins 8 caractères. La session expire après 2 h d'inactivité. |
| H20 | La minuterie passe chaque minute. Pour les tests, l'administrateur peut avancer l'horloge du système et lancer la minuterie tout de suite. |
| H21 | Données de la CCN : la couche « Sentiers récréatifs » publie un segment par entité. On regroupe les segments par nom de sentier (français). La difficulté du sentier est celle du segment le plus difficile ; le point de départ est le premier point du premier segment. |
| H22 | Météo : on utilise la prévision quotidienne d'Open-Meteo (pluie et neige) au point de départ, pour la date de la randonnée. |
| H23 | Les courriels sont envoyés par SMTP. Dans Docker Compose, le serveur est Mailpit (courriels visibles sur une page web) ; un vrai fournisseur demande seulement de changer `MAIL_HOST`. |

**Changements au domaine et à l'application** (les 17 contrats du livrable 2 passent toujours, sans modification) :

| # | Changement | Justification |
| --- | --- | --- |
| M1 | `Hike` accepte son historique au constructeur et a une méthode `needsClosing(now)`. | Reconstituer l'agrégat à partir de la base ; savoir quelles randonnées la minuterie doit fermer. |
| M2 | `HikeFacade` : `allHikes`, `hikesOfTrail`, `hikesDueForClosing`, `hikesDueForReminder`. | Rapport et minuterie. |
| M3 | `CloseHike.closeDueHikes()` et `SendHikeReminder.sendDueReminders()`. | La minuterie appelle une commande, jamais le domaine directement. |
| M4 | `CancelHike.listCancellableHikes(email)`. | Étape 1 de CU-11 : l'organisateur voit ses randonnées, l'administrateur les voit toutes. |
| M5 | Nouvelle commande `GenerateTrailUsageReport` et `TrailUsageReportDto`. | CU-12, qui n'était pas réalisé au livrable 2. Utilise `TrailUsageReportService` (H16). |
| M6 | `HikeSummaryDto.status` et `HikeDetailsDto.organizerEmail`. | Afficher le statut dans la gestion ; afficher le bouton d'annulation à l'organisateur de la randonnée. |
| M7 | `RegisterHikerImpl` refuse un mot de passe trop court avant toute écriture. | Aucun randonneur ne doit être créé sans compte (H19). |

## 4. Justification architecturale

### 4.1 Architecture propre

```mermaid
flowchart LR
    subgraph Infrastructure
        UI[Frontend Angular]
        WEB[Contrôleurs REST]
        TIMER[Minuterie]
        SEC[Spring Security]
        DB[(Dépôts JDBC<br/>PostgreSQL)]
        EXT[Courriel SMTP<br/>Open-Meteo<br/>API CCN]
    end
    subgraph Application
        CMD[Commandes<br/>cas d'utilisation]
        SVC[Interfaces des services]
    end
    subgraph Domaine
        FAC[Façades, agrégats,<br/>services de domaine]
        REPO[Interfaces des dépôts<br/>et fabriques]
    end
    UI -->|HTTP /api| WEB
    WEB --> CMD
    TIMER --> CMD
    CMD --> FAC
    CMD --> SVC
    FAC --> REPO
    DB -. implémente .-> REPO
    EXT -. implémente .-> SVC
```

- Le domaine et l'application n'ont **aucune annotation ni dépendance Spring**. La classe `ApplicationConfig` (racine de composition) crée les façades et les commandes et leur injecte les implémentations de l'infrastructure : les dépendances sont inversées et injectées.
- Les **contrôleurs** et la **minuterie** n'appellent que les commandes de l'application, jamais les dépôts ni les façades.
- Les **dépôts** (`infrastructure.persistence`) implémentent les interfaces du domaine avec JDBC et SQL explicite. Les entités du domaine restent sans annotation de persistance. Les stubs du livrable 2 sont toujours dans `src/test`.
- Les **services extérieurs** (`infrastructure.services`) implémentent les interfaces de `application.services`.
- Chaque appel de commande par un adaptateur s'exécute dans **une transaction** (`Transactions`).

### 4.2 Attributs de qualité

| Attribut de qualité | Mécanisme |
| --- | --- |
| **Authentification** | Spring Security, connexion par `POST /api/auth/login`. Le contexte de sécurité est gardé dans la session du serveur ; le navigateur n'a qu'un cookie de session `HttpOnly` et `SameSite=Lax`. L'identifiant de session est changé à la connexion (fixation de session) et la session est invalidée à la déconnexion. |
| **Mots de passe stockés en sécurité** | Hachage BCrypt (avec sel) ; seul le haché est en base. Les messages d'erreur de connexion ne disent pas si c'est le courriel ou le mot de passe qui est faux. |
| **Autorisation par rôle** | Rôles `ADMIN`, `HIKER` et `ORGANIZER` (randonneur certifié, H18). Les règles d'accès par URL sont dans `SecurityConfig`. Toute route non listée est refusée (`denyAll`). Seules la consultation des randonnées ouvertes, la connexion et l'enregistrement avec code d'invitation sont publiques. Le frontend cache les menus selon le rôle et protège ses routes avec des gardes, mais c'est le backend qui décide. |
| **Confidentialité des informations des randonneurs** | Les commandes reçoivent l'identité de la **session**, jamais du client : un randonneur ne peut lire ou modifier que son propre profil et ses propres inscriptions (`/api/me/...`). Seul l'administrateur peut consulter le profil d'un autre randonneur. Les vues publiques n'affichent que le nom de l'organisateur. Le domaine vérifie aussi qu'une inscription appartient au randonneur qui l'annule. |
| **Indisponibilité des services externes** | Les appels HTTP ont des délais d'expiration (3 s de connexion, 10 s de lecture). **Météo** : si Open-Meteo ne répond pas, le rappel est envoyé sans avertissement (CU-09, extension 2a). **CCN** : si l'API ArcGIS ne répond pas, on utilise une réplique locale des données de la CCN, puis la copie enregistrée en base (H12). **Courriel** : un échec d'envoi est attrapé et n'annule pas l'opération (H14). |
| **Intégrité des données** | Une transaction par commande. La ligne de la randonnée est verrouillée (`SELECT ... FOR UPDATE`) pendant la transaction : deux inscriptions simultanées à la dernière place sont traitées l'une après l'autre, ce qui protège la règle de capacité. |
| **Traçabilité** | Chaque événement de domaine est consigné dans la table `domain_events` et dans les journaux. L'historique du cycle de vie de chaque randonnée (acteur, heure, motif) est conservé. |

### 4.3 Concurrence et déploiement

**Style : application monopage (client riche) avec API REST.** Le frontend Angular s'exécute dans le navigateur et gère toutes les vues. Le backend n'envoie que des données JSON et ne garde que la session d'authentification. Justification :

- c'est la contrainte du cahier des charges (Angular et Spring Boot) ;
- l'interface réagit sans recharger la page (recherche, inscription, annulation) ;
- les cas d'utilisation sont des commandes courtes : REST suffit, une commande par requête et par transaction ;
- le frontend et l'API sont servis sur **la même origine** par nginx : pas de CORS et le cookie de session reste `SameSite`.

Les requêtes concurrentes sont traitées par le pool de fils de Tomcat ; la cohérence est assurée par les transactions et le verrou de ligne (section 4.2). La minuterie s'exécute dans son propre fil, avec les mêmes commandes.

```mermaid
flowchart LR
    U([Navigateur<br/>Angular]) -->|HTTP :4200| FE
    subgraph Docker Compose
        FE[frontend<br/>nginx<br/>fichiers Angular + relais /api]
        BE[backend<br/>Spring Boot :8080]
        DB[(db<br/>PostgreSQL 16 :5432)]
        MAIL[mail<br/>Mailpit SMTP :1025<br/>web :8025]
    end
    FE -->|HTTP /api| BE
    BE -->|JDBC| DB
    BE -->|SMTP| MAIL
    BE -->|HTTPS| METEO[Open-Meteo]
    BE -->|HTTPS| CCN[API ArcGIS de la CCN]
    U -.->|HTTP :8025| MAIL
```

## 5. Conception de l'expérience utilisateur

### 5.1 Maquette filaire

Toutes les vues partagent le même gabarit : une barre supérieure avec le logo, les liens du rôle et la session, puis le contenu. Les randonnées sont présentées en cartes ; le détail est en deux colonnes (randonnée et sentier), suivi des actions permises au rôle.

![Maquette filaire](images/maquette-filaire.png)

### 5.2 Storyboards

**Connexion**

![Storyboard Se connecter](images/storyboard-connexion.png)

**Déconnexion**

![Storyboard Se déconnecter](images/storyboard-deconnexion.png)

**Créer une randonnée**

![Storyboard Créer une randonnée](images/storyboard-creer-randonnee.png)

**S'inscrire à une randonnée**

![Storyboard S'inscrire à une randonnée](images/storyboard-inscription.png)

## 6. Fonctionnalité bonus : Carte de randonnée

Le tracé d'un sentier est affiché sur une carte quand un sentier est présenté (détail d'une randonnée, création d'une randonnée). À la création, l'organisateur clique sur la carte pour choisir le point de rencontre ; les autres utilisateurs le voient ensuite avec le tracé du sentier.

| Modification | Justification |
| --- | --- |
| Domaine (Randonnées) : objet-valeur `MeetingPoint` (latitude, longitude valides), attribut facultatif `Hike.meetingPoint`, champ `HikePlan.meetingPoint`. | Le point de rencontre fait partie de la randonnée ; il est facultatif pour garder les randonnées existantes valides. Un point invalide est refusé par le domaine. |
| Domaine (Sentiers) : objet-valeur `TrailRoute` (segments de `GeoPoint`) dans `Trail` et `TrailData`. | Le tracé vient des données de la CCN ; la couche anticorruption le traduit avec les autres attributs du sentier. |
| Application : `HikeCreateDto.meetingLatitude/meetingLongitude`, `HikeDetailsDto.meetingLatitude/meetingLongitude`, `TrailSummaryDto.startLatitude/startLongitude/route`. | Transporter le point de rencontre et le tracé jusqu'à l'interface. |
| Contrat `create_hike.feature` : scénarios « Point de rencontre choisi sur la carte » et « Point de rencontre invalide ». | Exigence de l'énoncé ; les autres contrats ne changent pas. |
| Persistance : colonnes `hikes.meeting_latitude/meeting_longitude` et `trails.route_json`. | Conserver le point et le tracé. |
| Frontend : port `MapAdapter` et adaptateur `LeafletMapAdapter` (Leaflet + tuiles OpenStreetMap), fourni par injection (`MAP_ADAPTER`) au composant `TrailMapComponent`. | Le service de cartographie est hors du domaine et de l'application. Remplacer le fournisseur de cartes demande seulement un nouvel adaptateur et la ligne qui le fournit dans `app.config.ts`. |

## 7. Démonstration

Vidéo : https://uottawa-my.sharepoint.com/personal/ssous046_uottawa_ca/_layouts/15/guestaccess.aspx?share=IQDt3fyDy_UpS7N5annX-aW-AerOJSx0t8AV4LHquRtStc0&e=397kJA

## 8. Références

- CAR-Req-01, exigences initiales du CAR-HMS, SEG 3502, automne 2026
- Énoncé du livrable 3, SEG 3502, automne 2026
- Notes de cours SEG 3502 (architecture propre, DDD) et dépôt d'exemple `auction-system-spring-mvc`
- Commission de la capitale nationale, « Sentiers récréatifs de la CCN », service ArcGIS `NCC_Paths_and_Trails`, données ouvertes
- Open-Meteo, API de prévisions : https://open-meteo.com/
- Leaflet (https://leafletjs.com/) et OpenStreetMap (https://www.openstreetmap.org/)
- Documentation Spring Boot, Spring Security et Angular
- R. C. Martin, *Clean Architecture*, Prentice Hall, 2017
