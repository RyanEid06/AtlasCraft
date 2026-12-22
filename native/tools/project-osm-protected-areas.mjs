import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { protectedAreaCohorts, protectedAreaAliases } from './protected-area-cohorts.mjs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
import { validateRing } from './validate-sourced-relief.mjs'

const [output] = process.argv.slice(2)
assert(output && process.argv.length === 3, 'Usage: node project-osm-protected-areas.mjs OUTPUT.json')

const wonders=new Map(JSON.parse(readFileSync(new URL('../app/src/main/assets/wonders.json',import.meta.url)))
  .map(row=>[row.id,row]))
function projectCohort({ data, digest: sourceSha256 }) {
  return data.rows.map(({id,mapSource,sourceSha256:rawSha,geometry,scope,refWhc})=>{
    const citadel=scope==='archaeological-citadel'
    const sanctuary=scope==='archaeological-sanctuary'
    const wonder=citadel?wonders.get(id):null
    assert((citadel ? wonder && /^\d+$/.test(refWhc) : /^heritage-\d+$/.test(id)) &&
      /^[a-f0-9]{64}$/.test(rawSha))
    assert(scope==null || sanctuary || citadel)
    assert(geometry.type==='MultiPolygon' && geometry.coordinates.length>0)
    const rings=geometry.coordinates.flat()
    for(const ring of rings) validateRing(ring)
    const maps=atlasProjections().map((p,index)=>{
      const {bounds}=projectOpenLines(rings,p)
      assert(bounds[2]>0 && bounds[3]>0 && bounds[2]<60 && bounds[3]<60,'Check projection seams before using a wide boundary')
      if(wonder) {
        const [x,y]=wonder.maps[index]
        assert(Math.hypot(bounds[0]+bounds[2]/2-x,bounds[1]+bounds[3]/2-y)<0.16,
          'Mapped citadel and existing rounded wonder pin disagree')
      }
      return {bounds,path:rings.map(line=>projectOpenLines([line],p).path+'Z').join('')}
    })
    const label=citadel?'Mapped citadel outline':sanctuary?'Mapped sanctuary outline':'Mapped protected-area outline'
    const note=citadel
      ?'OpenStreetMap extent of the Inca citadel on the ridge. This local outline is not the boundary of the larger Historic Sanctuary.'
      :sanctuary
        ?'OpenStreetMap extent of the monumental sanctuary. Not the official UNESCO boundary; the Temple of Mercury and quarry components are not outlined here.'
        :'Generalized map of the named protected area for study. It is not a surveyed or official UNESCO property boundary or buffer zone.'
    return {id,kind:citadel?'mapped-archaeological-site':'mapped-protected-area',label,note,
      ...((sanctuary || citadel) ? {referenceSource:'https://whc.unesco.org/en/list/'+(refWhc??id.slice('heritage-'.length))+'/maps/'} : {}),
      source:'https://www.openstreetmap.org/copyright',shortCredit:'',
      credit:data.attribution+' · Open Database License 1.0. Geometry kept as separate ODbL data.',
      mapSource,sourceSha256,maps}
  })
}
const aliases=protectedAreaAliases()
const rows=protectedAreaCohorts().flatMap(projectCohort).map(row => {
  const entries=aliases.get(row.id)
  return entries ? {...row, aliases:entries} : row
})
assert([...aliases.keys()].every(id=>rows.some(row=>row.id===id)))
assert(rows.length && new Set(rows.map(row=>row.id)).size===rows.length)
writeFileSync(output,JSON.stringify(rows)+String.fromCharCode(10))
console.log('Projected',rows.length,'qualified protected areas on both charts')
