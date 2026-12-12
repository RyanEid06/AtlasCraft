# AtlasCraft for Android

The native debug app uses `com.ryaneid.atlascraft.nativev2` so it can be installed alongside the legacy app. Open this directory in Android Studio or run the existing Gradle wrapper from the repository root with JDK 21 and the installed Android SDK 36 and Build Tools 36.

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

Antarctica appears on the World map and under Atlas → Geography → Polar regions. It is outside the 197-country quiz roster. The geography directory includes mapped rivers, and Practice offers a river location quiz. The river paths are generalized and carry no measured lengths or longest-river rankings.

Profile exports and restores a checksummed AtlasCraft JSON backup through Android’s document picker. Restore previews the profile and round counts before replacing the local data. The previous Capacitor app has a separate package and its SQLite exports use a different format.

The native CI workflow builds the debug APK and instrumentation APK and runs the native JVM tests and Android lint. The side-by-side development APK uses debug signing. Production signing and the original HTML map’s redistribution provenance are release decisions.
