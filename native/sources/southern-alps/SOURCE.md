# Southern Alps / Kā Tiritiri o te Moana: Aoraki and Haupapa

A central South Island teaching section, not the whole Southern Alps.
[New Zealand Department of Conservation](https://www.doc.govt.nz/parks-and-recreation/places-to-go/canterbury/places/aoraki-mount-cook-national-park/)
identifies Aoraki / Mount Cook and Haupapa / Tasman Glacier in this part
of the range. Keep the broad range ID `mountain-ranges-1159104623` and
separate original peak ID `mountain-peaks-1159107729`.
The original legacy pin is not moved by this model. A separate quiz-data
correction updates the official 3,724 m value using
[University of Otago's survey](https://www.otago.ac.nz/surveying/research/geodetic/aoraki2013-surveying-the-height-of-aoraki-mt-cook)
and [the New Zealand Geographic Board](https://www.linz.govt.nz/sites/default/files/nzgb_frameworks-v10_20180615.pdf#page=6).
The previous catalog value of 3,754 m was outdated. No height is asserted on the
model's label. The sampled official pin is ~3,653 m on this downsampled
grid, while the old generalized point is ~2,652 m; neither is a survey.

- **Terrain:** Sourced from the [LINZ Data Service](https://data.linz.govt.nz/layer/121859-new-zealand-lidar-1m-dem/),
  licensed by Toitū Te Whenua Land Information New Zealand for reuse
  under CC BY 4.0. Used public national mosaic STAC files BX15 and BX16
  under `new-zealand/new-zealand/dem_1m/2193`. Source assets verify as
  metadata checksums `34ab9db8760821f594adf0b54bf489015e3ae872777e4f7a2110bb7f5562575d`
  and `8a3f91c3c2abc01a733a614950cb6f45048a82c5a9b42217aae256cffde23ab6`.
  These are pinned published COG checksums, not hashes of complete
  local files; the cutout uses GDAL range reads. Capture coverage shows
  Canterbury LiDAR 2020–2025 and West Coast LiDAR 2020–2024, provided
  under the same licence. Cutout command:
  `gdalwarp -of GTiff -t_srs EPSG:4326 -te 170.074 -43.720 170.381 -43.456 -ts 250 249 -ovr AUTO -r bilinear -dstnodata -9999 -co COMPRESS=DEFLATE BX15.tiff BX16.tiff linz-aoraki-raster.tif`.
  Verified no no-data cells across the crop. The bundled teaching shape
  is not 1 m terrain: 250 × 249 samples, 123,504 triangles, 1.19×
  relief, illustrative colour. Cutout SHA-256 is
  `522022797e6a8f67b808bf8e3a2f6f20c741b784bd9020c5ddce76f83c35dd38`.
- **Historic ice:** [RGI 7.0 dataset](https://doi.org/10.5067/f6jmovy5navz)
  from NASA NSIDC DAAC, CC BY 4.0; [UNESCO region 18 archive](https://ihp-wins.unesco.org/en/dataset/randolph-glacier-inventory-rgi-7-0-glacier-product/resource/2a2044d1-2fd8-497e-b9b7-cd23a431bb66),
  SHA-256 `a5a88f4a9cffb194dfdc480bfcbb34d975754bd61656497889f2e2e4ceef55ce`.
  RGI unnamed `RGI2000-v7.0-G-18-01871`, GLIMS `G170307E43519S`,
  submission 749, date **2000-04-13**. This is the unique RGI polygon
  intersecting the [official Haupapa name point](https://gazetteer.linz.govt.nz/place/54358)
  and matches the documented glacier east of Aoraki. The
  [RGI method](https://www.glims.org/rgi_user_guide/regions/rgi18.html)
  explains why this RGI date differs from the underlying 2016 inventory:
  they remapped large glaciers to Landsat near 2000. All 104 rings
  preserved with 13 m topology-respecting simplification; both maps
  close true rings with even-odd fill. Not the current ice edge.
- **Water and names:** [Tasman Lake LINZ Topo50](https://data.linz.govt.nz/layer/50293-nz-lake-polygons-topo-150k/)
  polygon `t50_fid=5002933`, CC BY 4.0, cross-matched to the
  [official name record](https://gazetteer.linz.govt.nz/place/5823).
  Source-specific snapshot only, not real-time. On the 3D mesh, dark
  blue is that lake outside the turquoise 2000 ice overlay, so where
  the two source dates overlap the historic overlay remains readable.
  Named 3D annotations are from the NZ Gazetteer, including official
  [Aoraki / Mount Cook](https://gazetteer.linz.govt.nz/place/7297).
