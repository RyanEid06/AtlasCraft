# AtlasCraft for Android

AtlasCraft 2.3.1 Hybrid uses `com.ryaneid.atlascraft.nativev2` so it can be installed alongside the legacy app. Open this directory in Android Studio or run the existing Gradle wrapper from the repository root with JDK 21 and the installed Android SDK 36 and Build Tools 36.

```powershell
.\android\gradlew.bat -p native :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

## Hybrid navigation

- **Home** resumes learning and keeps the featured Daily Puzzle separate from optional practice.
- **Atlas** has a map and searchable country and feature results. Use the map region control to change scope and **Map layers** for collections, **Geography directory** for the full catalog, or **3D expeditions** for authored scenes. Geography details and existing country guides still open the original renderer; mapped reference points may instead open regional terrain.
- **Practice** keeps all 42 ordinary modes, with subject filters, saved sets, and paused rounds. **Progress** keeps mastery, review, preferences and backup/restore.
- For UI QA, check day and night themes, portrait and landscape, and a compact display at 200% system font size. Follow the [Hybrid design and validation notes](HYBRID-UX-NOTES.md) for the distinction between source checks, desktop rendering, and Android interaction.

The app bundles a separate country roster and Natural Earth base map. To reproduce the roster from the pinned owner-supplied HTML reference (not its geometry):

```powershell
node native/tools/import-countries.mjs 'C:/path/to/country-trainer.html'
```

The HTML supplies the 197-country roster, names, regions and aliases. The existing AtlasCraft country data supplies capitals and legacy facts for 195 entries. Taiwan uses Taipei and the Kosovo entry uses the English name Pristina. Kosovo uses the app-level ID `XK`. [Taiwan Tourism Administration](https://eng.taiwan.net.tw/m1.aspx?sNo=0002090), [Kosovo Official Gazette](https://gzk.rks-gov.net/ActDetail.aspx?ActID=16506&langid=2).

The World and Pacific base polygons and markers come from separately pinned Natural Earth vector v5.1.2 source files. `node native/tools/import-reference-map.mjs native/build/geography-sources` regenerates both projections and their 28 scope frames; `node native/tools/reference-hits.mjs` regenerates the independent installed-Chrome hit fixtures. See [native map provenance](MAP-PROVENANCE.md) for source hashes, boundary conventions, and verification limits.

The Phase 1 smoke script tests a fresh install in airplane mode on the existing `steadfast-qa-api37` AVD. Use a disposable emulator session and supply its verified ADB serial. The script enables airplane mode on that session and installs the native app and test APK.

`geography-sources.json` records the URLs and SHA-256 digests for the offline country statistics and projected geography layers. To regenerate these assets, save the pinned input files together and pass the directory to `node native/tools/import-geography.mjs`. The importer checks nine geographically referenced city locations and all 14 paired Oceania map controls.

Country details use Unicode CLDR 48 language classifications and currencies in use on January 1, 2025, plus geographic time zone identifiers from IANA tzdb 2025b. `geography-NOTICE.txt` and the Unicode license ship with those assets.

Antarctica appears on the World map and in Atlas > Geography directory > Polar regions. The country quiz roster stays at 197. The directory groups audited segments for the same geographic entity while keeping both projected shapes. The six-river learning collection uses rounded lengths from the 2024 World Factbook and keeps those reference values separate from generalized map paths. [World Factbook 2024 archive](https://www.thefactbook.org/fields/major-rivers-by-length-in-km/2024?order=az)

The curated directory also includes the 14 classic eight-thousanders and 21 wonders in three named collections. Summit position and reference elevation follow the linked summit table. The three wonders collections stay separate. Large sites use representative map markers, including a marker at the traditional Babylon site for the uncertain Hanging Gardens. Rebuild the bundled curriculum with `node native/tools/import-curriculum.mjs`. [UIAA](https://www.theuiaa.org/uiaa-position-on-8000m-peaks/) [Summit data](https://8000ers.com/cms/en/8000ers-mainmenu-205.html) [New Seven Wonders](https://world.new7wonders.com/lisbon-on-07-07-2007/) [New7Wonders of Nature](https://nature.new7wonders.com/wonders/) [Ancient Wonders](https://education.nationalgeographic.org/resource/seven-wonders-ancient-world/)

Progress → Preferences exports and restores a checksummed backup through Android’s document picker. Large exports use compressed JSON in the backup document. AtlasCraft accepts original backups and checks the payload before replacing local data. The previous Capacitor app has a separate package and its SQLite exports use a different format.

All learning and atlas data ships with the app. Android notifications use a local WorkManager job and the widget derives activity from the same Room records as Progress.

Native CI runs catalog integrity checks, native JVM tests, Android lint, debug and unsigned release builds, and a dedicated offline emulator verification step. CI debug certificates are not authorized release signing identities. See [verification and APK delivery](VERIFICATION.md) for the upgrade boundary and public release gates.

## Curated volcanoes and waterfalls

The dedicated map-identification modes use curated examples. The Atlas also includes the 1,209 entries in the Smithsonian Holocene volcano snapshot: four featured examples and 1,205 catalog-only points revealed at closer zoom. Historical evidence and the last listed eruption are not live activity alerts; a missing year is not a dormant or extinct classification. They use the same World and Pacific projections and original map renderer; no background geography or flag assets are replaced. The project stores source URLs and factual reference points, not third-party pictures, descriptions or map tiles.

| Feature | Reference |
|---|---|
| Vesuvius | [Smithsonian Global Volcanism Program, 211020](https://volcano.si.edu/volcano.cfm?vn=211020) |
| Kīlauea | [Smithsonian Global Volcanism Program, 332010](https://volcano.si.edu/volcano.cfm?vn=332010) |
| Mount St. Helens | [Smithsonian Global Volcanism Program, 321050](https://volcano.si.edu/volcano.cfm?vn=321050) |
| Niagara Falls | [Canadian Geographical Names Database, FDOSE](https://geonames.nrcan.gc.ca/search-place-names/unique?id=FDOSE) |
| Yosemite Falls | [U.S. Geological Survey GNIS, 252230](https://edits.nationalmap.gov/apps/gaz-domestic/public/summary/252230) |
| Mosi-oa-Tunya / Victoria Falls | [UNESCO World Heritage property reference point](https://whc.unesco.org/en/list/509/maps) |

Run `node native/tools/import-curriculum.mjs` from the repository root to reproduce the asset. Existing Iguazu and Mount Fuji records are not duplicated to populate these categories.

## Alternate answers for typed capitals

The offline `alternate-capitals.json` supplements the canonical country catalog. In Type All Capitals, South Africa accepts Pretoria (administrative), Cape Town (legislative), or Bloemfontein (judicial) for a single country answer. Other modes keep the existing canonical map and multiple-choice labels. [Source: South African Government](https://www.gov.za/about-sa/south-africa-glance).


## Native 2.1 implementation and verification

- Version 2.1 (code 4), `com.ryaneid.atlascraft.nativev2`, min SDK 24, target SDK 36. The native app uses Compose, Room, DataStore, WorkManager and Glance. Package, flag and background-map assets are unchanged. The original browser/Capacitor project remains separate.
- Rivers use the bundled Natural Earth v5.1.2 generalized line segments, grouped by stable feature ID. The Atlas River directory has a linked map and list, with a stronger selected stroke and a fit action. River-find practice displays candidate courses in the same color until the answer is submitted. Regional framing reuses the approved projections and fits outlying member anchors. Europe shows the European part of Russia in the regional frame; the World view shows its broader outline. Fixed-set practice frames the country targets and their bundled polygons; dispersed sets can need nearly a world view.
- The bundled roster is a study convention, not a statement of universal recognition. Antarctica is not counted. Country area is 2023 **land area**, and population is a 2023 estimate; both are pinned World Bank indicators where available. Density divides those two values and is unavailable without both. Mapped neighbors share an edge under the bundled Natural Earth boundaries, within the 197-entry roster. They are not maritime borders or an exhaustive statement about external territories, very short or disputed borders.
- `capital-roles.json` documents sourced roles for selected cases. Typed capital practice accepts reviewed recognized alternatives and spellings, including all three South African capitals and Lobamba for Eswatini. The Hague is a seat of government in the Atlas notes, not an alternate typed capital; Colombo is identified as the commercial capital, not a normal capital answer. The app distinguishes Bern's federal-city role and Sucre's constitutional role. The full country-by-country factual and multiple-capital review is not complete. `node native/tools/audit-catalog.mjs` checks bundled integrity, not political, factual or license clearance.
- Schema 8 adds nullable question mode to skill evidence. Older evidence is not rewritten; where possible the notebook displays the historical round mode and original submitted value. The independent-recall metrics ignore unknown modes, assisted answers and omissions. Recognition alone does not populate the mastery map's Familiar or Mastered tiers. Each skill uses its existing review interval, due date and known independent recall. Overall is the lowest of location, flag and capital. The current insights view processes up to 25,000 recent eligible records.
- The notebook groups recorded mistakes, identifies actual paired confusions when a wrong value resolves uniquely, and prioritizes overdue recurring errors. Recovery requires successful independent recall on two distinct subsequent local dates. Learning path progress is derived from that retained evidence; the Middle East is an explicit study grouping, not another continent. Retention shows the first observed eligible recall per skill within a 7-, 30- or 90-day horizon window (respectively +2, +6, +14 days) measured against the preceding independent correct recall, for observations in the last 365 local days. It reports the evidence count, excludes same-day retries, and withholds percentages under three samples.
- Comparison uses one consistent statistics snapshot and existing flags, map and links. Android pronunciation is optional, respects the app's audio setting, and only speaks through a verified installed non-network English voice. Pronunciation is an English approximation, not necessarily a local-language reading.
- Backups retain the supported JSON/compressed envelopes, now reporting export date, schema and counts when present. The optional daily worker uses a persisted grant to the user-selected folder; it validates a staged file before renaming, and retains five owned successful backups where deletion is supported. Actual timing depends on Android and the storage provider. Earlier files may lack an export date. Never mistake checksums for encryption. The preferences restore journal remains available after interruption.
- Native CI verifies debug and unsigned release builds, then runs airplane-mode instrumentation in the same runner against those artifacts. `native/tools/verify-emulator.sh` is scoped to the disposable CI AVD. Release signing happens outside CI with an authorized permanent key. Do not commit a keystore, password or backup. The legacy Android Actions artifact is a debug build for the older wrapper, not the native APK.

### Release signer and recovery

The owner-approved permanent Android signer has public certificate SHA-256
`4ce7d1c7ac7e6f708f7771f0b80d3946cf71a344735ff1775403d458cb29efcc`.
CI does not have the private key. Use the same key for future local release signing. The Windows signing password and recovery copy are held outside this repository; no secrets are checked into source. Make an independently stored encrypted recovery keystore using the local recovery helper, and keep its passphrase separately.

The former debug APKs use different certificates. Before switching signers, export an AtlasCraft native backup and verify the file; keep the old installation until you have done so. Android will not allow a direct update from the old debug signer to the permanent signer. Test restore in a disposable environment before relying on it.

### Map responsiveness and accessibility

Android map paths are prepared off the main thread and shared between routes that use the same projection. Drawing skips polygons and river traces outside the current viewport, with padding for their outlines and marker hits. The original map geometry and answer keys still govern taps. Country map questions have a searchable non-map answer list that uses the same scope and scorer. Typed country, capital and numeric questions expose a keyboard Done action.

The quiz clock refreshes only its own text at one-second display boundaries. Timed rounds still expire at the original 60-second elapsed limit.

### Focused geography

Mountain ranges and mountain peaks have separate Atlas categories. The 222 bundled Natural Earth range outlines are generalized extents, not trail maps or claims of precise boundaries. The Mountain Ranges view supports map selection and brings the chosen range into focus; Find a Mountain Range uses authentic nearby candidate outlines without revealing the answer. A selected river, range, lake, peak, or other feature opens its own map first; the map fits its real projected shape or a representative point when no polygon exists. A full-world control and separate facts view remain available. Scored map questions can open a larger view without changing the answer set or skipping scoring.

While typing in Atlas or a geography collection, AtlasCraft puts matching list results first and keeps the map out of the way. Clearing the search returns to map-first browsing.
