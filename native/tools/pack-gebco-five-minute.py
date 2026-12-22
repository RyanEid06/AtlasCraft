#!/usr/bin/env python3
"""Build a five-arc-minute sampled, offline tile index from GEBCO_2026 DAP2 data."""
from argparse import ArgumentParser
from hashlib import sha256
from pathlib import Path
import json
import struct
import numpy as np

ROWS = 2160
COLS = 4320
ROWS_PER_BAND = 270
STEP = 1/12
SOURCE_OFFSET = 10.5/240

def dap2_banded_grid(path, row_start):
    response = path.read_bytes()
    dds, separator, binary = response.partition(b"\nData:\n")
    if not separator or b"Int16 elevation" not in dds:
        raise ValueError(f"{path.name}: not the intended GEBCO DAP2 response")
    view = memoryview(binary)
    offset = 0
    def xdr_array(n, dtype):
        nonlocal offset
        counts = struct.unpack_from(">II", view, offset)
        if counts != (n, n):
            raise ValueError(f"{path.name}: XDR counts {counts}, wanted {(n, n)}")
        offset += 8
        array = np.frombuffer(view, dtype=dtype, count=n, offset=offset)
        offset += n*array.dtype.itemsize
        return array
    z = xdr_array(ROWS_PER_BAND * COLS, ">i4").reshape(ROWS_PER_BAND, COLS)
    lat = xdr_array(ROWS_PER_BAND, ">f8")
    lon = xdr_array(COLS, ">f8")
    if offset != len(view):
        raise ValueError(f"{path.name}: unaccounted trailing values")
    np.testing.assert_allclose(lat, -90 + SOURCE_OFFSET + STEP*(row_start+np.arange(ROWS_PER_BAND)),
                               atol=5e-8, rtol=0)
    np.testing.assert_allclose(lon, -180 + SOURCE_OFFSET + STEP*np.arange(COLS), atol=5e-8, rtol=0)
    if z.min() < -12000 or z.max() > 9000:
        raise ValueError(f"{path.name}: out-of-range or missing elevations")
    return z, lat, lon, sha256(response).hexdigest()

def main():
    p=ArgumentParser(description=__doc__)
    p.add_argument("bands", type=Path)
    p.add_argument("output", type=Path)
    a=p.parse_args()
    digest = []
    out=None
    for num in range(ROWS // ROWS_PER_BAND):
        f=a.bands/f"elevation-band-{num}.dods"
        z, lat, lon, fp = dap2_banded_grid(f, num*ROWS_PER_BAND)
        if out is None:
            out=bytearray(struct.pack("<8sHHfff",b"ATLASDEM",COLS,ROWS,float(lat[0]),float(lon[0]),STEP))
        out.extend(z.astype("<i2",copy=False).tobytes())
        digest.append({"band":num,"sha256":fp,"min_m":int(z.min()),"max_m":int(z.max())})
    if len(out) != 24 + ROWS * COLS * 2:
        raise ValueError("Incomplete global grid")
    a.output.write_bytes(out)
    metadata={"name":"GEBCO_2026 Grid, resampled to five arc-minutes",
      "attribution":"GEBCO Bathymetric Compilation Group 2026 (2026). The GEBCO_2026 Grid - a continuous terrain model for oceans and land at 15 arc-second intervals.",
      "doi":"10.5285/4f68d5c7-45eb-f999-e063-7086abc036fa",
      "terms":"https://www.gebco.net/data-products/gridded-bathymetry/terms-of-use",
      "intended_use":"Educational generalized relief; not for navigation",
      "sample_arc_minutes":5,"width":COLS,"height":ROWS,"bytes":len(out),
      "sha256":sha256(out).hexdigest(),"bands":digest}
    a.output.with_suffix(".json").write_text(json.dumps(metadata,indent=2)+"\n",encoding="utf-8")
    print(json.dumps({k:v for k,v in metadata.items() if k!="bands"}))
if __name__=="__main__":
    main()
