# SpinTraining

**Tu ne sais pas quelle séance faire aujourd'hui ? Lance la roue.**

SpinTraining est une application Android qui tire au sort ta prochaine séance d'entraînement parmi celles que tu as enregistrées, puis t'accompagne pendant la séance (blocs à valider, minuteur de repos).

## Le principe

1. Tu enregistres tes séances types par discipline : musculation, natation, course à pied ou autre (WOD, HIIT…).
2. Quand tu veux t'entraîner, tu lances la roue : elle choisit une séance au hasard.
3. Une séance terminée est **verrouillée pendant le cycle glissant** (7 jours par défaut, réglable de 1 à 30). Elle ne peut pas ressortir tant que le cycle n'est pas écoulé.

Résultat : tu varies tes entraînements sans avoir à planifier, et tu ne refais pas trois fois la même séance dans la semaine.

## Tutoriel

### 1. Configuration initiale

Au premier lancement :

- **Disciplines** : coche les sports que tu pratiques. Chacun aura son propre catalogue de séances.
- **Cycle glissant** : choisis pendant combien de jours une séance faite reste indisponible. Avec 7 jours, une séance faite lundi revient dans la roue le lundi suivant.

Tout est modifiable plus tard via l'icône de réglages en haut à droite de l'accueil.

### 2. Créer une séance

Depuis l'accueil, touche **GÉRER LES SÉANCES**, choisis la discipline (onglets en haut), puis le bouton **+**.

1. Donne un **nom** à la séance. C'est le seul champ obligatoire.
2. Choisis une **catégorie** (Push, Pull, Endurance, Fractionné…) ou crée la tienne avec **+ Autre**. Les catégories servent à filtrer la roue.
3. Choisis une **durée** (20, 30, 45, 60, 90 min ou Autre).
4. Saisis les **exercices**. Le mode **Texte rapide** est le plus simple : une ligne = un bloc.

```
Phase: titre | détail | repos
```

Seul le titre est obligatoire. Exemple pour la natation :

```
Échauffement: 400m 4 nages | 100 NL, 100 dos, 100 brasse, 100 4N | 1min
Série: 4x100m crawl | 1 souple, 2 allures | 30s
8x50 jambes | 45s
Récupération: 200m souple
```

Astuces :

- Touche une **phase** au-dessus du champ pour commencer une ligne sans la taper.
- Sans phase, le bloc est rangé en « Série ».
- Le repos accepte `45`, `45s`, `1min`, `1min30` ou `1'30`.
- L'**aperçu** sous le champ montre les blocs détectés et signale les lignes incomplètes.
- Tu peux coller une séance copiée depuis tes notes : les puces (`-`, `1.`) sont ignorées.

Le mode **Bloc par bloc** permet ensuite de retoucher un bloc, de le déplacer (↑ ↓) ou de le supprimer. Tu peux passer d'un mode à l'autre à tout moment sans perdre ta saisie.

### 3. Lancer la roue

Sur l'accueil :

1. Fais glisser l'écran ou touche l'onglet de la discipline voulue.
2. Filtre éventuellement par catégorie (**TOUT** par défaut). Le compteur **DISPO** indique combien de séances sont éligibles.
3. Touche **LANCER**. La roue tourne et s'arrête sur une séance.
4. Touche **DÉMARRER L'ENTRAÎNEMENT**, ou relance si elle ne te convient pas.

Si toutes les séances ont été faites pendant le cycle, l'application te le signale. Tu peux alors attendre, ou remettre tous les compteurs à zéro avec **RÉINITIALISER LE CYCLE GLISSANT** dans les réglages.

### 4. Pendant la séance

- Le **bloc actuel** est mis en avant. Touche **VALIDER CE BLOC ✓** quand tu l'as fini.
- Si le bloc a un temps de repos, le **minuteur** démarre automatiquement :
  - **−15s / +15s** pour ajuster ;
  - **PASSER LE REPOS** pour enchaîner tout de suite ;
  - l'écran reste allumé et le téléphone vibre à 3, 2, 1 puis à la fin ;
  - le bloc suivant est affiché pour te préparer.
- Tu peux cocher ou décocher n'importe quel bloc en le touchant dans la liste.
- **TERMINER LA SÉANCE** l'enregistre et la verrouille pour la durée du cycle. S'il reste des blocs non validés, une confirmation t'est demandée.
- **✕** abandonne la séance : elle ne compte pas dans le cycle.

Si tu quittes l'application ou si Android la ferme, la séance, les blocs validés et le repos en cours sont **restaurés** à la réouverture.

### 5. Personnaliser

Dans les réglages (icône en haut à droite de l'accueil) :

- activer ou désactiver des disciplines ;
- gérer les **catégories de séances** (CATS SÉANCES) et les **phases d'exercices** (CATS EXERCICES) de chaque discipline ;
- modifier la durée du cycle glissant ;
- réinitialiser le cycle.

## Développement

Projet Kotlin Multiplatform avec Compose Multiplatform. Seule la cible Android est maintenue pour l'instant ; la cible iOS ne compile pas.

| Dossier | Contenu |
|---|---|
| `shared/` | Toute la logique et l'interface (Compose, Room, modèles). |
| `androidApp/` | Point d'entrée Android (`MainActivity`). |
| `iosApp/` | Point d'entrée iOS (non maintenu). |

Prérequis : JDK 17+ et le SDK Android (chemin dans `local.properties`).

```sh
./gradlew :androidApp:assembleDebug     # construire l'APK debug
./gradlew :androidApp:installDebug      # installer sur un appareil ou un émulateur
./gradlew :shared:testDebugUnitTest     # lancer les tests unitaires
```

Les données sont stockées localement (base Room/SQLite), sans compte ni connexion.
