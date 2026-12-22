# Individual summit terrain

K2, Kangchenjunga, Lhotse, Makalu, Cho Oyu and Dhaulagiri I use individual zoom-13 crops of [Mapzen/Tilezen Terrain Tiles](https://registry.opendata.aws/terrain-tiles/), accessed 2026-12-20. SRTM data courtesy of the U.S. Geological Survey. See [Terrain Tiles attribution](https://github.com/tilezen/joerd/blob/master/docs/attribution.md) and the [USGS SRTM archive](https://www.usgs.gov/centers/eros/science/usgs-eros-archive-digital-elevation-shuttle-radar-topography-mission-srtm). Tiles are processed into a 193 × 193 point mesh and baked relief colors, with 1.32× vertical exaggeration. No source tiles, imagery or climbing routes are bundled. Displayed summit positions and reference heights come from the [named Main 8000ers reference table](https://8000ers.com/cms/en/8000ers-mainmenu-205.html), as in the Android catalogue. DEM samples are not survey heights, snow cover is illustrative, and the scenes are not navigation guides.

Build with Python + Pillow and Blender 5.3.1 from the repo root:

- `python native/tools/pack-individual-peaks.py native/build/individual-peaks --blender /path/to/blender`
- `python native/tools/pack-individual-peaks.py native/build/individual-peaks --package native/expedition/game/summit-models`

The first command only fetches missing input tiles. To reproduce a specific release, keep the source tile bytes matching manifest hashes; the public endpoint itself may change. Packing checks all model and input hashes and names the six assets by the existing Android feature IDs. Lhotse's tighter crop excludes the summit of neighboring Everest.

## Additional terrain crops

Nanga Parbat and Gasherbrum I and II use the same Mapzen/Tilezen
Terrain Tiles source and attribution. The Annapurna I and Shishapangma
meshes use NASADEM V001 SRTM reprocessing from the NASA EOSDIS Land
Processes DAAC ([NASA DOI](https://doi.org/10.5067/MEaSUREs/NASADEM/NASADEM_HGT.001)),
distributed by [OpenTopography](https://doi.org/10.5069/G93T9FD9).
The manifest identifies the exact TIFF and SHA-256 for each NASADEM crop.
The anchor is the existing catalog summit position, not the highest cell
in a grid. These 1.32x views remain educational terrain approximations;
no climb routes, raw tiles or imagery are shipped for these five.
