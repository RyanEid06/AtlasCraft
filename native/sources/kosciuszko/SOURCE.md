# Mount Kosciuszko and Lake Cootapatamba

Retain Atlas ID `mountain-peaks-1159106753`, the legacy western atlas
anchor and the 2,228 m answer. This lesson says mainland Australia,
not the highest point on all Australian territory or all of Oceania.

- Geoscience Australia: https://www.ga.gov.au/scientific-topics/national-location-information/geography/largest-longest-highest.
  Mainland Australia's highest summit, 2,228 m above sea level.
- NSW National Parks: https://www.nationalparks.nsw.gov.au/things-to-do/lookouts/mount-kosciuszko-summit-lookout
  identifies the named summit lookout, while
  https://theaustralianalpsnationalparks.org/wp-content/uploads/2014/01/catchmentrpt2011_summary.pdf
  documents Lake Cootapatamba as a glacial moraine-dammed lake. No
  government website photography is copied.
- Terrain: Copernicus GLO-30 Public, the tile
  `Copernicus_DSM_COG_10_S37_00_E148_00_DEM.tif`, SHA-256
  `3fb6c6d20b2662274be69746a6d77661b3bf6d82db4882e9d84868ffaaa26f80`.
  Region WGS84 `[148.228,-36.485,148.293,-36.431]` with 189 × 193 grid
  posts and EGM2008 source heights. The local 2,226.3 m grid high is
  approximately 41 m from the old general atlas marker. This is a
  measured surface reference, not a new summit survey. 1.30× marked
  vertical relief, illustrative terrain colour, no climbing route.
- Lake: NSW Hydrography / Spatial Services public HydroArea layer 10,
  name LAKE COOTAPATAMBA, TopoID 504987958, object ID 1055835. WGS84 ring,
  35 source points. Selected by a bounded geographic service query
  (west/south/east/north: 148.258/-36.470/148.275/-36.451).
  Query response SHA-256:
  `9ed49a4c7aeaa303e86c8a231410754b6f057e172395c99c9f600b38e28c3079`.
  Creative Commons Attribution per
  https://www.data.nsw.gov.au/data/dataset/nsw-hydrography/resource/0b34ab45-b4f5-4d34-ad92-84a018cc4605.
  The original outline is projected into the two atlas maps; in the 3D
  scene the lake colour is a surface-location illustration, not a live
  level or bathymetric model.
- Photo: Ché Lydia Xyang, “Lake Cootapatamba and Mt Kosciuszko,”
  1 January 2016, https://commons.wikimedia.org/wiki/File:Lake_Cootapatamba_and_Mt_Kosciuszko_-_panoramio.jpg.
  CC BY-SA 3.0 Unported, https://creativecommons.org/licenses/by-sa/3.0/.
  The Wikimedia 1,280 × 339 rendition was resized from the original; the
  downloaded rendition is unchanged, SHA-256
  `19048107d06e2fe48b8614b55befdc82c173cfb887a12b07648eafeb1dd51cde`.

Produced using Copernicus WorldDEM-30 © DLR e.V. 2010-2014 and
© Airbus Defence and Space GmbH 2014-2018 provided under COPERNICUS by
the European Union and ESA; all rights reserved. The organisations in
charge of the Copernicus programme by law or by delegation do not incur
any liability for any use of the Copernicus WorldDEM-30.

The alternate visual finish uses elevation-derived hillshade and a small,
original non-photographic color texture. Its blue tarn is rasterized from
the same NSW HydroArea outline used in the Atlas rather than inferred
from the terrain. No scenery, photographic satellite tiles or recent
water heights are claimed. The measured height geometry is unchanged and
the GLB still has a vertex-color fallback. A bounded query of the NSW
5 m elevation ImageServer timed out, so this lesson does not claim to use
that separate elevation product.
