# Karakoram: Baltoro and the high peaks

The catalog entry and two broad range outlines stay on the original
`mountain-ranges-1159104185` record. The optional local map and new
expedition show one representative section, not the full range. Names
and coordinates of K2 and the two Gasherbrum peaks use the original
catalog anchors. There are no climbing routes in this scene.

## Historic outline

[Randolph Glacier Inventory v7](https://doi.org/10.5067/f6jmovy5navz),
RGI 7.0 Consortium (2023), NASA NSIDC DAAC, CC BY 4.0.
The Baltoro record is `RGI2000-v7.0-G-14-11612`, source date **2002-07-10**.
It is not current ice extent. The selected outline was retrieved through
the [OGGM Glacier Directories mirror](https://cluster.klima.uni-bremen.de/~oggm/gdirs/oggm_v1.6/rgitopo/2023.1/RGI70/b_010/L1/RGI2000-v7.0-G-14/)
and the individual outline archive SHA-256 is
`ff670f54f39956aba525696f1b703725b9267d9e7760c268dca56d917a8ea885`.
The included WGS84 JSON was simplified by 50 m preserving topology:
the outside ring and all 365 holes remain. Parts of the 3D relief are
tinted using a sampled mask of that historic area, not live imagery.

## Elevation

[NASADEM Merged DEM Global 1 arc second V001](https://doi.org/10.5067/MEaSUREs/NASADEM/NASADEM_HGT.001),
NASA LP DAAC, distributed by [OpenTopography](https://doi.org/10.5069/G93T9FD9).
The source is `NASADEM_HGT_n35e076.tif`, SHA-256
`9fbe8dca82fc8f66c0ec8ee4a1031ad4032fc391432eeac10a8225282be96fbc`.
The 307×221 resampled terrain mesh uses 1.18× vertical exaggeration.
The boundary of the 3D scene is a crop, not the border of the range.
The app shows reference peak names, not elevations from locating the
highest cell in the crop. Raw tiles and photographic imagery are not
bundled. Metadata and mesh digest are in the Godot field manifest.
