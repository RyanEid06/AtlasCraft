# AtlasCraft: cloud review and what remains

Use the [active release checklist](RELEASE_CHECKLIST.md) for the owner-approved phase order and checkboxes. This file records the prior evidence and design decisions.

**Verdict:** the code-only cleanup is ready to reconcile. The second release is not ready to publish. This review distinguishes the cleaned source, the earlier Android test build, and the visual prototypes. Passing a check in one does not verify the other two.

## What the cloud checks cover

- **Fresh verification:** all 138 JVM tests passed again with no skips or failures, and Android debug lint passed on the clean replay. The separate desktop Godot visual pack also passed its route and asset smoke checks again. This second run did not start an Android emulator.

- **Exact pickup:** the Windows backup contained 134 updated source/project files plus one deletion. The code-only cleanup was replayed onto a fresh copy from that backup. All 628 tracked files in the resulting source/reference tree matched the candidate byte for byte. The handoff refuses to overwrite source that changed after backup.
- **Code cleanup:** Atlas navigation, directory, progress, preferences, map rendering, Practice setup, live rounds/results, and snapshot encoding have clearer file boundaries. Facts, catalog, and deck rooms now share their Practice setup while their existing Learn-return behavior stays separate. No semantic change to the Android manifest, database schema, bundled baseline data, or 3D engine appeared in this cleanup.
- **Rooms and learning:** 14 themed rooms and 47 defined modes remain. The Home/Learn/Practice/Progress structure, region-first learning and the rule that correct Practice answers must have been studied remain in the candidate. Unit coverage includes scoped modes, unseen wrong choices, and keeping subjects such as Rivers and Mountains separate. A unit test does not prove that every button is discoverable on a small phone.
- **Daily:** one five-guess country-map puzzle remains separate from the three optional practice questions. The optional questions are grouped as one practice set in the current UI. The widget uses one main action and preserves the intended resume route in unit checks; real refresh on a launcher is still open.
- **Static checks:** the 11 original authored 3D route IDs and private launch contract still match. Source-level contrast checked 574 defined color pairs, with a minimum ratio of 5.08:1; this does not test actual text, images, or TalkBack on a device. The offline catalog check found 197 countries and 6,071 regional terrain references.

## Visual promises: staged, incomplete, or still unverified

- **Previously verified on Android, before this cleanup:** 19 distinct 3D routes rendered and responded to gestures on the tested emulator build. Earlier regional study flows covered seven examples, and a prior realistic Europe/peaks session tested progress and restart. The exact later short session got through Europe before the emulator pause. Do not transfer those results to a new merged APK without rerunning.
- **Cloud visual work, not installed:** two sharper landmark photos; a Hagia Sophia flicker repair; three measured regional tiles (Galápagos, Yellowstone, Hawaiʻi Island); concepts for London, Dubai, and the Nile; and a separate Kīlauea terrain review. The wide terrain pass built valid geometry and markers for all 6,071 references on desktop; that is neither a human art review of every entry nor a mobile render guarantee. The newer Windows 3D source differs from the prototype base. Reconcile narrow changes; do not replace those renderer files.
- **Landmarks:** the current curated showcase has seven places each for Lebanon, Türkiye, France, the United Kingdom, and the UAE: 35 listings and five attributed offline photos. The wider catalog provides at least one listing for every country, but only those five have a seven-place shortlist. The other 192 countries do not yet have that curated treatment. High-quality bespoke imagery or interactive models for every landmark/terrain entry are not complete.
- **Everest-quality audit:** all eight Windows GLBs opened in Blender in the earlier check, but a successful import is not visual signoff. The signed Windows candidate, newer summit binaries, and actual Android rendering need to be checked together. Opening every authored scene does not by itself cover mobile lighting, sharpness, framing, performance, or return behavior.

## Scorecard: what still counts as proof

| Area | Current evidence / remaining gate |
|---|---|
| Usability and UX | Earlier map/room flows exist; exact merged build still needs fresh navigation, button-by-button and small-screen clutter checks. |
| UI and product design | Distinct themed rooms and static contrast verified; Android proof for colors, icons, photos, animations, right-thumb reach and large text is still open. |
| Accessibility | Equivalent input paths and labels exist; unassisted TalkBack puzzle, launcher and switch/keyboard reality checks are not signed off. |
| Ease of learning and progression | Scoped country/region study and Practice gating have unit and earlier flow evidence; redo the realistic Europe plus seven highest peaks session on the merged build. |
| Learning depth and reuse | Studied-only targets, unseen MCQ distractors and review machinery exist. One session does not prove seven-day retention or transfer to another format. |
| System design and portability | Code boundaries and persistence format were preserved; export/import, interrupted restore, old profiles and same-key upgrade need exact-build checks. |
| Privacy and safety | No cleanup permission or manifest change. Do not call backups encrypted or the final APK re-audited. Protected portable backup and live provider/reminder flows remain open. |
| Geography data quality | Catalog, sources and routing passed static checks; many landmark selections, images and source details remain to curate and validate. |
| 2D and 3D performance | Earlier emulator evidence is useful, not a physical-device benchmark. No 60 FPS or sustained mid-range Android signoff. |
| Verification and release | Public v1 is untouched. The new source is staged only; no new push, CI result, signed APK delivery, or second release. |

## When the laptop is back

1. Compare the guarded cleanup against the current checkout. If there are intervening edits, merge deliberately. Keep the existing app data, signer and assets intact.
2. Reconcile the visual candidates one at a time against the current renderer. Check all original routes, the additional summit models and representative weak terrain. Verify actual rendering, orbit direction, zoom, animation, controls, and return to the same map state. Do not confuse satellite-color previews with high-detail authored landmark models.
3. On a disposable emulator profile, run offline first-launch and small/large layout flows; ensure each room shows only its own content. Test Learn → Practice, every room/menu action, Europe plus seven peaks, exact Stats and persistence after force-stop, and the five-guess Daily Puzzle plus extras.
4. Exercise widget cold/warm start, locked/active/completed/next-day states, same puzzle and same remaining guesses; verify phone-only or launcher-specific checks only if authorized. Check TalkBack and sustained performance separately, with explicit device evidence.
5. Only after the exact merged build passes, verify the signed upgrade and contents, then run authorized Git/CI and prepare the review APK. The second release stays gated on user review and the evidence above.

## December 21 laptop integration

- [x] Compared the live checkout to the overnight source hashes. Applied 18 guarded source/documentation files; existing user edits and native package identity were preserved.
- [x] Rebased the guarded visual overlay on the current renderer. The additions are the Cedars and Jeita photo upgrades and credits, repaired Hagia Sophia mesh, optional Galápagos/Yellowstone/Hawaiʻi regional relief, and regional historical satellite color. Original 3D route keys, authored scenes, and regional fallback are retained.
- [x] Opened all eleven model files in the merged build in Blender's background import audit. This is an import check, not mobile visual sign-off.
- [x] Verified the immutable v1.0.0 to signed 2.4.0 upgrade offline on the disposable emulator. Lebanon study progress survived; the signer matched. The packaged Natural Earth base map and provenance hashes match the reviewed inputs. This is not a finding about the old Country Trainer HTML or unlabeled third-party assets.
- [ ] Finish exact-build region, small-screen, Daily Puzzle, and live widget walkthroughs.
- [x] Verified 20 distinct Android 3D routes plus Everest re-entry: all 11 original routes, six additional summit routes, and Galapagos, Yellowstone and Hawaii Volcanoes National Park. Each opened from the Atlas UI, rendered a nonblank viewport, responded to a swipe, and returned to the feature. This is a host-GPU emulator check, not a sustained phone measurement or individual art certification.
- [ ] Push only a verified review commit, observe CI, and give the signed ARM64 review APK on Desktop. Do not publish the second release until reviewed.
- [ ] Complete the longer content and evidence gates: curated seven-place sets beyond the five existing countries, per-asset visual review at scale, TalkBack and phone performance where authorized, protected backup interoperability and seven-day retention. Do not mark those complete based on emulator smoke.

- [x] The isolated clean-profile offline Android suite passed all 51 instrumented tests. It includes the country subregion flow, context-only Rivers item search, Practice handoff, progress/import evidence, and binding the one-action widget to the test launcher. Cold tap and live refresh still need their separate, visible launcher exercise.

### Exact checkout visual triage

The source inventory decoded all 227 raster files and parsed 11 GLBs without an invalid visual file. Contact sheets covered the bitmap files; the five landmark photos showed their credited subjects, and the two newest photos are at least 1600 pixels wide. This check includes development screenshots, not just shipped art, and is not an image-by-image geographic accuracy or rights certification. The 21 Android drawable XMLs and 6,071 regional previews are separate from this bitmap pass.

Two targeted follow-ups from the review: the Himalayas overview renders, but its broad low-detail framing is not the same as the dedicated Everest scene; the separate route should continue to be labeled as a range overview. Afghanistan's shipped tricolor should have neutral context before being presented as the only flag used today: the [Afghan UN mission uses the tricolor visual identity](https://www.un.org/en/ga/sixth/81/pdfs/statements/rule_of_law/08mtg_afghanistan.pdf), while the [de facto authorities publish a different flag](https://mfa.gov.af/en/flag-and-symbol/). Do not silently swap art or mark the historical answer wrong.

### Visual acceptance remains a hold on this version

The owner requested individual review of the 6,071 regional visuals before GitHub push or Desktop APK delivery. Generated meshes passing geometry and marker checks, and even successful desktop renders, are not individual visual approvals. Track each rendered site ID separately: capture pending, rendered, needs art adjustment, or reviewed. A passing image must have a readable focal feature and location marker, recognizable framing and sufficient local contrast. Where the inputs only support coarse terrain, label that scope honestly; do not claim a detailed model of a local landmark. Continue the audit before any handoff.

- [x] Seven distinct non-European real-app learning routes passed, including four separately verified regional scores.
- [x] Compared the Galapagos, Yellowstone and Hawaii measured scenes in Blender at paired, fixed cameras. Exposure-balanced land colors reveal more relief, preserving the coordinates, marker heights, model indices, and every sea-level/bathymetry vertex color byte. Median linear land luminance rose from 0.034 / 0.052 / 0.102 respectively to 0.150. The updated Android scene walkthrough is still needed; the earlier 20-route matrix used the preceding material colors.

- [x] The toned x86 candidate exercised all 14 Learn and Practice directories (47 modes; 49 room-specific labels). Offline widget pin/cold tap and live refresh passed on the actual launcher; it changed to Keep learning and six studied facts. The country path passed 320 dp / 200% text. Individual practice rounds and independent accessibility acceptance remain separate.
- [ ] Compare terrain using three states: not reviewed, good for its stated learning purpose, or needs work. Keep recorded judgments tied to the exact source review revision. Among the first 29 paired cases, 26 need stronger context/art, two showed useful measured terrain context, and one requires the existing authored landmark rather than its generic relief preview. No scene is rated Everest-equivalent on that basis.

### Owner size limit

The owner raised the signed ARM64 ceiling to **300 MB** (300,000,000 bytes) on Dec 22. Use extra bytes deliberately for sourced, identifiable visuals while keeping offline operation; it is not a target to fill. The latest built tone review APK is 68.64 MB. No audit screenshots or intermediate Blender work are packaged, and this APK remains undelivered while visual review is open.

### What the full terrain sweep proves

The Windows graphics backend captured and decoded 12,142 images in 6,071 uniquely indexed front/orbit pairs. All 6,071 changed under an orbit. Those are the reference revision before the named-pin, shoreline, and seafloor improvements. The separate 234-site affected group was re-rendered after those fixes; the exact captures and individual decisions are recorded separately. The report found 48 low-contrast and 29 dark-frame hints. These are triage signals, not art verdicts. Initial paired-image inspection judged 26 as needing context or authored visuals, two as readable measured context, and one as better served by its existing authored landmark. The other 6,042 remain not individually reviewed at that checkpoint. Do not push or copy the APK to Desktop while this visual gate remains open.

### Next study checkpoint: one progression map per subject

Owner direction: start after the current visual pass. Give the 14 existing subject rooms separate themed level paths while retaining their 47 existing modes. Each path highlights the next level, makes completed levels immediately replayable for review, and keeps the current saved progress, offline support, and study-before-graded-practice rule. Use stable level IDs and a list equivalent for accessibility. Replays do not erase mastery, reroll the Daily Puzzle, or multiply first-completion rewards. Challenges can have a reviewable optional track without gating the featured daily activity or changing its separate streak.

Plan the content independently for Countries, Flags, Capitals, Mountains, Rivers, Lakes, Waterfalls, Oceans & coasts, Deserts, Volcanoes, Polar regions, Wonders & landmarks, World facts, and Challenges. Keep each room's continent/subregion controls and its own visual language. Validate a full new learner path and immediate replay in the first room before applying the shared progression machinery to the rest.

### Feature-specific visual coverage rule

Use available, rights-cleared outlines or courses in 2D, with their real mapped extents/gaps and a clear representative pin where geometry is unavailable. In Godot, distinguish authored feature models from general terrain in both text and controls. A building should show the building, a peak its terrain and any sourced schematic routes, a range its larger relief, and a river a focused water-course scene. Subject identity cards do not need fake 3D. The Great Wall currently has two Atlas point entries and no authored wall route. Its next focused upgrade should re-use the stable IDs, show a reliably sourced multipart mapped alignment, and model a separately identified section at Mutianyu; do not claim complete line coverage or a survey from illustrative art.

The five-arc-minute GEBCO prototype passed fixed-camera visual comparison on ten representative sites, source and antimeridian checks, and the original Godot route smoke. It adds real geographic detail to generic regional views, especially ridges and seafloor. It does not turn generic city terrain into an authentic building model. The staged dense pack replaces the shipping coarse raster rather than bundling both; the older source remains available for comparison.

### Original visual brief (second-release order revised Dec 22)

1. Keep all 197 countries as 2D country outlines, with their existing country IDs and both projections. A country is not a 3D destination in itself. Each country's featured places need intentional coverage under the same rule. Filter colour and visibility by the active map category and zoom.
2. Natural and route-like features need real 2D geometry, not just pins: area boundaries or representative contours where the source supports them, and course lines for rivers and walls. A building may use an accurate pin if its recognisable 3D model is available. When a usable licensed source is missing, record the gap; never fabricate a shape or call a representative coordinate an outline.
3. Pair the 2D feature with an offline, recognizable Godot scene. Use a whole mountain, volcano or individual landmark when its extent can be represented honestly. For large rivers, ranges or long structures, a documented named section is acceptable; show where that section sits on the 2D extent. General regional terrain is useful context but is not evidence of a finished landmark model.
4. Great Wall is the first end-to-end change: preserve existing IDs, map actual wall fragments without bridging undocumented gaps, and model an explicitly identified section of Mutianyu. Baalbek keeps its existing authored Temple of Jupiter visit; its own 2D extent or accurate building pin must never be confused with a generic city or region slab. Track feature representation and sourced coverage for every country before declaring this version complete.
5. After the visual and geographic coverage phase, implement the 14 room roadmaps. Reference layout: winding vertical trail, large numbered native touch targets, visual milestones, distinct original themed scenery between turns; no copied Candy Crush art. Countries use small geographically meaningful clusters, variable-length continent chapters, immediate study-to-practice, and unlocked-level review without new rewards being double-counted. The existing free-choice full-continent and subregion learning remain available without going through the path.

Delivery remains on hold while this latest coverage gate is open. The signed production ARM64 APK must not exceed 300 MB as of December 22.
