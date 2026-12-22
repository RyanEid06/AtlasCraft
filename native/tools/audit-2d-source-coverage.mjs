// Source coverage inventory. Counts are not visual/emulator sign-off.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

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
const localContours = read('summit-contours.json').length
const wallIds = read('mutianyu-traces-odbl.json').ids
console.log(JSON.stringify({
  definition:'Raw source rows, before canonical aliases and runtime composition. Existing localized overlays listed separately.',
  countries:base,
  features:categoryRows,
  extraGeometry:{sourcedOutlineRows:variants.length, sourcedOutlineIds:[...overlayIds], summitContourRows:localContours, greatWallTraceIds:wallIds},
},null,2))
