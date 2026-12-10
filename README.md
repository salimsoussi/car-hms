# CAR-HMS — Système de gestion des événements de randonnée du Cairn

Backend Kotlin + Spring Boot (contrainte CAR-Req-01).

- Livrable 1 : domaine initial et contrats (document PDF remis sur Brightspace)
- Livrable 2 : domaine — voir [`docs/livrable2.md`](docs/livrable2.md)

## Exécuter les contrats

```bash
./gradlew test
```

Rapport HTML : `build/reports/cucumber/contrats.html`. Le workflow GitHub Actions
« Contrats Cucumber » (onglet Actions, déclenchement manuel) exécute la même commande.

## Organisation

- `src/main/kotlin/seg3102/carhms/domain/` : un sous-paquetage par sous-domaine (entités, objets-valeurs,
  événements, fabriques, dépôts, services de domaine, façade)
- `application/usecases/` : une interface par cas d'utilisation (sauf Sign In, Sign Out, Generate Trail Usage Report)
- `application/usecases/implementation/` : réalisations des cas d'utilisation
- `application/services/` : services extérieurs au domaine (courriel, météo, CCN, identité, horloge)
- `application/dtos/` : DTO des commandes
- `src/test/kotlin/seg3102/carhms/stubs/` : stubs des fabriques, dépôts et services
- `src/test/kotlin/seg3102/carhms/steps/` : définitions d'étapes Cucumber
- `src/test/resources/seg3102/carhms/contracts/` : un contrat Cucumber (.feature, en français) par commande

| Interface | Commandes |
| --- | --- |
| BrowseHikes | listOpenHikes, searchOpenHikes, listHikesMatchingSkillLevel, getHikeDetails |
| RegisterHiker | registerHiker |
| SignUpForHike | signUpForHike |
| CancelSignUp | listActiveSignUps, cancelSignUp |
| UpdateHiker | getHikerProfile, updateHikerInfo, updateMembershipStatus, recordLeaderCertification |
| CloseHike | closeHike |
| SendHikeReminder | sendHikeReminder |
| CreateHike | listAvailableTrails, createHike |
| CancelHike | cancelHike |
