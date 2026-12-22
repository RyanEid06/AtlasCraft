# Denali source candidate, existing atlas name and ID

- Existing peak `mountain-peaks-1159106297`: do not change its regional
  place coordinate [-150.97681, 63.0571], map/practice ID, or route to
  old regional terrain. The USGS and NOAA [2015 summit survey results](https://www.usgs.gov/news/national-news-release/new-elevation-nations-highest-peak)
  give 20,310 ft (roughly 6,190 m). NASA also reports the measured
  south summit as 6,190 m, not the earlier 1950s figure. A future numeric
  change may revise 6,194 to the dated surveyed 6,190 without moving
  the map point or rewriting saved/previously generated questions.
- The [National Geodetic Survey methods summary](https://www.ngs.noaa.gov/web/science_edu/presentations_library/files/Kinsman-NGS-2016_02_15_Denali_Panel_final.pdf#page=10)
  publishes 63.069131941° north, 151.0065069167° west (NAD83).
  This is approximately 2 km from the generalized atlas pin. The
  resampled lesson treats this as a named educational reference at
  30 m source scale, not a survey-grade WGS84 route or as proof of
  the DEM height. In source tiles, measured elevation at that
  reference samples ~6,170 m; a 6,180 m cell is about 40 m away.
- Source terrain: <https://registry.opendata.aws/copernicus-dem/> and
  [Copernicus Data Space data terms](https://dataspace.copernicus.eu/explore-data/data-collections/copernicus-contributing-missions/collections-description/COP-DEM).
  Two standard GLO-30 float rasters N63W152/N63W151 downloaded directly
  from the ESA/AWS registry S3 bucket, pinned hashes in the model manifest.
  Grid geometry is the source, snow colour illustrative and not current
  conditions. No photo assets or climbing routes.
- Redistribution and adaptation: COP-DEM-GLO-30-F licence, Articles 4 and 6, [ESA Mission-Specific Annex](https://s3.waw3-1.cloudferro.com/swift/v1/portal_uploads_prod/CSCDA_ESA_Mission-specific_Annex_31_Oct_22_latest.pdf#page=21). Terrain model and contours are derived from the two cited full-open grids; source rasters are not redistributed.
- Credit: produced using Copernicus WorldDEM-30 © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018 provided under COPERNICUS by the European Union and ESA; all rights reserved.
- Liability: The organisations in charge of the Copernicus programme by law or by delegation do not incur any liability for any use of the Copernicus WorldDEM-30.
- Reproduction: place the two SHA-pinned S3 COG rasters beside build-denali.py; run with Python (NumPy and Pillow) and Blender 5.3.1. Contours use the same mesh triangulation; the app uses four closed loops through 5,750 m. The south summit GPS position is annotated separately from catalog location and practice data.
