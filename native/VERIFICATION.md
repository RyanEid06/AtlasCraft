# AtlasCraft 2.0 verification

## Checkout and delivery

Implementation started on `main` at `468960489c02ecc52f6803aca241dfa1a6c5e564`. The local checkout and live GitHub ref matched before edits. The worktree stayed on `main`. The original map and country JSON, Antarctica backdrop, flag drawables, and legacy React/Capacitor source have no content changes. Atlas presentation uses the existing renderer. Canonical geographic features combine selected Natural Earth segments and add separately sourced point layers in the same World and Pacific projections.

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

## Device handoff

On a physical phone, verify map pan and pinch with the expanded map, a complete guided challenge and puzzle, real XP in Progress, a launcher widget refresh after a round, reminder delivery with permission granted and denied, and the backup/restore path before a signer change. Keep the existing installation and its data until an update path with the correct signing certificate or a verified backup has been established.
