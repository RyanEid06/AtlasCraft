import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
import { validateRing } from './validate-sourced-relief.mjs'

const [output] = process.argv.slice(2)
assert(output && process.argv.length === 3)
const bytes = readFileSync(new URL('../sources/english-heritage/core-areas-wgs84.json', import.meta.url))
const input = JSON.parse(bytes)
const digest = createHash('sha256').update(bytes).digest('hex')
assert.equal(input.license, 'OGL-3.0')
assert(/^[a-f0-9]{64}$/.test(input.rawSnapshotSha256) && input.rows.length > 0)
assert(new Set(input.rows.map(row => row.id)).size === input.rows.length)
const rows = input.rows.map(({id, geometry, mapSource, landClass}) => {
  assert(/^heritage-[0-9]+$/.test(id) && landClass === 'Core Area')
  assert(geometry.type === 'MultiPolygon' && geometry.coordinates.length > 0)
  const rings = geometry.coordinates.flat()
  for (const ring of rings) validateRing(ring)
  const maps = atlasProjections().map(projection => {
    const { bounds } = projectOpenLines(rings, projection)
    assert(bounds[2] > 0 && bounds[3] > 0 && bounds[2] < 60 && bounds[3] < 60)
    return {bounds, path: rings.map(line => projectOpenLines([line], projection).path + 'Z').join('')}
  })
  return {id, kind:'mapped-english-heritage-core', label:'Mapped heritage core area',
    note:"Generalized from Historic England's mapped property core, not the buffer zone or a legal survey.",
    credit:input.credit, shortCredit:'',
    source:'https://historicengland.org.uk/terms/website-terms-conditions/open-data-hub/',
    mapSource, sourceSha256:digest, maps}
})
writeFileSync(output, JSON.stringify(rows) + '\n')
console.log('Projected', rows.length, 'open-licensed Historic England heritage core areas')
