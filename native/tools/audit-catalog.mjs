import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
const assets = new URL('../app/src/main/assets/', import.meta.url);
const read = (name) => JSON.parse(readFileSync(new URL(name, assets), 'utf8'));
const countries = read('countries.json');
const map = read('reference-map.json');
const geo = read('geography.json');
const alternate = read('alternate-capitals.json');
const roles = read('capital-roles.json');
const ids = new Set(countries.map(({ code }) => code));
const normalize = (s) => s.normalize('NFKD').toLowerCase().replace(/\p{M}+/gu, '').replaceAll('&', 'and').replace(/[^\p{L}\p{N}]+/gu, '');
assert.equal(countries.length, 197);
assert.equal(ids.size, 197);
assert(ids.has('TW') && ids.has('XK') && !ids.has('AQ'));
assert.deepEqual(new Set(map.projections[0].countries.map((a) => a[0])), ids);
const pacific = new Set(countries.filter((item) => item.continent === 'Oceania').map((item) => item.code));
assert.deepEqual(new Set(map.projections[1].countries.map((a) => a[0])), pacific);
const names = new Map();
const capitals = new Map();
for (const c of countries) {
  const label = c.code.toLowerCase();
  assert(/^[A-Z]{2}$/.test(c.code) && c.capital && c.name && c.continent && c.subregion);
  assert(existsSync(new URL(`../app/src/main/res/drawable-nodpi/flag_${label}.png`, import.meta.url)), c.code);
  assert(map.frames[`c:${c.continent}`], c.continent);
  for (const s of [c.name, ...c.aliases]) {
    const k = normalize(s);
    assert(k && (!names.has(k) || names.get(k) === c.code), `Ambiguous name: ${s}`);
    names.set(k, c.code);
  }
  for (const city of [c.capital, ...(alternate[c.code] ?? []), ...(roles[c.code]?.aliases ?? [])]) {
    const key = normalize(city);
    assert(key);
    if (!capitals.has(key)) capitals.set(key, new Set());
    capitals.get(key).add(c.code);
  }
}
for (const [code, entry] of Object.entries(roles)) {
  assert(ids.has(code) && entry.source.startsWith('https://'));
  const c = countries.find((c) => c.code === code);
  assert(entry.roles[c.capital], code);
  for (const city of alternate[code] ?? []) assert(entry.roles[city], city);
}
for (const [code, entry] of Object.entries(geo.facts)) {
  assert(ids.has(code));
  assert(entry.population == null || entry.population > 0);
  assert(entry.landKm2 == null || entry.landKm2 > 0);
  assert(!entry.neighbors.includes(code));
  assert.equal(new Set(entry.neighbors).size, entry.neighbors.length);
  for (const other of entry.neighbors) {
    assert(ids.has(other) && geo.facts[other].neighbors.includes(code), `${code}-${other}`);
  }
}
const rivers = geo.features.filter((f) => f.category === 'Rivers');
for (const f of rivers) {
  assert.equal(f.maps.length, 2);
  for (const shape of f.maps) {
    assert(shape.slice(0, 4).every(Number.isFinite));
    assert(shape[2] > 0 && shape[3] > 0);
    assert(/^M[-+0-9., ML]+$/.test(shape[4]) && shape[4].includes('L'), f.id);
  }
}
const shared = [...capitals].filter(([, codes]) => codes.size > 1).map(([name, codes]) => [name, [...codes]]);
console.log(JSON.stringify({ countries: ids.size, countryNamesAndAliases: names.size,
  pacific: pacific.size, bundledRiverSegments: rivers.length,
  population: Object.values(geo.facts).filter((f) => f.population != null).length,
  landArea: Object.values(geo.facts).filter((f) => f.landKm2 != null).length,
  sharedCapitalLabels: shared }, null, 2));
