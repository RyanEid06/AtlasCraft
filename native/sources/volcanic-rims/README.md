# Volcanic rim lesson maps

These three mapped layers are **© OpenStreetMap contributors**, released under
[ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/), separate from the
base map catalog and the measured Copernicus relief. Visible attribution is
drawn in the device map and the source/license is linked from Facts.

- Vesuvius: the named 1944 summit crater rim, not the outside of Somma–Vesuvius.
  [Vesuvius National Park context](https://www.parconazionaledelvesuvio.it/en/visit-the-park/the-paths/the-great-cono-of-vesuvius/).
- Kīlauea: two separately traced caldera rim segments and the mapped Halemaʻumaʻu
  rim. [USGS mapping context](https://www.usgs.gov/maps/march-29-2021-kilauea-summit-eruption-contour-map).
- Mount St. Helens: a single mapped breached crater rim, correctly left open.
  [USGS geographic context](https://www.usgs.gov/volcanoes/mount-st.-helens/).

These are saved study geometries, not live lava positions, vent locations,
hazard boundaries, official park boundaries, or navigation advice. The actual
first-party map and original rim version are recorded in the source file.
The fourth playable volcano, Mount Rainier, uses three separately licensed
measured summit contours and a USGS summit reference; its old peak and
volcano IDs and both original 3D paths are unchanged.

To reproduce the two Android projections from this source:

    node native/tools/project-osm-volcanic-rims.mjs native/sources/volcanic-rims/volcanic-rims-wgs84.json native/app/src/main/assets/volcanic-rims-odbl.json
