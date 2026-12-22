import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
const [raw, output] = process.argv.slice(2)
const input = JSON.parse(readFileSync(raw,'utf8'))
assert.equal(input.license,'ODbL-1.0')
assert(input.features.length > 7000)
const lines = input.features.map(feature => {
  assert.equal(feature.geometry.type, 'LineString')
  return feature.geometry.coordinates
})
const maps = atlasProjections().map(projection => {
  const { bounds, path } = projectOpenLines(lines, projection)
  const [, , width, height] = bounds
  assert(width > 25 && width < 110 && height > 12 && height < 75)
  assert.equal(path.match(/M/g).length, input.features.length)
  assert(!path.includes('Z'))
  return { bounds, path }
})
writeFileSync(output,JSON.stringify({
  source:input.source, relationVersion:input.relationVersion,
  fragmentCount:input.features.length, maps
})+'\n')
console.log('Verified',input.features.length,'separate mapped lines in each projection.')
