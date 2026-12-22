"""Validate complete OSM polygon relations before projecting study geometry."""
import json
from math import isfinite

from shapely import LineString, MultiPolygon, normalize, orient_polygons
from shapely.ops import polygonize_full, unary_union

def read_relation(raw, relation_id, version):
    elements = json.loads(raw)["elements"]
    relation = next(e for e in elements if e["type"]=="relation" and e["id"]==relation_id)
    assert relation["version"] == version and relation["tags"]["type"] in ("multipolygon","boundary")
    return relation,elements

def closed_way_outline(raw, way_id, version):
    elements = json.loads(raw)["elements"]
    way = next(e for e in elements if e["type"] == "way" and e["id"] == way_id)
    assert way["version"] == version and len(way["nodes"]) >= 4 and way["nodes"][0] == way["nodes"][-1]
    # A closed way is a single outer member; use the same validation as a relation.
    boundary = polygon_from_members({"id": way_id, "members": [{"type": "way", "ref": way_id, "role": "outer"}]}, elements)
    return way, boundary

def polygon_from_members(relation, elements, clip=None):
    nodes={e["id"]:(e["lon"],e["lat"]) for e in elements if e["type"]=="node"}
    ways={e["id"]:e["nodes"] for e in elements if e["type"]=="way"}
    def rings(role):
        members=[m for m in relation["members"] if m["role"]==role]
        if not members:
            return unary_union([])
        assert all(m["type"]=="way" and m["ref"] in ways for m in members), "Incomplete relation members"
        points=[[nodes[n] for n in ways[m["ref"]]] for m in members]
        assert all(isfinite(x) and isfinite(y) and -180<=x<=180 and -90<=y<=90 for line in points for x,y in line)
        assert not any(abs(b[0]-a[0])>=180 for line in points for a,b in zip(line,line[1:])), "Chart seam needs separate verification"
        polygons,cut,dangles,invalid=polygonize_full([LineString(line) for line in points])
        assert cut.is_empty and dangles.is_empty and invalid.is_empty, (
            relation["id"], role, len(cut.geoms), len(dangles.geoms), len(invalid.geoms))
        assert not polygons.is_empty, "Do not invent missing relation boundaries"
        area=unary_union(list(polygons.geoms))
        return area.intersection(clip) if clip is not None else area
    outer,inner=rings("outer"),rings("inner")
    assert inner.difference(outer).area <= 1e-12, "A mapped interior ring is outside its boundary"
    result=outer.difference(inner)
    assert result.is_valid
    return result

def polygon_coordinates(geometry):
    area=orient_polygons(normalize(geometry))
    assert not area.is_empty and area.is_valid and area.geom_type in ("Polygon","MultiPolygon")
    polygons=[area] if area.geom_type=="Polygon" else list(area.geoms)
    def points(ring):
        return [[round(x,7),round(y,7)] for x,y in ring.coords]
    rings=[[points(p.exterior),*(points(h) for h in p.interiors)] for p in polygons]
    rounded=MultiPolygon([(r[0],r[1:]) for r in rings])
    assert rounded.is_valid and not rounded.is_empty, "Precision reduction must not create invalid rings"
    return rings
