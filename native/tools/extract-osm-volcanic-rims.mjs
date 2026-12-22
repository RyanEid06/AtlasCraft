import assert from 'node:assert/strict'
import {readFileSync,writeFileSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {join} from 'node:path'
const [dir,out]=process.argv.slice(2)
assert(dir && out, 'Usage: node extract-osm-volcanic-rims.mjs SNAPSHOT_DIRECTORY OUTPUT.json')
const sources=[
  ['vesuvius','volcano-211020','Vesuvius', '34409c7185a2edc7bd6b5959b1975e15ea4263c518d7a78dafb607973c64decb', [142886789]],
  ['kilauea','volcano-332010','Kīlauea', 'f90e233d8dbc321372200fc4e3c15ce9ee109641de152889ee75fa6ec62a0a4d', [585517508,596665372,639789327]],
  ['st-helens','volcano-321050','Mount St. Helens', '24fbafd88f34111ca61af9ef94fa2a2e6260af20ae61f45e5ff3219889ac96e8', [697286353]]
]
const rows=sources.map(([slug,id,name,sha256,ids])=>{
  const raw=readFileSync(join(dir,slug+'-osm-map.json')); const digest=createHash('sha256').update(raw).digest('hex')
  assert.equal(digest,sha256,'Pinned OSM data changed')
  const payload=JSON.parse(raw), n=new Map(payload.elements.filter(x=>x.type==='node').map(x=>[x.id,[x.lon,x.lat]]))
  const lines=ids.map(wayId=>{
    const w=payload.elements.find(x=>x.type==='way'&&x.id===wayId)
    assert(w && w.tags.geological==='volcanic_caldera_rim' && w.nodes.length>=2)
    const points=w.nodes.map(i=>{assert(n.has(i));return n.get(i)})
    assert(points.every(p=>p.length===2 && p.every(Number.isFinite)))
    return {wayId,version:w.version,timestamp:w.timestamp,name:w.tags.name??null,closed:w.nodes[0]===w.nodes.at(-1),points}
  })
  return {id,name,sourceSha256:digest,osmTimestamp:payload.osm3s?.timestamp_osm_base??null,lines}
})
writeFileSync(out,JSON.stringify({attribution:'© OpenStreetMap contributors',license:'ODbL-1.0',rows})+String.fromCharCode(10))
console.log('Verified separately selected crater-rim geometry',rows.map(x=>[x.name,x.lines.length]))
