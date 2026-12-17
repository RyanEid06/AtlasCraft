# AtlasCraft Hybrid: design and verification notes

The approved ten-screen prototype is the visual reference. Its sample names,
scores and progress are not app data. Compose uses the real offline catalog and
the unchanged practice, persistence and expedition engines.

## Design choices and evidence

- **Discovery without extra tabs.** Atlas keeps the map first and adds searchable
  layers, map-region cues and a real 3D expedition directory. Practice keeps
  visible subject groups and a search across all ordinary modes; advanced round
  options move behind one labeled disclosure. We use [Cockburn, Gutwin &
  Greenberg’s menu studies](https://ir.canterbury.ac.nz/items/fd5ec0a7-03bf-4b08-a1a9-ba211be3d837)
  as rationale for reducing visual search, not as evidence that this particular
  menu is faster. Verify with first-use discovery tasks and back/return checks.
- **Keep named lookup separate from exploring.** The map stays the primary Atlas
  view, while the searchable list labels both category and region and offers another way to find a known place or
  select a crowded pin. In [Goh, Lee and Razikin’s 180-participant mobile
  comparison](https://doi.org/10.1002/asi.23566), the list was fastest for their
  location-search and browsing tasks. This supports offering both routes,
  not a claim that AtlasCraft users are faster.
- **Learn, recall, then revisit.** Continue opens real guided learning or resumes
  the current round; the featured puzzle remains separate from optional
  practice. Feedback gives an actual result and expected answer, not color
  alone. Reviewing misses is available from results. Retrieval practice and
  post-test feedback have helped retention in controlled studies
  ([Roediger & Karpicke, 2006](https://pubmed.ncbi.nlm.nih.gov/16507066/);
  [Butler, Karpicke & Roediger, 2008](https://pubmed.ncbi.nlm.nih.gov/18605878/)).
  Those experiments do not establish AtlasCraft-specific learning gains.
- **Scale the layout, not the text down.** Home, Practice and score cards use
  fewer columns when space or font size demands it. The bottom navigation uses two rows when necessary to keep full destination labels without shrinking them. Calendar coloring is an
  overview; the previous-day, next-day and date-picker actions give the same
  information in text with larger targets. Use the [Compose 48 dp target
  guidance](https://developer.android.com/develop/ui/compose/accessibility/api-defaults),
  test [Android’s 200% setting](https://developer.android.com/about/versions/14/features#non-linear-font-scaling),
  and use [WCAG 2.2’s contrast criterion](https://www.w3.org/TR/WCAG22/#contrast-minimum)
  as a design target rather than claiming formal WCAG conformance.
- **Keep the approved palette readable.** The original gold accent stays on
  a decorative marker. Small hero text is lighter gold because the original
  pairing measured only 3.69:1. Run
  `node native/tools/audit-hybrid-contrast.mjs` against the current Kotlin
  theme. It checks defined token pairs, not rendered text or TalkBack.

## Device release gates

1. Compare all ten native screen families to the original prototype; capture
   Daily Learning and country rows before/after. Check 320 dp and a larger
   viewport, 100% and 200% font, both themes, landscape, insets, keyboard, and
   long labels. Check control names and announceable state in TalkBack.
2. Try four first-use tasks: resume a quiz, find a named feature, switch to a
   river/range layer, and find review for a completed round. Record observed
   taps/passes, not invented participant metrics.
3. Prove upgrade without uninstalling, backup/restore, offline start, progress
   and pause, the real widget and notification handling, and the complete
   practice catalog. Keep normal and legacy signing identities protected.
4. Require unchanged renderer and catalog inputs, then verify actual Android
   launches, movement and return for all 11 authored scenes and sample regional
   terrain. Check real pin and guide entry, re-entry, background/resume and
   host restoration. A desktop replay, a compile, or an equal file hash alone
   is not an Android runtime pass.
