"""Prepare source-attributed site outlines, not official UNESCO property limits."""
import argparse
import hashlib
import json
import re
from pathlib import Path
from shapely import Point
from shapely.errors import GEOSException
from osm_polygon_geometry import closed_way_outline, polygon_coordinates, polygon_from_members, read_relation

SNAPSHOTS = (
    ("heritage-120", 3531450, 25, "ef1e3896a3f3f853a52e8c77383f674bd2c3c1393fe477216e07d5a61ca012ff"),
    ("heritage-147", 2386081, 14, "64ced876537dbe801a1f39d36279b96a9daf051dea0f3565472ff27f49292f82"),
    ("heritage-156", 4475047, 24, "e540b8e4d8c4b8e26ac8bc1e5c69fe085fc98a7edc5e0ba00373cbf5bd819542"),
    ("heritage-28", 1453306, 35, "6c2607736f7f7f5dc65bf8ec97b2ecc9aa5a53a43f85e3747e5ebdd72802ed50"),
    ("heritage-303", 8787709, 22, "f1bbdd1cbbcb10530ad31b94a604672baa7a2564b940e77a23b365d0e9b0f58f"),
    ("heritage-308", 1643367, 63, "39344608074eb9f90f18385ef7889031e39184b84b93eba2276b159b7b31f36c"),
    ("heritage-64", 546717, 20, "2c27bfd09adff6479803033a909c3f9359693f504e09281dec4c400b9561a163"),
    ("heritage-76", 2163707, 29, "e9cd5dbd4f64a7496113cad9147905deee4555f308057cfc751e6297a65df7b8"),
    ("heritage-9", 3308134, 10, "fa4c8d65aae68e764d91b3f9c372ea34cecba84e1810fcdbb64d9813a98d48ea"),
)

def refine_boundary(geometry, anchor, tolerance, refine):
    # A tighter tolerance preserves more observed geometry. Never relax the
    # displacement cap or substitute a hull to force a reference to qualify.
    factors=(1,.5,.25,.125) if refine else (1,)
    for factor in factors:
        trial=tolerance*factor
        shape=geometry.simplify(trial,preserve_topology=True)
        covers=shape.covers(anchor)
        if not covers:
            assert refine, "Generalization lost the catalog location"
            continue
        if geometry.boundary.hausdorff_distance(shape.boundary) > trial*1.01:
            assert refine, "Too much boundary displacement"
            continue
        coordinates=polygon_coordinates(shape)
        if refine and sum(len(ring) for part in coordinates for ring in part)>5000:
            continue
        return shape, coordinates, trial
    raise AssertionError("No source outline within displacement and vertex budgets")


def select_boundary(source, site, element_id, version, digest, refine, scope, ref_whc=None, wikidata=None):
    ident=site["id"]
    data=(source/f"{ident}-{element_id}.json").read_bytes()
    assert hashlib.sha256(data).hexdigest()==digest, "Source response changed"
    if scope == "archaeological-citadel":
        assert ident.startswith("wonder-") and site["category"] == "Wonders"
        assert re.fullmatch(r"\d+", ref_whc or "") and re.fullmatch(r"Q\d+", wikidata or "")
        raw,geometry=closed_way_outline(data,element_id,version)
        tags=raw["tags"]
        assert tags.get("historic")=="archaeological_site" and tags.get("wikidata")==wikidata
        assert tags.get("name:en")==site["name"] and tags.get("ref:whc")==ref_whc
        # Interior validation point only. The projector separately checks the
        # existing rounded game pin against this outline and does not move it.
        anchor=geometry.representative_point()
        longitude,latitude=anchor.x,anchor.y
        primitive="way"
    else:
        raw,elements=read_relation(data,element_id,version)
        tags=raw["tags"]
        assert tags.get("ref:whc")==ident.removeprefix("heritage-"), "No exact OSM World Heritage reference ID"
        assert tags.get("boundary") in ("protected_area","national_park")
        if scope == "archaeological-sanctuary":
            assert site["collection"]=="Cultural World Heritage"
            assert tags.get("historic")=="archaeological_site" and tags.get("boundary")=="protected_area"
        else:
            assert scope=="protected-area"
            assert site["collection"] in ("Natural World Heritage","Mixed World Heritage")
        geometry=polygon_from_members(raw,elements)
        longitude,latitude=site["longitude"],site["latitude"]
        anchor=Point(longitude,latitude)
        primitive="relation"
    assert geometry.covers(anchor), "Study location falls outside the mapped area"
    west,south,east,north=geometry.bounds
    degrees=max(east-west,north-south)
    assert 0<degrees<10, "Recheck the intended scope before projecting"
    if scope in ("archaeological-sanctuary","archaeological-citadel"):
        # A small site can retain every source vertex rather than rounding its outline away.
        generalized, rings, tolerance = geometry, polygon_coordinates(geometry), 0
        assert sum(len(ring) for polygon in rings for ring in polygon) <= 5000
    else:
        tolerance=min(.001, max(.00004,degrees/1500))
        generalized,rings,tolerance=refine_boundary(geometry,anchor,tolerance,refine)
    result=dict(id=ident,name=site["name"],**{primitive:element_id},version=version,sourceSha256=digest,
        mapSource=f"https://www.openstreetmap.org/{primitive}/{element_id}",rawSource=f"https://api.openstreetmap.org/api/0.6/{primitive}/{element_id}/full.json",
        bounds=generalized.bounds,sourceReferenceLonLat=[longitude,latitude],simplificationDegrees=tolerance,
        geometry=dict(type="MultiPolygon",coordinates=rings))
    if scope != "protected-area":
        result["scope"] = scope
    if ref_whc:
        result["refWhc"] = ref_whc
    return result


def main():
    if not __debug__:
        raise RuntimeError("Source checks require assertions")
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("snapshot_directory",type=Path)
    p.add_argument("catalogue",type=Path)
    p.add_argument("output",type=Path)
    p.add_argument("--receipts",type=Path,help="Pinned collection of a different batch of complete OSM relation responses")
    p.add_argument("--refine",action="store_true",help="Try tighter source tolerances without relaxing the displacement or vertex bounds")
    args=p.parse_args()
    recipes=[(*entry, "protected-area", None, None) for entry in SNAPSHOTS]
    if args.receipts:
        fetched=json.loads(args.receipts.read_text(encoding="utf8"))["available"]
        recipes=[(r["id"],r["way"] if "way" in r else r["relation"],r["version"],r["sourceSha256"],
            r.get("scope","protected-area"),r.get("refWhc"),r.get("wikidata")) for r in fetched]
        assert len({r[0] for r in recipes})==len(recipes), "More than one relation for a site"
        assert all(
            re.fullmatch(r"(?:heritage-\d+|wonder-[a-z0-9-]+)", i) and int(n)>0 and int(v)>0 and
            re.fullmatch(r"[a-f0-9]{64}", sha) and scope in ("protected-area","archaeological-sanctuary","archaeological-citadel")
            for i,n,v,sha,scope,_,_ in recipes
        )
    catalogue=json.loads(args.catalogue.read_text(encoding="utf8"))
    atlas={site["id"]:site for site in (catalogue if isinstance(catalogue,list) else catalogue["features"])}
    rows=[]
    held=[]
    for ident,element_id,version,digest,scope,ref_whc,wikidata in recipes:
        try:
            row=select_boundary(args.snapshot_directory,atlas[ident],element_id,version,digest,args.refine,scope,ref_whc,wikidata)
            rows.append(row)
            print("OK",row["id"],row["name"],len(row["geometry"]["coordinates"]))
        except (AssertionError, KeyError, StopIteration, GEOSException) as exc:
            held.append(dict(id=ident,reason=str(exc) or type(exc).__name__))
            print("HELD",ident,held[-1]["reason"])
    assert rows, "No boundary candidates passed"
    output=dict(license="ODbL-1.0",attribution="© OpenStreetMap contributors",rows=rows,held=held)
    args.output.write_bytes((json.dumps(output,separators=(",",":"),ensure_ascii=False)+"\n").encode("utf8"))

if __name__=="__main__":
    main()
