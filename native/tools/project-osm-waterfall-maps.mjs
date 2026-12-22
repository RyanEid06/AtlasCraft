import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
import { validateRing } from './validate-sourced-relief.mjs'

const [input, output, ...contextFiles] = process.argv.slice(2)
assert(input && output, 'Usage: node project-osm-waterfall-maps.mjs WGS84.json OUTPUT.json [RIVER_CONTEXT.json ...]')
const bytes=readFileSync(input)
const data=JSON.parse(bytes)
assert.equal(data.license,'ODbL-1.0')
const sourceSha256=createHash('sha256').update(bytes).digest('hex')
const contexts=new Map()
const contextLabels={
  'waterfall-niagara':'Niagara River and three waterfall outlines',
  'waterfall-victoria':'Zambezi River and mapped brink sections',
  'wonder-iguazu-falls':'Iguazú River and mapped brink fragments',
}
for(const file of contextFiles){
  const bytes=readFileSync(file)
  const context=JSON.parse(bytes)
  assert(contextLabels[context.atlasId] && !contexts.has(context.atlasId))
  assert(context.license==='ODbL-1.0' && context.type==='MultiPolygon' && context.sources.length>0)
  assert(context.sources.every(s=>s.url.startsWith('https://api.openstreetmap.org/') && /^[a-f0-9]{64}$/.test(s.sha256)))
  for(const ring of context.coordinates.flat()) validateRing(ring)
  contexts.set(context.atlasId,{...context,sha256:createHash('sha256').update(bytes).digest('hex')})
}
const rows=data.rows.map(({id,label,note,see,source,sourceSha256:rawSha,shapes})=>{
  assert(/^[a-f0-9]{64}$/.test(rawSha) && source.startsWith('https://api.openstreetmap.org/'))
  assert(see.startsWith('https://'))
  assert(shapes.length>=1 && new Set(shapes.map(s=>s.wayId)).size===shapes.length)
  for (const {closed,points} of shapes) {
    assert(points.length>=2 && points.every(p=>p.length===2 && p.every(Number.isFinite)))
    assert.equal(closed,points[0].every((v,i)=>v===points.at(-1)[i]))
    if(closed) validateRing(points)
  }
  const riverContext=contexts.get(id)
  const maps=atlasProjections().map(projection=>{
    const {bounds}=projectOpenLines(shapes.map(s=>s.points),projection)
    assert(bounds[2]>0 && bounds[3]>0 && bounds[2]<1 && bounds[3]<1)
    const contextPath=riverContext?.coordinates.flat().map(ring=>projectOpenLines([ring],projection).path+'Z').join('')
    return { bounds, path:shapes.map(s=>projectOpenLines([s.points],projection).path+(s.closed?'Z':'')).join(''),
      ...(contextPath?{contextPath}:{}) }
  })
  return {id,kind:'mapped-waterfall',label:riverContext?contextLabels[id]:label,note,source:'https://www.openstreetmap.org/copyright',
    shortCredit:'',credit:data.attribution+' · Open Database License 1.0. Geometry kept as separate ODbL data.',
    factReference:see,sourceSha256,maps,
    ...(riverContext?{contextSourceSha256:riverContext.sha256}:{})}
})
assert.equal(new Set(rows.map(row=>row.id)).size,rows.length)
writeFileSync(output,JSON.stringify(rows)+String.fromCharCode(10))
console.log('Projected',rows.length,'separately licensed waterfall maps into both atlas charts')
