import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'

const [coastFile, out, ...reliefFiles] = process.argv.slice(2)
assert(coastFile && out, 'Usage: node native/tools/merge-sourced-outline-assets.mjs COAST.json OUT.json [RELIEF_WGS84.json ...]')
const rows = JSON.parse(readFileSync(coastFile, 'utf8')).map(row => ({...row, kind:'isolated-coast'}))
for (const filename of reliefFiles) {
  const row = JSON.parse(readFileSync(filename, 'utf8'))
  assert(row.featureIds.length && row.bands.length >= 3)
  const [west,south,east,north] = row.bounds
  const levels = row.bands.map(b => b.elevationM)
  assert(levels.every((level, i) => Number.isFinite(level) && (!i || level > levels[i-1])))
  for (const {line} of row.bands) {
    assert(line.length >= 4)
    assert.deepEqual(line[0], line.at(-1))
    assert(line.every(([x,y]) => x >= west && x <= east && y >= south && y <= north))
  }
  rows.push({
    id: row.featureIds[0], aliases: row.featureIds.slice(1), kind:'topographic-contours',
    label: 'Elevation contours: '+levels.map(level=>level.toLocaleString('en-US')).join(', ')+' m',
    note: 'Measured terrain contours around the peak, not a volcano boundary or a survey of summit height.',
    shortCredit: 'Copernicus DEM GLO-30.',
    credit: 'Produced using Copernicus WorldDEM-30 © DLR e.V. 2010–2014 and © Airbus Defence and Space GmbH 2014–2018 provided under COPERNICUS by the European Union and ESA; all rights reserved.',
    source: row.source, sourceSha256: row.sourceSha256,
    maps: atlasProjections().map(projection => {
      const { bounds } = projectOpenLines(row.bands.map(b=>b.line), projection)
      assert(bounds[2]>0 && bounds[3]>0 && bounds[2]<1 && bounds[3]<1)
      return { bounds, path:row.bands.map(({line})=>projectOpenLines([line],projection).path+'Z').join('') }
    }),
  })
}
const ids = rows.flatMap(row=>[row.id,...row.aliases??[]])
assert.equal(new Set(ids).size, ids.length)
writeFileSync(out, JSON.stringify(rows)+'\n')
console.log('Projected', ids.length, 'feature IDs using', rows.length, 'unique sourced outlines')
