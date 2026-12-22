# Mapped protected areas for natural and mixed heritage study

© OpenStreetMap contributors, licensed under [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/).
The independent WGS84 file and Android projection are distributed as ODbL
data, separate from the base map and the UNESCO catalog. The app shows OSM
credit on the map and links to the source terms in Facts. Saved offline map
questions retain attribution for newly stored outlines through restarts.

Each accepted relation expressly tags the same `ref:whc` as the existing
stable catalog feature. We verify complete relation members, valid topology,
and that the existing catalog location lies inside the mapped protected area.
Topology-preserving generalization uses a recorded tolerance, never hand-drawn
boundaries. These are representations of the mapped protected areas, not
official UNESCO property, buffer-zone, or legal boundaries. No UNESCO
boundary shapes were downloaded or republished.

Initial accepted study areas: Yellowstone, Sagarmatha, Kakadu, Serengeti,
Iguazú (Argentina), Yosemite, Tikal and Everglades. Simien was deliberately
held because the catalog reference is outside that mapped relation, and
Grand Canyon was not admitted from an incomplete response. Building/site
references with no suitable licensed geometry retain their original pins.

The open source relations were discovered using Wikidata’s CC0 structured
World Heritage Site ID (P757) and OpenStreetMap relation ID (P402), then checked
against the primary OSM relation. The WGS84 record lists all admitted OSM
relation versions, response SHA-256 digests and mapped extents.

With the original exact CPU-side OSM response snapshots and optional Shapely
2.1.2 installed:

    python native/tools/extract-osm-heritage-boundaries.py SNAPSHOT_DIRECTORY native/app/src/main/assets/world-heritage.json native/sources/heritage-boundaries/protected-areas-wgs84.json

The second cohort adds Mammoth Cave, Niokolo-Koba, Darien, Tai, the Machu
Picchu sanctuary (not just the ruins), Chitwan, Huascaran, Kaziranga, Brazil's
Iguacu National Park (distinct from the Argentine park), Garajonay, Gros
Morne and Uluru-Kata Tjuta. The Sundarbans did not contain the catalog
reference; three other candidates failed the simplification-displacement
check. Their separate held records and source receipt hashes are in the
second WGS84 cohort. The third cohort adds fourteen mapped areas.
Ujung Kulon's relation has a node with a polygon-outer role and was held
rather than repaired or guessed; Virgin Komi Forests excludes the catalog
reference in the available relation and was likewise held.

Olympic, Pirin and Great Smoky Mountains now qualify in an independent
refined cohort. The extractor's optional --refine uses tighter tolerances
without changing the displacement bound for each tolerance or admitting
more than 5,000 vertices per area. The Sundarbans still fails the anchor
check. Earlier cohort paths remain unchanged.

The fourth cohort adds seventeen areas including Teide National Park,
Gunung Mulu, Khangchendzonga, Vatnajokull and Okefenokee. Four complete
responses did not qualify: three did not contain the existing study anchor
and one did not contain a complete valid area relation. No missing areas
were approximated with point buffers. The fifth cohort adds another nineteen
areas; Lake Malawi National Park was not represented by the geometry of an
incomplete mapped relation.

Use the extractor's optional --receipts with the matching complete raw source
snapshots to reproduce later cohorts. Add admitted cohorts to cohorts.json
in append order; the coverage audit and projection read this same manifest
and compute each packed row's own source-file digest. To reproduce both
Android charts from the compact committed inputs without Python or network:

    node native/tools/project-osm-protected-areas.mjs native/app/src/main/assets/heritage-boundaries-odbl.json

Komodo National Park is also a [New7Wonders of Nature](https://nature.new7wonders.com/wonders/)
lesson. The Wonder and World Heritage entries retain their own IDs and
positions but share the same named park outline via geometry-aliases.json.
This is not an island coastline or the official UNESCO property boundary.

The Baalbek row uses the same source parser, outline renderer, and ODbL
credit as the earlier waves. Record source:
https://api.openstreetmap.org/api/0.6/relation/3310874/full.json (v16).
It keeps 51 source vertices and shares one shape between `heritage-294`
and `place-baalbek`. The local extent is the mapped sanctuary, not the
official inscribed property. UNESCO's three component records are at
https://whc.unesco.org/en/list/294/maps/. The separate Mercury and quarry
areas are not outlined in this row.

Machu Picchu's wonder card uses OSM way 157376572 v34, the named Inca citadel (Wikidata Q676203 and UNESCO reference 274). The historic sanctuary catalogue entry keeps its existing wider outline; the citadel is not an alias for that extent. The existing rounded wonder pin is unchanged. The complete source way is https://api.openstreetmap.org/api/0.6/way/157376572/full.json.
