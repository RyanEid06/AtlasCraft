import assert from 'node:assert/strict'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { runInNewContext } from 'node:vm'

const source = process.argv[2]
assert(source, 'Usage: node native/tools/import-countries.mjs <path-to-country-trainer.html>')
const html = readFileSync(source)
assert.equal(
  createHash('sha256').update(html).digest('hex'),
  '921c2db939feb4db0d98b50a3f7593b40ca534db0f4a650d0323950f7ed3f3c9',
  'Review the HTML before accepting a different reference revision',
)

const sourceText = html.toString('utf8')
const mapSource = sourceText.match(/^const DATA=(.+);$/m)?.[1]
const regionSource = sourceText.match(/^const D=({[\s\S]*?});\r?\nconst AL=/m)?.[1]
const aliasSource = sourceText.match(/^const AL="([^"]+)";/m)?.[1]
const legacy = readFileSync(new URL('../../src/data/countries.ts', import.meta.url), 'utf8')
const legacySource = legacy.match(/export const COUNTRIES: Country\[\] = (\[[\s\S]*?\n\]);/)?.[1]
assert(mapSource && regionSource && aliasSource && legacySource, 'Expected reference declarations are missing')
const regions = JSON.parse(regionSource)
const oldRows = runInNewContext(legacySource, Object.create(null), { timeout: 500 })
const renamed = new Map([
  ['Cape Verde', 'Cabo Verde'],
  ['Côte d’Ivoire', "Cote d'Ivoire"],
  ['São Tomé and Príncipe', 'Sao Tome and Principe'],
])
const additions = new Map([
  ['Taiwan', { code: 'TW', capital: 'Taipei' }],
  ['Kosovo', { code: 'XK', capital: 'Pristina' }],
])
const aliases = aliasSource.split(';').map(pair => pair.split('='))
const names = new Map(oldRows.map(country => [country.name, country]))
const countries = []

for (const [continent, subregions] of Object.entries(regions)) {
  for (const [subregion, members] of Object.entries(subregions)) {
    for (const name of members.split(',')) {
      const legacyName = renamed.get(name) ?? name
      const row = additions.get(name) ?? names.get(legacyName)
      assert(row?.code && row.capital, `No capital or ID for ${name}`)
      countries.push({
        code: row.code,
        name,
        capital: row.capital,
        continent,
        subregion,
        fact: row.fact ?? '',
        aliases: [...new Set([
          ...(legacyName === name ? [] : [legacyName]),
          ...aliases.filter(([, display]) => display === name).map(([alias]) => alias),
        ])],
      })
    }
  }
}

assert.equal(countries.length, 197)
assert.equal(new Set(countries.map(country => country.code)).size, 197)
assert.equal(new Set(countries.map(country => country.name)).size, 197)
assert(aliases.every(([, name]) => countries.some(country => country.name === name)))
assert(oldRows.every(row => countries.some(country => country.code === row.code)))
const assets = new URL('../app/src/main/assets/', import.meta.url)
mkdirSync(assets, { recursive: true })
writeFileSync(new URL('countries.json', assets), '[\n' + countries.map(country => '  ' + JSON.stringify(country)).join(',\n') + '\n]\n')

const reference = JSON.parse(mapSource)
const codeByName = new Map(countries.map(country => [country.name, country.code]))
const pathFormat = /^[MLZ0-9., +\-]+$/
const projections = [reference.W, reference.P].map(scene => ({
  context: scene.t.map(path => {
    assert(pathFormat.test(path), 'Unsupported contextual path grammar')
    return path
  }),
  countries: Object.entries(scene.c).map(([name, feature]) => {
    const code = codeByName.get(name)
    assert(code && (!feature.d || pathFormat.test(feature.d)), `Invalid feature: ${name}`)
    assert([feature.x, feature.y, feature.a].every(Number.isFinite), `Invalid coordinates: ${name}`)
    return [code, feature.d || '', feature.x, feature.y, feature.a]
  }),
}))
assert.deepEqual(projections.map(scene => scene.countries.length), [197, 14])
assert.deepEqual(projections.map(scene => scene.context.length), [44, 24])
assert.deepEqual(projections.map(scene => scene.countries.filter(([, path, , , area]) => !path || area < 15).length), [47, 11])
assert.equal(Object.keys(reference.VB).length, 28)
writeFileSync(new URL('reference-map.json', assets), JSON.stringify({ frames: reference.VB, projections }) + '\n')
console.log(`Wrote ${countries.length} country records and the two reference map projections`)
