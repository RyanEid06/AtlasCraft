"""Fetch a bounded native-post Copernicus GLO-30 crop, without full-tile transfer.

Requirements: Python 3, numpy, requests; Pillow for optional independent local
pixel comparison. The tool is offline-content preparation, never app runtime.
A request crossing tile edges is rejected rather than silently clipped.
"""
from pathlib import Path
import struct as S,math,hashlib,zlib,json,re,argparse
import numpy as np
import requests

if not __debug__:
    raise RuntimeError("Source verification requires Python assertions enabled.")

MAX_HEAD=65536
MAX_TILE=8*1024*1024
ROOT='https://copernicus-dem-30m.s3.amazonaws.com/'
def sha(x):return hashlib.sha256(x).hexdigest()
class RangeSource:
    def __init__(self, url):
        assert re.fullmatch(re.escape(ROOT)+r'(Copernicus_DSM_COG_10_[NS]\d{2}_00_[EW]\d{3}_00_DEM)/\1\.tif',url)
        self.url=url;self.session=requests.Session();self.etag=None;self.length=None;self.receipts=[]
    def read(self,offset,size):
        assert 0<=offset and 0<size<=MAX_TILE and (self.length is None or offset+size<=self.length)
        headers={'Range':f'bytes={offset}-{offset+size-1}','Accept-Encoding':'identity'}
        if self.etag:headers['If-Match']=self.etag
        with self.session.get(self.url,headers=headers,timeout=(10,60),stream=True) as r:
            assert r.status_code==206,(r.status_code,r.headers)
            match=re.fullmatch(r'bytes (\d+)-(\d+)/(\d+)',r.headers.get('Content-Range',''))
            assert match and tuple(map(int,match.groups()[:2]))==(offset,offset+size-1),r.headers
            total=int(match[3]);tag=r.headers.get('ETag')
            assert tag and (self.etag is None or self.etag==tag) and (self.length is None or total==self.length)
            self.etag=tag;self.length=total
            assert r.headers.get('Content-Encoding','identity')=='identity'
            value=r.raw.read(size+1)
            assert len(value)==size
        self.receipts.append({'offset':offset,'length':size,'sha256':sha(value)})
        return value
class ClassicCog:
    def __init__(self, source):
        self.source=source
        head=source.read(0,MAX_HEAD)
        assert head[:2] in (b'II',b'MM')
        endian='<' if head[:2]==b'II' else '>'
        magic,offset=S.unpack_from(endian+'HI',head,2)
        assert magic==42 and 8<=offset<MAX_HEAD-2
        count=S.unpack_from(endian+'H',head,offset)[0]
        assert 0<count<128 and offset+2+12*count+4<=MAX_HEAD
        tags={}
        for i in range(count):
            o=offset+2+i*12;tag,kind,n,p=S.unpack_from(endian+'HHII',head,o)
            if tag not in {256,257,258,259,277,284,317,322,323,324,325,339,33550,33922,34735}:continue
            fmt,width={3:('H',2),4:('I',4),12:('d',8)}[kind]
            assert 0<n<=1000
            loc=o+8 if n*width<=4 else p
            assert 0<=loc and loc+n*width<=MAX_HEAD
            tags[tag]=S.unpack_from(endian+fmt*n,head,loc)
        assert all(tags[k]==v for k,v in {258:(32,),259:(8,),277:(1,),284:(1,),317:(3,),339:(3,)}.items())
        self.width,self.height=tags[256][0],tags[257][0];self.tw,self.th=tags[322][0],tags[323][0]
        assert 180<=self.width<=3600 and 180<=self.height<=3600 and 64<=self.tw<=1024 and 64<=self.th<=1024
        self.nx=math.ceil(self.width/self.tw);self.ny=math.ceil(self.height/self.th)
        self.offsets,self.lengths=tags[324],tags[325]
        assert len(self.offsets)==len(self.lengths)==self.nx*self.ny
        assert all(0<off<source.length and 0<n<=MAX_TILE and off+n<=source.length for off,n in zip(self.offsets,self.lengths))
        geo=tags[34735];assert (2048,0,1,4326) in [geo[i:i+4] for i in range(4,len(geo),4)]
        assert (1025,0,1,2) in [geo[i:i+4] for i in range(4,len(geo),4)] # pixel is point
        self.dx,self.dy=tags[33550][:2];tie=tags[33922]
        assert tie[:3]==(0.,0.,0.) and self.dx>0 and self.dy>0
        self.lon,self.lat=tie[3:5]
        self.cache={}
    def tile(self,i,j):
        assert 0<=i<self.nx and 0<=j<self.ny
        k=j*self.nx+i
        if k in self.cache:return self.cache[k]
        raw=self.source.read(self.offsets[k],self.lengths[k]);length=self.tw*self.th*4
        inflater=zlib.decompressobj()
        b=inflater.decompress(raw,length+1)
        assert len(b)==length and inflater.eof and not inflater.unconsumed_tail and not inflater.unused_data
        # TIFF predictor 3 reverses horizontal byte differencing and plane order.
        q=np.cumsum(np.frombuffer(b,dtype='uint8').reshape(self.th,self.tw*4),axis=1,dtype='uint8')
        a=q.reshape(self.th,4,self.tw).transpose(0,2,1).copy().view('>f4').reshape(self.th,self.tw).astype('float32')
        self.cache[k]=a
        return a
    def crop(self,box):
        w,s,e,n=box;assert w<e and s<n
        assert self.lon<=w and e<=self.lon+self.dx*(self.width-1)
        assert self.lat-self.dy*(self.height-1)<=s and n<=self.lat, "Crop crosses native source bounds."
        x0=round((w-self.lon)/self.dx);x1=round((e-self.lon)/self.dx)+1
        y0=round((self.lat-n)/self.dy);y1=round((self.lat-s)/self.dy)+1
        assert 0<=x0<x1<=self.width and 0<=y0<y1<=self.height and x1-x0<=400 and y1-y0<=400
        a=np.empty((y1-y0,x1-x0),dtype='float32')
        for j in range(y0//self.th,(y1-1)//self.th+1):
            for i in range(x0//self.tw,(x1-1)//self.tw+1):
                xs,xe=max(x0,i*self.tw),min(x1,(i+1)*self.tw)
                ys,ye=max(y0,j*self.th),min(y1,(j+1)*self.th)
                a[ys-y0:ye-y0,xs-x0:xe-x0]=self.tile(i,j)[ys-j*self.th:ye-j*self.th,xs-i*self.tw:xe-i*self.tw]
        assert np.isfinite(a).all() and a.min()>-12000 and a.max()<10000
        return a,(x0,y0,x1,y1)

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument("tile",help="Exact Copernicus_DSM_COG_10_Nxx_00_Eyyy_00_DEM name")
    ap.add_argument("--bounds",nargs=4,type=float,required=True,metavar=("WEST","SOUTH","EAST","NORTH"))
    ap.add_argument("--out",type=Path,required=True,help="New directory for grid.npz and source.json")
    ap.add_argument("--verify-local",type=Path,help="Optional complete source TIFF to compare pixels independently")
    args=ap.parse_args()
    assert re.fullmatch(r'Copernicus_DSM_COG_10_[NS]\d{2}_00_[EW]\d{3}_00_DEM',args.tile)
    assert all(math.isfinite(x) for x in args.bounds)
    w,s,e,n=args.bounds
    assert -180<=w<e<=180 and -90<=s<n<=90
    assert not args.out.exists(), "Choose a new output directory."
    src=RangeSource(ROOT+args.tile+'/'+args.tile+'.tif')
    cog=ClassicCog(src)
    a,(x0,y0,x1,y1)=cog.crop(args.bounds)
    x=cog.lon+np.arange(x0,x1,dtype="float64")*cog.dx
    y=cog.lat-np.arange(y0,y1,dtype="float64")*cog.dy
    report={"source":src.url,"dataset":"Copernicus DEM GLO-30 (WorldDEM-30)",
        "etag":src.etag,"full_length":src.length,"fetched":sum(r["length"] for r in src.receipts),
        "ranges":src.receipts,"requested_bounds":args.bounds,"actual_native_post_bounds":[float(x[0]),float(y[-1]),float(x[-1]),float(y[0])],
        "post_grid":[x0,y0,x1,y1],"height_shape":list(a.shape),"pixel_sha256_le_f32":sha(a.astype("<f4").tobytes()),
        "min_m":float(a.min()),"max_m":float(a.max()),"license":"https://s3.waw3-1.cloudferro.com/swift/v1/portal_uploads_prod/CSCDA_ESA_Mission-specific_Annex_31_Oct_22_latest.pdf#page=21",
        "credit":"Copernicus WorldDEM-30 (c) DLR e.V. 2010-2014 and (c) Airbus Defence and Space GmbH 2014-2018 provided under COPERNICUS by the European Union and ESA; all rights reserved.",
        "note":"Source chunks are identified by ETag and SHA-256. Not a full-file checksum; this is a native-post crop, not a summit height survey."}
    if args.verify_local:
        from PIL import Image
        ref=np.asarray(Image.open(args.verify_local))
        assert ref.shape==(cog.height,cog.width) and np.array_equal(a,ref[y0:y1,x0:x1])
        report["verified_local_full_source_sha256"]=sha(args.verify_local.read_bytes())
    args.out.mkdir(parents=True,exist_ok=False)
    np.savez_compressed(args.out/"grid.npz",longitude=x,latitude=y,height_m=a)
    (args.out/"source.json").write_text(json.dumps(report,indent=2)+"\n",encoding="utf8")
    print(json.dumps(report,indent=2))

if __name__=="__main__":
    main()
