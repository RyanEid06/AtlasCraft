# AtlasCraft release checklist

**December 22 decision:** official release #2 covers the verified study and lookup experience with the existing offline maps and 3D. Broader 2D coverage, bespoke 3D, and worldwide landmark showcases are v3 work. Do not present deferred visuals as complete. Rights and attribution for shipped assets, exact-build checks, and signed delivery remain release gates.
Tick an item only with evidence for the stated artifact and test. The
[follow-through worklog](FOLLOW_THROUGH.md) retains detailed QA history and
the [verification ledger](VERIFICATION.md) distinguishes observed evidence
from the 9.5+ quality target. A rendered screenshot alone is not approval.

## A. Finish the geography visuals

### Requirements for every relevant entry

- [x] Preserve the app roster, country IDs and offline World/Pacific outlines
  in the checked native map. Countries themselves stay 2D.
- [ ] Keep authored route IDs, coordinates, camera controls, and existing
  user data intact in the final build.
- [ ] Give every non-building feature a sourced 2D shape or course in its
  category colour. Use real areas or landform envelopes and real linework
  at a readable zoom. Keep discontinuities. Never invent an outline to
  replace an unknown footprint. A building may use an accurate pin if its
  proper 3D model is present.
- [ ] Pair the 2D feature with a recognisable, usable offline Godot visit.
  Show a whole mountain, volcano, individual wonder or building when
  practicable. For rivers, ranges, the Great Wall or other huge features,
  show a named section and show its location on the broader 2D map.
  Regional relief is a secondary context view, not a substitute for a
  recognisable feature model.
- [ ] For **all 197 countries**, make a sourced featured-place portfolio.
  Keep existing seven-place showcases and fill the missing countries;
  distinguish an editorial shortlist from factual directory entries.
  Verify each selected attraction against the representation rule above.
- [ ] Keep category-specific layers isolated, zoom-aware and uncluttered.
  Check 2D/3D from the feature in the actual app and return to the same
  original place. Retain all prior routes, even while improving presentation.

### Work in order

- [x] Baseline capture: 6,071 stable regional locations, two renderer views
  each, 12,142 decoded images and no missing/duplicate identifiers.
- [x] Checked all 11 original authored 3D routes plus all six added individual
  summit routes in the previous Android x86 build; three regional samples
  and an Everest re-entry also rendered, orbited and returned.
- [x] Fixed identified shared issues in candidate renderer: named location
  pins, scoped bay framing, depth-shaded seafloor cutaways for 113 cataloged
  submerged volcanoes, and dark exposure in three measured tiles.
- [x] Validated a three-times finer shared terrain sample grid in the desktop
  renderer and adopted it with source credit and smoke checks. This improves
  terrain, not city or building geometry.
- [x] Compress the dense regional elevation grid losslessly (5,519,006 bytes
  saved). Verify all 9,331,200 decoded source cells and eight real offline
  Android launch/orbit/return samples; all eight opening crops identical.
  Do not interpret this storage check as art or device-performance approval.
- [ ] **Great Wall first:** verify real multipart map alignment, actual line
  focus, and a clearly named Mutianyu 3D study section with mapped alignment
  and disclosed illustrative architecture. Keep existing wonder and
  heritage map IDs.
  - [x] Verify eight independently mapped local fragments in both bundled
    projections; preserve breaks, original IDs, original anchors and credits.
  - [x] Open the dedicated Towers 8–10 lesson in the desktop Godot renderer;
    verify the actual model, flight, and Tower 9 focus. The architecture is
    illustrative, not surveyed.
  - [x] Build a credited wider map from 8,078 separately mapped OSM
    fragments. Check projections and source coverage near Jiayuguan,
    Mutianyu and Shanhaiguan without connecting missing sections.
  - [x] Verify both original entries on an offline Android debug build:
    real local map lines, correct named 3D view, orbit and same-item return.
  - [x] Verify the wider map, local highlight, 3D orbit and both same-item
    returns together on the latest offline x86 Android debug build.
  - [ ] Refine the boxy tower profiles and stylized canopy.
  - [x] Verify the shared native early-Back and renderer-reopen guard:
    two Everest and two Aoraki launches rendered in a new process
    and returned to the exact prior card.
  - [x] Verify early Back and rapid reopen on the actual Mutianyu wonder
    entry. Both offline Android trials rendered in a new process and
    returned to the same card.
- [ ] **Mountains/ranges:** source visible summit context and 2D range
  outlines, verify whole-peak and representative range models, and use
  schematic named climb routes only where supported.
  Begin with the seven authored summit lessons. Use measured, labelled
  elevation contours or a sourced landform outline, not a guessed
  mountain footprint. Validate each against its existing 3D crop.
  - [x] Derive closed elevation contours for the seven authored peaks from
    their tile hashes and native mesh crops. Check both atlas projections.
  - [x] Verify the contour legend, summit dot, 3D orbit and same-item
    return for all seven on the exact offline Android debug APK.
  - [x] Match the next five summit model inputs, closed contours and stable
    roster IDs in both projections. Verify source credits and preserve the
    original seven maps byte-for-byte in the data audit.
  - [x] Verify all five new contour lessons in the offline Android app:
    measured paths, NASADEM credits on the two relevant Facts pages,
    3D orbit and same-item return. Everest also passed on the same APK.
  - [x] Fit all five new overview cameras without changing original
    entry cameras; confirm visible margins in actual offline Android
    screenshots. Retest orbit and return, including after an AVD reboot.
  - [x] Broad Peak massif: show measured contours without a claimed
    summit pin, retain original regional route, verify both offline and
    fit the new opening frame without cutting off the mountain.
  - [x] Aconcagua peak: distinct measured summit contours and focus with
    the same terrain bytes as the original Andes section. Android verified
    summit Facts, orbit, same-map Back, and unchanged original opening.
  - [x] Kilimanjaro peak: sourced Uhuru reference, measured Kibo
    contours and crater relief. Verified brighter Android opening,
    orbit and exact local-map Back; the old park view still matches.
  - [x] Keep the smaller measured terrain imports: 17.06 MB less in the test PCK; all 16 affected Android route opening crops pixel-identical.
  - [x] Aoraki summit: measured local contours and closer offline 3D; historic Southern Alps and original regional views remain pixel-identical.
  - [x] Jbel Toubkal peak: sourced height, measured contours and Android orbit/Back; previous range, regional view and mesh aliases preserved.
  - [x] Denali south summit: measured contours, 2015 height source, full offline credit, real 3D orbit/Back with original region intact.
  - [x] Mont Blanc peak: real contours, dated IGN Facts, and offline 3D orbit/Back; original Alps view pixel-identical and same mesh reused.
  - [x] Fujisan peak: measured cone and JMA/GSI reference, true contours,
    illustrative winter palette. Verified offline 3D orbit, same local
    map Back and separate volcano and UNESCO regional routes.
  - [ ] Refine model-edge shading and continue individual art review;
    functional pass is not final art review. Keep exact surveyed markers
    for Broad Peak and Manaslu on hold until independently corroborated.
  - [x] Karakoram pilot: preserve the broader range, mark the 3D extent,
    show the dated Baltoro outline on the local map, and verify actual
    offline Android orbit and return to that exact map selection.
  - [x] Mont Blanc pilot: verify the western Alpine section, dated Mer
    de Glace overlay and same-map Back offline; keep the Alps polygon
    and separate summit record, and retest the Karakoram field.
  - [x] Aconcagua pilot: keep the Andes range outline and the separate
    Aconcagua quiz point, show the 2010 Horcones Inferior source shape,
    and verify local map to Godot and Back on the exact Android build.
  - [x] Keep a visible location cue where the exact 3D crop is too small
    on the wider range map. On Android, Andes shows it on the wide map
    only; the local map retains its precise crop and historic ice outline.
  - [x] Rockies pilot: retain the full range, show the dated Athabasca
    Glacier outline in the Columbia Icefield section, and verify Godot
    orbit and same-map Back offline. Andes passed in the same build.
  - [x] High Atlas pilot: use the Toubkal summit and measured contours
    without changing the original peak record. Checked correct Facts
    source, improved opening angle, orbit, and same-map Back on Android.
  - [x] Southern Alps pilot: retain the range and use the historical
    Haupapa outline plus LINZ terrain and lake context. Verify the
    offline map, Godot orbit and same-map Back; High Atlas also passed.
  - [x] Ellsworth pilot: source the Vinson section through REMA, keep
    its separate quiz and the original Antarctica tour, and verify
    all three render/orbit/return loops with Southern Alps on Android.
  - [x] Compare Elbrus's twin contours and summit controls on the exact
    offline Android APK; preserve the western 5,642 m answer, existing map
    point and separate regional view. Recheck orbit and same-map return.
  - [x] Verify Manaslu's three measured local contours, recognizable
    summit view and dated, credited offline photo, with original wider
    relief and nearby Everest / Himalayas routes preserved on Android.
  - [x] Verify Puncak Jaya's measured western summit and distinct dated
    2018/2024 ice outlines in the Atlas and on the offline Android model.
    Switching back restores the same frame; original regional remains.
  - [x] On the offline Android emulator at 320 dp and 200% text, open the Puncak
    focused lesson, switch ice years and return to its same map. The general
    TalkBack and full small-screen review remain open.
  - [x] Kosciuszko: separate the mainland summit from Oceania's Puncak Jaya;
    show measured contours, the mapped Lake Cootapatamba shoreline, 2016
    credited offline photo and real 3D summit-to-lake focus with exact Reset.
    Android verified the original regional terrain and exact local Back.
  - [x] Rainier: preserve the original Volcanoes route and original regional
    mountain terrain. The separate peak adds USGS relief, four contours, two
    historical 1970 glacier outlines and an attributed NPS photo. Android
    proved Emmons focus, Reset, orbit and exact local-map return.
  - [x] Mount Kenya: measured 30 m relief with three distinct selectable summit
    markers, four elevation contour bands and a credited 2008 photograph.
    Android verified all three markers, Reset, orbit and same-map Back.
    The model cannot resolve the narrow rock towers; sharper source data
    and individual art approval are still open. Original regional retained.
  - [x] Mount Stanley: corrected erroneous 4,979 m reference to 5,109 m
    without regrading older question snapshots. Four measured contours,
    all 46 primary January 2022 ice records, credited 2021 photo, actual
    glacier focus, exact Reset, orbit and same-map Back verified on Android.
    Original regional retained. Fine rock detail and art approval remain open.
  - [x] Lossless generated field-scene compaction: 4,700,912 bytes less
    in the exact packaged PCK; all 19 decoded resources unchanged. All 24
    measured-field Android routes orbited and returned, and all 24 opening
    viewport crops matched pixel-for-pixel. Final codec boundary test passes;
    final x86 APK hash is identical to the tested artifact.
  - [x] Mount Hood: source-verified 3,426 m height, four mapped contours,
    two dated glacier outlines, actual recognizable summit and credited photo.
    New compact measured-grid route uses exact USGS source posts; Android
    orbit, glacier focus, Reset and same-map Back verified. Existing mountain
    and volcano regional entries retained. Full individual art review open.
  - [x] Matterhorn: true 2023 aerial texture over exact 10 m posts sampled
    from official 2024 2 m terrain; two summit controls and mapped Hörnli hut.
    Five measured contours, source facts, orbit/Reset and same-map Back
    verified on exact Android build. Opening and hut-focus framing fixed.
  - [x] Matterhorn: replace misleading generalized local national border
    with 254 verified official line segments. Android local map crosses
    the summit correctly; wider map and older maps/render views unchanged.
  - [x] Monte Rosa: measured central massif with 2023 aerial texture, exact
    16 m posts, four contours, 202 official border lines, distinct Dufourspitze
    and Nordend and wide hut context. Two 3D entries, controls, map and return
    verified on offline Android; 12 unchanged view crops exact.
  - [x] Mount Shasta: corrected USGS 4,317 m answer while preserving the old
    skill and prior question answer; 2022 aerial imagery, source contours,
    distinct Shastina control and credited offline photo. Five real Android
    routes verified, eight unchanged view crops exact. Existing regional and
    volcano routes distinct; source texture size preflight added.
  - [x] Mount Whitney: real measured 2D contours and eight public mapped
    trail sections, original source gap preserved; optional 3D trail toggle,
    Portal focus, credited 2020 imagery/photo, exact reset and return verified.
    Six real Android routes passed including original Everest and Baalbek.
  - [x] Improve Whitney summit close-up with independent exact higher-detail
    source field, preserving real wide trail, Portal and prior routes. Six
    Android routes passed again, 12 unchanged crops exact; 320dp/200% source
    labels, controls, orbit and same-map return tested.
  - [ ] Apply the sourced local boundary rule to future cross-border fields.
    Do not invent local lines or pass a generalized border off as precise.
  - [x] Measured-grid compact presentation at 320dp / 200% type: real
    Matterhorn viewport expanded, all four controls and credit fit, label
    clear of marker, orbit and same-map Back passed; 11 normal map/render
    crops unchanged. More device and accessibility checks remain open.
  - [x] Verify the focused Mount Vinson route, three local contours,
    2004 GPS fact, offline orbit and same-map return. Confirm the existing
    regional, range and Antarctica route still renders from its original entry.
  - [x] Drakensberg pilot: preserve range and separate peak, mark one real
    open cliff section and the Sentinel. Android confirmed the map opens
    first, optional credited photo, then 3D orbit and exact section return.
  - [ ] Extend the representative section approach to other ranges;
    review the Karakoram terrain's cutout edges and labels at small sizes.
  - [x] California Sierra Nevada: preserve full generalized mapped outline,
    separate Spanish range and regional route. Reuse exact Whitney 105,625
    post crest grid and imagery with independent range identity, measured
    contours and separate 3D framing. Android private-entry gate regression
    corrected; six real offline routes passed, old peak and Karakoram crops
    unchanged. No duplicate terrain or texture; not a whole-range model.
  - [x] Cascade Range: southern Shasta/Shastina measured section, original
    wide range outline, both summit pins and exact Reset. Same real source
    terrain/texture reused without duplicate assets; separate peak and
    volcano routes preserved. Six offline Android routes checked.
  - [x] Mount Baker: sourced 3,286m summit reference, real September 2017
    aerial image and 3DEP measured elevation contours, named GNIS Sherman
    Crater and actual USGS credited photo. Compare 4 measured relief
    shading strengths, verify exact source-derived texture, 6 actual offline
    Android routes, 320dp/200% type, crater control, Reset and same-map return.
  - [x] Grand Teton: actual broad and finer USGS elevation grids and real
    aligned July 2022 aerial images, official 4,199m source, measured contour
    pairs and named GNIS Middle Teton wider-field control. Offline historical
    photo and 8 real Android routes passed, including Everest/Baalbek and
    320dp/200% type; exact Reset and same-map return.
  - [ ] Audit the remaining summits and range representations. Latest scoped
    baseline: 35 of 641 peak records have focused measured lessons and
    10 of 222 range records have a measured focus. The rest are not signed off.
- [ ] **Rivers/lakes/waterfalls:** highlight actual courses or water-area
  outlines, and use visible grounded water geometry for whole/section
  visits; separate generalized course linework from an exact surveyed route.
- [ ] **Oceans/coasts/polar/deserts:** verify sourced shapes, depths where
  applicable, and clear 3D terrain or an identifiable coastal/polar segment.
- [ ] **Volcanoes:** verify maps and identifiable models and distinguish
  historical eruption data from present activity; avoid a fake cone from
  unresolved bathymetry.
- [ ] **Wonders/cities/featured places:** cover the 197 country portfolios,
  preserve existing studies, add documented models or mapped detail under
  the building exception. Review supplied imagery and source rights.
- [ ] Individual visual queue: good / needs work / not reviewed. Inspect
  framing, source accuracy, marker legibility, colour, sharpness and
  relevance to what is being taught. Exact-render coverage is not an
  Everest-quality approval. Record evidence per site and retest changed
  families on the final revision.
- [ ] Re-run the exact builds and test affected assets visibly in Android.
  Keep hardware performance and accessibility as unverified until tested;
  do not touch a physical phone without authorization.

### Detail controls

- [x] Remove the manual Pacific projection and single-item practice
  buttons everywhere in geography details. Verify map and Facts views
  and the main Practice directory on offline Android. Map projection
  stays automatic (Oceania follows the Pacific projection).

## B. Build study roadmaps first

- [x] Use one themed path per room, with an original background, winding
  native trail and real numbered buttons. Borrow the reference's navigation
  idea, not Candy Crush branding, characters or art. Keep scenery away from
  hit targets; accommodate right-handed use and large font settings.
- [x] Give each room meaningful clusters and level goals. Show the next
  recommended level, distinguish ready/completed/locked states, and let
  users tap a completed level for immediate review.
- [x] **Countries:** small nearby-country clusters form continent chapters.
  Bigger continents get more levels; don't force exactly ten. Each level
  teaches its cluster then lets the learner practice it directly. Keep
  custom study for a selected chunk, region or entire continent separate
  from guided progression. Antarctica remains a polar topic, not a country.
- [x] Countries
- [x] Flags
- [x] Capitals
- [x] World Facts
- [x] Mountains
- [x] Rivers
- [x] Lakes
- [x] Waterfalls
- [x] Oceans & Coasts
- [x] Deserts
- [x] Volcanoes
- [x] Polar Regions
- [x] Wonders & Landmarks
- [x] Challenges, without locking or replacing the separate Daily Puzzle
- [x] Preserve all 47 supported modes and default tab roles. Maintain
  studied-only correct answers, original progress, native storage and
  offline play. Wrong choices may be unfamiliar. Use stable level IDs,
  distinguish first completion from replay rewards, and preserve progress on
  restart. Include an accessible text/list route for the same levels. The
  final signed upgrade remains a separate release test.
Evidence: R3 opened all 14 offline trails and 13 actual first study cards.
Countries completed the full Baltic flow: a 2/3 kept the next level locked,
3/3 unlocked British Isles, and immediate review survived a force-stop.
R7 checked the large-text list/review route and the complete 14-room question
bank. The owner approved the existing trail layout and count; leave them
unchanged. A visible trail does not prove every full session.

- [ ] Exercise the intended New → Study → Practice → Complete → Review loop
  in each room, then test first launch, small screens, large text, Stats,
  regional selection and resume. Retest the familiar Europe and seven-peak
  workflow plus widget and Daily Puzzle on the final app.

## A1. Sourced 2D map follow-through (remaining coverage moves to v3)

- [x] Inventory exact native runtime by visible category: countries and dependencies as polygons; rivers and walls as courses; lakes, islands, deserts, ranges and appropriate coastal water as shapes; peaks and volcanoes as measured contours or mapped summit/crater sections. A building pin is valid. A city or point reference is not a fake boundary.
  Initial observed runtime inventory is in the Dec 22 R13 worklog. It is a
  baseline, not a claim that every catalogue row has geometry.
- [x] Verify actual maps for all three Waterfalls lessons and the Iguazu
  wonder, and for all four playable Volcanoes lessons on the offline Android
  emulator. Catalog-only volcano and heritage points remain separate.
- [x] Replace the historical unlicensed native map input with pinned
  public-domain Natural Earth polygons. See [MAP-PROVENANCE.md](MAP-PROVENANCE.md)
  for the asset boundary and redistribution terms.
- [ ] Record World and Pacific shape coverage separately, including source, stable feature ID, compact/zoomed visibility, and rendered crop evidence. Do not count a box, buffer around a pin, regional renderer record, or duplicate alias as a verified real outline.
- [ ] Preserve original coordinates, feature IDs, clip/camera paths, practice scope, and current 3D entry points. Existing 3D app behavior remains a regression gate; new bespoke 3D visuals, more seven-place country portfolios, and art sign-off are separate follow-up work.
- [ ] Resolve redistribution terms for shipped content before publishing. Missing outlines may be deferred to v3; disclose the current point-only classes and do not call them complete.

## C. Final CI, signing and GitHub delivery

- [ ] Review the production source and diff. Keep intermediate models,
  captured QA frames, personal data and signing material out of Git.
  Validate data rights/attribution, catalog identity, route/section
  alignment and the no-network-permission offline contract.
- [ ] Run Gradle unit tests, lint, legacy tests and build, offline Android
  suites, visual walkthroughs, exact signed upgrade and local package
  checks. Record actual results for nontrivial performance, TalkBack and
  retention; device-only and day-seven requirements cannot pass by proxy.
- [ ] Push a normal verified review-branch commit to GitHub, run native and
  legacy CI on that exact SHA, and record actual run outcomes. No force
  push, change to immutable v1, or new public release without user approval.
- [ ] Verify the final existing-key ARM64 signed APK, actual size below the
  owner ceiling of **300,000,000 bytes**, one ABI, hash, manifests and
  payload match. Build into a fresh output directory; inspect for large
  unreferenced incremental ZIP slots. Publish only the final approved APK as a GitHub release asset, then verify the download checksum again. No Desktop delivery.
- [ ] Report the exact result, tests and any real remaining gaps. Do not call deferred v3 work or untested physical-device checks done.
