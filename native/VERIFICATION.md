# AtlasCraft verification

## 9.5+ quality plan: baseline handoff

The release baseline is the published source commit a47e7a5 and the private signed
2.3.1 ARM64 APK (versionCode 7, SHA-256 41A2BC72FDB3DBF39835CF079A0F8DFB143ECCDE30DF2B3E1645D304246BFEC2).
No later private candidate should be scored as if it were this baseline.
The signed 2.3 -> 2.3.1 install path succeeded in airplane mode on an API 37 AVD
with ARM64 translation. It did not measure state retention on a seeded profile
or real phone performance. The signed baseline reproduced the initial Practice
search placement and locked-puzzle return gaps.

| Gate | Status | Current evidence or remaining requirement |
| --- | --- | --- |
| Signed baseline identity | PASS | APK digest, package, ABI, manifest and v2/v3 signing certificate verified. |
| Signed physical upgrade | NOT RUN | Historical signed upgrade passed install and retained seeded results; current exact candidate and a physical spare test profile still need verification. |
| Original base-map redistribution | BLOCKED | Exact HTML import identified; permission for the inherited path payload is unverified. Licensed overlays do not clear it. |
| First-session participant check | NOT RUN | Independent uncoached route tests; report sample and failures. |
| Physical TalkBack and launcher/reminders | NOT RUN | Verify complete no-vision task, real launcher delivery and cancellation. |
| 2D/3D two-GPU performance | NOT RUN | Earlier AVD data is not a physical-phone baseline or sustained thermal measurement. |
| Delay and transfer learning outcomes | NOT RUN | Predefined seven-day matched assessment required; immediate results are flow checks. |
| Public candidate and rating | NOT RUN | No push, publication, or category reassessment. |



### Scorecard coverage, not new scores

Status applies to the complete acceptance gate, not individual passing checks. Physical runs are outside the authorized emulator-only scope. Retention requires actual held-out participant data; exact-candidate verification depends on these gates.

| Category | Gate status | Evidence so far | Open before reassessment |
| --- | --- | --- | --- |
| Usability | NOT RUN (full gate) | Ranked mode search and full Africa river route on AVD | Uncoached new-player completion sample |
| UX | NOT RUN (full gate) | Same setup and puzzle after study; ordinary blocked rounds recover through a tested focused route | Rotation, process-death, multi-batch/saved-set and midnight recovery matrix |
| UI | NOT RUN (full gate) | 320 dp/200% matrix captured five routes in light/dark and portrait/landscape; four landscape cases lacked expected hints. Separate Practice IME and Atlas expansion smokes. | Full theme, font, orientation and inset matrix |
| Product design | NOT RUN (full gate) | Shared ranked next action on Home and Progress; results favor retry or the next action | Widget/recommendation consistency and uncoached participants |
| Accessibility | BLOCKED | Neutral map-position chooser with persistent five-guess state, search semantics and contrast tokens | Experienced TalkBack users, flag/silhouette equivalence, target and focus audit |
| Ease of learning | NOT RUN (full gate) | Scoped lock leads to exact missing fact and a playable question | Uncoached lock explanation and task completion |
| Progression | NOT RUN (full gate) | Persisted study unlocks scoped practice and Daily Puzzle | Every progression state, delayed evidence and recovery |
| Learning depth | BLOCKED | Four offline worked examples and unhinted checks; Nile UI graded 3/3 | Independent content QA, transfer integration and seven-day outcomes |
| Reuse of learning | BLOCKED | Only studied correct facts; ranking and decoy JVM coverage | Due/review assistance rules and alternate-format retention |
| System design | NOT RUN (full gate) | Existing Nav/Room/renderer boundaries retained; v10 adds isolated legacy archive tables | Start/write races, process death and renderer failure coverage |
| Data portability | NOT RUN (full gate) | Room-backed ZIP, redaction, legacy archive confirmation and lossless fixture round trip | Legacy import confirmed with a synthetic archive, restart and incremental replay; protected backup, cross-device restore and spreadsheet acceptance open |
| Privacy and safety | NOT RUN (full gate) | Offline baseline manifest, explicit export notices, non-exported renderer | Protected backups/provider revocation and final manifest checks |
| Geographic quality | NOT RUN (full gate) | Pinned Natural Earth base, 211 hit fixtures, Tarawa fix and named river/summit/WDI references | Signed package and remaining data-source/metric review |
| 2D map performance | BLOCKED | Matched World and Pacific diagnostics on software-rendered AVD; Pacific regressed and the backdrop experiment was not adopted | Matched cool and sustained traces on two physical GPU families |
| 3D runtime/performance | BLOCKED | All 13 routes rendered and returned on the latest local x86/host-GL build; defensive native launch wrapper | SwiftShader black terrain, runtime failure recovery and sustained physical runs |
| Verification | BLOCKED | Exact local APK/test hashes, JVM/local Android and legacy checks | Exact signed physical upgrade, candidate CI, retention and release approval |

### December 20 exact local x86 checkpoint

- PASS: 39 normal Android regression tests on the offline API 37 QA AVD, excluding launcher pinning. Includes saved-round recovery after explicit study, direct Learning paths discovery and v10 persistence fixtures. APK 404B061FF7900C0B24B15500DDDD891843450C68BCD40E78C11012407A78B6E6; test APK 5416FE0C6143473E878D710A3C4B83C07EEC9BA8B36459A79E6271DED092014C. Log: build/quality-checkpoint2/saved-round-paths-resumed-instrumentation.log.
- PASS: Current map and provenance regenerated byte-for-byte. Independent headless-browser hit test: 197 World / 14 Pacific; no missing anchor or different generated fixture. Catalog audit, 63 theme-token contrast pairs (minimum 4.78:1), 14 legacy tests, TypeScript lint and web packaging also passed. This is not a legal determination for the inherited map or a physical performance test.
- PASS (staging inspection): ARM64 unsigned APK 6C98102856DA25B0D71BD1A413CFD7AE9621744F29C8BC8C00EFDC588E7C6EBC; 104 JVM tests and release lint. Packaged map, provenance and notice match the audited files; frozen Godot pack and all four ARM64 libraries are byte-identical to the signed 2.3.1 baseline. Godot pack headless QA passed. No network or exact-alarm permissions; non-debuggable; runtime min API 24; platform backup disabled with cloud/transfer exclusions. Not signed or installed.
- NOT RUN (full UI gate; partial local sample): 20 compact 320 dp/200% portrait/landscape light/dark captures; 16 met the script's route expectations, and four Atlas samples showed map/search/Full screen but not the lower requested controls. The landscape images demonstrate limited content height; no claim of compact search with IME, full insets, or TalkBack based on these images. Display settings were restored. Evidence: build/quality-checkpoint2/dec20-compact-theme/report.json.
- PASS (follow-up exact local APKs): x86 EB2D90766F89D6467554D28533D992148A576B91D4269FA632B9BCE05D1AA4C4, test D02E5AB3CC3EC5F65D037FB67DF4927905D714EF209D4C519B023E62BC4FF5CE; 40 normal offline Android tests, 104 JVM tests and debug lint. The numeric legacy fixture failed at the unavailable-source note before the fix, and then verified the note, unchanged snapshot and unchanged score. Unsigned ARM64 package DF576A3A2249045FB4C798195998A9C98B771E61210998F212596972CBAD6825 (46,237,497 bytes) passed release lint and repeated the exact manifest, backup rules, map and frozen-payload checks. Neither artifact qualifies as the final signed upgrade.
- PASS (latest compact landscape slice): exact x86 853D43E1B32AA5C5553E08B309F5FE4C4D97ADF98B7A95F2080F260B8CA7C185, same test APK as above, 104 JVM / 40 offline Android / debug lint. In both themes at 320 dp/200%, Home and Practice content height went from 120 to 152 dp, and the four non-overlapping Practice tabs measured 134 x 48 dp. Final Progress label stays on one line. Ten landscape captures, with one light Home script expectation manually resolved against the actual due-review card. Intermediate portrait build reached the river-length setup through a scroll with the IME still enabled. Full inset/keyboard/platform matrix not claimed. Latest unsigned ARM64 4B775F7F0AF4099C73575A47334DD52877D8EA2A09ECB70F048B507FEB1008D3 passed release lint and manifest and frozen-payload inspection.
- PASS (exact x86 host-GPU route replay): 13/13 intended scenes, including both regional terrain routes, visually checked on Intel UHD OpenGL ES translator. Orbit and Android Back worked for all 13. APK 853D43E1B32AA5C5553E08B309F5FE4C4D97ADF98B7A95F2080F260B8CA7C185. The largest and smallest cropped orbit deltas were 75% and 7%, not performance metrics. See build/quality-checkpoint2/dec20-exact-renderer-matrix. Software backend and phone performance remain open.
- PASS (widget lesson slice): verified a bound staging widget and one clickable Start learning card on the QA launcher. The staging process was absent before tapping, and a real launcher tap opened the guided step. Evidence: build/quality-checkpoint2/dec20-widget-qa-pin.log and build/quality-checkpoint2/dec20-widget-cold/. No exact-candidate cold puzzle/resizing/reminder or physical launcher qualification claimed.
- BLOCKED (complete scorecard): No physical checks under the current emulator-only scope, no independent participants or day-seven outcomes, no exact-SHA CI. Do not infer a final score or deliver a public candidate from local x86 evidence.

### First local candidate (not public)

Renderer-enabled x86_64 QA APK SHA-256 58C791032DF0390A9F97FCD14FF8C0BB71F640340427018342C6091277300D90.
On the disposable offline API 37 AVD, started from river-length search, selected Africa, studied Congo, returned to Africa setup with 1 of 2 ready, and began the Congo question. The blank-profile Daily Puzzle returned directly after neutral location study from Home and the cold widget deep link. Warm widget deep link kept the displayed prompt and guess budget. No physical pinned launcher, TalkBack, midnight or session identity assertions for this new route.
75 JVM tests, 27 normal Android tests, debug lint, catalog, contrast audit, 14 legacy tests, type check, web build and packaged Godot headless smoke passed. The follow-up compact QA APK (SHA-256 C1A29CFEB74AABC65ECFFAB34EE26C1BAA9E824F2C59F659BC4A96E213D79533) repeated 75 JVM and 27 Android tests, the Congo and widget flows, and showed the first matching Practice result at 320 dp and 200% font with IME open. The original base map, Godot library and expedition pack stayed byte-identical to the first QA candidate. Debug x86 results are not signed ARM64 approval.

### Integrated local quality checkpoint (emulator only)
- First integrated x86 candidate hash BB6268799F2FECAC7371412B40F64266BC24007D84739845C65F22BCBA458C62 passed 85 JVM tests, debug lint and 28 Android tests offline. UI smoke demonstrated the alternate map inputs consuming the regular puzzle budget and preserving the wrong guess after a cold widget restart, a correct unhinted Nile relationship check, and a real Android picker export. The exported ZIP had a non-restorable atlas-progress-v1 manifest and five CSV tables; the seeded Room test exercised private-field opt-in and default redaction.
- Follow-up x86 QA hash 716BFF10DC661C41140143F9122C02F5CDA9A585D1B3A41BEDDE526C1ED8ED64; test hash D4E3F6EE83C1C48751BC101F4C6B887638BA28FC5F99C49537E2A88FDD2531E8. 90 JVM tests, 28 offline Android tests and debug lint passed. Real clean-profile Home and Progress offered the same next action and opened the learning track. The neutral map picker and widget guess-budget smoke passed again.
- Unsigned ARM64 package hash CB7442FFC6662117BCC83FB33D04EF087D63329B0DA877B0BECF67B97654960D; release build and release lint passed. Verified only arm64-v8a, non-debuggable, API 24 minimum, no network/exact-alarm permission. New map and provenance are inside this package, with Godot pack SHA-256 D67ACFF86F7BC12BCB06F86F31C90D37A2C380C6F31554EE28F15BF0D567C304 unchanged. This is an unsigned staging package, not a version upgrade or candidate delivered to the owner. Both follow-up APKs predate the automatic-backup grant handoff.
- Map audit: 197 World and 14 Pacific hit fixtures passed independent browser selection, retained 28 frames, and moved only the Kiribati marker in the Tarawa follow-up. See MAP-PROVENANCE.md for named inputs/notices; the retired original remains unverified and no prior package is recertified by this work.
- Explicit emulator-only scope: physical ARM64 seeded upgrade, two-GPU sustained performance, physical launcher/TalkBack/notification evidence, independent review, and seven-day retention remain NOT RUN. No push/publication or Desktop APK replacement.

- Follow-up with legacy preview in Preferences: renderer-enabled x86_64 QA APK SHA-256 786567D89ED83EDF2367F0CCF7849C350E0731303BDE92F0DEC40F775800CC38; 96 JVM and 30 offline Android tests passed, debug lint 0 errors. The launcher-pinning test was not included. The real Preferences picker accepted a 53,248-byte synthetic database generated from the original TypeScript SQL. It displayed one round, one answer, one study mark, one historic badge, and zero skips. Dismissing the preview left the source SHA-256 unchanged. The private signed ARM64 Desktop build was not replaced.

- Final compact local QA: renderer-enabled x86_64 APK SHA-256 1924EB58159F2FDE725DC5D65CA42CD45BA811FEE8BBF49DEBF9B9F53F4494C2. 96 JVM and 30 offline Android tests passed (no launcher-pinning), including both the Rivers and Mountain Ranges routes. The first map-first iteration failed those two standard-font shortcut checks, so map-first placement is now limited to high text scale. Debug lint: 0 errors. At 320 dp/200%, the expansion action was directly accessible in both orientations, opening the World map and returning without scroll. The unselected viewport measured at least 470 px in portrait and 320 px in landscape; the landscape capture shows the map and full zoom controls instead of a clipped strip. Native map and seven Godot-related APK entries exactly match the earlier backup QA build. Compact selected-state, full palette and inset matrix, and physical smoothness remain open. Stopped only the disposable QA AVD.

- Integrated Android checkpoint (selection, v10 storage, expedition preflight): x86 QA APK SHA-256 D4BCC6FB194701A490AF420895740E1AA5A6CF20E24AB99117212DEBBC7928B9; instrumentation APK SHA-256 5A9C5DECF150E71B1DF1EB55BC483DFAF48E2C3CFCB617C4C52424C594671105. 98 JVM tests, debug lint and 34 Android tests passed in airplane mode. Brazil selected-state map height rose from 162 px to 358 px at compact 200% landscape. The visible country-details action opened the existing profile and returned to the same selected map. Legacy v9 migration preserved seeded native rows; v10 fixture covered exact replay, deltas and conflicts, rollback and full backup/restore. This artifact has no confirm/import UI. No physical or signing checks.

- User-facing legacy confirmation build EAD1B4F1BB9A32135749F72A41A1E5CB212D731CA93FD0F43FBE10E376A2FCE0 (x86 QA) passed 98 JVM tests and debug lint. On the real offline emulator surface: picked original synthetic export, canceled, confirmed its archive, restarted/reopened, refused exact replay, and applied only new rows from a later version while skipping a conflicting old answer. Stale-review transaction test passed; the full suite was 34/35 because one immediate river screenshot sampled 0 blue pixels. The isolated test passed on the exact same APK and the actual Rivers flow rendered 5,439 blue pixels consistently in five captures. The test now waits for the same qualifying pixels instead of assuming a composed node is already presented; no production drawing change. Everest reached the scene heading and terrain and returned to its Atlas entry in the same emulator build; the initial screenshot captured the introductory flight, so that particular pixel difference does not establish orbit behavior.

- Integrated named geography source records and the presented-frame Rivers assertion. Exact local x86 QA APK SHA-256 FCF83DC336B127C70860451C6343E342A9B02DB05E896C36CE06ED2CDC2083BF; test APK SHA-256 C2934A26D94E349E33BAF8097909D843D3DAE0D79568D01D1F8543B0BF15FF3A. 101 JVM tests and 35 regular offline Android tests passed; debug lint 0 errors (35 warnings, 8 hints). The launcher pin test is excluded. Six CIA Major Rivers values and 14 selected heights have named references; World Bank historical indicators distinguish year and metric. No saved questions or scoring changed. Per-operand provenance in frozen snapshots and full accuracy review are open.
- Protected full backup option remains open. Cached libraries and installed API 37 image do not include the Android-compatible OpenPGP dependency or API 24 image needed for the proposed RFC 9580 two-way interoperability check. No dependency/image downloads, keys, or real backup files used.

- Graphics backend comparison: the software API 37 AVD displayed a black Everest mesh after the introductory flight. The Intel UHD OpenGL ES translator on the same AVD rendered the expected Everest scene with snow and shaded terrain, visibly changed the camera on drag after the scene had settled, and returned to the source feature. Host-graphics candidate was FCF83DC336B127C70860451C6343E342A9B02DB05E896C36CE06ED2CDC2083BF. The unchanged map, pack and Godot files matched the previous artifact. This is emulator graphics compatibility evidence, not a phone FPS, thermals, or full renderer readiness pass.

- Exact FCF83DC3 x86 host-GPU matrix: visually reviewed 11 authored scenes plus Galapagos and Yellowstone colored terrain on Intel UHD OpenGL ES Translator. All 13 rendered the intended heading/content, changed after gestures, and returned to the expected feature or country-guide place. Eleven entry/return body crops were pixel-identical; two country-guide crops (Baalbek and Hagia Sophia) differed, but both returned to the original place section. No claim of pixel-identical return for those two, physical rendering parity, thermal performance or renderer readiness watchdog. Software SwiftShader still renders Everest terrain black after the flight.

- Progress now shows a due count or next review date from the same study-gated schedule as its recommendation, plus an explanation of overdue priority and why hints/skips do not advance it. Skill history labels distinguish studied, recalled and delayed recall evidence without changing interval or XP logic. Exact x86 QA APK SHA-256 C66B0C68FDF177F008C20B8D714B7FE5170B60018FF3737587AD24D2A0FA2CCD; test APK SHA-256 F76AFA0DDF4EC3B0408BD1E7C315C71EB30C59B09122C47DE59CB59BE8F83D7B. 103 JVM tests and 36 regular offline Android tests passed; releaseQA-only seeded on-screen review test opened the explanation and restored its original synthetic profile afterward. Debug lint passed. Full 3D route matrix evidence is from the prior FCF83DC3 artifact; no renderer sources changed afterward, and no phone device was used. The disposable QA AVD was stopped. No push, publish, new production signing, or Desktop APK replacement.

- Historical signed 2.3 -> 2.3.1 seeded QA upgrade: the exact same-signer ARM64 APK, running through translation in offline API 37, preserved a completed 5/5, 650-point world-map learning round and an unfinished Level 2 flag round. The 2.3.1 gate held the unfinished round in Paused rounds until the required flags were studied, but did not offer direct guidance. This is baseline retention evidence, not the matching-signer v10 upgrade or physical-device gate.
- Real numeric feedback: on x86 APK 46AC797F419E5B22010239009F6A1B6771AB53D341E1C75C943031142B7DEE4A, studied Congo, correctly estimated 4,700 km and saw the frozen 2024 CIA Major Rivers source only after answering. The result action remains above the reference text. Large map gestures can consume center-screen vertical scrolling; the numeric input was reached using the page gutter. This is not a compact UI or full map-accessibility pass.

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

## December 21 integrated 2.4.0 review candidate

- Host: Windows SDK 36 and a dedicated host-GPU Android API 37 emulator in airplane mode. No physical phone was used. A fresh synthetic profile passed all 51 Android instrumentation cases in 109 seconds. Offline Gradle ran 138 JVM tests, debug and release lint, and x86_64 plus ARM64 assembly.
- Signed personal review package: 2.4.0/code 9, arm64-v8a, 68,622,245 bytes, SHA-256 `c5a74f43b7a05c3df5dda8944c2bfab9e92fb8f32eb51387f7a8b48d0a2a3e59`. The immutable v1.0.0 to review upgrade preserved a Lebanon study record in place. The signed APK contains identical tested renderer and photo payloads and the reviewed [Natural Earth base map](MAP-PROVENANCE.md). It is not a public release.
- All eleven bundled GLBs imported into Blender. The Windows Godot export verified selected tiles at Galapagos, Yellowstone and Hawaii Volcanoes and rejected the land-only tiles for unrelated and offshore coordinates. These checks do not establish mobile art quality or sustained frame rate. See [the follow-through checklist](FOLLOW_THROUGH.md) for Android walkthroughs and remaining gates.

### Sixteen-category evidence ledger

The baseline scores are from the 2.3.1 quality plan. A PASS refers only to the named evidence, not a new score or a pass of that category. The candidate is 2.4.0/code 9; Android evidence is API 37 offline unless otherwise stated.

| Area | 2.3.1 | Evidence observed | Remaining acceptance |
| --- | ---: | --- | --- |
| Usability | 6.5 | PASS, scoped Practice discovery and River-only item search in the offline suite. | NOT RUN: 10 new players, two-tap discovery and first-session completion. |
| UX | 6.5 | PASS, exact frozen flag round recovery after its prerequisite; scoped Learn/Practice and retained Atlas search. | NOT RUN: full widget, midnight and recreation matrix on the signed package. |
| UI | 8 | PASS, 574 defined theme pairs (minimum 5.08:1); exact compact walkthrough tracked separately. | NOT RUN: all viewport, font, theme and IME pairings on signed build. |
| Product design | 7.5 | PASS, clean Home and subject-room routes; four top-level destination roles. | NOT RUN: uncoached user test of the next-action hierarchy. |
| Accessibility | 5 | PASS, map answer-picker and accessibility-node flows covered by the emulator suite. | NOT RUN: independently completed TalkBack runs and physical reach/target checks. |
| Ease of learning | 6.5 | PASS, fresh country study starts in the chosen subregion; practiced answers stay scoped. | NOT RUN: independent first-session completion and understanding. |
| Progression | 6.5 | PASS, exact round recovery, stored progress and review-schedule UI. | NOT RUN: all restart, day rollover, preference and launcher combinations. |
| Learning depth | 7.5 | PASS, the graded answer and required facts must have been studied; unfamiliar distractors remain allowed. | NOT RUN: independent content review and blinded day-seven outcome. |
| Reuse | 8 | PASS, saved-set and differentiated review-credit paths have automated coverage. | NOT RUN: alternate-format day-seven recall. |
| System design | 8 | PASS, isolated code cleanup, offline execution and same-signer synthetic upgrade. | NOT RUN: all interruption, low-memory and parallel-start cases on device. |
| Data portability | 7.5 | PASS, offline backup/import and signed app upgrade on the emulator. | NOT RUN: complete protected portable export and cross-tool import matrix. |
| Privacy and safety | 8.5 | PASS, signed manifest has no Internet, network-state or exact-alarm permission. | NOT RUN: live provider, reminders and protected backup coverage. |
| Geography data | 7 | PASS, exact replacement map/provenance match, 197 country entries and 6,071 terrain references. | OPEN: all numeric source definitions, asset-rights review and 192 curated country showcases. |
| 2D map performance | 5.5 | PASS, Android gestures and navigation behavior, not a benchmark result. | NOT RUN: matched two-device cool and sustained frame/latency traces. |
| 3D runtime and performance | 6 | PASS, 20 Android route/orbit/return checks plus Everest re-entry; eleven Blender imports. | NOT RUN: physical/sustained ARM64 results and other GPU backends. |
| Verification | 8 | PASS, 138 JVM, both lint variants, 51 offline Android tests and signed emulator upgrade. | OPEN: exact-SHA hosted CI, phone/TalkBack/reminder review and independent rating. |

### Local packaging cross-checks

- The signed 68.62 MB file contains 27.32 MB of offline 3D pack and 23.92 MB of native libraries (compressed ZIP entry sizes). The other classes, catalogs, photos, flags and packaging account for the remainder. It remains below the unchanged 70 MB ARM64 limit.
- Legacy compatibility: all 14 local JavaScript/SQLite tests passed, TypeScript lint passed, and Vite built into a scratch output directory. Vite size and future config-loader warnings remain; the legacy wrapper is not the signed native APK.

### Exact Android renderer matrix

All 20 distinct routes and a second Everest launch passed on the API 37 host-GPU emulator. For each, Android opened the real Compose Atlas destination, Godot reported a rendered scene, a swipe visibly changed the viewport, and Back returned to the feature. The test captured frames before and after input. It did not establish orbit direction or frame rate. Galapagos, Yellowstone, and Hawaii Volcanoes returned actual terrain and near-black center-crop fractions of 0.3%, 0.1%, and 0.0%, respectively. The 1008-by-1137 example render buffers for Nile and Hagia matched the displayed viewport. No result is claimed for a physical GPU or software renderer.

The owner set the delivered signed ARM64 ceiling to **150,000,000 bytes** on December 21. About 70 MB remains the preferred target, not the hard cap. CI warns above the preference and rejects ARM64 release packaging over the ceiling; the final exact signed APK must be checked separately. The latest built tone revision is 68,642,725 bytes; audit screenshots are not shipped.
