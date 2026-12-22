#!/usr/bin/env node
import assert from 'node:assert/strict'
import { readFileSync, statSync } from 'node:fs'
const read = path => JSON.parse(readFileSync(new URL(path, import.meta.url), 'utf8'))
const local = read('../sources/summit-contours/contours-wgs84.json')
const asset = '../app/src/main/assets/summit-contours.json'
const packaged = read(asset)
const summitManifest = read('../expedition/game/summit-models/manifest.json')
const everest = read('../expedition/game/everest-routes.json')
const referenceIds = ['mountain-peaks-1159105715', ...Object.keys(summitManifest)]
assert.equal(local.length, referenceIds.length)
assert.deepEqual(local.map(x=>x.id).sort(), referenceIds.sort())
assert.deepEqual(packaged.map(x=>x.id), local.map(x=>x.id))
assert(statSync(new URL(asset, import.meta.url)).size < 480_000)
for (const [index, feature] of local.entries()) {
  const found = summitManifest[feature.id]
  assert.deepEqual(feature.bounds, found?.bounds_wgs84 ?? everest.bounds_wgs84)
  if (found) assert.deepEqual(feature.summit, found.summit_coordinate)
  assert.deepEqual(packaged[index].elevationsM, feature.bands.map(b=>b.elevationM))
  assert.equal(packaged[index].credit, feature.credit)
  if (found?.raster_url) assert.match(feature.credit, /^NASADEM.*OpenTopography\.$/)
  else assert.equal(feature.credit, undefined)
  assert(feature.bands.length >= 1 && feature.bands.length <= 3)
  assert.equal(packaged[index].maps.length, 2)
  for (const band of feature.bands) {
    const [w,s,e,n] = feature.bounds
    assert.deepEqual(band.line[0], band.line.at(-1))
    assert(band.line.every(([x,y])=>x>=w && x<=e && y>=s && y<=n))
  }
  for (const map of packaged[index].maps) {
    const [x,y,width,height] = map.bounds;
    assert(map.summit[0] >= x && map.summit[0] <= x+width &&
           map.summit[1] >= y && map.summit[1] <= y+height)
    assert.equal(map.path.match(/M/g).length, feature.bands.length)
    assert(!map.path.includes('Z'), 'Contour lines must not become a filled polygon')
  }
}
console.log('PASS: bundled summit contour sets, exact model crops, bundled World/Pacific linework.')
