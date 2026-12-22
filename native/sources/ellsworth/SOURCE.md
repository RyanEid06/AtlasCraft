# Ellsworth: Vinson Massif

A measured Sentinel Range section, not the entire Ellsworth Mountains
or Antarctica. Keep the original Ellsworth range `mountain-ranges-1159104437`,
the separate Vinson Massif peak record `mountain-peaks-1159105413`,
and the existing Antarctica expedition unchanged. The
[Mount Vinson Gazetteer](https://data.aad.gov.au/aadc/gaz/display_name.cfm?gaz_id=136397)
(US-ACAN; SCAR Composite Gazetteer) names the specific summit, distinct
from Vinson Massif. Its local annotation uses a checked high cell of the
sampled relief, and does not replace the generalized catalog point.
The [USGS survey](https://pubs.usgs.gov/publication/ofr20071047SRP069)
reported 4,892 m; neither the raster high point nor the contours are
survey claims.

Howat et al. (2022), [Reference Elevation Model of Antarctica,
Mosaics v2](https://doi.org/10.7910/DVN/EBW8UC). DEMs provided by the Byrd
Polar and Climate Research Center and the Polar Geospatial Center under
NSF-OPP awards 1043681, 1542736, 1543501, 1559691, 1810976, and 2129685.
[PGC acknowledgement policy](https://www.pgc.umn.edu/guides/user-services/acknowledgement-policy/).
[Public REMA usage and rights](https://www.pgc.umn.edu/guides/stereo-derived-elevation-models/pgc-dem-products-arcticdem-rema-and-earthdem/)
permit distribution and modification of the public DEM. No commercial
satellite imagery is included.

Two 32 m REMA v2 COGs were read directly from public HTTPS:
`31_18/31_18_32m_v2.0_dem.tif` and `32_18/32_18_32m_v2.0_dem.tif`,
under `https://pgc-opendata-dems.s3.us-west-2.amazonaws.com/rema/mosaics/v2.0/32m/`.
The [provider mosaic VRT](https://pgc-opendata-dems.s3.us-west-2.amazonaws.com/rema/mosaics/v2.0/32m_dem_tiles.vrt)
SHA-256: `472ae1725276134d8eaecdf46dc87c35627ae2ce58bb0d2597bc765fae34f89a`.
Bilinear GDAL warp: `-t_srs EPSG:4326 -te -86.16 -78.667 -85.07 -78.395 -ts 250 249 -ovr NONE`.
Cutout SHA-256 `2dfd2179ade606d7ef575afef9e09a36a03561b11e9423edb92278081c464916`.
No nodata cells. WGS84 ellipsoidal values were converted with the
PROJ EGM96 vertical transformation (EPSG:4979 to EPSG:9707).
4,000, 4,250 and 4,500 m contours are genuine measured paths from
the same mesh diagonals and closed in both atlas projections.
The 3,500 m line reaches the crop border and was omitted, not falsely
closed. 1.08× visual relief; snow tones are illustrative, not a forecast,
a dated glacier extent, a trail, or a claim about current conditions.
