import assert from 'node:assert/strict'
import { writeFileSync } from 'node:fs'
import { protectedAreaCohorts, protectedAreaWonderAliases } from './protected-area-cohorts.mjs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
import { validateRing } from './validate-sourced-relief.mjs'

const [output] = process.argv.slice(2)
assert(output && process.argv.length === 3, 'Usage: node project-osm-protected-areas.mjs OUTPUT.json')

function projectCohort({ data, digest: sourceSha256 }) {
  return data.rows.map(({id,mapSource,sourceSha256:rawSha,geometry})=>{
    assert(/^heritage-\d+$/.test(id) && /^[a-f0-9]{64}$/.test(rawSha))
    assert(geometry.type==='MultiPolygon' && geometry.coordinates.length>0)
    const rings=geometry.coordinates.flat()
    for(const ring of rings) validateRing(ring)
    const maps=atlasProjections().map(p=>{
      const {bounds}=projectOpenLines(rings,p)
      assert(bounds[2]>0 && bounds[3]>0 && bounds[2]<60 && bounds[3]<60,'Check projection seams before using a wide boundary')
      return {bounds,path:rings.map(line=>projectOpenLines([line],p).path+'Z').join('')}
    })
    return {id,kind:'mapped-protected-area',label:'Mapped protected-area outline',
      note:'Generalized map of the named protected area for study. It is not a surveyed or official UNESCO property boundary or buffer zone.',
      source:'https://www.openstreetmap.org/copyright',shortCredit:'',
      credit:data.attribution+' · Open Database License 1.0. Geometry kept as separate ODbL data.',
      mapSource,sourceSha256,maps}
  })
}
const aliases=protectedAreaWonderAliases()
const rows=protectedAreaCohorts().flatMap(projectCohort).map(row => {
  const entries=aliases.get(row.id)
  return entries ? {...row, aliases:entries} : row
})
assert([...aliases.keys()].every(id=>rows.some(row=>row.id===id)))
assert(rows.length && new Set(rows.map(row=>row.id)).size===rows.length)
writeFileSync(output,JSON.stringify(rows)+String.fromCharCode(10))
console.log('Projected',rows.length,'qualified protected areas on both charts')
