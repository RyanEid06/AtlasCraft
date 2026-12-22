# Grand Teton: summit above Jackson Hole

Existing roster ID mountain-peaks-1159106281, unchanged 4,199 m quiz answer,
legacy map anchor and location; source added, USGS
https://www.usgs.gov/geology-and-ecology-of-national-parks/grand-teton-national-park
lists 4,199m / 13,775ft, highest Teton summit. Some NPS descriptions list
13,770ft (https://www.nps.gov/places/000/grand-teton.htm). Retain and openly
label the existing USGS value rather than conflate the reported heights.

- Public-domain USGS 3DEP bounded dynamic output 1024x1024 float32, WGS84
  bbox [-110.860,43.700,-110.730,43.780], all elevation cells valid.
  Original SHA 58f3026c156d9792ebe53b13000145b71f0d9bc4c99d7953a8b792154424eb90.
  Broad 341x341 every-third exact output post (X 0..1020, Y 1..1021),
  ~29–31m spacing, preserves exact observed maximum 4193.456m and base
  2027.228m (not a surveyed summit claim). Finer independent 361x361
  native-post crop (X 273..633, Y 316..676), ~9–10m spacing, no new
  interpolated elevation samples, same measured summit, bounds nested within
  wide source. Geometry 116,281/130,321 posts; 231,200/259,200 triangles.
- Real same-date 6 intersecting NAIP tiles, July 19 2022, 0.6m original.
  Broad actual image SHA 973f6730d7e761c606a2ed953e6a7fd5b1ed0e2fba097a5c4eeb0c46695a8882
  matches original terrain source extent; a separately acquired 1024px
  finer aerial crop SHA bd6e1d6b44c4f37cac03de3be389841ab4437d1eba897e1bbb6722dbac6917b7
  covers exact detail source pixel edges with ~3.60x3.06m source output,
  remapped center-to-center to terrain sample bounds (box recorded in
  manifest). Actual true colour, limited edge fade, no synthetic snow,
  no exaggerated vertical scale or survey of present glacier conditions.
- Four measured contours in both atlas projections: 3,400m encloses both
  Grand and Middle; 3,600 and 3,800m rings distinct; 4,000m only Grand.
  The dashed box marks the wider field and the 3D visit opens closer.
- Middle Teton is a named separate summit southwest of Grand Teton;
  USGS GNIS ID 1601431 official high-point coordinate lon -110.8112917,
  lat 43.7299004. Rendered contextual marker uses a measured local high
  post within 11m (3895.674m sampled, not a reference height); remains
  independent of the Grand Teton quiz ID. NPS context
  https://www.nps.gov/places/000/grand-teton.htm; no inferred climbing trail.
- Phil Stoffer public-domain USGS photo, approximately 2003, full original
  1200x900 frame SHA 1471ca39ff883136ef8ea0a8b85a238cbd24664422da24ad0c501d3136d1d407,
  credited https://www.usgs.gov/media/images/grand-tetons-national-park-19;
  shows Grand Teton rising over Jackson Hole. Full picture encoded
  240,210-byte WebP, no invented scene or textual height copied from photo.
- Blender reference mesh scratch SHAs: broad
  14038d8884ce3d1d019744132216e7288682bd3fee8096b5a1a589d2e7720786;
  detail 190ab85c433f7d94c19a04358d5edc63ec12574ca061fc58dc09faca2484a80f.
  Three angled previews of both fields inspected, northeast chosen for
  distinctive jagged face. Broad grid 266,843 bytes / texture 247,184;
  detail grid 285,913 / 243,612-byte actual finer texture Q80. Source URLs,
  receipt hash, grid sizes, imagery extent and actual texture/height hashes
  recorded in source-manifest.json. Historical imagery, not live weather.

Exact R1b Android debug SHA 8b402c26ab023de34ac9bb2cb6c168d3412c16d589a924cb90e8c07f6fc21d49: 8 real offline lesson/legacy routes passed; actual displayed fine source 130,321 posts, Middle Teton opens 116,281-post wider surface, marker moved 466.0px, exact Reset, 72.44% orbit and same selected map Back. 320dp/200% type: default 673x651 terrain viewport, readable controls and source credit, actual Middle Teton switch, 54.86% compact orbit and same-map return. Original display restored. This is not physical-device or all-art verification.
