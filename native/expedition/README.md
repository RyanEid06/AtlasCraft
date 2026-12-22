# Expedition renderer integration

This optional module keeps Godot in a private Android process. Pass the stable feature ID, not an arbitrary pack path or URL. The learning engine, widget, Room, notifications, and backup stay in the Android host. The renderer returns without writing learning progress; an embedded route never starts the separate pilot quiz.

The regular app can build without the renderer. For expedition builds, point `ATLAS_GODOT_4_8` at the verified Godot 4.8 editor, set `-PatlasExpedition=true`, and select `-PatlasExpeditionAbi=x86_64` for emulator QA or `arm64-v8a` for the phone build. The Android host uses SDK 36, Build Tools 36.0.0, and the pinned Godot library. The CI script verifies the downloaded engine and Android runtime before using them.

The Android atlas reveals pins as the map zooms in. Every catalog country has at least one sourced map visit; the eleven authored 3D scenes cover selected destinations, not all the reference pins. Terrain is generalized and heights are sometimes exaggerated. Snow, mist, blowing sand and river shimmer are short illustrative effects, not current conditions or hazard alerts. Android's disabled animator setting skips these effects and the extended flight.

The asset pack is generated; do not commit cached imports, PCKs, AARs, APKs, or screenshot output. See game/SOURCES.md for terrain, map data and model attribution. Godot release/source: https://github.com/godotengine/godot/tree/4.8-stable ; engine license and third-party notices: https://docs.godotengine.org/en/4.8/about/complying_with_licenses.html

### Android launch boundary

Once the engine loop starts, the Activity reapplies Godot's Android window
policy to keep its surface clear of system bars and cutouts. It reuses the
engine's inset handling instead of adding a nested listener. No authored scene
coordinates or cameras change.

For Android graphics QA, capture a full screenshot in portrait and landscape,
with both gesture and three-button navigation. Check that the top controls and
footer clear the bars and that dragging still tracks the finger. On the verified
emulator serial, inspect the expedition SurfaceView layer in
`dumpsys SurfaceFlinger` (active buffer and destination bounds) alongside
`dumpsys window` (app bounds and insets). The `430×820` Godot design size is
not the Android buffer size: `canvas_items` scales the design to the window.
The Android buffer size alone does not prove the 3D subviewport's render size;
that requires separate engine viewport telemetry or a GPU capture. For terrain
fallback, repeat matching routes and orbits on the hardware and software GPU
backends and record the actual GL renderer and visible geometry, not just FPS
or successful Activity startup.

The Android host checks that the renderer Activity resolves, then reads only the
pack's four magic bytes when the player taps a 3D entry. A missing, unreadable,
or wrong-format pack or a failed Activity launch leaves the player on the offline
Atlas screen and logs only a fixed reason code. A valid header is not an integrity
check and does not establish scene readiness.

The frozen expedition does not report the outcome of a normal scene launch.
Android lifecycle, the Godot engine loop and a drawn frame do not prove the
requested scene loaded: the engine shows its launch flight before handing off
to the terrain viewport. The existing readiness marker is benchmark-only. A
scene-aware five-second watchdog remains open; it would need a supported signal
after the requested terrain or authored scene is usable (and on known load
failure), followed by Android verification. Do not automatically exit a frozen
scene on just an Activity or engine timing heuristic.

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

### Optional measured regional terrain

Galápagos and Yellowstone use sampled NOAA ETOPO 2022 relief; Hawaiʻi Island uses sampled USGS 3DEP land elevation. The measured tiles reuse existing geographic feature IDs, with declared vertical exaggeration. Regional surface color uses the NASA Earth Observatory Blue Marble July 2004 composite, not live weather. Land-only Hawaiʻi deliberately keeps the bathymetric fallback for offshore volcanoes. All unrelated coordinates keep the shared offline terrain path. Hagia Sophia retains the existing source credit in SOURCES.md; the local asset repair removes overlapping fascia faces and consolidates constant material colors without replacing the landmark geometry.

The measured tile land vertex colors received a bounded exposure adjustment for mobile readability. `python native/tools/grade-measured-relief.py path/to/original-tiles path/to/staging` reproduces it from ungraded assets. It preserves hue direction and does not alter geometry, coordinates, marker elevation, or sea-level/bathymetry colors. It is a presentation adjustment, not a change to the scientific source data.

For bays and gulfs whose default region shows almost no coast, the renderer chooses the smallest of the bounded regional windows that shows a recognizable amount of real shoreline. Other sites keep their existing framing. Named pin labels use the existing location names. For the 113 negative-elevation volcano references derived from the bundled Smithsonian GVP snapshot, the regional preview shows the sampled ETOPO seafloor as a cutaway and labels it coarse terrain, not a surveyed cone. This does not state current activity. IDs, launch routes and measured land-tile selection stay unchanged.
