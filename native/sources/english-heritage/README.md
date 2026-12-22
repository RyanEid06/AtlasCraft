# Historic England heritage core areas

[Historic England's World Heritage polygons](https://www.data.gov.uk/dataset/3ac5c299-6805-476b-af9b-90aadec5e7b4/historic-england-world-heritage-sites)
are published under the UK Open Government Licence 3.0. The [publisher's
terms](https://historicengland.org.uk/terms/website-terms-conditions/open-data-hub/)
require credit for Historic England and the underlying Ordnance Survey data.
The asset and its visible map credit preserve both. This is Historic England's
interpretation, not a reproduction from the UNESCO website, a legal survey,
or endorsement of AtlasCraft.

Source layer 10 from the National Heritage List for England view, retrieved
2026-12-22, WGS84, seven decimal places. Its 28 public rows contain nineteen
Core Area geometries and nine separate Buffer Zone geometries; the latter
were not included. The pinned input receipt records the exact raw response
digest. Fifteen of the nineteen core rows match an existing stable AtlasCraft
reference and contain its original anchor. The remaining four are held,
without guessed shapes or replacement anchors.

The packed asset is separate from the OpenStreetMap ODbL dataset.
To reproduce both charts from the compact committed input:

    node native/tools/project-english-heritage.mjs native/app/src/main/assets/heritage-core-ogl.json
