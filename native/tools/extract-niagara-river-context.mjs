import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { geoClipRectangle, geoStream } from 'd3-geo'

const [directory, output] = process.argv.slice(2)
assert(directory && output, 'Usage: node extract-niagara-river-context.mjs SNAPSHOT_DIRECTORY OUTPUT.json')
const specs = [
  [103659,24,'a466e090d027e870470a7bad0ac1093c9e4fb81abd8bf8e9c9303d325f0941e0'],
  [6463587,11,'8a7129051cc8f513a0aa639cd87cddd343b16b9175979f20c55185ebebc2c604'],
]
const bounds = [-79.087,43.071,-79.062,43.091]
const equal = (a,b) => a[0]===b[0] && a[1]===b[1]
function contains(ring,[x,y]) {
  let inPolygon=false
  for(let i=1;i<ring.length;i++){
    const [a,b]=ring[i-1], [c,d]=ring[i]
    if((b>y)!==(d>y) && x<(c-a)*(y-b)/(d-b)+a) inPolygon=!inPolygon
  }
  return inPolygon
}
function closedRings(parts) {
  const left=parts.map(refs=>[...refs]), rings=[]
  while(left.length) {
    let ring=left.shift()
    while(ring[0]!==ring.at(-1)){
      const tail=ring.at(-1)
      const adjacent=left.flatMap((seq,i)=>seq[0]===tail||seq.at(-1)===tail?[i]:[])
      assert.equal(adjacent.length,1, 'River boundary must join at exactly one shared OSM node')
      const [next]=left.splice(adjacent[0],1)
      ring=ring.concat((next[0]===tail?next:next.reverse()).slice(1))
    }
    assert(ring.length>=4,'No artificial boundary closure')
    rings.push(ring)
  }
  return rings
}

const sources=[], polygons=[]
for (const [id,version,sha256] of specs){
  const data=readFileSync(join(directory,'niagara-water-'+id+'.json'))
  assert.equal(createHash('sha256').update(data).digest('hex'),sha256)
  const elements=JSON.parse(data).elements
  const nodes=new Map(elements.filter(r=>r.type==='node').map(r=>[r.id,[r.lon,r.lat]]))
  const ways=new Map(elements.filter(r=>r.type==='way').map(r=>[r.id,r.nodes]))
  const relation=elements.find(r=>r.type==='relation'&&r.id===id)
  assert.equal(relation.version,version)
  assert.equal(relation.tags['waterway:name'],'Niagara River')
  assert.equal(relation.tags.water,'river')
  function rings(role) {
    return closedRings(relation.members.filter(m=>m.role===role).map(member=>{
      const refs=ways.get(member.ref)
      assert(member.type==='way' && refs?.every(n=>nodes.has(n)), 'Incomplete source river bank')
      return refs
    })).map(ring=>ring.map(n=>nodes.get(n)))
  }
  const outers=rings('outer'), inners=rings('inner')
  assert(outers.length>0)
  const grouped=outers.map(r=>[r])
  for (const inner of inners){
    const parent=grouped.filter(([outer])=>contains(outer,inner[0]))
    assert.equal(parent.length,1,'A source island must belong to one river polygon')
    parent[0].push(inner)
  }
  let current, line
  const sink={
    point(x,y){line.push([+x.toFixed(7),+y.toFixed(7)])},
    lineStart(){line=[]},
    lineEnd(){
      const ring=line.filter((p,i)=>i===0||!equal(p,line[i-1]))
      if(ring.length<3)return
      if(!equal(ring[0],ring.at(-1)))ring.push(ring[0])
      if(ring.length>=4)current.push(ring)
    },
    polygonStart(){current=[]},
    polygonEnd(){if(current.length)polygons.push(current)},
    sphere(){throw new Error('Unexpected global source')}
  }
  geoStream({type:'MultiPolygon',coordinates:grouped},geoClipRectangle(...bounds)(sink))
  sources.push({id,version,url:'https://api.openstreetmap.org/api/0.6/relation/'+id+'/full.json',sha256})
}
assert(polygons.length>=2)
assert(polygons.flat(2).every(([x,y])=>x>=bounds[0]&&x<=bounds[2]&&y>=bounds[1]&&y<=bounds[3]))
writeFileSync(output,JSON.stringify({license:'ODbL-1.0',attribution:'© OpenStreetMap contributors',scope:'Niagara River study context',
  clipBounds:bounds,sources,type:'MultiPolygon',coordinates:polygons})+String.fromCharCode(10))
console.log(polygons.length,'real clipped water polygons; no extrapolation or gap-filling')
