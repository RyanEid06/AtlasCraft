# Native base map provenance

The Android World and Pacific background polygons are generated from Natural Earth vector v5.1.2. The previous Country Trainer HTML paths had no identified redistribution terms and are not inputs to the current base map. This is a source change, not permission to distribute unrelated third-party assets.

| Packaged content | Source |
| --- | --- |
| World and Pacific country and non-roster context polygons | Natural Earth 1:50m Admin-0 Countries, pinned v5.1.2 tag |
| Marker coordinates | Natural Earth 1:50m Populated Places Simple (eligible capital on main component) or a deterministic interior point of the licensed country geometry. The Kiribati marker uses a Tarawa-area component. |
| World Antarctica context and physical overlays | Existing separately pinned sources in geography-sources.json; not copied from Country Trainer HTML |
| 197 country, 14 Pacific and 28 frame identities | Existing app roster and scope contract. Frame rectangles recomputed from the licensed projected geometry. |

Natural Earth [terms](https://www.naturalearthdata.com/about/terms-of-use/) permit modification and electronic dissemination, with no required credit. The bundled notice gives optional credit. Natural Earth's [disputed-boundary policy](https://www.naturalearthdata.com/about/disputed-boundaries-policy/) is de facto; boundary depiction and quiz scope are not a claim about sovereignty. The exact source URLs, SHA-256 digests, project parameters, and model treatment are bundled in reference-map-provenance.json.

## Reproduce and verify

From the repository root, use the installed Node toolchain and pinned dependencies:

    node native/tools/import-reference-map.mjs native/build/geography-sources
    node native/tools/reference-hits.mjs
    node native/tools/audit-catalog.mjs

The first command refuses inputs not matching the pinned digests. To regenerate into a staging directory, pass a second output-directory argument. The second command uses an installed Chrome executable (set CHROMIUM_EXECUTABLE if it isn't at the default Windows path); it regenerates an independent browser SVG hit fixture from the new map, not from the native hit implementation or the old HTML. Override the map and fixture paths via the first two arguments if needed. The catalog audit verifies source pins, packed map digest, schemas, projections, roster and marker counts.

- Both maps use Natural Earth 1, explicit central meridians 0 and 165E, and antimeridian clipping with the viewport as final clip. This matches the existing overlay projection, including points and routes with stable 3D IDs.
- Existing 2D overlay importer reproduced geography.json and Antarctica geometry byte-for-byte in scratch with the new base. All 5,008 verified overlay positions with direct source coordinates matched to within one-decimal rounding. A separate browser run matched 197 World and 14 Pacific selection targets. Android interactions and device performance are separate tests.
- Both North America initial scopes include the mainland Alaska component; far-side Aleutian fragments remain selectable by the World map without expanding those regional crops across the antimeridian. World and Pacific retain all 47 and 11 previous marker IDs. Solomon Islands uses an explicit force-marker override without changing its physically measured projected area. Tuvalu retains its separate marker alongside the licensed polygon. The pinned Tarawa populated-place point lies just outside the coarse Kiribati outline, so the marker uses an interior point on the nearest licensed geometry component. The Kiribati outline, area, and both scope crops are unchanged by that marker choice.
- The old HTML importer can still reproduce the separate country roster, not the base map. The legacy web map imports the separate world-atlas dependency rather than the old native JSON. Historical commits, older personal APKs, and untracked user collateral are not altered by this change.

Before public release, verify the exact signed APK contains these reviewed assets, not merely this working tree. Record the owner rights decision, audit everything else packaged or redistributed, and finish signed-device acceptance. Old artifacts must not be included in release collateral.

## December 21, 2026: signed review package

The extracted files match the checked-in reviewed assets: `reference-map.json` SHA-256 `ace8b699fa4f9a85207eca82af759580c651c7db8decb1272db64772cab97543` and `reference-map-provenance.json` SHA-256 `10b17c0b7a1ab3553aaf67859c010201dee943dcfcdd2c14c223491df4c5f727`. The [upstream terms](https://www.naturalearthdata.com/about/terms-of-use/) describe the Natural Earth raster and vector data as public domain and explicitly permit modification and electronic distribution. This clears the provenance question for the replacement base polygons and their marker inputs, not for unrelated visual assets or historical copies of the Country Trainer HTML.
