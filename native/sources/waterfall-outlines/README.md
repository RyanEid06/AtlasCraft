# Waterfall study maps (OpenStreetMap data)

The source file here and `native/app/src/main/assets/waterfall-outlines-odbl.json`
are **© OpenStreetMap contributors**, licensed under the [Open Database License
1.0](https://opendatacommons.org/licenses/odbl/1-0/). The independent waterfall
layer is not mixed into the Natural Earth base database. The app credits it
on the interactive map and links to the [data license and attribution
page](https://www.openstreetmap.org/copyright) from Facts.

| Lesson | Geometry shown |
| --- | --- |
| Niagara Falls | The three mapped water areas for Horseshoe, American, and Bridal Veil Falls. |
| Yosemite Falls | The mapped Yosemite Creek course clipped only at existing Upper and Lower Falls nodes; includes the Middle Cascades. |
| Mosi-oa-Tunya / Victoria Falls | Six named cliff lines at the brink. They are not a continuous curve or the World Heritage property boundary. |
| Iguazu Falls | Nineteen waterfall fragments, including the Devil’s Throat. The linework is not the outline of the national parks. |

No source way joins a separate way. Open paths do not become artificial
polygons. Actual locations, source IDs, way versions, bounding-box URLs and
raw response SHA-256 digests are in the WGS84 file; it contains no contributor
accounts or broader private/public raw records. Existing Android IDs, pins,
3D routes and models are unchanged. None of these geometry types promises a
surveyed edge or the real-time wetted extent.

The public OSM feeds can change. Do not silently regenerate from newer data
using the pinned receipts. With the exact four extracted API snapshots, named
`{niagara,victoria,yosemite,iguazu}-osm-map.json`:

    node native/tools/extract-osm-waterfall-maps.mjs SNAPSHOT_DIRECTORY native/sources/waterfall-outlines/waterfall-outlines-wgs84.json
    node native/tools/project-osm-waterfall-maps.mjs native/sources/waterfall-outlines/waterfall-outlines-wgs84.json native/app/src/main/assets/waterfall-outlines-odbl.json native/sources/waterfall-outlines/niagara-river-context.json

The compact WGS84 file suffices for reproducing the packaged projections
without network access.

The Niagara field map also shows two exact clipped Niagara River water areas,
including hidden island rings. The bank layer is context, not a claimed border
or waterfall footprint. The raw relation IDs and response digests are saved in
`niagara-river-context.json`. `extract-niagara-river-context.mjs` assembles all
members at their shared OSM nodes before clipping to the study view.
