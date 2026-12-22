"""Extract an exact local river view from complete, pinned OSM multipolygons."""
import argparse
import hashlib
import json
from pathlib import Path

from shapely import LineString, MultiPolygon, box, normalize, orient_polygons
from shapely.ops import polygonize_full, unary_union

RECIPES = {
    "niagara": ("waterfall-niagara", "Niagara River", [-79.087,43.071,-79.062,43.091], [
        (103659,24,"a466e090d027e870470a7bad0ac1093c9e4fb81abd8bf8e9c9303d325f0941e0"),
        (6463587,11,"8a7129051cc8f513a0aa639cd87cddd343b16b9175979f20c55185ebebc2c604"),
    ]),
    "victoria": ("waterfall-victoria", "Zambezi River near Victoria Falls", [25.835,-17.934,25.871,-17.912], [
        (49740,95,"42b03852709f011abc9f89dd13d192cc8121853ba64cb6b69a4e63cb3933e1fc"),
        (20506610,1,"8c3d761338d579c853c53f47f5de16ecffd32ebd30f43bbeaefad7e3d10110d5"),
        (20506611,1,"0c6a1e3deeacaf035360afaa75e0ae9a81bda0e2ca5e96f35b20ffd7898c2114"),
    ]),
    "iguazu": ("wonder-iguazu-falls", "Iguazú River near the falls", [-54.466,-25.712,-54.422,-25.670], [
        (94184,16,"74359125feec2366b0a24f4ba666fd4db71301b7df92d527c4358bf25be48a57"),
        (3461132,19,"2db4ba7602eda07e6375f31f873311f734947b5972df1a4ec962a9957c640e40"),
        (7937990,6,"0d38e1d79ba6b56aae36c6531cca042409fda1be5c1a2dd977a94ab9038d7c49"),
    ]),
}

def parse_relation(raw, relation_id, version, clipping):
    elements = json.loads(raw)["elements"]
    nodes = {e["id"]:(e["lon"],e["lat"]) for e in elements if e["type"]=="node"}
    ways = {e["id"]:e["nodes"] for e in elements if e["type"]=="way"}
    r = next(e for e in elements if e["type"]=="relation" and e["id"]==relation_id)
    assert r["version"] == version and r["tags"]["type"] == "multipolygon"
    assert r["tags"]["natural"] == "water"
    def rings(role):
        relevant=[m for m in r["members"] if m["role"]==role]
        if not relevant:
            return unary_union([])
        assert all(m["type"]=="way" and m["ref"] in ways for m in relevant)
        lines=[LineString([nodes[n] for n in ways[m["ref"]]]) for m in relevant]
        polys,cut,dangles,invalid=polygonize_full(lines)
        assert cut.is_empty and dangles.is_empty and invalid.is_empty, (
            relation_id, role, len(cut.geoms),len(dangles.geoms),len(invalid.geoms))
        assert not polys.is_empty, "Never invent missing banks from partial source geometry"
        return unary_union(list(polys.geoms)).intersection(clipping)
    outer=rings("outer")
    inner=rings("inner")
    assert inner.difference(outer).area <= 1e-12, "Island outside the qualified river polygon"
    result=outer.difference(inner)
    assert result.is_valid
    return result

def extract(source_directory, recipe):
    atlas_id,name,bounds,specs=RECIPES[recipe]
    clipping=box(*bounds)
    sections=[]
    receipts=[]
    for ident,version,digest in specs:
        raw=(source_directory/f"{recipe}-water-{ident}.json").read_bytes()
        assert hashlib.sha256(raw).hexdigest()==digest, f"Source response changed: {ident}"
        sections.append(parse_relation(raw,ident,version,clipping))
        receipts.append(dict(id=ident,version=version,url=f"https://api.openstreetmap.org/api/0.6/relation/{ident}/full.json",sha256=digest))
    study_water=orient_polygons(normalize(unary_union(sections)))
    assert not study_water.is_empty and study_water.is_valid and study_water.geom_type in ("Polygon","MultiPolygon")
    polygons=[study_water] if study_water.geom_type=="Polygon" else list(study_water.geoms)
    def points(ring):
        return [[round(x,7),round(y,7)] for x,y in ring.coords]
    rings=[[points(p.exterior),*(points(h) for h in p.interiors)] for p in polygons]
    rounded=MultiPolygon([(r[0],r[1:]) for r in rings])
    assert rounded.is_valid and not rounded.is_empty, "Grid rounding must not create overlaps or invalid rings"
    print(f"{recipe}: {len(rings)} context areas, {sum(map(len,rings))} rings, {max(0, sum(s.area for s in sections)-study_water.area):.10g} square degrees of source overlap unioned")
    return dict(license="ODbL-1.0",attribution="© OpenStreetMap contributors",atlasId=atlas_id,
        scope=name,clipBounds=bounds,sources=receipts,type="MultiPolygon",coordinates=rings)

def main():
    if not __debug__:
        raise RuntimeError("Source validation requires assertions")
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("recipe",choices=RECIPES)
    parser.add_argument("source_directory",type=Path)
    parser.add_argument("output",type=Path)
    args=parser.parse_args()
    data=extract(args.source_directory,args.recipe)
    args.output.write_bytes((json.dumps(data,separators=(",",":"),ensure_ascii=False)+"\n").encode("utf8"))

if __name__=="__main__":
    main()
