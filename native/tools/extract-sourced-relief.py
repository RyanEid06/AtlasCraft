"""Build compact, measured teaching contours from a verified native-post DEM crop.

Neither the crop's highest sample nor an authored anchor is a surveyed summit.
Open/clipped lines are deliberately excluded rather than closed artificially.
"""
import argparse
import hashlib
import importlib.util
import json
import math
from pathlib import Path
import re
import numpy as np

_spec = importlib.util.spec_from_file_location("summit_contours", Path(__file__).with_name("pack-summit-contours.py"))
_summit = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_summit)

def dist_sq(point, a, b):
    u, v = b[0] - a[0], b[1] - a[1]
    norm = u*u + v*v
    if not norm:
        return (point[0]-a[0])**2 + (point[1]-a[1])**2
    t = max(0, min(1, ((point[0]-a[0])*u + (point[1]-a[1])*v)/norm))
    return (point[0]-a[0]-t*u)**2 + (point[1]-a[1]-t*v)**2

def simplify_line(points, epsilon):
    if len(points) <= 2:
        return points
    i = max(range(1, len(points)-1), key=lambda p: dist_sq(points[p], points[0], points[-1]))
    if dist_sq(points[i], points[0], points[-1]) <= epsilon**2:
        return [points[0], points[-1]]
    return simplify_line(points[:i+1], epsilon)[:-1] + simplify_line(points[i:], epsilon)

def simplify_ring(ring, anchors, epsilon=.000075):
    assert ring[0] == ring[-1]
    pivot = max(range(1, len(ring)-1), key=lambda p: dist_sq(ring[p], ring[0], ring[0]))
    compact = simplify_line(ring[:pivot+1], epsilon)[:-1] + simplify_line(ring[pivot:], epsilon)
    assert compact[0] == compact[-1] and len(compact) >= 4
    assert all(_summit.contains(ring, anchor) and _summit.contains(compact, anchor) for anchor in anchors)
    deviation = max(math.sqrt(min(dist_sq(p, a, b) for a, b in zip(compact, compact[1:]))) for p in ring)
    assert deviation <= epsilon
    return compact, deviation

def signed_area(ring):
    return sum(x*v-u*y for (x,y),(u,v) in zip(ring,ring[1:])) / 2

def extract(directory, ids, anchors, levels):
    source = json.loads((directory/"source.json").read_text(encoding="utf8"))
    with np.load(directory/"grid.npz", allow_pickle=False) as rows:
        grid, x, y = rows["height_m"], rows["longitude"], rows["latitude"]
    h,w = grid.shape
    assert (h,w) == tuple(source["height_shape"]) and 2 <= min(h,w) <= max(h,w) <= 400
    assert np.isfinite(grid).all() and len(x)==w and len(y)==h
    assert hashlib.sha256(grid.astype("<f4").tobytes()).hexdigest() == source["pixel_sha256_le_f32"]
    west,south,east,north = source["actual_native_post_bounds"]
    np.testing.assert_allclose([x[0], y[-1], x[-1], y[0]], [west,south,east,north], atol=1e-10, rtol=0)
    assert len(ids) == len(anchors) and len(ids) == len(set(ids))
    assert all(re.fullmatch(r"[-a-z0-9]{1,100}", i) for i in ids)
    assert all(west < lon < east and south < lat < north for lon,lat in anchors)
    assert levels == sorted(set(levels))
    row,col = (int(i) for i in np.unravel_index(np.argmax(grid), grid.shape))
    data = grid.tolist()
    def to_wgs(point):
        i,j = point
        return [round(west+i*(east-west)/(w-1),7),round(north-j*(north-south)/(h-1),7)]
    bands=[]
    for lev in levels:
        choices = [line for line in _summit.contours(data, lev) if _summit.contains(line, (col, row))]
        assert choices, f"No genuine closed source loop at {lev} m"
        line = [to_wgs(p) for p in max(choices,key=lambda r:abs(signed_area(r)))]
        assert all(west<=lon<=east and south<=lat<=north for lon,lat in line)
        compact, delta = simplify_ring(line, anchors)
        print(f"{lev} m: {len(line)} -> {len(compact)} source line points; max deviation {delta:.8f}°")
        bands.append({"elevationM":lev,"line":compact})
    return {"featureIds":ids,"bounds":[west,south,east,north],"bands":bands,
            "source":source["source"],"sourceSha256":source["pixel_sha256_le_f32"],
            "checksumOf":"verified little-endian float32 native crop, not full tile",
            **({"componentReceipts":source["components"]} if "components" in source else
               {"sourceEtag":source["etag"],"rangeReceipts":source["ranges"]})}

def main():
    _summit.test()
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("crop",type=Path);p.add_argument("out",type=Path)
    p.add_argument("--id",action="append",required=True)
    p.add_argument("--anchor",action="append",nargs=2,type=float,required=True)
    p.add_argument("--levels",nargs="+",required=True,type=int)
    a=p.parse_args()
    data=extract(a.crop,a.id,a.anchor,a.levels)
    a.out.write_bytes((json.dumps(data,separators=(",",":"))+"\n").encode("utf8"))

if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Run with assertions enabled")
    main()
