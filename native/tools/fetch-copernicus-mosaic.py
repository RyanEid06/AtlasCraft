"""Stitch a bounded Copernicus crop from adjacent, verified native-post tiles.

No interpolation, missing-cell fill, shifting or seam smoothing is permitted.
The source receipts for each selected tile stay separate.
"""
import argparse
import importlib.util
import json
import math
from pathlib import Path
import numpy as np

spec = importlib.util.spec_from_file_location("cog", Path(__file__).with_name("fetch-copernicus-crop.py"))
cog_io = importlib.util.module_from_spec(spec)
spec.loader.exec_module(cog_io)

def stitch_verified_posts(tiles, dx, dy):
    assert tiles and math.isfinite(dx) and math.isfinite(dy) and dx > 0 and dy > 0
    tiles=[(np.asarray(x,dtype="float64"),np.asarray(y,dtype="float64"),np.asarray(a,dtype="float32"))
           for x,y,a in tiles]
    first_x=min(x[0] for x,_,_ in tiles)
    first_y=max(y[0] for _,y,_ in tiles)
    last_x=max(x[-1] for x,_,_ in tiles)
    last_y=min(y[-1] for _,y,_ in tiles)
    n=round((last_x-first_x)/dx)+1
    m=round((first_y-last_y)/dy)+1
    assert 2<=min(n,m)<=max(n,m)<=400
    longitude=first_x+np.arange(n,dtype="float64")*dx
    latitude=first_y-np.arange(m,dtype="float64")*dy
    mosaic=np.full((m,n),np.nan,dtype="float32")
    for x,y,a in tiles:
        assert a.shape==(len(y),len(x)) and np.isfinite(a).all()
        i=np.rint((x-first_x)/dx).astype(int)
        j=np.rint((first_y-y)/dy).astype(int)
        assert (i>=0).all() and (i<n).all() and (j>=0).all() and (j<m).all()
        assert (np.diff(i)==1).all() and (np.diff(j)==1).all(), "Not a common native lattice"
        assert np.allclose(longitude[i],x,rtol=0,atol=1e-10) and np.allclose(latitude[j],y,rtol=0,atol=1e-10), "Not a common native lattice"
        selection=np.ix_(j,i)
        previous=mosaic[selection]
        present=~np.isnan(previous)
        assert np.array_equal(previous[present],a[present]), "Two native posts disagree at the seam"
        mosaic[selection]=a
    assert np.isfinite(mosaic).all(), "There is an uncovered post; never patch a DEM seam"
    return longitude,latitude,mosaic

def fetch(box, destination):
    west,south,east,north=box
    assert all(math.isfinite(x) for x in box)
    assert -180<=west<east<=180 and -90<=south<north<=90
    lon_tiles=range(math.floor(west),math.floor(math.nextafter(east,-math.inf))+1)
    lat_tiles=range(math.floor(south),math.floor(math.nextafter(north,-math.inf))+1)
    assert 2<=len(lon_tiles)*len(lat_tiles)<=4, "A mosaic needs two to four adjacent tiles"
    tiles=[]
    receipts=[]
    spacing=None
    for lat in lat_tiles:
        for lon in lon_tiles:
            tile=f"Copernicus_DSM_COG_10_{'S' if lat<0 else 'N'}{abs(lat):02d}_00_{'W' if lon<0 else 'E'}{abs(lon):03d}_00_DEM"
            src=cog_io.RangeSource(cog_io.ROOT+tile+"/"+tile+".tif")
            cog=cog_io.ClassicCog(src)
            if spacing is None: spacing=(cog.dx,cog.dy)
            assert (cog.dx,cog.dy)==spacing, "Different native post spacings; resampling disabled"
            piece=(max(west,cog.lon),max(south,cog.lat-(cog.height-1)*cog.dy),
                   min(east,cog.lon+(cog.width-1)*cog.dx),min(north,cog.lat))
            grid,post_grid=cog.crop(piece)
            x0,y0,x1,y1=post_grid
            x=cog.lon+np.arange(x0,x1,dtype="float64")*cog.dx
            y=cog.lat-np.arange(y0,y1,dtype="float64")*cog.dy
            tiles.append((x,y,grid))
            receipts.append(dict(source=src.url,etag=src.etag,ranges=src.receipts,post_grid=post_grid,
                actual_native_post_bounds=[float(x[0]),float(y[-1]),float(x[-1]),float(y[0])],
                height_shape=list(grid.shape),pixel_sha256_le_f32=cog_io.sha(grid.astype("<f4").tobytes())))
    x,y,grid=stitch_verified_posts(tiles,*spacing)
    report=dict(
        source="https://dataspace.copernicus.eu/explore-data/data-collections/copernicus-contributing-missions/collections-description/COP-DEM",
        dataset="Copernicus DEM GLO-30 (WorldDEM-30), exact native-post mosaic",
        components=receipts,requested_bounds=box,
        actual_native_post_bounds=[float(x[0]),float(y[-1]),float(x[-1]),float(y[0])],
        height_shape=list(grid.shape),pixel_sha256_le_f32=cog_io.sha(grid.astype("<f4").tobytes()),
        min_m=float(grid.min()),max_m=float(grid.max()),
        note="Two to four exact adjacent native crops. No interpolation or seam fill.")
    destination.mkdir(parents=True,exist_ok=False)
    np.savez_compressed(destination/"grid.npz",longitude=x,latitude=y,height_m=grid)
    (destination/"source.json").write_text(json.dumps(report,indent=2)+"\n",encoding="utf8")
    print(json.dumps(report))

def main():
    if not __debug__:
        raise RuntimeError("Source verification needs Python assertions")
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--bounds",nargs=4,required=True,type=float)
    parser.add_argument("--out",required=True,type=Path)
    args=parser.parse_args()
    assert not args.out.exists()
    fetch(args.bounds,args.out)

if __name__=="__main__":
    main()
