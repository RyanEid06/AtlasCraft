# AtlasCraft for Android

AtlasCraft 2.0 uses `com.ryaneid.atlascraft.nativev2` so it can be installed alongside the legacy app. Open this directory in Android Studio or run the existing Gradle wrapper from the repository root with JDK 21 and the installed Android SDK 36 and Build Tools 36.

```powershell
.\android\gradlew.bat -p native :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

The app packages its country catalog and projected map geometry at build time. To regenerate them from the audited HTML reference:

```powershell
node native/tools/import-countries.mjs 'C:/path/to/country-trainer.html'
```

The HTML supplies the 197-country roster, names, regions and aliases. The existing AtlasCraft country data supplies capitals and legacy facts for 195 entries. Taiwan uses Taipei and the Kosovo entry uses the English name Pristina. Kosovo uses the app-level ID `XK`. [Taiwan Tourism Administration](https://eng.taiwan.net.tw/m1.aspx?sNo=0002090), [Kosovo Official Gazette](https://gzk.rks-gov.net/ActDetail.aspx?ActID=16506&langid=2).

The map import retains both projected path sets, draw order, marker coordinates and the 28 reference frames. The reusable native renderer consumes these assets directly. `native/tools/reference-hits.mjs` regenerates the independent browser hit-test fixtures from the same HTML with an existing Chromium executable and Playwright installation, specified by `CHROMIUM_EXECUTABLE` and `PLAYWRIGHT_MODULE`.

The Phase 1 smoke script tests a fresh install in airplane mode on the existing `steadfast-qa-api37` AVD. Use a disposable emulator session and supply its verified ADB serial. The script enables airplane mode on that session and installs the native app and test APK.

`geography-sources.json` records the URLs and SHA-256 digests for the offline country statistics and projected geography layers. To regenerate these assets, save the pinned input files together and pass the directory to `node native/tools/import-geography.mjs`. The importer checks nine geographically referenced city locations and all 14 paired Oceania map controls.

Country details use Unicode CLDR 48 language classifications and currencies in use on January 1, 2025, plus geographic time zone identifiers from IANA tzdb 2025b. `geography-NOTICE.txt` and the Unicode license ship with those assets.

Antarctica appears on the World map and under Atlas → More → Polar regions. The country quiz roster stays at 197. The directory groups audited segments for the same geographic entity while keeping both projected shapes. The six-river learning collection uses rounded lengths from the 2024 World Factbook and keeps those reference values separate from generalized map paths. [World Factbook 2024 archive](https://www.thefactbook.org/fields/major-rivers-by-length-in-km/2024?order=az)

The curated directory also includes the 14 classic eight-thousanders and 21 wonders in three named collections. Summit position and reference elevation follow the linked summit table. The three wonders collections stay separate. Large sites use representative map markers, including a marker at the traditional Babylon site for the uncertain Hanging Gardens. Rebuild the bundled curriculum with `node native/tools/import-curriculum.mjs`. [UIAA](https://www.theuiaa.org/uiaa-position-on-8000m-peaks/) [Summit data](https://8000ers.com/cms/en/8000ers-mainmenu-205.html) [New Seven Wonders](https://world.new7wonders.com/lisbon-on-07-07-2007/) [New7Wonders of Nature](https://nature.new7wonders.com/wonders/) [Ancient Wonders](https://education.nationalgeographic.org/resource/seven-wonders-ancient-world/)

Progress → Preferences exports and restores a checksummed backup through Android’s document picker. Large exports use compressed JSON in the backup document. AtlasCraft accepts original backups and checks the payload before replacing local data. The previous Capacitor app has a separate package and its SQLite exports use a different format.

All learning and atlas data ships with the app. Android notifications use a local WorkManager job and the widget derives activity from the same Room records as Progress.

The native CI workflow builds the debug APK and instrumentation APK and runs the native JVM tests and Android lint. Its debug signer differs from the local development signer. See [verification and APK delivery](VERIFICATION.md) for the upgrade boundary and public release gates.

## Curated volcanoes and waterfalls

The offline Atlas now has two small starter collections and dedicated map-identification modes. These are curated examples, not a complete global inventory. They use the same World and Pacific projections and original map renderer; no background geography or flag assets are replaced. The project stores source URLs and factual reference points, not third-party pictures, descriptions or map tiles.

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
