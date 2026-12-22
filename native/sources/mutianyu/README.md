# Mutianyu mapping and study-model sources

The app shows a **local sample** of the Great Wall, not the full UNESCO
property, the full line of the Wall or a surveyed model. The retained
catalog IDs are wonder-great-wall and heritage-438.

- The derived vector files in this directory and the packaged
  mutianyu-traces-odbl.json are **© OpenStreetMap contributors** and
  licensed under the [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/).
  [Required contributor credit and license details](https://www.openstreetmap.org/copyright).
  The exact selected fragments are in wall-lines.geojson and the
  exact sampled alignment and watchtower footprints in wall-section.json.
  The data are separate from the Natural Earth map database and app code.
  The collection records the bounded source URL and its response hash.
  Separate ways are not joined, and uncertain fragments are omitted.
- Only Mutianyu Towers 8–10 are included in the interactive section.
  Masonry, parapets, vegetation and unsurveyed dimensions are original
  illustrative modelling, not a scan, and must not be used for navigation.
  [UNESCO property description](https://whc.unesco.org/en/list/438/) and
  [Mutianyu site description](https://en.mutianyugreatwall.com/article/4DnhqEdbIOy)
  provide history and architectural context.
- Ridge relief uses the two Terrarium tiles listed with exact source URLs
  and hashes in terrain-tiles.json. See the
  [Mapzen Terrain Tiles registry](https://registry.opendata.aws/terrain-tiles/)
  and [source attribution](https://github.com/tilezen/joerd/blob/master/docs/attribution.md).

Regenerate the Android linework from repository root:

    node native/tools/project-mutianyu.mjs native/sources/mutianyu/wall-lines.geojson native/app/src/main/assets/mutianyu-traces-odbl.json

Rebuild the illustrative 3D section in a scratch directory using
native/tools/pack-mutianyu-detail.py and Blender. Copy wall-section.json
to scratch as mutianyu-section.json. Store the two verified PNGs under
scratch/terrarium, named 13496-6176.png and 13497-6176.png, along with
terrain-tiles.json as attribution-inputs.json. Run the script with
the scratch path and --blender pointing to the Blender executable.
Verify the exported GLB and named anchors before moving them into Godot.

## Wider wall map

The wider option uses 8,078 separately mapped wall ways from
[OpenStreetMap relation 318110](https://www.openstreetmap.org/relation/318110),
version 933. It omits towers, forts, other unrelated objects, uncertain
FIXME ways and area-only entities. It does not attempt to restore vanished
sections or bridge gaps. The linework is simplified independently per
way at 45 m for wider-scale use; the Mutianyu teaching map remains more
detailed and highlights the exact underlying 3D section.

The ODbL source link and checksum are carried in great-wall-overview.geojson,
which contains the complete derived geometry used by the app. The official
[Jiayuguan](https://whc.unesco.org/en/documents/119891/) and
[Shanhaiguan](https://whc.unesco.org/en/documents/119888/) reference maps
help corroborate the endpoints; no UNESCO map images are redistributed.

    python native/tools/pack-wall-overview.py raw-osm-relation.json native/sources/mutianyu/great-wall-overview.geojson
    node native/tools/project-wall-overview.mjs native/sources/mutianyu/great-wall-overview.geojson native/app/src/main/assets/wall-overview-odbl.json
