import { readFileSync, writeFileSync } from 'node:fs'
import { geoNaturalEarth1 } from 'd3-geo'

const assets = new URL('../app/src/main/assets/', import.meta.url)
const read = name => JSON.parse(readFileSync(new URL(name, assets), 'utf8'))
const projection = geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
const sites = new Map()
function add(id, name, coordinates) {
  if (!/^[-a-z0-9]{1,90}$/.test(id) || !name || !Array.isArray(coordinates)) return
  const [lon, lat] = coordinates
  if (!Number.isFinite(lon) || !Number.isFinite(lat) || Math.abs(lon) > 180 || Math.abs(lat) > 90) return
  sites.set(id, [name, +lon.toFixed(5), +lat.toFixed(5)])
}
for (const file of ['world-heritage.json', 'volcano-reference.json']) {
  for (const row of read(file).features) add(row.id, row.name, [row.longitude, row.latitude])
}
for (const row of read('places-to-visit.json')) {
  add(`place-${row.focus ?? row.code.toLowerCase()}`, row.label, [row.longitude, row.latitude])
}
for (const row of [
  ...read('geography.json').features, ...read('highest-peaks.json'),
  ...read('wonders.json'), ...read('curated-landforms.json'),
]) {
  if (sites.has(row.id) || !row.maps?.[0]) continue
  const value = row.maps[0]
  add(row.id, row.name, projection.invert([value[5] ?? value[0], value[6] ?? value[1]]))
}
writeFileSync(new URL('regional-terrain-sites.json', assets), JSON.stringify(Object.fromEntries(sites)) + '\n')
console.log(`Indexed ${sites.size} existing atlas reference points for measured regional terrain.`)
