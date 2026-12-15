# RECAP'

Application Android de listes de tâches, pensée pour la saisie vocale.

## Installer l'application sur le téléphone

1. Sur le téléphone, ouvrez la page **Releases** du dépôt :
   https://github.com/krispan59-glitch/recap/releases/tag/derniere-version
2. Touchez **RECAP.apk** pour le télécharger.
3. Ouvrez le fichier téléchargé. Android demande d'autoriser l'installation
   « depuis cette source » (Chrome ou Fichiers) : acceptez, puis touchez **Installer**.
4. Si Play Protect affiche un avertissement (« application inconnue »), touchez
   **Plus de détails → Installer quand même**.

Pour une mise à jour, refaites simplement la même chose : la nouvelle version
s'installe par-dessus l'ancienne, sans perdre les listes.

## Fonctions

- Accueil : **Historique des listes**, **Nouvelle liste**, **Fil chrono**, **Synchroniser**,
  **Quitter**, **Quitter et synchroniser**.
- Listes numérotées « Liste n° … « nom » créée le jj/mm/aaaa », renommables, supprimables
  (avec confirmation, renumérotation automatique).
- Tâches saisies au clavier ou à la voix, puis échéance **J** (jour + heure ou « pour la journée »)
  ou **M** (mois), puis **tag ?** (Privé, Prof., Partenaires, éditer tag). Bouton **Retour** à chaque étape.
  Une tâche sans échéance est rattachée au mois de sa création.
- Couleurs : vert = faite ; noir = à venir ; rouge = la veille de l'échéance, le jour même et si dépassée.
  Tâche « mois » : surlignée en jaune dès la veille du 1er du mois, rouge à partir du 16.
- **Fil chrono** : toutes les tâches de toutes les listes dans l'ordre chronologique, filtrables par tags
  (les tâches sans tag restent toujours affichées).
- Notification chaque jour vers 18h listant les tâches du lendemain.
- Données enregistrées sur le téléphone (incluses dans la sauvegarde Android), export/import d'un fichier,
  synchronisation via un fichier dans Google Drive.

## Technique

Kotlin, Jetpack Compose. L'APK est compilé automatiquement par GitHub Actions
(`.github/workflows/build-apk.yml`) à chaque envoi de code.
