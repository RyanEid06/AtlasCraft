# AtlasCraft for Android

The native debug app uses `com.ryaneid.atlascraft.nativev2` so it can be installed alongside the legacy app. Open this directory in Android Studio or run the existing Gradle wrapper from the repository root with JDK 21 and the installed Android SDK 36 and Build Tools 36.

```powershell
.\android\gradlew.bat -p native :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

The app packages its country catalog at build time. To regenerate it with the audited HTML reference:

```powershell
node native/tools/import-countries.mjs 'C:/path/to/country-trainer.html'
```

The HTML supplies the 197-country roster, names, regions and aliases. The existing AtlasCraft country data supplies capitals and legacy facts for 195 entries. Taiwan uses Taipei and the Kosovo entry uses the English name Pristina. Kosovo uses the app-level ID `XK`. [Taiwan Tourism Administration](https://eng.taiwan.net.tw/m1.aspx?sNo=0002090), [Kosovo Official Gazette](https://gzk.rks-gov.net/ActDetail.aspx?ActID=16506&langid=2).

The Phase 1 smoke script tests a fresh install in airplane mode on the existing `steadfast-qa-api37` AVD. Use a disposable emulator session and supply its verified ADB serial. The script enables airplane mode on that session and installs the native app and test APK.
