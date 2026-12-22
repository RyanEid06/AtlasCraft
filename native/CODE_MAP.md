# Native AtlasCraft: where to make a change

The native app uses Compose, Room/DataStore, bundled offline data, and an
optional Godot module. Start with the feature files below rather than adding
screen or rendering logic to the navigation shell.

| Change | Start here |
| --- | --- |
| Top-level tabs, navigation and widget routing | `ui/AtlasScreen.kt`, `ui/WidgetDailyLaunch.kt` |
| Atlas directory, search and layer selection | `ui/AtlasDirectory.kt` |
| Map entry points for the Atlas, study and quizzes | `ui/AtlasMap.kt` |
| Map gestures, rendering, palette and prepared paths | `ui/AtlasMapRenderer.kt`; geometry and hit data under `domain/` |
| Course themes, room content and scope controls | `ui/rooms/`; the shared setup route is `ui/AtlasPracticeRoutes.kt` |
| Practice setup, saved sets and round UI | `ui/PracticeSetupScreen.kt`, `ui/PracticeRunScreen.kt`; host in `ui/LegacyPracticeScreen.kt` |
| Study-first rules, questions and difficulty | `domain/StudyGate.kt`, `domain/Practice.kt`; state in `ui/PracticeViewModel.kt`, persisted formats in `ui/PracticeSnapshots.kt` |
| Progress summary, calendar and skills | `ui/AtlasProgress.kt` |
| Profile, reminders and data/export settings | `ui/AtlasPreferences.kt`, `ui/BackupSettings.kt` |
| Shared Atlas screen cards and typography | `ui/AtlasScreenComponents.kt` |
| Assets, stable catalog IDs and data credits | `app/src/main/assets/` and [map provenance](MAP-PROVENANCE.md) |
| Optional 3D routes and models | `ui/ExpeditionEntry.kt`, `expedition/game/` |

Kotlin entries are relative to the native app package under `app/src/main/java/`.
Keep saved scope and session IDs stable across navigation changes. Keep source
and asset work separate, and preserve the fallback for missing expedition assets.

Run native JVM tests and lint from the repository root:

```sh
bash native/tools/ci-gradle.sh :app:testDebugUnitTest :app:lintDebug
```

Those checks do not replace emulator, widget, 3D rendering or device QA.
