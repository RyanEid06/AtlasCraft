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
    node native/tools/project-osm-waterfall-maps.mjs native/sources/waterfall-outlines/waterfall-outlines-wgs84.json native/app/src/main/assets/waterfall-outlines-odbl.json native/sources/waterfall-outlines/niagara-river-context.json native/sources/waterfall-outlines/victoria-river-context.json native/sources/waterfall-outlines/iguazu-river-context.json

The compact WGS84 files reproduce the packaged projections without a network
connection or Python dependency.

## River context

The close Niagara, Victoria and Iguazú maps show genuine river banks and
islands beneath the selected waterfall areas or brinks. Bank coloring does
not show artificial seams between neighboring source polygons. Boundaries
at the edge of the limited study window are clipping edges, not natural
banks. The Yosemite map stays a sourced creek course through the three falls.

Each WGS84 context file carries pinned relation versions, response digests,
the selected view bounds, and ODbL attribution. The extraction script uses
GEOS polygonization and actual source nodes, rejects incomplete rings and
invalid geometry, and unions real water areas before preparing the map.
No gaps are filled by hand.

With the exact raw relation snapshots named `niagara-water-RELATION.json`,
`victoria-water-RELATION.json`, or `iguazu-water-RELATION.json` and the optional
source-build dependency Shapely 2.1.2 installed:

    python native/tools/extract-osm-river-context.py niagara SNAPSHOT_DIRECTORY native/sources/waterfall-outlines/niagara-river-context.json
    python native/tools/extract-osm-river-context.py victoria SNAPSHOT_DIRECTORY native/sources/waterfall-outlines/victoria-river-context.json
    python native/tools/extract-osm-river-context.py iguazu SNAPSHOT_DIRECTORY native/sources/waterfall-outlines/iguazu-river-context.json
