# AtlasCraft Codex worklog

## Objective and status

- Phase 0 is complete and awaiting the user's architecture/roadmap approval. The canonical [audit and implementation plan](ATLASCRAFT_NATIVE_PLAN.md) covers both sources, feature migration, map parity, architecture, schema, risks and the roadmap. Implementation begins with Phase 1 after approval.
- Use native Kotlin, Jetpack Compose, Room and Jetpack Glance for the future app. Accounts, servers, AI, API keys and runtime network dependencies are out of scope.
- Reuse the installed Android SDK, emulator and system image. New emulator and system-image downloads are out of scope. Get approval before downloading anything larger than 200 MB.
- The existing app is the feature baseline. `main` points at `1b3b09d094966787180afa56f50f9a416484bcc6`. The `APK/` directory was already untracked and contains the existing debug APK.
- The primary worktree is `AtlasCraft-APK` on `native-v2`, tracking `origin/native-v2`. The plan and this worklog are the Phase 0 edits. The app source, dependencies and workflow match `main`.

## Existing project

- `src/App.tsx` connects the title screen, practice setup, learning, history and profile. `PlayHub` supports continent combinations, presets and 10, 20 or all questions. `QuizArena`, `game/engine.ts` and `game/timer.ts` implement seven country, capital and flag quiz variants, scoring, answer streaks, awards and pause/resume behavior.
- `src/data/countries.ts` contains 195 country records keyed by ISO codes. `WorldMap.tsx` uses Natural Earth 110m topology, D3 projection, Canvas hit testing and pins for small targets. It handles regional framing, pan, pinch, wheel and button zoom. `FlagBadge.tsx` uses bundled SVG flags. `LearnMode.tsx` provides the atlas, flashcards and searchable directory with learned markers.
- `src/db/sqlite.ts` stores profiles, sessions, attempts, country mastery and achievements in sql.js. The database bytes live in IndexedDB, with a user-facing SQLite export. This data is tied to the web storage model. Any Room import path is an architecture decision for the next phase.
- Vite and Workbox bundle the core geography assets and precache the web app. The legacy HTML also references Google Fonts, with runtime caching in the PWA. `android/` contains a Java Capacitor bridge for `com.ryaneid.atlascraft`. The current workflow builds the web app, syncs the bridge and packages a debug APK using JDK 21 and SDK 36.
- The ignored local Graphify index at `graphify-out/graph.json` covers this repository's code at `1b3b09d`, with no source edits. It indexed 39 code files (303 nodes, 615 edges). Gradle extraction is partial and XML is outside the index. A focused quiz/map/persistence query returned the expected source files, which were checked directly. Refresh after the native source changes.

## Verification and next action

- Both supplied files were read from Downloads and hashed. Archive integrity passed and all 93 files matched the `main` snapshot byte for byte. HTML data confirmed 197 country entries and flags, 22 subregions, 26 explicit aliases, separate world/Pacific path data and a dot-only Tuvalu in both maps.
- The on-disk HTML ran under Playwright with external HTTP(S) blocked. Compact light and wide dark views, button zoom/reset, drag, two-pointer pinch, Tuvalu marker and ring, text alias and duplicate handling, skip/reveal and set persistence/replay passed. Three reference screenshots are in the task visualization folder under `atlascraft-phase0`. All 14 legacy tests passed in this phase.

- Windows baseline uses Node 24.22.3 and npm 11.19.1 locally, with Node 22 in CI. Android Studio, Temurin JDK 21, Android SDK 36 and Build Tools 36.0.0 are installed. Use JDK 21 for the existing Gradle wrapper. ADB 37.0.1 is available under SDK `platform-tools`. Emulator 37.2.12 lists `steadfast-qa-api37`, and an Android 37 system image is installed.
- `npm test` passed (14), `npm run lint` passed and `npm run build` succeeded. `cap copy android` refreshed the ignored bridge assets, and all 13 generated files matched the production build byte for byte. The original APK in `APK/` stays separate.
- The offline `gradlew.bat :app:assembleDebug` check passed with JDK 21 and a temporary init script selecting installed Build Tools 36.0.0. The root `assembleDebug` also targets standalone Capacitor libraries and did not complete locally due to the default Build Tools 35 download and missing library annotation and metadata dependencies. The temporary Gradle override was removed and there are no Gradle file changes.
- `android/app/build/outputs/apk/debug/app-debug.apk` passed APK signature verification and contained byte-identical copies of all 13 web build files. SHA-256 `CF0B08392EDA3179BDE7D265E3F2BBC6A90CFCF279E34B26E81F1F2A76B25197`. This is a packaging check. CI, emulator runtime and physical-device behavior were outside this check.
- Exact next action after approval is Phase 1 of the plan. Resolve the side-by-side package/legacy import direction before any upgrade distribution. Geometry rights and forward projection provenance remain open release decisions. Preserve `main` and the existing untracked APK.
