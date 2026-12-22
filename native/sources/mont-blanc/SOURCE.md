# Alps: Mont Blanc and the Mer de Glace

The measured section is a small part of the western Alps, not a model
of the whole Alpine range. Keep the app's Alps range ID
`mountain-ranges-1159104297`, and keep the separate Mont Blanc summit ID
`mountain-peaks-1159105949` and its existing quiz reference untouched.

Two input NASADEM V001 tiles cover the selected area, with source hashes
embedded in the field manifest. Data courtesy of NASA LP DAAC, accessed
through OpenTopography. [NASA dataset](https://doi.org/10.5067/MEaSUREs/NASADEM/NASADEM_HGT.001)
and [OpenTopography distribution](https://doi.org/10.5069/G93T9FD9).
The 307×221 height mesh is displayed with 1.18× vertical exaggeration.
The green valley and light alpine snow shades are illustrative, not
observations of current vegetation or snow cover.

Blue sections indicate the **2003-08-13** Mer de Glace/Geant inventory
boundary, not current extent. From
[Randolph Glacier Inventory 7](https://doi.org/10.5067/f6jmovy5navz),
RGI 7.0 Consortium (2023), NASA NSIDC DAAC, CC BY 4.0. The exact record
`RGI2000-v7.0-G-11-00757` was retrieved through the
[OGGM repository mirror](https://cluster.klima.uni-bremen.de/~oggm/gdirs/oggm_v1.6/rgitopo/2023.1/RGI70/b_010/L1/RGI2000-v7.0-G-11/).
The individual derived outline archive SHA-256 is
`10143ed49a63a4e9b44aecba2516f9c2181e1e81a399438fbb5a740f67c0567f`.
The WGS84 map keeps the outer polygon and its 24 holes. It was simplified
to 12 m in its source projected CRS, and then rasterized against the
same terrain grid for the 3D coloring.

Mont Blanc uses the existing catalog position. Chamonix uses
[GeoNames record 3027301](https://www.geonames.org/3027301/chamonix-mont-blanc.html),
[CC BY 4.0](https://www.geonames.org/about.html). The Mer de Glace marker
is a labeled point inside the historic shape, not its terminus today.
The [municipality's massif guide](https://www.chamonix.fr/la-commune/le-territoire/patrimoine-naturel/le-massif-du-mont-blanc/)
provides context. No external photographs, paths, navigation instructions,
raw raster tiles, or survey height adjustments are included.
