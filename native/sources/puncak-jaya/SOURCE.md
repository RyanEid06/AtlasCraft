# Puncak Jaya / Carstensz Pyramid | summit and historical ice
- Stable existing mountain identifier: mountain-peaks-1159107539. Keep
  its legacy quiz anchor, 4,884 m reference height and regional route.
  Indonesia's tourism site
  https://www.indonesia.travel/id/id/destination/maluku-papua/papua/gunung-carstensz-pyramid
  and the USGS glacier atlas https://pubs.usgs.gov/pp/p1386h/indonesia/indonesia.html
  support the names and 4,884 m reference. NASA Earth Observatory
  https://science.nasa.gov/earth/earth-observatory/puncak-jaya-indonesia-4781/
  explains Oceania vs mainland Australian Seven Summits conventions.
  Do not present the mainland Australia convention as wrong or change quiz IDs.
- Source terrain: Copernicus GLO-30 Public, original 47,217,694-byte
  `Copernicus_DSM_COG_10_S05_00_E137_00_DEM.tif`, SHA-256
  `6b482f391853c89c54e6984f31fba92e91f1f400ce785eadc773fe137cb3fa2a`.
  Registry https://registry.opendata.aws/copernicus-dem/. Inspect tags
  and use the matching EGM2008 source credit; measured old terrain and
  any historical snow overlays must not imply current conditions.
- Dated ice polygons: Ibel, David; Mölg, Thomas; Sommer, Christian (2025):
  Surveying tropical glacier change on Puncak Jaya (Irian Jaya/West Papua,
  Indonesia) in recent years using multispectral high-resolution satellite
  imagery, publishing updated map of change 1850–2024 [dataset]. PANGAEA,
  https://doi.org/10.1594/PANGAEA.979847, CC BY 4.0
  https://creativecommons.org/licenses/by/4.0/. Use the corrected
  October 30, 2025 release, not Version 1 or the paper's satellite imagery.
  Measurements and study:
  https://doi.org/10.5194/tc-19-6629-2025.
- 28 March 2018 individual ZIP SHA-256
  `9fe28b641a0bc5be979eb1cbee6ba49cbe49ad1cefcd64f064580ff49182cf27`;
  29 June 2024 individual ZIP SHA-256
  `c73c4d41dffc3fa131123fc9b38b2c2705f0e304397216d4cc0796300afb5bae`.
  Source UTM zone 53S (EPSG:32753). Both archive CRCs pass. Parsed
  original shapes retain 6 rings/1,432 vertices in 2018 and 5 rings/682
  vertices in 2024. Direct planar areas are 467,976.99 m² and 165,254.72 m²
  (~65% smaller in 2024), matching the published basin total at its
  stated precision. This is combined mapped ice area, not a prediction
  or a declaration of current ice cover.
- Planned learning view: a recognizable local limestone summit plus
  dated 2018/2024 outlines where the original data covers it; never
  merge the glacier with the summit, invent a summit survey, call a
  reference point a boundary, mask major landforms, or imply that the
  historical DEM comes from the observation dates. Use real contiguous
  paths without interpolation across unobserved gaps.

Processing: standard inverse Transverse Mercator (Snyder, USGS PP 1395)
for UTM 53S, no simplification or closure across gaps. Terrain heights
and the draped outlines use the same checked grid triangle diagonals.
The named western summit-area grid cell (137.159414 E, 4.078633 S;
4,789.8 m sampled) is distinct from the preserved Natural Earth point
and the 4,884 m reference. Higher sampled cells on other eastern ridges
are not labelled the summit. No external satellite images were bundled.
