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

Use the extractor's optional --receipts with the matching complete raw source
snapshots to reproduce the second cohort. The compact committed inputs below
reproduce both Android charts without Python or network:

    node native/tools/project-osm-protected-areas.mjs native/sources/heritage-boundaries/protected-areas-wgs84.json native/sources/heritage-boundaries/protected-areas-wave-2-wgs84.json native/sources/heritage-boundaries/protected-areas-wave-3-wgs84.json native/sources/heritage-boundaries/protected-areas-refined-wgs84.json native/app/src/main/assets/heritage-boundaries-odbl.json
