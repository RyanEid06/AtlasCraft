# AtlasCraft v2: 2D coverage and quality gate

Decision (Dec 22): finish missing 2D and replace weak old 2D before calling public v2 complete. A private test APK can be delivered earlier, but its remaining gaps must be named. Post-v2 3D art is a separate task; preserve the existing interactive scenes.

## What counts

- Check the canonical item in the running app, not just a source row. Do not count aliases twice or count a close-up as a world outline.
- Match the geometry to the subject: a coastline/boundary for an area, a trace for a river or wall, real topographic contours for a peak, a mapped site or footprint for a landmark. A pin, generic circle, or a broad country outline is not a local site's geometry.
- Assess existing outlines at the intended study zoom and in the applicable projections. Flag an overly coarse silhouette, broken/disconnected geometry, misplaced marker, inappropriate broad frame, or missing context. A valid geometry file alone is not a visual pass.
- Keep truthful distinctions: country/region outline, site boundary, building footprint, local representative section, and specific protected-area core are not interchangeable. A city quiz can legitimately use a pin to ask location, but its pin alone does not count as a finished 2D visit.
- Accept only auditable source data with redistribution terms, matching stable IDs, and the required on-map or directly reachable credits. Use real offline Android captures for representative and risky cases. Never substitute fake footprints to meet a count.

## Audit order and delivery

1. Run the existing source audit plus the actual packaged atlas inventory. Classify every canonical item as keep, review old 2D, or missing at the intended layer. Report lesson items separately from reference-only records; both stay in the inventory.
2. Prioritize playable study/roadmap targets and glaring old defaults. For local landmarks start with qualified sites that already have good evidence (e.g. Baalbek). Then work through all remaining subjects and reference layers, not just one continent.
3. Integrate verified fixes in source-labeled batches, keep the IDs/routes, and compare the new screenshots to the old ones. Track unresolved source or rendering gaps per item instead of hiding them.
4. Complete the offline and compact-screen regression, signed ARM64 verification (under 300 MB), and hosted CI. Report exact scope on every APK.

## Baseline evidence

The current source audit verifies all 197 national shapes on the World chart and 14 on the Pacific chart, and reports real raw traces for the existing river, lake, island, range, bay, desert, sea and similar path datasets. Those counts are not a claim about the quality of every old path. Local overlays currently include 32 independently indexed sourced geometry rows (33 IDs), four waterfall outlines including Iguazu, three separately sourced volcanic-rim rows, 73 OSM heritage boundaries and 15 English core areas. These overlap the raw catalogs, and are not sums of complete canonical items. The per-category runtime report and the quality/gap ledger take priority over raw source counts.

## First mapped-landmark candidate: Baalbek

- [UNESCO's adopted Baalbek record](https://whc.unesco.org/en/list/294/maps/) separately identifies the sanctuary, Mercury temple, and Roman quarry. It lists 15.11 ha, 1.61 ha, and 0.63 ha respectively. Its map is a scope reference, not the distributable geometry source used here.
- The [OSM ruins relation](https://www.openstreetmap.org/relation/3310874) version 16 contains eight outer ways that stitch into one closed 51-vertex ring (approximately 13.39 ha in a local planar check). This qualifies for review as a mapped sanctuary extent, not the official UNESCO boundary.
- Do not bundle the mapped quarry as the inscribed component: the OSM quarry way covers approximately 3.92 ha, and no independently qualified Mercury outline is currently in the staged source. Keep both as distinct gaps rather than treating the sanctuary ring as the whole property. Keep the Baalbek 3D pillars and original launch IDs unchanged.

## First canonical ledger (exact offline Android package)

The installed runtime emitted 6,061 distinct feature IDs. The 197 National Map outlines are a separate inventory. Outcomes are structural triage, not a visual pass:

| Structural class | Count |
| --- | ---: |
| Existing vector outline, review quality | 1,616 |
| Existing vector first flagged as possibly coarse | 146 |
| Sourced local/qualified outline, review visually | 129 |
| Local detail only, not a two-chart outline | 23 |
| Point only, no local geometry | 4,147 |

The 4,147 point-only entries are 1,140 cities, 29 landmarks, 577 mountain peaks, 1,204 volcano reference entries, 16 wonders, and 1,181 World Heritage entries. A pin can still be the correct quiz target, particularly in city identification; it does not qualify as a mapped visit. The first coarse-outline screen flagged 65 islands, 22 lakes, 22 rivers, 12 ranges, 11 territories, 6 deserts, 3 peninsulas/capes, 2 seas, 2 bays and 1 strait/channel. These are review candidates, not 146 confirmed defects.

Primary order: fix high-impact visit gaps (starting with the qualified Baalbek sanctuary), then the older outlined study-room examples that fail the visual check, then the remaining point-only items including reference records. Do not call the test APK complete 2D coverage.

## Sourced landmark updates

- Baalbek's mapped sanctuary is now integrated for both existing entry IDs. Actual offline Android proof showed its local outlined map and the recorded scope in Facts. Neither the quarry nor the Mercury component is claimed complete.
- The Machu Picchu Wonder uses the [mapped citadel](https://www.openstreetmap.org/way/157376572), OSM closed way version 34 (103 vertices, ODbL). Its old pin and lesson ID are retained. The separate [UNESCO Historic Sanctuary](https://whc.unesco.org/en/list/274/) is a wider property and does not inherit the citadel footprint. Packaged Android tests verified both the new overlay and the unchanged wider entry.
- The baseline class counts above are historical. Run the packaged inventory again before reporting a new total.

### Next source review: Petra (not packaged)

Both the Wonder and World Heritage Petra entries are point-only in the baseline. [UNESCO's adopted map](https://whc.unesco.org/en/list/326/maps/) identifies a 26,171 ha property. [OSM way 424506592](https://www.openstreetmap.org/way/424506592), version 12, is a closed local approximation tagged with Petra's WHC ID 326 and Wikidata ID Q5788. Its 45 distinct vertices enclose about 26,861 ha (about 2.6% more than UNESCO's published extent). Source response SHA-256: `4681EB4A5A2337B770D70C2067004E8D01EBFB20A3C34C11F96BE956B8A02C80`. Compare with the adopted map and validate both existing anchors before using the ring. If accepted, label it as the mapped park boundary, never the official UNESCO polygon. A non-redistributed numerical check against the adopted reference coordinate table found approximately 97% grid overlap at 100 m resolution, before a datum correction. A ±200 m sensitivity test kept overlap about 94–97%; this supports a park-scale approximation, not boundary precision. The existing map pins share the World anchor; preserve the separate rounded Pacific anchors and stable IDs.

OSM's [Treasury way](https://www.openstreetmap.org/way/488848937) is a four-vertex footprint; it does not establish the shape of the rock-cut rooms. Do not use it as an outline of all Petra or as the basis of an exact 3D replica.

## Verified follow-up inventory

The exact installed R8 Android inventory still contains 6,061 canonical features. The sanctuary and citadel changes moved three IDs from point-only to sourced (Baalbek's two distinct launch entries share physical geometry). Current counts: 4,144 point-only, 1,616 existing vector rows under visual review, 146 potentially coarse, 132 sourced outline rows under visual review, and 23 local-only. This is structural coverage, not a blanket quality pass.
