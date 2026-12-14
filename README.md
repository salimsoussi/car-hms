# CAR-HMS — Système de gestion des événements de randonnée du Cairn

Application web du club Cairn : backend Kotlin + Spring Boot, frontend Angular, base PostgreSQL.

- Livrable 1 : domaine initial et contrats (PDF remis sur Brightspace)
- Livrable 2 : [`docs/livrable2.md`](docs/livrable2.md)
- Livrable 3 : [`docs/livrable3.md`](docs/livrable3.md)

## Démarrer l'application

Prérequis : Docker Desktop (ou Docker Engine avec le plugin Compose).

```bash
docker compose up --build
```

| Service | Adresse |
| --- | --- |
| Application (frontend Angular) | http://localhost:4200 |
| API du backend | http://localhost:8080/api |
| Courriels envoyés (Mailpit) | http://localhost:8025 |

Le premier démarrage télécharge les dépendances et peut prendre quelques minutes. Au premier démarrage, la base est
remplie avec les données de démonstration ci-dessous. Pour repartir d'une base vide : `docker compose down -v`.

## Comptes de test

Mot de passe de tous les comptes : **`Cairn2026!`**

| Rôle | Courriel | Remarque |
| --- | --- | --- |
| Administrateur | `admin@cairn.ca` | adhésions, certifications, rapport, minuterie |
| Organisateur de randonnée | `max@cairn.ca` | randonneur avancé, certification « Difficile » valide jusqu'en 2028 |
| Randonneuse | `ana@cairn.ca` | niveau intermédiaire |
| Randonneur | `bob@cairn.ca` | niveau débutant |

## Codes d'invitation

Codes libres pour enregistrer un nouveau randonneur (« Devenir membre ») : **`CAIRN-0004`** à **`CAIRN-0020`**.
Les codes `CAIRN-0001` à `CAIRN-0003` ont servi aux comptes ci-dessus. Chaque code ne sert qu'une fois.

## Fermeture des randonnées et rappels (minuterie)

Les cas d'utilisation « Fermer une randonnée » et « Envoyer un rappel » sont déclenchés par une minuterie
(`HikeTimer`) **toutes les minutes**. Pour les tester sans attendre une échéance réelle, connectez-vous comme
administrateur et ouvrez **Administration** :

- **Exécuter la minuterie maintenant** : ferme les randonnées dont la date limite est atteinte et envoie les rappels
  des randonnées qui débutent dans les 24 prochaines heures.
- **+1 h / +6 h / +24 h** : avance l'horloge du système (pour atteindre une date limite ou la fenêtre de 24 h du rappel).
  **Heure réelle** remet l'horloge à l'heure actuelle.

Les données de démonstration contiennent la randonnée « Rando express » : sa date limite est 5 minutes après le
démarrage et elle débute 30 h après le démarrage. Exemple : avancer de 6 h puis exécuter la minuterie, elle est fermée
et le rappel est envoyé à Ana et Bob (visible dans Mailpit).

## Service météo injoignable

Le rappel utilise Open-Meteo (gratuit, sans clé). Pour simuler une panne, décommentez `WEATHER_URL` dans
`docker-compose.yml` (adresse invalide), puis `docker compose up -d backend`. Les rappels sont alors envoyés
sans avertissement météo.

## Carte de randonnée (bonus)

Le détail d'une randonnée affiche le tracé du sentier (données de la CCN) et le point de rencontre sur une carte
(Leaflet + OpenStreetMap). À la création, l'organisateur clique sur la carte pour choisir le point de rencontre.

## Données de la CCN

Les sentiers viennent du service public ArcGIS de la CCN « Sentiers récréatifs » (`NCC_Paths_and_Trails`).
Si l'API ne répond pas, l'application utilise une réplique locale partielle de ces données
(`src/main/resources/ncc/sentiers-replique.geojson`), puis la copie déjà enregistrée en base.

## Développement sans Docker

```bash
./gradlew bootRun                         # backend sur :8080 avec une base H2 en mémoire
cd frontend && npm install && npm start   # frontend sur :4200 (relaie /api vers :8080)
```

Les courriels exigent un serveur SMTP sur `localhost:1025` (par exemple `docker compose up mail`) ; sans lui,
les envois échouent sans bloquer les opérations.

## Contrats

```bash
./gradlew test
```

Les 17 contrats Cucumber (`src/test/resources/seg3102/carhms/contracts`) s'exécutent avec les stubs du livrable 2.
Workflows GitHub Actions (onglet Actions, déclenchement manuel) : « Contrats Cucumber » et « Application complète »
(Docker Compose + tests de bout en bout de l'API, `scripts/smoke-test.sh`).

## Organisation du code

| Dossier | Contenu |
| --- | --- |
| `src/main/kotlin/seg3102/carhms/domain` | domaine (aucune dépendance à Spring) |
| `src/main/kotlin/seg3102/carhms/application` | commandes (cas d'utilisation), DTO, interfaces des services |
| `src/main/kotlin/seg3102/carhms/infrastructure/web` | contrôleurs REST (appellent seulement les commandes) |
| `src/main/kotlin/seg3102/carhms/infrastructure/persistence` | dépôts JDBC et fabriques du domaine |
| `src/main/kotlin/seg3102/carhms/infrastructure/services` | courriel (SMTP), météo (Open-Meteo), CCN (ArcGIS), horloge |
| `src/main/kotlin/seg3102/carhms/infrastructure/security` | Spring Security, comptes, service Identité |
| `src/main/kotlin/seg3102/carhms/infrastructure/scheduling` | minuterie |
| `src/main/kotlin/seg3102/carhms/infrastructure/config` | composition (injection), transactions, données de démonstration |
| `frontend/` | application Angular |
