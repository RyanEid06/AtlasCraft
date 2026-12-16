# Expedition renderer integration

This optional module keeps Godot in a private Android process. Pass the stable feature ID, not an arbitrary pack path or URL. The learning engine, widget, Room, notifications, and backup stay in the Android host. The renderer returns without writing learning progress; an embedded route never starts the separate pilot quiz.

The regular app can build without the renderer. For expedition builds, point `ATLAS_GODOT_4_8` at the verified Godot 4.8 editor, set `-PatlasExpedition=true`, and select `-PatlasExpeditionAbi=x86_64` for emulator QA or `arm64-v8a` for the phone build. The Android host uses SDK 36, Build Tools 36.0.0, and the pinned Godot library. The CI script verifies the downloaded engine and Android runtime before using them.

The Android atlas reveals pins as the map zooms in. Every catalog country has at least one sourced map visit; the eleven authored 3D scenes cover selected destinations, not all the reference pins. Terrain is generalized and heights are sometimes exaggerated. Snow, mist, blowing sand and river shimmer are short illustrative effects, not current conditions or hazard alerts. Android's disabled animator setting skips these effects and the extended flight.

The asset pack is generated; do not commit cached imports, PCKs, AARs, APKs, or screenshot output. See game/SOURCES.md for terrain, map data and model attribution. Godot release/source: https://github.com/godotengine/godot/tree/4.8-stable ; engine license and third-party notices: https://docs.godotengine.org/en/4.8/about/complying_with_licenses.html

### Rebuild the regional reference assets

The embedded terrain is an offline coarse regional view, not a site survey,
landmark model, weather forecast, or authoritative border. Eleven featured
expeditions are separate from this fallback. The three named Dubai towers are
scaled to documented heights; the surrounding blocks are illustrative.

Download NOAA ETOPO 2022 60 arc-second NetCDF at
`https://oceanwatch.pifsc.noaa.gov/erddap/griddap/ETOPO_2022_v1_60s.nc`.
Use the index query `?z[start:15:stop][0:15:21599]`, with `start=1350*n` and
`stop=start+1335` for bands 0–7. URL-encode brackets and save each band as
`etopo-z-N.nc`. Download the [Holocene GVP WFS](https://volcano.si.edu/database/webservices.cfm)
GeoJSON separately. From the repo root, with Python NumPy and SciPy installed:

```sh
python3 native/tools/pack-world-relief.py /path/to/noaa-bands native/expedition/game/regional-etopo.bin
npm ci
node native/tools/pack-volcano-reference.mjs /path/to/holocene-wfs.geojson
node native/tools/pack-regional-sites.mjs
node native/tools/audit-catalog.mjs
```

The packed terrain SHA-256 is `f5105185e394781c0760e8cc44f6da313e1d572d88112f68a19af6501039df5d`.
The factual volcano overlay is reference-only at closer zoom; it does not replace
the featured quiz bank or imply a volcano's current activity.
