import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { geoNaturalEarth1 } from 'd3-geo'

const [path] = process.argv.slice(2)
assert(path, 'Usage: node native/tools/pack-volcano-reference.mjs holocene-wfs.geojson')
const assets = new URL('../app/src/main/assets/', import.meta.url)
const read = name => JSON.parse(readFileSync(new URL(name, assets), 'utf8'))
const bytes = readFileSync(path)
const data = JSON.parse(bytes)
assert.equal(data.type, 'FeatureCollection')
assert.equal(data.numberMatched, data.features.length)
assert.equal(data.features.length, 1209, 'Review any change in the pinned Holocene catalog')
const curated = new Set(read('curated-landforms.json').filter(r => r.category === 'Volcanoes').map(r => r.id))
const world = geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
const pacific = geoNaturalEarth1().scale(world.scale()).translate(world.translate()).rotate([-165, 0])
const allowedEvidence = {
  'Eruption Observed': 'observed eruption', 'Eruption Dated': 'dated eruption',
  'Evidence Credible': 'credible Holocene evidence', 'Evidence Uncertain': 'uncertain Holocene evidence',
  'Unrest / Holocene': 'unrest or Holocene evidence',
}
const seen = new Set()
const features = []
for (const { geometry, properties: p } of data.features) {
  const { Volcano_Number: number, Volcano_Name: name, Longitude: longitude, Latitude: latitude } = p
  const id = `volcano-${number}`
  assert(Number.isSafeInteger(number) && /^[1-9][0-9]{5}$/.test(String(number)) && !seen.has(id), id)
  seen.add(id)
  assert(typeof name === 'string' && name.trim(), id)
  assert(Number.isFinite(longitude) && Math.abs(longitude) <= 180, id)
  assert(Number.isFinite(latitude) && Math.abs(latitude) <= 90, id)
  assert.equal(geometry?.type, 'Point', id)
  assert.deepEqual(geometry.coordinates, [longitude, latitude], id)
  if (curated.has(id)) continue
  const year = p.Last_Eruption_Year
  const era = !Number.isInteger(year) || year === 0 ? 'not listed' : year < 0 ? `${-year} BCE` : `${year} CE`
  const primary = p.Primary_Volcano_Type?.trim() || 'Type not listed'
  const evidence = allowedEvidence[p.Evidence_Category] ?? 'unclassified catalog evidence'
  const maps = [world, pacific].map(projection => {
    const [x, y] = projection([longitude, latitude]).map(value => +value.toFixed(1))
    return [x, y, 30, 23, '']
  })
  features.push({
    id, name: name.trim(), category: 'Volcanoes', catalogOnly: true,
    region: p.Country?.trim() || null, collection: 'Holocene volcano reference',
    elevationM: Number.isFinite(p.Elevation) && p.Elevation >= -12000 && p.Elevation <= 9000 ? p.Elevation : null,
    source: `https://volcano.si.edu/volcano.cfm?vn=${number}`,
    fact: `${primary}. Last listed eruption: ${era}. Catalog evidence: ${evidence}. Not current eruption status.`,
    longitude, latitude, maps,
  })
}
features.sort((a, b) => a.id.localeCompare(b.id, 'en'))
writeFileSync(new URL('volcano-reference.json', assets), JSON.stringify({
  title: 'Smithsonian Global Volcanism Program, Volcanoes of the World',
  compiler: 'E. Venzke', version: '5.4.1 (15 November 2026)',
  doi: 'https://doi.org/10.5479/si.GVP.VOTW5-2026.5.4',
  license: 'https://creativecommons.org/publicdomain/zero/1.0/',
  terms: 'https://volcano.si.edu/gvp_termsofuse.cfm',
  source: 'https://webservices.volcano.si.edu/geoserver/GVP-VOTW/ows?service=WFS&version=1.0.0&request=GetFeature&typeName=GVP-VOTW%3ASmithsonian_VOTW_Holocene_Volcanoes&outputFormat=application%2Fjson',
  retrieved: data.timeStamp,
  sourceSha256: createHash('sha256').update(bytes).digest('hex'),
  features,
}) + '\n')
console.log(`Packed ${features.length} reference points plus ${seen.size - features.length} authored volcanoes.`)
