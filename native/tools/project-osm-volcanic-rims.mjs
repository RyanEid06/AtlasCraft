import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
import { validateRing } from './validate-sourced-relief.mjs'

const [input, output] = process.argv.slice(2)
assert(input&&output,'Usage: node project-osm-volcanic-rims.mjs WGS84.json OUTPUT.json')
const bytes=readFileSync(input)
const data=JSON.parse(bytes)
assert.equal(data.license,'ODbL-1.0')
const sourceSha256=createHash('sha256').update(bytes).digest('hex')
const legends={
  'volcano-211020':['Mapped summit crater rim','The mapped 1944 summit crater rim of the Gran Cono, not the boundary of the larger Somma–Vesuvius complex.'],
  'volcano-332010':['Mapped caldera and crater rims','Two mapped caldera-rim fragments and the mapped Halemaʻumaʻu rim. This fixed study view does not show current lava, vents or hazard boundaries.'],
  'volcano-321050':['Mapped open crater rim','The breached summit rim is drawn as the original open line, not closed into a polygon. The larger volcano and hazard areas extend beyond it.'],
}
const rows=data.rows.map(({id,lines})=>{
  const [label,note]=legends[id]
  assert(lines.length && new Set(lines.map(l=>l.wayId)).size===lines.length)
  for(const {points,closed} of lines) {
    assert(points.length>=2 && points.every(p=>p.length===2 && p.every(Number.isFinite)))
    assert.equal(closed,points[0].every((v,i)=>v===points.at(-1)[i]))
    if(closed) validateRing(points)
  }
  const maps=atlasProjections().map(p=>{
    const {bounds}=projectOpenLines(lines.map(l=>l.points),p)
    assert(bounds[2]>0&&bounds[3]>0&&bounds[2]<1&&bounds[3]<1)
    return {bounds,path:lines.map(l=>projectOpenLines([l.points],p).path+(l.closed?'Z':'')).join('')}
  })
  return {id,kind:'mapped-volcanic-rim',label,note,source:'https://www.openstreetmap.org/copyright',
    shortCredit:'',credit:data.attribution+' · Open Database License 1.0. Geometry kept as separate ODbL data.',
    sourceSha256,maps}
})
assert.equal(new Set(rows.map(r=>r.id)).size,Object.keys(legends).length)
writeFileSync(output,JSON.stringify(rows)+String.fromCharCode(10))
