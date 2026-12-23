# Rules for Claude Code sessions in this repository

Snoozer, an Android app built from the same rules as the
`android-app` template (a private repository). The owner is **not a developer
and does not review code**. CI, tests, lint and these rules are the safety net. Follow them every
time.

## Workflow
1. **One focused change per branch and pull request.** Start a new branch from an up-to-date
   `main` (`git fetch origin main && git checkout -b <branch> origin/main`). Never reuse an old
   or merged branch for a new change.
2. **Before finishing, run and fix everything:**
   ```
   ./gradlew testDebugUnitTest lintDebug
   ```
   CI builds the debug and release APKs on every push, so don't build them here unless a step below asks for it.
   If you touched `scripts/` or the workflows, also run `python3 -m unittest discover -s scripts/tests`.
   Then push and make sure CI on the pull request is green. On a `claude/` branch of this repository (never a fork's) CI
   only builds (no tests or lint), so **the run above is the only test and lint run before the merge**; they run
   again on `main` afterwards. A newer merge cancels the older run on `main`, so merges
   don't need to wait for each other.
3. **Write the pull request description in plain language** (fill in `.github/pull_request_template.md`):
   what changed and why, in words a non-developer understands, and **exactly what to tap on the
   phone to test it** (step by step, with what they should see). The owner tests by installing
   the debug APK from the pull request's CI run (Checks → CI → Artifacts). It installs as a
   separate app, "Snoozer Dev" (`to.wim.snoozer.debug`), next to the released one.
4. **Testing on the phone does not block merging.** The owner doesn't review code, so green CI is
   what a pull request needs to be merged. The owner tries the change afterwards with the test steps
   from the description (the debug APK stays on the pull request's CI run, and every push to
   `main` builds a new one) and always before a release. A problem found then is fixed in a new
   pull request.

## Never do these without asking first (and saying why)
- Delete, skip, `@Ignore`, or weaken tests, lint checks, CI steps or workflows to make something
  pass. Don't add a lint baseline or disable a lint check. **Never remove the release workflow.**
- Add Android permissions (beyond the ones explained in `PRIVACY.md`), network access (the app
  has no `INTERNET` permission), analytics, crash reporting, ads or tracking.
- Add new dependencies (libraries or Gradle plugins). Prefer what is already in
  `gradle/libs.versions.toml`. Settings are stored with **DataStore**.
- Change the `applicationId` (`appId` in `app/build.gradle.kts`) or the signing setup. The app is
  released: phones would refuse to update it.
- Rename a Tasker command id or the shortcut action: they live inside users' Tasker tasks and
  launchers.

## Never commit
Secrets, keystores (`*.jks`, `*.keystore`), `keystore.properties`, passwords or API keys.

## Code rules
- Kotlin + Jetpack Compose + Material 3, single `app` module, mainstream libraries only.
- **Every logic change gets new or updated unit tests** (`app/src/test/`). Keep logic in plain
  Kotlin classes without Android types (no `Context`, `View`, Compose) so it runs on the JVM.
  Composables only display state and forward clicks.
- **All user-visible text goes in `app/src/main/res/values/strings.xml`**, never hard-coded.
  Add the translation to **every** `values-xx/strings.xml` (currently: `nl`, `fr`, `de`, `es`, `it`).
- **Stored data and backup:** settings the user would want on a new phone go in the DataStore
  `backed_up_settings` (Android backs it up); sign-in tokens and device-only state go in another
  file (never backed up). See `docs/architecture.md`, "Backup".
- Dependency versions live only in `gradle/libs.versions.toml`.
- Versions are automatic (git tags / release workflow). Don't edit `versionName`/`versionCode`.
- A change to `app/src/main/res/xml/shortcuts.xml` must also be made in
  `app/src/debug/res/xml/shortcuts.xml` (the debug build's copy with the `.debug` package). Keep the shortcut there, not
  published from code: Pixel Quick Tap only offers manifest shortcuts (see `docs/decisions.md`).

## Keep docs in sync
- Behaviour change → update `docs/` and, if it touches data or permissions, `PRIVACY.md`.
- Notable decision (new library, architecture choice, minSdk change, …) → add a dated entry to
  `docs/decisions.md`.
- Structure: `docs/structure.md`. Design and flow: `docs/architecture.md`. What is tested and
  how: `docs/testing.md`. Look and feel: follow Material 3 (the `material-design-3-ui` skill) and
  this app's own choices in `docs/design.md`.

## Shared wording
Shared settings and actions use the same words in every app and language (strings are kept in
English, Dutch, German, French, Spanish and Italian).

| Meaning | en | nl | de | fr | es | it |
| --- | --- | --- | --- | --- | --- | --- |
| Theme: follow the device | System | Systeem | System | Système | Sistema | Sistema |
| Theme: light / dark | Light / Dark | Licht / Donker | Hell / Dunkel | Clair / Sombre | Claro / Oscuro | Chiaro / Scuro |
| Settings section | Appearance | Weergave | Darstellung | Apparence | Apariencia | Aspetto |
| Wallpaper colours | Dynamic color | Dynamische kleuren | Dynamische Farben | Couleurs dynamiques | Color dinámico | Colori dinamici |
| Back | Back | Terug | Zurück | Retour | Atrás | Indietro |
| Cancel / Save | Cancel / Save | Annuleren / Opslaan | Abbrechen / Speichern | Annuler / Enregistrer | Cancelar / Guardar | Annulla / Salva |
| Clear | Clear | Wissen | Löschen | Effacer | Borrar | Cancella |
| Retry | Retry | Opnieuw proberen | Wiederholen | Réessayer | Reintentar | Riprova |
| Dynamic color, supporting text | Use colors from your wallpaper | Kleuren van je achtergrond gebruiken | Farben deines Hintergrundbilds verwenden | Utiliser les couleurs du fond d’écran | Usar los colores del fondo de pantalla | Usa i colori dello sfondo |
| Go to settings | Open settings | Naar instellingen | Zu den Einstellungen | Ouvrir les paramètres | Abrir ajustes | Apri impostazioni |
| Setup needed (Notion apps) | Connect to Notion | Verbind met Notion | Mit Notion verbinden | Connexion à Notion | Conéctate a Notion | Collegati a Notion |
| Close a dialog that only shows something | Close | Sluiten | Schließen | Fermer | Cerrar | Chiudi |
| Finish an editing mode | Done | Klaar | Fertig | OK | Listo | Fine |
| Leave an account | Sign out | Uitloggen | Abmelden | Se déconnecter | Cerrar sesión | Esci |
| Screen reader: reorder handle | Reorder | Volgorde wijzigen | Neu anordnen | Réorganiser | Reordenar | Riordina |
| Screen reader: move a row | Move up / Move down | Omhoog / Omlaag | Nach oben / Nach unten | Monter / Descendre | Subir / Bajar | Sposta su / Sposta giù |

- Prefer the shortest clear wording ("System", not "Follow device (Auto)").
- American spelling in English ("color").
- Address the user informally in Dutch, German, Spanish and Italian (je, du, tú, tu) and with
  "vous" in French.
- Labels and buttons in sentence case.
- Help text only says what the screen doesn't: a consequence ("Your SIMKL lists stay as they
  are"), where data goes, or a term people may not know. It never restates a label ("Hide
  specials" needs no "Leave out special episodes"), describes a standard control (drag handles,
  switches, tapping a row) or explains why the app was built this way. One sentence where
  possible; longer setup steps go in an `ExpandableSetting` or the user guide.
- Subtext under settings rows (Snoozer's own rule, owner-approved 2026-12-05; see Android's
  settings pattern and settings guidelines):
  1. A row that holds a value shows the current value.
  2. A row that opens a settings page shows that page's state when it has one ("Off", "1 of 2 on",
     "System"). No single state means no subtext. Never a list of what is inside or a description.
  3. A switch or action row has subtext only for a consequence, where data goes or a term people
     may not know: one short sentence. It never restates the label or says what tapping does.
  4. A longer explanation goes in footer text below the group or on the page the row opens.
  Warning lines, disabled-state status and the shared Dynamic color line stay.
- Buttons name the action as briefly as the language allows; drop "mark as", "markeren als",
  "als … markieren" and the like when the screen already makes it clear ("Gezien", not
  "Markeren als gezien").

## Decisions stay in this repository
A choice made for this app (a look, a component, a rule) applies to this app only.
- Never copy it into the template (`wimvdon/android-app`) or another app's repository, and
  never write it down as a rule for "all apps" or "every app", unless the owner asks for exactly
  that in their own words.
- When a change looks useful for other apps, say so in the pull request description and let the
  owner decide.
- In the template itself, change only what the owner asks for. Apps made from the template
  later get it; existing apps don't, unless the owner asks.

## Releasing (only when the owner asks)
Actions → Release → Run workflow on `main` → choose `patch`, `minor` or `major`.
See `docs/installation.md`, "Making a release".

Start it only once CI on the newest commit of `main` is green: the release checks that once and
stops within a minute (it doesn't wait) while CI is still running.