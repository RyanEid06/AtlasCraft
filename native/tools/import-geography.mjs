import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { geoArea, geoNaturalEarth1, geoPath } from 'd3-geo'

const input = process.argv[2]
assert(input, 'Usage: node native/tools/import-geography.mjs <source-directory>')
const assets = new URL('../app/src/main/assets/', import.meta.url)
const year = 2023
const version = 'v5.1.2'
const sourceRecords = []
const world = geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
const pacific = geoNaturalEarth1().scale(world.scale()).translate(world.translate()).rotate([-165, 0])
const projectors = [geoPath(world).digits(1), geoPath(pacific).digits(1)]
const countries = JSON.parse(readFileSync(new URL('countries.json', assets)))
const countryCodes = new Set(countries.map(country => country.code))

function readBytes(filename, url) {
  const bytes = readFileSync(join(input, filename))
  sourceRecords.push({ filename, url, sha256: createHash('sha256').update(bytes).digest('hex') })
  return bytes
}

function read(filename, url) { return JSON.parse(readBytes(filename, url)) }

function naturalEarth(layer) {
  const filename = layer + '.geojson'
  const url = `https://raw.githubusercontent.com/nvkelso/natural-earth-vector/${version}/geojson/${filename}`
  return read(filename, url).features.map(feature => ({
    ...feature,
    properties: Object.fromEntries(Object.entries(feature.properties).map(([key, value]) => [key.toLowerCase(), value])),
  }))
}

function worldBank(filename, indicator) {
  const url = `https://api.worldbank.org/v2/country/all/indicator/${indicator}?date=${year}&format=json&per_page=500`
  const [page, rows] = read(filename, url)
  assert.equal(page.pages, 1)
  const values = new Map()
  for (const row of rows) {
    if (!countryCodes.has(row.country.id) || !Number.isFinite(row.value)) continue
    assert.equal(row.date, String(year))
    assert(!values.has(row.country.id), `Duplicate World Bank country code ${row.country.id}`)
    values.set(row.country.id, row.value)
  }
  return values
}

const population = worldBank('population.json', 'SP.POP.TOTL')
const land = worldBank('land-area.json', 'AG.LND.TOTL.K2')
const admin = naturalEarth('ne_50m_admin_0_countries')
const edges = new Map()
const neighbors = new Map(countries.map(country => [country.code, new Set()]))
for (const { geometry, properties: p } of admin) {
  const code = [p.iso_a2, p.iso_a2_eh, p.adm0_a3 === 'KOS' && 'XK'].find(value => countryCodes.has(value))
  if (!code) continue
  const polygons = geometry.type === 'Polygon' ? [geometry.coordinates] : geometry.coordinates
  for (const polygon of polygons) {
    for (const ring of polygon) {
      for (let i = 1; i < ring.length; i++) {
        const endpoints = [ring[i - 1], ring[i]].map(point => point.map(n => n.toFixed(5)).join(',')).sort()
        const key = endpoints.join('|')
        const other = edges.get(key)
        if (!other) edges.set(key, code)
        else if (other !== code) {
          neighbors.get(other).add(code)
          neighbors.get(code).add(other)
        }
      }
    }
  }
}

const facts = Object.fromEntries(countries.map(({ code }) => [code, {
  population: population.get(code) ?? null,
  landKm2: land.get(code) ?? null,
  neighbors: [...neighbors.get(code)].sort(),
}]))

const cldrRoot = 'https://raw.githubusercontent.com/unicode-org/cldr-json/48.0.0'
const cldrData = `${cldrRoot}/cldr-json/cldr-core/supplemental`
const cldrTerritories = read('cldr-territory.json', `${cldrData}/territoryInfo.json`).supplemental.territoryInfo
const cldrCurrencies = read('cldr-currency.json', `${cldrData}/currencyData.json`).supplemental.currencyData.region
const cldrLicense = readBytes('cldr-LICENSE.txt', `${cldrRoot}/LICENSE`)
const tzdb = readBytes('iana-zones.tab', 'https://data.iana.org/time-zones/tzdb-2025b/zone1970.tab').toString('utf8')
assert(tzdb.includes('This file is in the public domain.'))
const zones = new Map(countries.map(({ code }) => [code, []]))
for (const line of tzdb.split(/\r?\n/)) {
  if (!line || line.startsWith('#')) continue
  const [codes, , zone] = line.split('\t')
  for (const code of codes.split(',')) zones.get(code)?.push(zone)
}
const currencyDate = '2025-01-01'
const territories = Object.fromEntries(countries.map(({ code }) => {
  const languages = Object.entries(cldrTerritories[code]?.languagePopulation ?? {})
  const currency = (cldrCurrencies[code] ?? []).flatMap(entry =>
    Object.entries(entry).filter(([, dates]) => dates._tender !== 'false' &&
      (!dates._from || dates._from <= currencyDate) && (!dates._to || dates._to >= currencyDate))
      .map(([iso]) => iso))
  return [code, {
    official: languages.filter(([, item]) => item._officialStatus === 'official').map(([tag]) => tag),
    otherOfficial: languages.filter(([, item]) => ['de_facto_official', 'official_regional'].includes(item._officialStatus))
      .map(([tag]) => tag),
    currencies: [...new Set(currency)],
    zones: [...new Set(zones.get(code))],
  }]
}))

function rounded(number) { return Number(number.toFixed(1)) }
function shape(feature, path) {
  if (feature.geometry.type === 'Point') {
    const [x, y] = path.projection()(feature.geometry.coordinates).map(rounded)
    return [x, y, 28, 28, '']
  }
  const [lo, hi] = path.bounds(feature)
  assert(lo.every(Number.isFinite) && hi.every(Number.isFinite), 'Missing projected bounds')
  const coordinates = feature.geometry.coordinates
  const sequence = feature.geometry.type === 'LineString' ? coordinates
    : feature.geometry.type === 'MultiLineString' ? coordinates.reduce((a, b) => a.length >= b.length ? a : b, [])
    : null
  const anchor = sequence?.length ? path.projection()(sequence[Math.floor(sequence.length / 2)]).map(rounded) : []
  return [rounded((lo[0] + hi[0]) / 2), rounded((lo[1] + hi[1]) / 2),
    Math.max(28, rounded((hi[0] - lo[0]) * 1.22)), Math.max(28, rounded((hi[1] - lo[1]) * 1.22)),
    path(feature) ?? '', ...anchor]
}

const physical = []
const featureIds = new Set()
function add(features, categories, options = {}) {
  for (const feature of features) {
    const p = feature.properties
    const category = categories[p.featurecla?.toLowerCase()] ?? options.category
    const name = p.name_en || p.name
    if (!category || !name || !feature.geometry?.coordinates?.length || (options.filter && !options.filter(p))) continue
    const fingerprint = createHash('sha256').update(JSON.stringify(feature.geometry)).digest('hex').slice(0, 12)
    const prefix = category.toLowerCase().replace(/[^a-z]+/g, '-')
    const baseId = `${prefix}-${p.ne_id || fingerprint}`
    const id = featureIds.has(baseId) ? `${baseId}-${fingerprint}` : baseId
    if (featureIds.has(id)) continue
    featureIds.add(id)
    physical.push({
      id,
      name, category, region: p.region || p.adm0name || null,
      ...(options.metric?.(feature) ?? {}),
      maps: projectors.map(path => shape(feature, path)),
    })
  }
}

add(naturalEarth('ne_50m_rivers_lake_centerlines'), { river: 'Rivers' })
add(naturalEarth('ne_50m_lakes'), {}, {
  category: 'Lakes and reservoirs',
  metric: feature => ({ mappedAreaKm2: rounded(geoArea(feature) * 6371.0088 ** 2) }),
})
// Keep the map's official feature ID and generalized geometry. Only the outdated figure is revised.
const reviewedPeakElevations = new Map([
  ["1159106019", { elevationM: 2061, source: "https://karpatskyi-park.in.ua/en/location/hoverla-2/" }],
  ["1159106087", { elevationM: 1629, source: "https://www.usgs.gov/educational-resources/elevations-selected-summits-east-rocky-mountains" }],
  ["1159106281", { elevationM: 4199, source: "https://www.usgs.gov/geology-and-ecology-of-national-parks/grand-teton-national-park" }],
  ["1159106239", { elevationM: 3286, source: "https://www.usgs.gov/volcanoes/mount-baker/" }],
  ["1159106313", { elevationM: 4421, source: "https://www.nps.gov/seki/planyourvisit/whitney.htm" }],
  ["1159106277", { elevationM: 4317, source: "https://www.usgs.gov/volcanoes/mount-shasta" }],
  ["1159105985", { elevationM: 4634, source: "https://www.sac-cas.ch/en/huts-and-tours/sac-route-portal/pointe-dufour-539/alpinism/" }],
  ["1159105929", { elevationM: 4478, source: "https://www.sac-cas.ch/en/huts-and-tours/sac-route-portal/monte-cervino-1138/alpinism/" }],
  ["1159106287", { elevationM: 3426, source: "https://www.usgs.gov/volcanoes/mount-hood/" }],
  ["1159105299", { elevationM: 5109, source: "https://ugandawildlife.org/national-parks/rwenzori-mountains/" }],
  ["1159105297", { elevationM: 5199, source: "https://kws.go.ke/park/mt-kenya-national-park/" }],
  ["1159106339", { elevationM: 4392, source: "https://www.nps.gov/mora/faqs.htm" }],
  ['1159106753', {
    elevationM: 2228, // Geoscience Australia, highest mountain on the mainland.
    source: "https://www.ga.gov.au/scientific-topics/national-location-information/geography/largest-longest-highest",
  }],
  ['1159107539', {
    elevationM: 4884, // USGS glacier atlas for Irian Jaya / Indonesian New Guinea.
    source: "https://pubs.usgs.gov/pp/p1386h/indonesia/indonesia.html",
  }],
  ['1159105953', {
    elevationM: 5642, // Highest (west) summit referenced by NASA Earth Observatory in 2002.
    source: "https://science.nasa.gov/earth/earth-observatory/mt-elbrus-caucasus-range-2941/",
  }],
  ['1159105413', {
    elevationM: 4892, // 2004 GPS elevation published by Gildea and Splettstoesser (USGS, 2007).
    source: "https://doi.org/10.3133/ofr20071047SRP069",
  }],
  ['1159105269', {
    elevationM: 4167, // Morocco's forest agency, published regional geography (2024).
    source: "https://anef.gov.ma/documents/publications/eies-padidzof-fev-2024-final.pdf#page=118",
  }],
  ['1159106297', {
    elevationM: 6190, // USGS / NOAA 2015 GPS survey: 20,310 feet, converted to whole metres.
    source: "https://www.usgs.gov/news/national-news-release/new-elevation-nations-highest-peak",
  }],
  ['1159105949', {
    elevationM: 4807, // IGN’s 4,807.47 m measurement on 17 September 2026, rounded; snow/ice vary.
    source: "https://geodesie.ign.fr/actualites/premiere-mesure-de-la-pesanteur-au-sommet-du-mont-blanc",
  }],
  ['1159108719', {
    elevationM: 6961, // Official 6,960.8 m, rounded to the whole-metre catalog unit.
    source: "https://www.ign.gob.ar/Novedades/NuevaAlturaAconcagua",
  }],
  ['1159107729', {
    elevationM: 3724,
    source: "https://www.otago.ac.nz/surveying/research/geodetic/aoraki2013-surveying-the-height-of-aoraki-mt-cook",
  }],
])
add(naturalEarth('ne_10m_geography_regions_elevation_points'), { mountain: 'Mountain peaks' }, {
  metric: ({ properties: p }) => reviewedPeakElevations.get(String(p.ne_id)) ??
    (Number.isFinite(p.elevation) && p.elevation > 0 ? { elevationM: p.elevation } : {}),
})
add(naturalEarth('ne_10m_geography_regions_polys'), {
  'range/mtn': 'Mountain ranges', island: 'Islands', 'island group': 'Islands',
  desert: 'Deserts', 'pen/cape': 'Peninsulas and capes', peninsula: 'Peninsulas and capes',
})
add(naturalEarth('ne_10m_geography_marine_polys'), {
  ocean: 'Oceans', sea: 'Seas', bay: 'Bays and gulfs', gulf: 'Bays and gulfs',
  strait: 'Straits and channels', channel: 'Straits and channels',
})
const cities = naturalEarth('ne_50m_populated_places_simple')
add(cities, {}, { category: 'Cities', filter: p => p.adm0cap === 1 || p.scalerank <= 5 })
add(admin, {}, { category: 'Territories and dependencies', filter: p => p.type === 'Dependency' })
const antarctica = admin.find(({ properties }) => properties.adm0_a3 === 'ATA')
assert(antarctica, 'Missing Natural Earth Antarctic coastline')
add([antarctica], {}, { category: 'Polar regions' })

const reference = JSON.parse(readFileSync(new URL('reference-map.json', assets)))
for (const [code, , x, y] of reference.projections[1].countries) {
  const [, , wx, wy] = reference.projections[0].countries.find(row => row[0] === code)
  const [px, py] = pacific(world.invert([wx, wy]))
  assert(Math.hypot(px - x, py - y) <= 1, `Pacific projection differs for ${code}`)
}
for (const code of ['VA', 'MC', 'SG', 'SM', 'TV', 'AD', 'LI', 'MT', 'GD']) {
  const city = cities.find(({ properties: p }) => p.iso_a2 === code && p.adm0cap === 1)
    ?? cities.find(({ properties: p }) => p.iso_a2 === code)
  const [, , x, y] = reference.projections[0].countries.find(row => row[0] === code)
  const [px, py] = world(city.geometry.coordinates)
  assert(Math.hypot(px - x, py - y) <= 0.5, `Independent city control differs for ${code}`)
}
assert.equal(Object.keys(facts).length, 197)
assert(population.size >= 180 && land.size >= 180)
assert.equal(new Set(physical.map(feature => feature.id)).size, physical.length)
physical.sort((a, b) => a.category.localeCompare(b.category, 'en') || a.name.localeCompare(b.name, 'en'))
writeFileSync(new URL('geography.json', assets), JSON.stringify({ year, currencyDate, facts, territories, features: physical }))
writeFileSync(new URL('antarctica-context.json', assets), JSON.stringify({
  path: projectors[0](antarctica), bottom: rounded(projectors[0].bounds(antarctica)[1][1]),
}))
writeFileSync(new URL('geography-sources.json', assets), JSON.stringify({
  worldBankYear: year, naturalEarth: version, cldr: '48.0.0', currencyDate, tzdb: '2025b', sources: sourceRecords,
}, null, 2) + '\n')
writeFileSync(new URL('unicode-LICENSE.txt', assets), cldrLicense)
console.log(`Population ${population.size}/197, land area ${land.size}/197, ${physical.length} projected features`)
