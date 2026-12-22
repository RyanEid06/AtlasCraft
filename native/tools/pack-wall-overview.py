import argparse, json, math, hashlib
from collections import Counter
from pathlib import Path

SOURCE = "https://api.openstreetmap.org/api/0.6/relation/318110/full.json"
def simplify(points, tolerance_m=45):
    # Country-scale reference only. Each OSM way is simplified independently.
    if len(points) <= 2:
        return points
    mid_lat = math.radians(sum(y for _, y in points) / len(points))
    xy = [(x * 111195 * math.cos(mid_lat), y * 111195) for x,y in points]
    retain = {0, len(xy)-1}
    ends = [(0, len(xy)-1)]
    while ends:
        i, j = ends.pop()
        ax, ay = xy[i]
        vx, vy = xy[j][0]-ax, xy[j][1]-ay
        length = vx*vx+vy*vy
        farthest = tolerance_m*tolerance_m
        keep = None
        for k in range(i+1,j):
            px, py = xy[k][0]-ax, xy[k][1]-ay
            t = max(0,min(1,(px*vx+py*vy)/length)) if length else 0
            d = (px-t*vx)**2+(py-t*vy)**2
            if d > farthest:
                farthest, keep = d, k
        if keep is not None:
            retain.add(keep)
            ends.extend(((i,keep),(keep,j)))
    return [points[i] for i in sorted(retain)]
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("raw",type=Path)
    p.add_argument("output",type=Path)
    a=p.parse_args()
    blob=a.raw.read_bytes()
    data=json.loads(blob)["elements"]
    relation=next(r for r in data if r["type"]=="relation" and r["id"]==318110)
    assert (relation["tags"]["ref:whc"], relation["tags"]["name:en"])==("438","Great Wall of China")
    members={r["ref"] for r in relation["members"] if r["type"]=="way"}
    nodes={r["id"]:(r["lon"],r["lat"]) for r in data if r["type"]=="node"}
    rows=[]; rejected=Counter()
    for w in data:
        if w["type"]!="way" or w["id"] not in members: continue
        tags=w.get("tags",{})
        if tags.get("historic") not in {"citywalls","wall",None} or tags.get("man_made")=="tower":
            rejected["not tagged as an actual wall line"]+=1; continue
        if tags.get("barrier")!="city_wall" and tags.get("historic")!="citywalls":
            rejected["not tagged as a city wall"]+=1; continue
        if "fixme" in {k.lower() for k in tags} or tags.get("area")=="yes" or tags.get("construction"):
            rejected["uncertain, area-only or under construction"]+=1; continue
        if not all(i in nodes for i in w["nodes"]):
            rejected["unavailable coordinates"]+=1; continue
        coords=[nodes[i] for i in w["nodes"]]
        if not coords or not all(86<x<126 and 31<y<52 for x,y in coords):
            rejected["outside reference region"]+=1; continue
        line=[list(map(lambda v: round(v,5), pt)) for pt in simplify(coords)]
        if len(line)<2 or len(set(map(tuple,line)))<2:
            rejected["no readable line"]+=1; continue
        rows.append({"type":"Feature","id":w["id"],"geometry":{"type":"LineString","coordinates":line},"properties":{}})
    rows.sort(key=lambda x:x["id"])
    assert len(rows)>7000 and len({r["id"] for r in rows})==len(rows)
    points=[p for row in rows for p in row["geometry"]["coordinates"]]
    bbox=[min(x for x,y in points),min(y for x,y in points),max(x for x,y in points),max(y for x,y in points)]
    third=lambda label,lon,lat: sum(abs(x-lon)<.15 and abs(y-lat)<.15 for x,y in points)
    landmarks={"Jiayuguan":third("Jiayuguan",98.21616,39.80139),
               "Mutianyu":third("Mutianyu",116.56068,40.43583),
               "Shanhaiguan":third("Shanhaiguan",119.75248,40.00830)}
    assert all(landmarks.values()),landmarks
    a.output.write_text(json.dumps({"type":"FeatureCollection","bbox":bbox,"attribution":"© OpenStreetMap contributors",
       "license":"ODbL-1.0","licenseUrl":"https://opendatacommons.org/licenses/odbl/1-0/",
       "source":SOURCE,"sourceSha256":hashlib.sha256(blob).hexdigest(),"relationVersion":relation["version"],
       "simplificationM":45,"scope":"Generalized directly mapped wall fragments. Coverage is incomplete and does not reconstruct lost walls.",
       "features":rows},ensure_ascii=False,separators=(",",":"))+"\n",encoding="utf8")
    print(json.dumps({"ways":len(rows),"vertices":len(points),"points_near_reference_area":landmarks,
                      "excluded":dict(rejected),"bounds":bbox,"bytes":a.output.stat().st_size},indent=2))
if __name__=="__main__": main()
