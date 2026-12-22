# Approved study layout implementation plan

> For agentic workers: use executing-plans to implement each checked task in order with exact Android proof.

**Rules:** [Study-screen rules](STUDY_UI_RULES.md) are mandatory for new and existing surfaces.

**Goal:** Apply the approved Niagara study experience throughout AtlasCraft without replacing existing learning, map, or Godot routes.

**Architecture:** Share the location-detail scaffold and compact facts/links, then reuse lifecycle-aware study credit on dedicated lesson routes. Keep the navigation and themes owned by the existing rooms. Record only facts actually presented; existing study IDs, progress and level practice remain the source of truth.

**Tech Stack:** Native Kotlin/Compose, existing Navigation, lifecycle-aware coroutines, Room, JVM and offline Android instrumentation.

**Spec:** Joseph approved the real map-first Niagara screens. Use the existing themed place title, then the focused map or photo, then the applicable 3D or Explore places button on the left and Facts on the right. No local-map +/-/reset controls. Real facts in short bullets with one clear optional Internet source. Manual Mark studied is for deliberate single-item search only; a guided study visit records after five seconds of eligible foreground reading without navigating away. The trail/readout (such as 0/17), subjects, offline maps and existing 3D content are not redesigned.

## Constraints and checks

- Preserve all routes and stable item IDs. Only show Similar shots within Facts when a real alternate map, photo, or section is available. Keep their existing destinations; do not show generic Map options.
- No automatic credit for reference-only, search, replay, practice, placeholder or background screens. Preserve completed credit on restart; do not change quiz scoring, question-selection policy or level-unlock requirements.
- Preserve required data credits in the map/source path. Populate fact bullets from pinned catalog/curated evidence, never guess missing metrics.
- Preserve safe screen insets, readable action labels and accessible controls on compact or large-text layouts.
- Tests on the dedicated offline emulator only. Keep original Godot scene assets and behavior unchanged. The approved removal of Quick challenge is the only change to the pack; per-entry comparison confirms only Main.gdc differs. Signed ARM64, final CI and release are separate gated tasks, with a 300 MB ceiling.

## 1. Shared location details, Mountains first

- [x] Update the exact Android test so Everest starts a genuine seven-peak visit, shows no manual study action, earns the existing peak criteria, and allows next/skip without losing progress.
- [x] Add a non-Niagara feature test: centered study map first; Facts and Explore side by side below; intentional search alone shows Mark studied. Preserve renderer-unavailable behavior.
- [x] Replace the temporary Niagara gate in GeographyScreen/AtlasScreen with shared controls and explicit route intent. Keep photos, detailed fields, broader Great Wall views, data attributions, and existing 3D entry/return.
- [x] Add compact facts, visible-skill selection and shared foreground timing. Capture Mountains, Waterfalls and a Landmark; verify range/local-map, photo-first and existing 3D routes. Exact Phase 1: 68/68 offline Android, 13/13 smoke, JVM and lint.

## 2. Dedicated study surfaces, Countries first

- [x] Prove a new country remains unlearned after skipping before dwell, saves after eligible foreground reading, and does not auto-advance. Typed one-item search retains manual credit. Add exact recovery of a frozen round after timed focused study.
- [ ] Finish auditing shared FocusedStudyScreen from all entry points (roadmap, Daily Puzzle and paused round); paused-round recovery passed, other entries still require explicit checks.
- [x] Apply the map-first structure and explicit entry intent to Country Profile. Preserve Featured Places, pronunciation, comparisons and sources. Exact profile R1 passed 69 offline tests; a screen review prompted a pinned Facts return, and the existing route ID is preserved in the next candidate.
- [x] Extend durable foreground credit to Flashcards and World Facts. Verified a capital revealed briefly does not count, a held answer saves, and typed World Facts lookup remains manual. Candidate passed 71/71 offline Android checks.
- [ ] Audit and migrate the last older guided lesson surfaces: Daily Challenge and legacy Learning Studio. Keep Daily Puzzle streak, saved assignment, explicit Next and practice rewards separate.
- [ ] Replay Europe and seven peaks, then every applicable room mode. Confirm stats, learned-only correct targets, optional unfamiliar distractors, data persistence and quiz-only level completion.

## 3. Release review

- [ ] Capture the compact layout, Android offline regressions, and real 3D entry/orbit/return on a representative unchanged scene. Document physical-only or retention checks still open.
- [ ] Apply the [v2 2D coverage and quality gate](V2_2D_AUDIT.md) and confirm data rights before public release. Build/verify the exact signed ARM64, then authorized GitHub CI and package delivery separately.
