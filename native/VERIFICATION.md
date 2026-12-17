# AtlasCraft verification

## 2.3.1 Study before practice

Correct answers are drawn from explicit study records. Unfamiliar wrong
choices may appear in multiple choice, but every fact needed to solve a
comparison or ranking must be studied. The practice gate is applied at
preview, round creation, and resume, not only in the visible controls. Study
records are reused across days; "Studied this week" is now just a narrower
optional focus.

The regression suite covers a blank profile, multiple-choice decoys, two-fact
comparisons, maps with combined prerequisites, shared-capital recall,
and guided daily content. The previous baseline's history and paused
snapshots are retained. A paused round from before this change may need
additional study to reopen; it is not deleted. No database schema change or
change to the 3D engine, catalog assets, or stable feature IDs.

## 2.3 Hybrid

The Hybrid redesign changes native Android presentation and navigation. It does
not replace the bundled catalog, storage format, Godot code, 3D assets or their
stable entry IDs. The comparison baseline is AtlasCraft 2.2 at
`f9f70c45e822744b1805537364ea09d09e925a77`.

- The offline catalog and [Hybrid theme audit](HYBRID-UX-NOTES.md) are distinct
  from testing the app through the Android UI.
- Desktop Godot replay interacted with all 11 authored scenes and 3 regional
  examples. All 42 comparison captures matched pixel for pixel. This does not
  establish Android launch, input, accessibility, or performance.

| Check | Verified on the Hybrid candidate |
| --- | --- |
| Build | x86-64 debug and test APKs, ARM64 release, debug/release lint and 64 JVM tests passed. |
| Offline Android | 25 tests passed on the disposable Android emulator in airplane mode, including navigation, map gestures, curriculum, backup, practice persistence and staging widget binding. |
| 3D runtime | All 11 authored scenes rendered, responded to an orbit gesture and returned to the launching screen. Galápagos and Yellowstone also rendered in color, orbited and returned via the World Heritage detail route on Android host OpenGL. |
| Graphics backend | The Windows Android emulator’s SwiftShader backend rendered those two regional surfaces black. The same app and frozen renderer pack rendered both correctly after restarting the same emulator with host OpenGL. This is an observed emulator limitation, not a physical-phone result. |
| First session | A clean, non-debuggable emulator build opened offline. Home suggested Learning paths; Level 1 was visible before scrolling. Five correct taps on the actual map led to a 5/5 result and the next visit recommended Level 2. Practice and an Atlas search for the Nile were reachable through the public navigation. |
| Performance | In an x86-64 release-config emulator with host OpenGL, repeat cold draws took 344, 279 and 250 ms. Everest averaged 61.9 FPS during eight orbit swipes. Eight broad Atlas pans had 24 missed deadlines in 210 frames (p95 27 ms); a separate deeper-zoom sample had 7 in 247 (p95 18 ms). The broad-map pan still drops frames, and these are not hardware-phone measurements. |
| Compact navigation | At 320 dp and 200% system text in both themes, the two-row navigation kept the complete labels on one line and all four destinations responded. Normal text sizes keep the prototype's four-item bar. |
| Search identities | The Rainier regression reproduces the unmarked duplicate, then verifies distinct mountain and volcano subtitles without replacing either feature. |
| Launch state | Inline and full-screen Atlas pins returned to the same map selection and viewport. Everest resumed through Android Recents in the same renderer process. When the optional renderer Activity was unavailable, Baalbek's offline details still opened without a dead 3D button. |
| Daily and widget | The launcher widget's one action opened Daily Learning and resumed the same puzzle when already playing. Duplicate guesses did not consume a try; restart retained the remaining guesses, and the fifth distinct miss revealed the answer. |
| Upgrade | Same-package staging install used an in-place update; first-install timestamp and data directory stayed unchanged. No existing installation was uninstalled. |
| Frozen content | Compared 25 content and renderer asset/native-library ZIP entries with 2.2; all were byte-identical. The generated ART profiles are not content and changed with the UI rebuild. The ARM64 build includes the same Godot pack, targets SDK 36, requires at least API 24, is not debuggable, and has no network or exact-alarm permission. |
| Legacy web | TypeScript, all 14 tests, and production web build passed, with no changes to the legacy app source. |

- The signed personal-review APK is delivered locally only. No store or GitHub
  release is implied. An emulator can validate navigation and show missed
  frame deadlines, but it cannot establish smoothness on a real phone. Full
  TalkBack speech, reminder delivery on a real phone, and distribution rights
  for the original reference geometry have not been verified.

## Historical verification (2.0 and later checkpoints)

The following notes are preserved for reproducibility. References to a
“candidate” in them describe the indicated version, not Hybrid.

### 2.0 candidate

Unpushed local review changes on top of `91f2145`. The results here supersede older claims where they conflict. The staging APK is not the final ARM64 build.

- **Offline Android:** 17 instrumentation tests passed on the disposable API 37 emulator. The pinch check initially targeted the clipped map from the outgoing screen. It now waits for the full-size viewport; pinch, drag, and fit passed three targeted runs plus the full suite. Both the geography data and hit rules are unchanged by this test adjustment.
- **Build:** staging debug and instrumentation APKs compiled, debug lint ran, and the JVM reports had 46 tests with zero failures or errors. The legacy build, lint, and tests also passed locally before the Android test adjustment. Final release lint, compilation, and tests must still be repeated on the exact reviewed source.
- **Compact geography:** the focused Himalayas map occupied 60% of screen height at 320 dp and 150% font scale. The full world control was still available; Pacific projection and practice remained reachable via Facts & practice.
- **Widget:** lesson and puzzle links opened the intended screens offline. This does not cover launcher host resizing, live widget refresh, or physical reminder delivery.
- **Performance:** two matched Atlas pans improved from 30.8/30.9 to 36.6/36.6 compositor FPS after simplifying only the rendered outline at appropriate zoom levels. The emulator still misses the 60 FPS target. The separate 3D terrain and landmark prototype recorded 38.7 compositor FPS during an Everest orbit; it is not integrated into the release.
- **Distribution:** no final push, public release, or signed Desktop APK for this candidate. Owner review comes first, then both GitHub workflows on the exact SHA. The Country Trainer HTML matches the pinned map importer hash, but neither its source text nor the original import commit names a redistribution source or terms for the background geometry.


## Native 2.1 candidate acceptance

This section supersedes status statements in the historical reports below. Starting checkpoint: `5160056924ce1a6bbd6a719803163d25df35a6dd`, confirmed as live `origin/main` before work. This candidate retains the original native package, the 197-country roster, flags, and map asset bytes. The prior goal and eight reference images were available on the development computer; screenshot acceptance is not exhaustive.

| Area | Status | Evidence or remaining check |
| --- | --- | --- |
| Build and manifest | PASS | JDK 21 and SDK/Build Tools 36 built debug, instrumentation and unsigned release. Both lint variants had zero errors (debug: 23 warnings and 7 hints; release: 20 warnings and 7 hints). All 44 JVM tests passed, including the single-continent path framing, viewport-culling and quiz-clock regressions. Package, 2.1 (4), min/target SDK and unsigned release permissions inspected. No network or exact-alarm permissions. |
| Catalog integrity | PASS | `node native/tools/audit-catalog.mjs`: 197 countries and flags, 223 normalized names and aliases, 14 Pacific countries, 349 original river segments, 222 mountain-range outlines, symmetric bundled neighbors, 195 population and 194 land-area entries. This is an integrity audit, not independent verification of every fact. |
| Multi-capital behavior | PASS | Engine acceptance cases cover South Africa, Eswatini, Sri Lankan spelling and rejection of The Hague and Colombo as ordinary capital answers. Six sourced role entries; a world-wide role/alias fact audit remains NOT RUN. |
| Ordinary practice | PASS | All 42 ordinary modes generate and accept valid question answers from bundled data. This is engine coverage; complete interactive rounds for every mode, outcome and filter are NOT RUN. |
| Preserved redesign follow-ups | PASS | Existing prior checkpoint evidence covers map-based saved sets, per-set history, matching-pair evidence, starter sets and volcano/waterfall collections. New schema preserves original data and map hit fixtures. |
| Rivers and map interactions | PASS | Offline instrumentation reached Rivers and checked projected blue strokes on the rendered map. Pinch, drag and reset restored sampled map pixels, and the original hit fixtures passed. All-region screenshot and TalkBack matrices remain NOT RUN. |
| Learning studio | PASS | Unit fixtures cover independent recall, sparse calculations, confusion normalization and recovery. Offline UI smoke opened mastery, notebook, paths and retention. A full populated-state matrix, extended analytics simulations and all path-stage outcomes remain NOT RUN. |
| Daily learning | PASS | Existing deterministic 90- and 365-day scheduler simulations run with the current source, plus evidence-identity and reward regressions. The signed 55ad581 ARM64 candidate was played through a full guided daily challenge and daily puzzle offline. Not a human learning-gain measurement. |
| Upgrade and backup | PASS | Same-debug-key QA install, migrations from Room 1–7, historical format import without fabricated mode, invalid/corrupt backup rejection and interrupted preference restore passed. Compact five-year export/restore preserved 1,826 rounds, 21,912 attempts, 64 saved sets and corresponding evidence. The built-in Documents provider also produced and verified an automatic backup on the QA emulator. The signed ARM64 candidate at checkpoint 55ad581 rejected an in-place update from the old debug certificate, restored that verified QA backup, and retained the saved set after restart. SAF failure and reboot cases remain NOT RUN. |
| Comparison and pronunciation | NOT RUN | Offline UI smoke selected and displayed Lebanon and Portugal with the expected capitals and source notes. Actual pronunciation, TalkBack, font scale and device voice availability still need coverage. |
| Startup and gestures | FAIL | The signed ARM64 release candidate at checkpoint 55ad581 first launched in 1.33 s on the API 37 QA emulator. A separate debug/SwiftShader pan sample under concurrent host build load rendered 71 frames with p95 350 ms; that is not a 60 FPS result. Path preparation was moved off the UI thread and off-viewport geometry is no longer submitted on each map frame. The signed 55ad581 baseline under SwiftShader recorded 111 frames, 110 janky, with median 129 ms and p95 150 ms. The quiz clock now updates its header independently at visible-second boundaries. The optimized release and real phone are separate performance checks; emulator results are not a 60 FPS guarantee. |
| Exact-commit Actions | NOT RUN | Earlier CI hit KSP marker resolution and an explicit Maven Central HTTP 429. The native CI uses the pinned implementation, the official Central mirror, and one bounded retry for a verified transient transport error, with all test and lint tasks still required. Track the [native workflow](https://github.com/RyanEid06/AtlasCraft/actions/workflows/native-android.yml) and [legacy workflow](https://github.com/RyanEid06/AtlasCraft/actions/workflows/android-apk.yml) on the pushed SHA. Native build and executed offline emulator are separately reported steps in the same runner. |
| Permanent signer and daily-use APK | NOT RUN | Owner approved a new signing key. The public certificate SHA-256 is `4ce7d1c7ac7e6f708f7771f0b80d3946cf71a344735ff1775403d458cb29efcc`. A protected Windows recovery copy was verified outside the source tree; portable off-computer recovery remains owner-controlled. Old debug installations cannot be upgraded in place to this signer. |
| Owner acceptance | NOT RUN | No authorized physical-phone connection. Installation, launcher resize/refresh, actual notification delivery/permission behavior, voice and comfort/accessibility acceptance remain owner/device checks. |
| Public distribution | BLOCKED | No public release was authorized; original HTML-derived background map redistribution rights remain unresolved. A separate documented Natural Earth layer does not establish rights to that background map. |

The local API 37 disposable emulator passed **15 instrumentation tests** in airplane mode on the candidate (36.6 seconds for the suite). Compilation of the instrumentation APK by itself does not count. Local artifact validation covered the unsigned release, not a signed final APK.

### Owner acceptance after a verified permanent build

Check signer continuity first. If it does not match, keep the previous app installed and export/verify a native backup before considering a signer migration. On the phone, test upgrade/restore, airplane mode, all four tabs, map gestures and microstates, Rivers, a daily challenge and puzzle, paths/mistakes/mastery/retention, a typed multi-capital round, comparison and offline pronunciation if supported, widget refresh and resize, scheduled reminder granted/denied and after a reboot, then backup/export and restart. Do not test destructive restore on unbacked-up data.

## Historical verification


## Checkout and delivery

Implementation started on `main` at `468960489c02ecc52f6803aca241dfa1a6c5e564`. The local checkout and live GitHub ref matched before edits. The worktree stayed on `main`. The original map and country JSON, Antarctica backdrop, flag drawables, and legacy React/Capacitor source have no content changes. Atlas presentation uses the existing renderer. Canonical geographic features combine selected Natural Earth segments and add separately sourced point layers in the same World and Pacific projections.

The tested implementation commit is `faf90d5af89d3d5b13c1521851ab0f01376071f6`. Both GitHub workflows passed against that commit. [Native CI](https://github.com/RyanEid06/AtlasCraft/actions/runs/49021626598) [Legacy CI](https://github.com/RyanEid06/AtlasCraft/actions/runs/49021626522)

Room migrations 5→6 and 6→7 retain old tables and add separate abandoned and paused session flags. Older backup rows acquire default values for those flags on import. The app keeps committed attempts when a round is set aside or ended. Earlier versions used shared skill IDs for some compound questions. Those historic rows are preserved, so the old attempt log carries the original attribution. New composite questions use independent IDs.

See [the project worklog](../CODEX_WORKLOG.md) for the exact checkpoint and observed CI and device evidence.

## Acceptance matrix

| Area | Status | Evidence and boundary |
|---|---|---|
| Country geometry and flags | PASS | Existing reference assets unchanged. `MapReferenceTest` exercises both projections, world and Pacific hit fixtures, microstates, and the bundled roster. `MapGestureTest` exercises pan, pinch and reset. |
| Catalog and source quality | PARTIAL | Canonical IDs for the audited river groups, Dead Sea, and split oceans. Olympus entries retain distinct IDs and locations. The modern and Ancient Wonders collections have seven entries each, and a separate official-membership mountain list has 14. A wider equivalence audit, alternate-capital audit, and additional dedicated volcano and waterfall collections remain open. |
| Skill eligibility and evidence | PARTIAL | Country and physical generation both use the exact tested skill for eligibility. Composite map, ranking, matching and comparison questions use distinct evidence IDs. Matching is recorded as one composite result, without per-pair review evidence. |
| Custom sets | PARTIAL | Multi-mode sets, fixed items, dynamic filters, optional timer, difficulty, count preview, set records, duplication and archive. Geographic region filters depend on available region metadata. A map-based set picker and dedicated per-set history screen remain open. |
| Daily challenge | PASS for automated engine coverage | Each country bundle introduces only unseen core skills. Other focuses introduce a defined skill per item, including wonders and physical facts. `DailyLearningTest` covers partial knowledge and exhausted scope. The guided lesson and questions are frozen. |
| Puzzle and variety | PASS for automated engine coverage | Requires exposed skills, gives due reviews priority, shortens when needed and withholds XP from replay. `DailySimulationTest` exercises the 90-day, 365-day mixed and 365-day narrow cases. See metrics below. |
| Completion and activity | PASS for instrumented correctness cases | Independent submitted answers qualify; all skips and hint-only work do not. An incorrect independent answer can qualify upon finishing the round. Paused rounds retain attempts and may be resumed by choice. Daily reward identity stays tied to the original assignment; activity uses the local date of completion. XP is separately capped for repeat ordinary practice on the same date. |
| Visual direction | PARTIAL | Light Compose theme, four tabs, compact Home, ordered Practice hub, blue atlas controls, actual local progress, and compact preferences. Geometry and flags remain real. Full comparison across the requested screenshots, all device widths and every game state is still a separate verification gate. |
| Progress and badges | PARTIAL | Core mastery uses real location, flag and capital counts. Calendar uses chronological local dates and stored completion markers. Older days use the historical rewards available for those days. Locked and earned badges appear in Progress. Earned dates are shown where the recorded history establishes the date. |
| Widget and reminders | PARTIAL | Compact Glance layout displays dynamic messages and a real streak. Larger layouts include goal and action links. Mood logic and a spring-forward reminder interval have JVM tests. Physical notification delivery and all widget resize and state combinations require device evidence. |
| Backup and migration | PASS for automated scenarios | Room opening against exported historical schemas and test round retention. Backup checksum, size, truncation, malformed format, duplicate data rollback, and interrupted preference restore covered. Large exports use a bounded gzip payload inside the backup document. |
| Accessibility and performance | PARTIAL | Emulator gesture suite and representative screens. Full TalkBack navigation, physical-device performance, and larger-font and landscape coverage remain gates. |
| Packaging and upgrade | PARTIAL | Same package ID and incremented version code. The earlier GitHub debug APK and the local installable APK use different debug certificates. Android requires the original signing key for an in-place update over that GitHub APK. A local same-key update on the QA emulator is a separate check. |
| Public release | NO-GO | Stable production signing and the redistribution provenance of the original HTML-derived map are open. |

## Practice mode coverage

The ordinary inventory is generated by `Practice.kt`, `AdvancedPractice.kt` and `PhysicalPractice.kt`. `CurriculumTest` checks question generation, valid answers, rejected invalid answers, unique subjects and unique choices with the actual bundled assets. This verifies generator contracts across modes. Per-mode device interaction coverage is narrower.

| Group | Existing modes |
|---|---|
| Map and country identity | `FIND_COUNTRY`, `NAME_HIGHLIGHT`, `TYPE_HIGHLIGHT`, `IDENTIFY_REGION`, `SILHOUETTE`, `NEIGHBOR` |
| Flags | `FLAG_TO_COUNTRY`, `COUNTRY_TO_FLAG`, `FLAG_ON_MAP`, `TYPE_FLAG` |
| Capitals and recall lists | `CAPITAL_MATCH`, `FIND_CAPITAL`, `CAPITAL_TO_COUNTRY`, `MATCH_CAPITALS`, `TYPE_ALL`, `TYPE_ALL_CAPITALS` |
| Statistics | `POPULATION`, `AREA`, `HIGHER_LOWER`, `RANK_POPULATION`, `ESTIMATE_POPULATION` |
| Mixed | `MYSTERY`, `MIXED_EXAM`, `TIMED`, `SURVIVAL` |
| Physical | `FIND_RIVER`, `FIND_LAKE`, `FIND_PEAK`, `IDENTIFY_FEATURE` |
| System routes | `REVIEW`, `DAILY_LESSON`, `DAILY_PUZZLE` |

New modes cover wonder location and highlighted wonder identity, three physical estimates, river and peak rankings, peak comparisons, country land-area and population-density rankings, and unscored daily replay. Physical find modes use map marker taps with matching accessible answer buttons. Learning progress tracks those marker questions independently from identifying a shown feature.

## Data and retention

- The 197-country roster includes Taiwan and Kosovo, with Antarctica outside the country count. Population has 195 entries and land area 194, both from the existing 2023 World Bank asset. Rankings exclude unavailable values. Country density is population per km² of land.
- Natural Earth has 3,530 raw features. The audited canonical groups remove 10 duplicate records while preserving their shapes. Fourteen peak records use the published summit table, retaining five existing geographic IDs and adding nine. Three sets of seven wonders bring the catalog to 3,550 rows. This count does not imply that every remaining Natural Earth same-name entry has had an independent identity audit.
- The six major-river reference lengths have a named edition and are separate from the generalised geometries. Lake area questions explicitly use approximate mapped area. Cultural, natural and ancient wonder facts and representative markers are reproducible from `tools/import-curriculum.mjs`. Source links and map attribution are in the [native data notes](README.md).
- The simulation records per-day due opportunities and selections. When a day's due queue exceeds five, the puzzle can serve at most five and Quick Review remains available. The narrow six-skill case necessarily repeats on adjacent days. The simulator runs with deterministic seeds, independent recall outcomes, and gaps in use.

| Simulation | New skills | Unique puzzle skills | Due served / opportunities | Adjacent due repeats | Adjacent other repeats | Avoidable adjacent repeats |
|---|---:|---:|---:|---:|---:|---:|
| 90 days, 36 countries, partial knowledge, week away | 107 | 108 | 410 / 4,741 | 2 | 0 | 0 |
| 365 days, mixed country and wonders, higher errors, break | 117 | 117 | 1,206 / 7,777 | 44 | 0 | 0 |
| 365 days, two known countries, 56% error probability, break | 0 | 6 | 436 / 436 | 393 | 1,015 | 0 |

All three tests produced zero empty or shortened puzzles with those fixtures. The separate fresh/short unit test covers zero exposed skills and a two-skill puzzle. The broad mixed case showed 556 map locations, 149 capital choices, 139 wonder locations, 194 flag choices, 339 typed flag recalls and 373 reverse capital questions. Later intervals switch eligible flag questions to typed recall and can reverse capital questions. The simulations measure the scheduler and templates with fixed outcomes and do not establish human learning gains.

## Verification and APK

- Windows, JDK 21, installed SDK/Build Tools 36. Gradle passed `:app:testDebugUnitTest` (29 tests), `:app:lintDebug` (0 errors, 25 warnings, 4 hints), `:app:assembleDebug`, `:app:assembleDebugAndroidTest` and `:app:assembleRelease` (unsigned release). The compiler emitted one Kotlin type-inference warning in the instrumentation fixture.
- The disposable `steadfast-qa-api37` overlay, serial `emulator-5562`, passed 11 instrumentation tests in airplane mode. `CurriculumTest` checked all 39 ordinary modes with bundled data. The backup fixture exported and restored 1,095 completed rounds in compact format. The historical-schema suite opened all six prior schema versions.
- The 14 legacy tests, TypeScript check and Vite production build passed. Vite reported its existing large chunk and config-loader warnings.
- The local signed test APK is `native/build/final-qa/AtlasCraft-2.0-test.apk`. Package `com.ryaneid.atlascraft.nativev2`, version `2.0`, version code `2`, size **20,163,859 bytes**, SHA-256 `93d8110d7a459a6aaa18ee2ecd4684c825e186f6079aa440763ced94758927c6`.
- `apksigner verify --print-certs` passed. The local debug certificate fingerprint is `f362708af345c607f91700a453893cf0c50731a60b38fcc13be85d0e579e3c58`. The previous GitHub debug APK uses `a4626e362f56afccbabc0968b31dc189e83f0edd41932bf8a4dc4c0bb12d3dde`. The local APK upgraded the same-key emulator installation. For the previous GitHub installation, an in-place update needs the original signer. The local APK is installable on a fresh device or can replace a matching-key build using `adb install -r AtlasCraft-2.0-test.apk` with the intended device selected.
- `aapt dump permissions` confirmed no Internet, network-state or exact-alarm permissions. The APK bundles byte-identical copies of the repository's country roster, reference map, polar context, Natural Earth data, wonders and summit data.
- Graphify refreshed from the repository root with its cached local environment, yielding 1,301 nodes and 3,145 edges. Gradle is partially parsed and XML is outside its AST index.

## Device handoff

On a physical phone, verify map pan and pinch with the expanded map, a complete guided challenge and puzzle, real XP in Progress, a launcher widget refresh after a round, reminder delivery with permission granted and denied, and the backup/restore path before a signer change. Keep the existing installation and its data until an update path with the correct signing certificate or a verified backup has been established.

## December 15 handoff and independent rerun

- Source remains on `main` at `faf90d5af89d3d5b13c1521851ab0f01376071f6`. The native and legacy GitHub workflow pages both showed **Success** for that implementation commit. No app source, permissions, signing identity, or map assets were changed in this handoff.
- Rechecked the signed test APK with `apksigner`, the SHA-256 hash and the package manifest. Verified installation on the existing disposable API 37 emulator, then reran `adb shell am instrument -w` in airplane mode with Wi-Fi off: **11 passed**. No new Android emulator or system image was downloaded. The 14 legacy tests, TypeScript check and Vite build also passed in this rerun.
- Confirmed Home, Atlas, Practice and Progress on the installed build with the Android system in dark mode. AtlasCraft still rendered light. Also opened the Rivers directory and a river detail. The evidence ZIP combines the original checkpoint's actual emulator captures with six December 15 rechecks (09-*). These are not the mockups.

| UI reference | Actual evidence | Boundary |
|---|---|---|
| B01 / A01 Home | 01-home-fresh, in-progress and completed; 09-recheck-home-system-dark | Actual dashboard states; four tabs, not a separate Profile tab. |
| B02 / A02 Atlas | 02-atlas-world, 02-atlas-expanded, 09-recheck-atlas, 09-recheck-rivers, 09-recheck-river-detail | Real geometry and flags take precedence over reference artwork. Selected Italy and the full physical-layer matrix are not asserted from these captures. |
| B03 / A03 Practice | 03-practice-hub, 09-recheck-practice | Hub capture plus generator instrumentation; not a screenshot of every mode or set operation. |
| A04 / A07 / A08 quiz and feedback | 04-challenge-recall, 04-challenge-map-feedback, 04-challenge-correct, 04-challenge-incorrect, 06-map-puzzle-incorrect, 06-restored-paused | Representative feedback and resume evidence, not every input method and mode. |
| B06 / A09 Challenge | 04-challenge-guided, in-progress and result | Real guided and recall flow. |
| B07 / A10 Puzzle | 05-puzzle-locked, ready, active, correct and result | Locked/starter, active and completed states. |
| B04 / B05 / A05 Progress | 07-progress-fresh, 07-progress-populated, 07-preferences, 09-recheck-progress | Populated fixture and preferences; no extra Profile tab. |
| A06 Launcher widgets | 08-widget-2x2-completed, 08-widget-4x2-completed, 08-widget-resize-controls | Previous emulator checkpoint. 4×3, full daypart/state matrix and physical notification delivery are unverified. |

**Go / no-go:** GO for a fresh personal beta install or a matching-signer test update. For regular personal use, check the phone's signer and run the physical-device checklist in the preceding section before relying on it. Public release is NO-GO pending stable release signing and the HTML-derived map's redistribution rights. Also outstanding: the full accessibility, device-size and performance matrix and the explicitly partial features above. Do not uninstall an older native build to get past a signature mismatch before exporting and verifying a backup.

A fresh source rebuild on the laptop did not finish in this handoff. Offline Gradle lacked the Kotlin 2.2.21 compiler JAR, and I stopped the network retry while it had not resolved that dependency. The prior source build and the verified CI runs are distinct from the fresh APK install and on-device instrumentation above.

## Goal follow-up: commit 088ec123abbc64617f6889190d4a38c34ec6981b

- Implemented country-map selection for fixed practice sets, per-set completed history and replay by stable ID, independent capital-matching review evidence, curated starter sets, and dedicated volcano/waterfall marker quizzes. Added six sourced reference points, with no duplicate Mount Fuji or Iguazu records. Existing country catalog, reference geometry, Antarctica, flags, and legacy app stayed byte-for-byte unchanged. No Room schema or signing identity was changed.
- The map/search list share the same saved IDs. In the installed app, the map picked Malta, produced a one-question round about Malta, and stored a 1/1 completion in that set's History. A new waterfall starter opened its dedicated mode with three eligible questions. Earlier test captures use the fixture label Italy-QA; the actual selected marker was Malta.
- Matching keeps every choice selectable for each capital, avoiding automatic last-answer credit by elimination. It stores separate capital-to-country recognition reviews and does not turn these into unassisted free-recall capital credit. Skipped, guided and replay attempts do not earn independent matching evidence. Storage guards duplicate submissions and tests confirmed that the other country is not credited.
- Windows/JDK 21, installed SDK and Build Tools 36: offline Gradle unit tests, lint, debug APK, instrumentation APK and unsigned release APK passed. **31 JVM tests, 0 failures; 0 lint errors.** Release preparation still uses a local debug-signed APK for testing. A 56,908,512-byte Kotlin compiler downloaded from Maven Central was checked against its published SHA-1 and used from a local build-only repository; no new emulator or system image.
- The existing API 37 disposable emulator accepted the test APK over the prior matching-key version (version code 2 to 3). In airplane mode the final APK passed **13 instrumentation tests**, including persistence, all 41 ordinary question modes, migration, map reference, map gestures and backup. An earlier Fit assertion failed while Gradle was compiling, then passed isolated and in both subsequent full offline runs; no production map behavior was changed to make the test pass.
- Signed local test APK: **2.0, version code 3**, `com.ryaneid.atlascraft.nativev2`, **19,518,950 bytes**. SHA-256 `8EB60598FA9738AFF90B470402661B0F2D028ACD8A4BA49530B10FB34D445637`. Verified original debug signer on this laptop and no package-level Internet, network-state or exact-alarm permission. CI artifacts use a different debug signer, so do not switch between them without a verified backup and update plan.
- [Native Android workflow](https://github.com/RyanEid06/AtlasCraft/actions/runs/49586449023) and [legacy workflow](https://github.com/RyanEid06/AtlasCraft/actions/runs/49586449088) target the exact commit above. The owner approved this source push. No app release was published.
- **Remaining acceptance:** physical-phone upgrade/signature and backup validation, real reminder delivery and the full launcher-widget state/resize matrix, complete TalkBack and performance coverage, and original map redistribution rights plus stable release signing for public distribution. The catalog is curated and not comprehensive. The full slash goal is not being certified complete on emulator evidence alone.

**Test order for the phone, when the owner is ready:** keep any existing installation, export a backup, and verify it before a signer change. Test Atlas pan/pinch and full-screen return, a guided challenge plus puzzle, a map-selected saved set plus History, and a completed lesson that refreshes the launcher widget. Then check reminder delivery granted and denied.

### Final CI and screen checks for this checkpoint

Both linked GitHub runs completed successfully for `088ec123abbc64617f6889190d4a38c34ec6981b`. I exercised the four tabs at 320 dp with 150% text and checked Atlas in standard-font landscape. These are representative screen checks, not a full TalkBack or accessibility audit. The lesson route from a cold start and the puzzle route from a warm app both reached the intended screens offline. A real launcher notification and the complete widget state/size sweep still need a phone and launcher check. The normal Graphify launcher still fails on this Windows setup, so the earlier graph index is not evidence for this checkpoint.

## Expedition, learning track, and featured puzzle

The sections above describe historical builds, not this Android candidate. Current verification targets are:

- Source audit: all 197 countries have at least one sourced target in their country guide. The metadata includes 1,270 UNESCO properties across 173 of those countries plus 29 individually reviewed records, including the 24 gap countries. The UNESCO field extract is separately licensed CC BY-SA 4.0; no UNESCO media is packaged.
- Engine smoke: the exact packed game passes headless route and input checks. Render inspection covers twelve compact screens (eleven detailed 3D visits and the opening map). Other destinations have a sourced map view rather than a fake model.
- Android QA: whole-atlas zoom thresholds, country-guide links, one-tap widget at launcher and while running, offline end-to-end game creation, a five-guess cap with duplicate-country protection and cross-process resume, dedicated puzzle streak, optional practice isolation, and learning-level unlocks. Retest against the current candidate; prior widget and renderer scores do not certify a new build.
- Data and upgrades: Room v9 adds one field for guesses; the existing ID, past attempts, and signing workflow are unchanged. Instrumentation checks schemas v1 through v8 and both current and legacy backup imports. Do not bypass an Android signature mismatch by uninstalling a real installation.

Use `node native/tools/audit-catalog.mjs`, the Android workflow, and the serial-guarded `verify-launcher-widget.py` / `verify-daily-puzzle.py` tools. GPU performance on a physical phone, notifications, the complete launcher-size matrix, and original reference map redistribution provenance remain distinct release gates.

## AtlasCraft 2.2 acceptance boundary

- Native game candidate keeps existing package, local saves and four main tabs.
  The offline Atlas includes 197 country guides, 1,270 licensed heritage sites,
  1,209 Smithsonian volcano references and measured regional terrain. Regional
  terrain is not a building model. Eleven authored expeditions have their own scenes.
- One five-guess puzzle has a separate streak. Three optional practice challenges,
  regional learning levels and one-action widget do not require a network.
- Previous exact Windows stage passed 17 offline emulator tests, including
  the disposable test build. Separate launcher and five-guess restart checks
  were verified before the final candidate. Test later changes separately.
- Renderer smoke and desktop visual QA are not an Android app runtime or device
  test. Real TalkBack, physical upgrade and notifications still require acceptance.
- Keep original release signing identity on the owner’s Windows machine. Only
  sign the exact green GitHub revision. Public map redistribution remains unresolved.
