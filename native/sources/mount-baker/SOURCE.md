# Mount Baker: glaciated summit and Sherman Crater

Existing roster ID mountain-peaks-1159106239, retained 3,286 m answer and
original legacy map anchor; source updated to official USGS
https://www.usgs.gov/volcanoes/mount-baker/ (highest North Cascades peak).
Separate Smithsonian volcano ID volcano-321010 untouched.

- Public-domain USGS 3DEP bounded dynamic output, 1024x1024 float32
  WGS84 bbox [-121.890,48.725,-121.745,48.820], no missing cells.
  Exact source height raster SHA 44321d5979859f6dfae75121543f4407d5f1429c35130e14c4d9af6d40dd6694.
  Grid uses every third output pixel centre from indices 1..1021 in
  each direction (341x341, ~31 m), preserving measured maximum 3284.086 m.
  Measured grid heights are not a new summit survey and acquisition dates
  of individual elevation pixels are not established by the dynamic service.
- True matching natural-colour NAIP imagery: all 12 intersectors dated
  September 27 2017, 1m source. Actual downloaded raster SHA
  50765018d78b5ebbf91a689347554f59d0cc88b4f5b86281324d8834bdffd0df.
  Output extent matches the USGS elevation raster exactly. Dated snow and
  ice, not live conditions or surveyed current glacier limits. Source crop,
  1024 WebP Q84, 34% measured terrain-gradient relief shade and narrow edge fade. No invented snow or geometry. Reproduced byte-for-byte by native/tools/shade-measured-aerial.py --crop 1 1 1022 1022 --strength .34 (texture SHA 5c0260af2caeaba4fcbfb96d4aa0e0f9ec7c1ef3c15831907afd7db6d678cf28); Blender compared 0%, 22%, 34% and 46%, selecting 34% for contrast on actual snow texture.
- Four closed measured summit contours in both atlas projections:
  2,200 / 2,600 / 3,000 / 3,200 m, not invented peak footprint.
- USGS names Sherman Crater approximately 800m south and 400m lower than
  summit https://www.usgs.gov/volcanoes/mount-baker/science/mount-baker-140000-years-ago-present.
  GNIS point ID 1525671, lon -121.8145899 lat 48.7692867:
  https://edits.nationalmap.gov/apps/gaz-domestic/public/search/names/1525671.
  The 3D marker is positioned at nearest actual grid post (about 9m away,
  2921.37m sampled elevation); the exact GNIS coordinate is retained.
  This is a named terrain landmark, not a surveyed crater boundary or trail.
- USGS public-domain Ken McGee historical photo of Sherman Crater left
  of actual summit, posted March 21 2001, capture date not stated:
  https://www.usgs.gov/media/images/sherman-crater-left-true-summit-mount-baker-wa.
  Original 1536x1024 JPEG SHA be57380749850d4a93a7ba9bca244660fd65283d3db83074511c592fea07546f.
  Full frame resized 1440x960, WebP, source and photographer preserved.
- Blender reference GLB scratch SHA 2d594d8644aa88543b46a7e465ae9f76013b156bf4839de64597f44385b039b2;
  116,281 actual posts / 231,200 triangles. Lossless grid 282,320 bytes,
  real shaded texture 243,150 bytes, offline credited photo 188,056 bytes.
  Source receipts and exact geometry in source-manifest.json.

Exact shaded R2 Android debug SHA afd6b2abc37d030b2ee200cac2cf66725396413262a19be81834044924455c37: six real offline routes passed (Baker focused and independent regional/volcano paths, Cascade, Sierra and Whitney). Actual crater marker 166.65px from summit, exact Reset, 52.92% orbit crop change, same map Back. 320dp/200% type: both buttons and credit visible, crater button responds, 54.37% orbit change and same-map return; display restored. 60ms decode/51ms mesh on one emulator, not sustained or physical device performance. This is a measured source-derived lesson, not full art signoff.
