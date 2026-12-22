import { protectedAreaCohorts, protectedAreaAliases } from './protected-area-cohorts.mjs'
// Source coverage inventory. Counts are not visual/emulator sign-off.
import assert from 'node:assert/strict'
import { readFileSync, readdirSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { validateRing, validateSourcedRelief } from './validate-sourced-relief.mjs'

const assets = new URL('../app/src/main/assets/', import.meta.url)
const read = file => JSON.parse(readFileSync(new URL(file, assets), 'utf8'))
const hasTrace = path => typeof path === 'string' &&
  new Set(path.match(/-?\d+(?:\.\d+)?,-?\d+(?:\.\d+)?/g) ?? []).size >= 2

const countryIds = new Set(read('countries.json').map(row => row.code))
const base = read('reference-map.json').projections.map((projection, i) => {
  const all = projection.countries.filter(([id]) => countryIds.has(id))
  return { chart:i===0?'World':'Pacific regional chart', rows:all.length,
    shapes:all.filter(([,path])=>hasTrace(path)).length,
    pointOnly:all.filter(([,path])=>!hasTrace(path)).map(([id])=>id) }
})

const vectorAssets = [
  ['geography.json','features'], ['highest-peaks.json',null], ['curated-landforms.json',null],
  ['volcano-reference.json','features'], ['wonders.json',null], ['world-heritage.json','features'],
  ['places-to-visit.json',null],
]
const categoryRows = []
for (const [filename, key] of vectorAssets) {
  const file=read(filename)
  const rows=key ? file[key] : file
  const groups=new Map()
  for (const row of rows) {
    const name=row.category ?? row.collection ?? 'Reference places'
    const group=groups.get(name) ?? { file:filename, category:name, rows:0, bothCharts:0, oneChart:0, pins:0, referenceOnly:0 }
    group.rows++
    if (row.catalogOnly) group.referenceOnly++
    const coverage=(row.maps ?? []).filter((projection)=>
      Array.isArray(projection) && hasTrace(projection[4])).length
    if (coverage===2) group.bothCharts++
    else if (coverage===1) group.oneChart++
    else group.pins++
    groups.set(name,group)
  }
  categoryRows.push(...groups.values())
}
const variants=read('sourced-feature-outlines.json')
const overlayIds=new Set()
for (const variant of variants) {
  assert(['isolated-coast','topographic-contours'].includes(variant.kind))
  assert(/^https:\/\//.test(variant.source))
  assert(/^[a-f0-9]{64}$/.test(variant.sourceSha256))
  assert(variant.maps.length===2 && variant.maps.every(({bounds,path})=> bounds.length===4 &&
    bounds.every(Number.isFinite) && bounds[2]>0 && bounds[3]>0 && hasTrace(path) && path.endsWith('Z')))
  for (const id of [variant.id,...variant.aliases??[]]) {
    assert(!overlayIds.has(id), 'Duplicate contour/coast feature ID: '+id)
    overlayIds.add(id)
  }
}
assert.deepEqual(base.map(chart=>chart.shapes), [197, 14], 'Country outline regression')
const sources=new URL('../sources/feature-outlines/', import.meta.url)
const sourceFiles=[
  'hallasan-contours-wgs84.json', 'snowdon-contours-wgs84.json', 'rainier-volcano-contours-wgs84.json', 'table-mountain-contours-wgs84.json',
  ...['gnis','geonames'].flatMap(dir=>readdirSync(new URL(dir+'/',sources))
    .filter(file=>file.endsWith('.json')).sort().map(file=>dir+'/'+file)),
]
const seenSourceIds=new Set()
for (const file of sourceFiles) {
  const source=JSON.parse(readFileSync(new URL(file,sources),'utf8'))
  const { levels, evidence }=validateSourcedRelief(source)
  const packed=variants.find(row=>row.id===source.featureIds[0])
  assert(packed?.kind==='topographic-contours' && packed.sourceSha256===source.sourceSha256)
  assert.deepEqual([packed.id,...packed.aliases??[]], source.featureIds)
  assert.equal(packed.referenceSource, evidence?.source)
  for (const {bounds:[x,y,w,h],path,studyPoint} of packed.maps) {
    assert.equal(path.match(/Z/g).length,levels.length)
    assert.equal(Boolean(studyPoint),Boolean(evidence))
    if (studyPoint) assert(studyPoint.length===2 && studyPoint[0]>=x && studyPoint[0]<=x+w &&
      studyPoint[1]>=y && studyPoint[1]<=y+h, 'Projected marker outside focused map')
  }
  for(const id of source.featureIds) {
    assert(!seenSourceIds.has(id))
    seenSourceIds.add(id)
  }
}
assert.equal(variants.filter(row=>row.kind==='topographic-contours').length,sourceFiles.length)

const waterfallWgs=readFileSync(new URL('../sources/waterfall-outlines/waterfall-outlines-wgs84.json',import.meta.url))
const waterfallSha=createHash('sha256').update(waterfallWgs).digest('hex')
const waterfallSource=JSON.parse(waterfallWgs)
assert.equal(waterfallSource.license,'ODbL-1.0')
const waterfallMaps=read('waterfall-outlines-odbl.json')
const contextIds=new Set()
for(const name of ['niagara','victoria','iguazu']){
  const bytes=readFileSync(new URL('../sources/waterfall-outlines/'+name+'-river-context.json',import.meta.url))
  const context=JSON.parse(bytes)
  assert.equal(context.license,'ODbL-1.0')
  assert(!contextIds.has(context.atlasId))
  contextIds.add(context.atlasId)
  const row=waterfallMaps.find(r=>r.id===context.atlasId)
  assert.equal(row.contextSourceSha256,createHash('sha256').update(bytes).digest('hex'))
  const rings=context.coordinates.flat()
  assert(rings.length>1 && context.sources.length>=2)
  for(const ring of rings) validateRing(ring)
  assert(row.maps.every(m=>(m.contextPath.match(/Z/g)?.length??0)===rings.length))
}
assert.equal(waterfallMaps.length,waterfallSource.rows.length)
assert.equal(new Set(waterfallMaps.map(row=>row.id)).size,waterfallMaps.length)
for (const row of waterfallMaps) {
  const original=waterfallSource.rows.find(source=>source.id===row.id)
  assert(!overlayIds.has(row.id))
  assert(row.kind==='mapped-waterfall' && row.sourceSha256===waterfallSha && original)
  assert(original.source.startsWith('https://api.openstreetmap.org/') && /^[a-f0-9]{64}$/.test(original.sourceSha256))
  assert.equal(new Set(original.shapes.map(shape=>shape.wayId)).size,original.shapes.length)
  for (const shape of original.shapes) {
    assert(shape.points.length>=2 && shape.points.every(p=>p.length===2 && p.every(Number.isFinite)))
    if (shape.closed) validateRing(shape.points)
  }
  assert.equal(row.maps.length,2)
  for(const {path,bounds} of row.maps) {
    assert(bounds.length===4 && bounds.every(Number.isFinite) && bounds[2]>0 && bounds[3]>0)
    assert(path.startsWith('M') && hasTrace(path))
    assert.equal(path.match(/M/g).length,original.shapes.length)
    assert.equal(path.match(/Z/g)?.length??0,original.shapes.filter(shape=>shape.closed).length)
  }
}
const eligibleWaterfalls=read('curated-landforms.json').filter(f=>f.category==='Waterfalls')
assert(eligibleWaterfalls.every(f=>waterfallMaps.some(row=>row.id===f.id)), 'A Waterfalls lesson is missing its geometry')

const volcanicSourceBytes=readFileSync(new URL('../sources/volcanic-rims/volcanic-rims-wgs84.json',import.meta.url))
const volcanicSource=JSON.parse(volcanicSourceBytes)
const volcanicMaps=read('volcanic-rims-odbl.json')
assert.equal(volcanicSource.license,'ODbL-1.0')
assert.equal(volcanicMaps.length,volcanicSource.rows.length)
for(const row of volcanicMaps){
  const raw=volcanicSource.rows.find(source=>source.id===row.id)
  assert(raw && /^[a-f0-9]{64}$/.test(raw.sourceSha256))
  assert.equal(row.sourceSha256,createHash('sha256').update(volcanicSourceBytes).digest('hex'))
  assert.equal(row.kind,'mapped-volcanic-rim')
  assert(!overlayIds.has(row.id), 'Volcanic rim already has a different local source overlay')
  assert.equal(row.maps.length,2)
  assert(row.maps.every(m=>m.bounds.length===4 && m.bounds.every(Number.isFinite) && hasTrace(m.path) &&
    m.path.match(/M/g).length===raw.lines.length && (m.path.match(/Z/g)?.length??0)===raw.lines.filter(s=>s.closed).length))
  for(const l of raw.lines) if(l.closed) validateRing(l.points)
}
const playableVolcanoes=read('curated-landforms.json').filter(f=>f.category==='Volcanoes')
assert(playableVolcanoes.every(f=>overlayIds.has(f.id)||volcanicMaps.some(row=>row.id===f.id)),
  'A playable volcano has no qualified local shape')
const parkSource=new Map()
for(const {data,digest} of protectedAreaCohorts()){
  for(const raw of data.rows){
    assert(!parkSource.has(raw.id))
    parkSource.set(raw.id,{raw,digest})
  }
}
const parkMaps=read('heritage-boundaries-odbl.json')
assert.equal(parkMaps.length,parkSource.size)
assert.equal(new Set(parkMaps.map(row=>row.id)).size,parkSource.size)
const authoritativeHeritage=new Map(read('world-heritage.json').features.map(row=>[row.id,row]))
const authoritativeVisits=new Map([
  ...read('wonders.json').map(row=>[row.id,row.name]),
  ...read('places-to-visit.json').map(row=>['place-'+row.focus,row.label]),
])
const areaAliases=protectedAreaAliases()
assert([...areaAliases.keys()].every(id=>parkSource.has(id)))
for (const packed of parkMaps) {
  assert(parkSource.has(packed.id))
  const {raw,digest}=parkSource.get(packed.id)
  const citadel=raw.scope==='archaeological-citadel'
  assert(/^[a-f0-9]{64}$/.test(raw.sourceSha256) &&
    (citadel?authoritativeVisits.get(packed.id)===raw.name:authoritativeHeritage.has(packed.id)))
  assert.equal(packed.mapSource,'https://www.openstreetmap.org/'+(citadel?'way/'+raw.way:'relation/'+raw.relation))
  assert(packed.kind===(citadel?'mapped-archaeological-site':'mapped-protected-area') && !overlayIds.has(packed.id))
  assert.deepEqual(packed.aliases??[],areaAliases.get(packed.id)??[])
  for(const id of packed.aliases??[]) {
    assert(!overlayIds.has(id) && !waterfallMaps.some(row=>row.id===id) && !volcanicMaps.some(row=>row.id===id))
    assert.equal(authoritativeVisits.get(id),authoritativeHeritage.get(packed.id).name,
      'Shared geometry must identify the same named place')
  }
  assert.equal(packed.sourceSha256,digest)
  const rings=raw.geometry.coordinates.flat()
  for(const ring of rings) validateRing(ring)
  assert.equal(packed.maps.length,2)
  assert(packed.maps.every(({path,bounds})=>hasTrace(path) && bounds.length===4 &&
    bounds.every(Number.isFinite) && (path.match(/Z/g)?.length??0)===rings.length))
}
const englishBytes=readFileSync(new URL('../sources/english-heritage/core-areas-wgs84.json',import.meta.url))
const englishSource=JSON.parse(englishBytes)
const englishMaps=read('heritage-core-ogl.json')
const englishDigest=createHash('sha256').update(englishBytes).digest('hex')
assert.equal(englishSource.license,'OGL-3.0')
assert.equal(englishMaps.length,englishSource.rows.length)
assert.equal(new Set(englishMaps.map(row=>row.id)).size,englishMaps.length)
for(const row of englishMaps){
  const src=englishSource.rows.find(r=>r.id===row.id)
  assert(src?.landClass==='Core Area' && authoritativeHeritage.has(row.id))
  assert(!parkSource.has(row.id) && !overlayIds.has(row.id))
  assert(row.kind==='mapped-english-heritage-core' && row.sourceSha256===englishDigest)
  const rings=src.geometry.coordinates.flat()
  for(const ring of rings) validateRing(ring)
  assert(row.maps.length===2 && row.maps.every(map=>hasTrace(map.path) &&
    (map.path.match(/Z/g)?.length??0)===rings.length))
}
const localContours = read('summit-contours.json').length
const wallIds = read('mutianyu-traces-odbl.json').ids
console.log(JSON.stringify({
  definition:'Raw source rows, before canonical aliases and runtime composition. Existing localized overlays listed separately.',
  countries:base,
  features:categoryRows,
  extraGeometry:{sourcedOutlineRows:variants.length, sourcedOutlineIds:[...overlayIds], waterfallOutlineIds:waterfallMaps.map(row=>row.id), riverContextIds:[...contextIds], volcanicRimIds:volcanicMaps.map(row=>row.id), protectedAreaIds:parkMaps.map(row=>row.id), protectedAreaAliases:[...areaAliases.values()].flat(), englishHeritageCoreIds:englishMaps.map(row=>row.id), summitContourRows:localContours, greatWallTraceIds:wallIds},
},null,2))
