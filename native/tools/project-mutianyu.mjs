import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { atlasProjections, projectOpenLines, svgOpenLine } from './atlas-vector-projection.mjs'
const [sourceFile, outputFile] = process.argv.slice(2)
const source = JSON.parse(readFileSync(sourceFile, 'utf8'))
assert.equal(source.license, 'ODbL-1.0')
assert.equal(source.features.length, 8)
const lines = source.features.map(({ id, geometry, properties }) => {
  assert.equal(geometry.type, 'LineString')
  assert.equal(id, properties.source_way)
  assert(geometry.coordinates.length >= 2)
  assert(geometry.coordinates.every(([lon, lat]) => lon > 116.52 && lon < 116.60 && lat > 40.40 && lat < 40.46))
  return geometry.coordinates
})

const section = JSON.parse(readFileSync(join(dirname(sourceFile), 'wall-section.json'), 'utf8'))
const nearest = center => section.wall.reduce((best, p, index) => {
  const distance = coords => Math.hypot(coords[0] - center[0], coords[1] - center[1])
  return distance(p) < distance(section.wall[best]) ? index : best
}, 0)
const ends = ['8', '10'].map(n => nearest(section.towers[n].center)).sort((a,b) => a-b)
const activeSection = section.wall.slice(ends[0], ends[1] + 1)
assert(activeSection.length > 10)
assert(lines.some(line => {
  const start = line.findIndex(point => point.every((v, axis) => v === activeSection[0][axis]))
  return start !== -1 && activeSection.every((point, offset) =>
    point.every((value, axis) => line[start + offset]?.[axis] === value))
}), '3D section must follow an unchanged segment of the displayed alignment')
const credit = 'Mapped Mutianyu fragments only. © OpenStreetMap contributors (ODbL).'
const maps = atlasProjections().map(projection => {
  const { bounds, path } = projectOpenLines(lines, projection)
  const vertices = lines.reduce((count, line) => count + line.length, 0)
  assert.equal((path.match(/M/g) ?? []).length, lines.length)
  assert.equal((path.match(/L/g) ?? []).length, vertices - lines.length)
  assert(!path.includes('Z'))
  assert(bounds[2] < 0.2 && bounds[3] < 0.2)
  return { bounds, path, sectionPath: svgOpenLine(activeSection.map(projection)) }
})
writeFileSync(outputFile, JSON.stringify({
  ids: ['wonder-great-wall', 'heritage-438'], credit,
  source: 'https://www.openstreetmap.org/copyright',
  wayIds: source.features.map(({id}) => id),
  maps,
}) + '\n')
console.log('Verified eight independent wall alignments in World and Pacific; no filled geometry or joined gaps.')
