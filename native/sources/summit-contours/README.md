# Summit study contours

These are elevation contours sampled from the same Mapzen/Tilezen Terrain
Tiles used by the seven authored offline summit lessons. Source for the
model inputs: USGS SRTM; the per-tile URL and SHA-256 are retained in
everest-routes.json and summit-models/manifest.json alongside each GLB.
The exporter verifies those hashes before sampling and follows the same
triangle diagonal as the 3D mesh. Vertical exaggeration in the model is
not applied to the contours' printed elevations.

A line is displayed only if the original crop contains a genuine closed
loop around the source summit coordinate. Clipped lines are not joined
or used as a boundary. These are approximate study contours, not a
defined mountain footprint, a surveyed summit height, or route advice.

To regenerate contours-wgs84.json, use native/tools/pack-summit-contours.py
with the cached inputs recorded by the peak and Everest model generators.
Supply separate arguments for the Everest tile directory and route manifest.
Then project the result:

    node native/tools/project-summit-contours.mjs native/sources/summit-contours/contours-wgs84.json native/app/src/main/assets/summit-contours.json

The first command describes replaying the original seven rows. Five newer
rows are measured from the additional models documented in
[Individual summit terrain](../../expedition/game/summit-models/README.md).
The three Tilezen rows and two direct NASADEM rows follow the triangle
diagonal used by their models. Project the combined file with the same
command above; the original seven entries are preserved.
