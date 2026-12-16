#!/usr/bin/env python3
"""Validate and pack eight official NOAA ETOPO latitude bands."""
from argparse import ArgumentParser
from pathlib import Path
import struct, hashlib
import numpy as np
from scipy.io import netcdf_file
parser = ArgumentParser(description=__doc__)
parser.add_argument("source", type=Path, help="Folder with the eight etopo-z-N.nc files")
parser.add_argument("output", type=Path)
args = parser.parse_args()
root = args.source
out=bytearray(struct.pack('<8sHHfff',b'ATLASDEM',1440,720,-90+1/120,1/120,.25))
for i in range(8):
    p=root/f'etopo-z-{i}.nc'
    with netcdf_file(p,mmap=False) as handle:
        la,lo,z=(handle.variables[k] for k in ('latitude','longitude','z'))
        assert (la.units,lo.units,z.units)==(b'degrees_north',b'degrees_east',b'meters'),(la.units,lo.units,z.units)
        assert la.shape==(90,) and lo.shape==(1440,) and z.shape==(90,1440)
        np.testing.assert_allclose(la[:],-90+1/120+(90*i+np.arange(90))*.25,atol=1e-6,rtol=0)
        np.testing.assert_allclose(lo[:],1/120+np.arange(1440)*.25,atol=1e-6,rtol=0)
        values=z[:]
        assert np.isfinite(values).all() and (values>=-12000).all() and (values<=9000).all()
        out += np.rint(values).astype('<i2').tobytes()
    print(p.name,hashlib.sha256(p.read_bytes()).hexdigest(),float(values.min()),float(values.max()))
digest=hashlib.sha256(out).hexdigest()
assert len(out)==2073624 and digest=='f5105185e394781c0760e8cc44f6da313e1d572d88112f68a19af6501039df5d',(len(out),digest)
args.output.write_bytes(out)
print('PASS',len(out),digest)
