# Sourced 2D feature outlines

## Jeju Island (natural wonder)

AtlasCraft shows the generalized coastline of the main island, not the limits
of Jeju province, nearby islets, or the three component areas of the distinct
[UNESCO World Heritage property](https://whc.unesco.org/en/list/1264/).
Existing catalog IDs and reference anchors are unchanged. This adds no model
and does not change any layered expedition.

- Source: [Natural Earth 1:10m admin-0 countries, v5.1.2](https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/ne_10m_admin_0_countries.geojson),
  [public domain](https://www.naturalearthdata.com/about/terms-of-use/).
- Full input SHA-256: 239eec57ac17f100a11e2536cffc56752c318b50ae765b0918ff7aab4ce8f255.
- Filter: South Korea (ADM0_A3 KOR), exactly one closed exterior containing
  the island interior 126.53E, 33.38N; 61 source points including closure.
  Projected in World and Pacific independently without inventing vertices.
- Reproduce from the verified source using
  `node native/tools/project-sourced-coasts.mjs INPUT.geojson JEJU-COAST.json`.

No UNESCO polygons are republished in this row. The UNESCO Sites Navigator
provides useful boundary references, but public viewing does not by itself
authorize offline bulk redistribution; verify the exact layer license first.

## Hallasan and Halla

Two existing lessons use one set of measured 1,400, 1,600 and 1,800 metre
contours. The first lesson is the peak and the second is the documented
volcanic complex; both IDs, their historical reference map anchors and
their independently sourced elevation facts remain unchanged. The lines
describe local terrain, not a mapped national park or entire volcanic
extent. None of the existing 3D data is touched.

- Korean Tourism Organization: [Baengnokdam crater lake](https://english.visitkorea.or.kr/svc/contents/contentsView.do?vcontsId=104744).
- Source: [Copernicus DEM GLO-30 documentation and obligations](https://dataspace.copernicus.eu/explore-data/data-collections/copernicus-contributing-missions/collections-description/COP-DEM).
- Reproducible crop: `hallasan-native-crop.json` records source tile, ETag,
  three verified byte ranges with SHA-256 and the actual native-post grid.
  The source grid has 347 by 318 samples. The teaching outlines omit the
  open 1,000 m and 1,200 m intersections at the crop edge and retain closed
  measured contours that enclose both catalog anchors.
- `extract-sourced-relief.py` fits the original triangulated terrain, keeps
  original intersections and simplifies line paths within 0.000075°.
  The reductions are 1,921 to 263, 1,341 to 203 and 307 to 42 samples.
  It rejects an off-crop reference, samples with the wrong hash or an
  incomplete ring; it verifies both original and simplified containment.
- Rendered credits: Copernicus DEM GLO-30 on the map, full Copernicus
  production attribution in Facts and the data record.

Regenerate both packaged projections without storing complete input datasets:

    node native/tools/project-sourced-coasts.mjs INPUT.geojson JEJU-COAST.json
    node native/tools/merge-sourced-outline-assets.mjs JEJU-COAST.json native/app/src/main/assets/sourced-feature-outlines.json native/sources/feature-outlines/hallasan-contours-wgs84.json native/sources/feature-outlines/snowdon-contours-wgs84.json native/sources/feature-outlines/rainier-volcano-contours-wgs84.json native/sources/feature-outlines/gnis/mountain-peaks-*.json native/sources/feature-outlines/geonames/mountain-peaks-*.json native/sources/feature-outlines/table-mountain-contours-wgs84.json

Use a shell with glob expansion, or pass the sorted GNIS JSON paths explicitly.
The audit reports the unique outlines and IDs. A point-only
lesson remains labeled that way until its reusable geometry is qualified.
The CI audit verifies nested, non-crossing source contours, both projections,
one-to-one source receipts, and the positions of separately sourced markers.

## Yr Wyddfa / Snowdon

- The preserved overview reference at approximately -4.1041°, 53.08609°
  was not a safe point around which to pick summit contours.
- [Natural Resources Wales, Yr Wyddfa strategic viewpoint record](https://landmap-portal.naturalresources.wales/downloads/viewpoint_visible_settings/individual/SNP/SNP01%20-%20Key%20Viewpoint%20Visible%20Setting.pdf)
  supplies six-figure British National Grid square SH609543. Its centre
  (260950 E, 354350 N; EPSG:27700) transformed with PROJ through pyproj
  3.7.2 to approximately -4.07674962°, 53.06823869°. This is a 100 m
  reference square, not a surveyed summit coordinate.
- The actual measured highest native crop post (-4.07625°, 53.06861111°)
  transforms back inside that same square. Its raster elevation is not
  substituted for the catalogue elevation.
- The exact three 900, 950 and 1,000 m terrain rings contain the qualified
  square centre after simplification (451 to 54, 347 to 39, 115 to 19
  vertices). The lower 800 m contour does not close inside this source crop
  and was not patched artificially. The source PDF is referenced, not bundled.
- The app preserves the stable peak ID and overview point and uses separate 2D geometry to
  distinguish the source-led contour field from the regional 3D scene extent.

## Domestic summit pilot: GNIS + measured terrain

The [USGS domestic names download](https://www.usgs.gov/us-board-on-geographic-names/download-gnis-data)
is public domain; USGS records the primary coordinate at the highest point
for Summit class records. GNIS is used to identify the place, not measure its
elevation. Copernicus DEM GLO-30 is the terrain source. The first nine source JSONs in
`gnis/` record both the GNIS name/ID/longitude/latitude and exact DEM receipt
ranges, ETag and native-grid SHA-256. The full GNIS archive digest is
`282bf669cb7b9c7fce83e72636b912564a86cbf3888eb4831f130cb56bc5e102`.
The large source archive is not bundled.

The source join required the same normalized name, Summit category, compatible
location, and no competing close match. Each accepted native crop has a peak
within 150 m of the GNIS reference, with three actual closed nested bands
enclosing the reference. We show the independently sourced local dot without
moving the historical catalog/3D overview anchors. The first strict pilot
omitted Slide Mountain at a source tile seam; the verified mosaic below added it.

Mount Marcy initially failed the elevation sanity check. The deduced raster
maximum is not used as the official height. The [USGS quadrangle table](https://www.usgs.gov/educational-resources/elevations-selected-summits-east-rocky-mountains)
and [New York DEC](https://dec.ny.gov/places/high-peaks-wilderness-complex)
both give 5,344 ft; the catalog now uses 1,629 m (rounded) with its own
numeric provenance. The feature ID, quiz identity, and saved evidence in
previous sessions are unchanged.

For any GNIS row, use its source tile and native bounds to replay the pinned
crop with `fetch-copernicus-crop.py`; confirm the exact bound, ETag and SHA-256.
Pass the saved ID, GNIS longitude/latitude, and listed elevations to
`extract-sourced-relief.py`; set the same GNIS location evidence in the result.

## Second wave: 14 more U.S. summits, plus four European peaks

Ten more names were qualified with the same USGS GNIS / Copernicus checks.
For Slide Mountain, Mount Osborn, Crazy Peak and Nevada’s Wheeler Peak,
`fetch-copernicus-mosaic.py` combines native posts from two exact source tiles:
no interpolation, seam filler, or resampling. Each tile retains its own ETag,
byte-range digests and cropped-post digest. The resulting grid is independently
checked for regular spacing, no holes and no conflicting overlapping posts.
The seam unit fixtures are in `test-copernicus-mosaic.py`.

Four European summit references (Mount Olympus, Gerlachovský štít, Botev and
Hoverla) use the [GeoNames geographic database](https://www.geonames.org/export/)
under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Each compact
`geonames/` source record includes its archive hash, site record ID, attributed
coordinate and offset to the nearest measured high post (30–68 m). Copernicus
supplies three actual contour bands per peak, not the named reference height.
Their old overview pins and 3D routes remain unchanged. Source-matched here
does not mean the whole mountain catalog has been audited or completed.
The [Carpathian National Nature Park](https://karpatskyi-park.in.ua/en/location/hoverla-2/)
lists Hoverla at 2,061 m. This replaces the previous 2,058 m catalog figure
with an independent named elevation citation, not the DEM maximum.

## Table Mountain (natural wonder)

Three measured contours at 750, 875 and 1,000 m from a native Copernicus
GLO-30 crop. The marked point is the highest measured local raster sample,
not a surveyed beacon or the text elevation. It is 12.5 m from the mapped
[Maclear's Beacon reference](https://www.openstreetmap.org/node/282699448);
[SANParks](https://www.sanparks.org/parks/table-mountain/what-to-do/activities/hikes-walks-trails)
provides official context identifying the highest point, separately from the
map measurement. The original overview anchor, stable Wonder ID and
regional terrain visit are unchanged.
