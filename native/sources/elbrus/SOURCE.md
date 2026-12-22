# Mount Elbrus: two summits

- Keep mountain-peaks-1159105953/5,642 m, the current regional map and
  progress IDs. A separate Volcanoes record, if present, stays in that
  subject and is not offered inside Mountains.
- NASA Earth Observatory (2002), https://science.nasa.gov/earth/earth-observatory/mt-elbrus-caucasus-range-2941/:
  Elbrus in the Caucasus, historic astronaut photograph as a shape
  reference, 5,642 m and a double summit. The geographic Europe framing
  is the Caucasus watershed convention, not a claim all definitions
  place the Europe-Asia boundary in the same location.
- Smithsonian GVP, https://volcano.si.edu/volcano.cfm?vn=214010:
  west summit (42.4422222, 43.3511111), 5,642 m; east (42.4547222,
  43.3480556), 5,621 m, published subfeatures. These positions are
  coarse education references. Compare actual local DSM ridge and
  occupied summit cell before assigning an in-model pin; don't conflate
  sampled surface heights with the named reference elevations.
- Terrain candidate: Copernicus DEM GLO-30 Public via the AWS Open Data
  registry at https://registry.opendata.aws/copernicus-dem/.
  The listed AWS collection is the 2021 release, not the newer Earth
  Engine 2024_1 dataset. License and official wording:
  https://dataspace.copernicus.eu/explore-data/data-collections/copernicus-contributing-missions/collections-description/COP-DEM.
  Model/contours must inherit attribution and disclaimer. No image is
  redistributed from NASA or Smithsonian by this draft.
- Acceptance: both cones and the saddle recognizable on a phone-shaped
  opening, modeled directly from the checked DSM; locally sourced closed
  contours in both atlas projections, intentional west/east interaction,
  full rotation and exact native return offline. Do not invent a trail,
  describe current snow, label surface samples as summit survey results
  or fake volcanic activity. Check APK delta before integration.

## Verified scratch inputs

- GLO-30 Public tile `Copernicus_DSM_COG_10_N43_00_E042_00_DEM.tif`,
  41,375,641 bytes; SHA-256
  `c21e795d4e769850be0bccac480f742ab00abe8f36202be3dd8583e1ff0c7eba`.
  Its GeoTIFF tags describe WGS84 sampled grid posts, 1 arc-second
  spacing and a 42–43 E / 43–44 N cell. EGM2008 elevations per the
  Copernicus Product Handbook; no change of vertical datum.
- Resample 247 × 247 grid posts inside lon 42.356–42.530, lat
  43.288–43.410. Source view uses no current glacier extent file.
  Horizontal scale preserves longitude and latitude spacing at this
  latitude, with 1.19× illustrative vertical relief.
- Western/eastern highest cells on this crop are distinct: 5,631.3 m
  and 5,607.5 m in the DSM and 1,279 m apart. The modeled high cells
  are about 370 m / 155 m from the published subfeature points. Treat
  this as a source-position discrepancy, not surveyed coordinates of
  the two peaks. The GVP-reported answer is still 5,642 m west,
  5,621 m east. Render matching measured 4,000 / 4,500 / 5,000 m
  contours and separate 5,500 m rings. The exposed camera does not
  trace climbing routes.
- Exact modified-terrain notice: produced using Copernicus WorldDEM-30
  © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018
  provided under COPERNICUS by the European Union and ESA; all rights
  reserved. The organisations in charge of the Copernicus programme by
  law or by delegation do not incur any liability for any use of the
  Copernicus WorldDEM-30.
