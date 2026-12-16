import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { geoNaturalEarth1 } from 'd3-geo'

const [sourcePath] = process.argv.slice(2)
assert(sourcePath, 'Usage: node native/tools/pack-heritage.mjs UNESCO-export.json')
const assets = new URL('../app/src/main/assets/', import.meta.url)
const roster = JSON.parse(readFileSync(new URL('countries.json', assets), 'utf8'))
const countries = new Map(roster.map(c => [c.code, c.name]))
const source = JSON.parse(readFileSync(sourcePath, 'utf8'))
assert(source.length > 1000, 'Expected the full public dataset')
const world = geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
const pacific = geoNaturalEarth1().scale(world.scale()).translate(world.translate()).rotate([-165, 0])
const ids = new Set()
const coverage = new Set()
const features = []
for (const row of source) {
  if (!/^\d+$/.test(row.id_no) || ids.has(row.id_no) || !row.name_en?.trim()) continue
  const codes = [...new Set(row.iso_codes ?? [])].filter(code => countries.has(code))
  if (!codes.length) continue
  const geometry = row.coordinates?.geometry
  const points = geometry?.type === 'MultiPoint' ? geometry.coordinates
    : geometry?.type === 'Point' ? [geometry.coordinates] : []
  const location = points.find((p) => p?.length === 2 && p.every(Number.isFinite)
    && Math.abs(p[0]) <= 180 && Math.abs(p[1]) <= 90 && (p[0] !== 0 || p[1] !== 0))
  if (!location) continue
  ids.add(row.id_no)
  codes.forEach(code => coverage.add(code))
  const year = Number(row.date_inscribed)
  assert(year >= 1978 && year <= 2100 && ['Natural', 'Cultural', 'Mixed'].includes(row.category), row.id_no)
  const [longitude, latitude] = location
  const maps = [world, pacific].map(project => {
    const [x, y] = project(location).map(value => +value.toFixed(1))
    return [x, y, 30, 23, '']
  })
  features.push({
    id: `heritage-${row.id_no}`, name: row.name_en.trim(), codes,
    region: codes.map(code => countries.get(code)).join(' / '),
    collection: row.category + ' World Heritage',
    year, shared: row.transboundary === 'true' || codes.length > 1,
    longitude, latitude, maps,
  })
}
features.sort((a,b) => a.year - b.year || a.id.localeCompare(b.id, 'en'))
assert.equal(features.length, ids.size)
assert(coverage.size >= 150 && features.length >= 1100, 'Unexpectedly sparse UNESCO export')
const result = {
  attribution: 'UNESCO DataHub, World Heritage List (whc001), adapted under CC BY-SA 4.0.',
  source: 'https://data.unesco.org/explore/dataset/whc001/information/',
  license: 'https://creativecommons.org/licenses/by-sa/4.0/',
  features,
}
writeFileSync(new URL('world-heritage.json', assets), JSON.stringify(result) + '\n')
console.log(`Retained ${features.length} sourced sites across ${coverage.size} roster countries.`)
console.log('Countries without a UNESCO pin: ' + [...countries.keys()].filter(c => !coverage.has(c)).join(' '))
