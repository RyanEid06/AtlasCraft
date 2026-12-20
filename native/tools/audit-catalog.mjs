import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
import { createHash } from 'node:crypto';
const assets = new URL('../app/src/main/assets/', import.meta.url);
const read = (name) => JSON.parse(readFileSync(new URL(name, assets), 'utf8'));
const countries = read('countries.json');
const map = read('reference-map.json');
const mapSource=read('reference-map-provenance.json');
assert.equal(mapSource.schemaVersion,1);
const packagedMap=readFileSync(new URL('reference-map.json',assets),'utf8').replaceAll('\r\n','\n');
assert.equal(createHash('sha256').update(packagedMap).digest('hex'),mapSource.geometry.mapSha256);
assert.equal(mapSource.dataSources.length,2);
const expectedMapInputs = {
  'ne_50m_admin_0_countries.geojson':'3e458fc036ad0a66411f2c1e6cac49c5d7bfb81cb1123bc513b22511a2b7fdeb',
  'ne_50m_populated_places_simple.geojson':'8e70756b39fae9bcdc1e332bfc510c024c5edd3a13203ffd20092ee37b61d978',
};
assert.deepEqual(Object.fromEntries(mapSource.dataSources.map(source=>[source.file,source.sha256])),expectedMapInputs);
assert(mapSource.dataSources.every(source=>source.terms==='https://www.naturalearthdata.com/about/terms-of-use/' &&
  source.url===`https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/${source.file}`));
assert.deepEqual(map.markerOverrides, {World:['SB'],Pacific:['SB']});
assert.deepEqual(mapSource.geometry.markerOverrides,map.markerOverrides);
assert.deepEqual(map.projections.map((s,i)=>s.countries.filter(c=>!c[1]||c[4]<15||
  map.markerOverrides[i?'Pacific':'World'].includes(c[0])).length),[47,11]);
assert.deepEqual(map.projections.map(s=>s.context.length),mapSource.geometry.contexts);
assert.equal(Object.keys(map.frames).length,28);
assert(map.projections.every(s=>s.countries.every(c=>c[1]&&/^[MLZ0-9., +\-]+$/.test(c[1])&&
  [c[2],c[3],c[4]].every(Number.isFinite)&&c[4]>=0)));
const geo = read('geography.json');
const alternate = read('alternate-capitals.json');
const roles = read('capital-roles.json');
const visits = read('places-to-visit.json');
const heritage = read('world-heritage.json');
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
const visitKeys = new Set();
for (const place of visits) {
  assert(ids.has(place.code) && place.label && place.fact && place.country, JSON.stringify(place));
  assert(Number.isFinite(place.longitude) && Math.abs(place.longitude) <= 180);
  assert(Number.isFinite(place.latitude) && Math.abs(place.latitude) <= 90);
  assert.equal(new URL(place.sourceUrl).protocol, 'https:');
  if (place.coordinateSource) assert.equal(new URL(place.coordinateSource).protocol, 'https:');
  assert.equal(place.maps.length, 2);
  assert(place.maps.every(([x, y, w, h, path]) => [x, y, w, h].every(Number.isFinite)
    && w > 0 && h > 0 && path === ''));
  if (place.focus) {
    assert(!visitKeys.has(place.focus), place.focus);
    visitKeys.add(place.focus);
  }
}
const heritageIds = new Set();
const heritageCountries = new Set();
assert(heritage.license.startsWith('https://creativecommons.org/licenses/by-sa/4.0/'));
for (const site of heritage.features) {
  assert(/^heritage-\d+$/.test(site.id) && !heritageIds.has(site.id) && site.name, site.id);
  heritageIds.add(site.id);
  assert(site.codes.length > 0 && site.codes.every(code => ids.has(code)), site.id);
  site.codes.forEach(code => heritageCountries.add(code));
  assert(Number.isFinite(site.longitude) && Math.abs(site.longitude) <= 180);
  assert(Number.isFinite(site.latitude) && Math.abs(site.latitude) <= 90);
  assert.equal(site.maps.length, 2);
  assert(site.maps.every(([x, y, w, h, path]) => [x, y, w, h].every(Number.isFinite)
    && w > 0 && h > 0 && path === ''));
}
assert(heritageIds.size >= 1100 && heritageCountries.size >= 150);
assert.deepEqual(new Set([...heritageCountries, ...visits.map(place => place.code)]), ids,
  'Every atlas country needs at least one sourced place or heritage property.');
const relief = read('regional-terrain-sites.json');
const volcanoes = read('volcano-reference.json');
for (const [id, [label, lon, lat]] of Object.entries(relief)) {
  assert(/^[-a-z0-9]{1,90}$/.test(id) && label, id);
  assert(Number.isFinite(lon) && Math.abs(lon) <= 180, id);
  assert(Number.isFinite(lat) && Math.abs(lat) <= 90, id);
}
const anchor = (id, name, lon, lat) => assert.deepEqual(relief[id],
  [name, +lon.toFixed(5), +lat.toFixed(5)], id);
for (const site of heritage.features) anchor(site.id, site.name, site.longitude, site.latitude);
for (const place of visits) anchor(`place-${place.focus ?? place.code.toLowerCase()}`,
  place.label, place.longitude, place.latitude);
const uniqueVolcanoes = new Set(read('curated-landforms.json')
  .filter(site => site.category === 'Volcanoes').map(site => site.id));
for (const site of volcanoes.features) {
  assert(/^volcano-[1-9][0-9]{5}$/.test(site.id) && !uniqueVolcanoes.has(site.id), site.id);
  assert(site.catalogOnly && site.category === 'Volcanoes' && site.maps.length === 2, site.id);
  assert(site.fact.endsWith('Not current eruption status.'), site.id);
  anchor(site.id, site.name, site.longitude, site.latitude);
  uniqueVolcanoes.add(site.id);
}
assert.equal(uniqueVolcanoes.size, 1209);
assert.equal(volcanoes.license, 'https://creativecommons.org/publicdomain/zero/1.0/');
const grid = readFileSync(new URL('../expedition/game/regional-etopo.bin', import.meta.url));
assert.equal(grid.subarray(0, 8).toString('ascii'), 'ATLASDEM');
assert.equal(grid.readUInt16LE(8), 1440);
assert.equal(grid.readUInt16LE(10), 720);
assert.equal(grid.readFloatLE(20), 0.25);
assert.equal(grid.length, 24 + 2 * 1440 * 720);
assert.equal(createHash('sha256').update(grid).digest('hex'),
  'f5105185e394781c0760e8cc44f6da313e1d572d88112f68a19af6501039df5d');
const shared = [...capitals].filter(([, codes]) => codes.size > 1).map(([name, codes]) => [name, [...codes]]);
console.log(JSON.stringify({ countries: ids.size, countryNamesAndAliases: names.size,
  pacific: pacific.size, bundledRiverSegments: rivers.length, reviewedCountryVisits: visits.length,
  heritageSites: heritageIds.size, heritageCountries: heritageCountries.size,
  regionalReliefReferencePoints: Object.keys(relief).length, volcanoes: uniqueVolcanoes.size,
  population: Object.values(geo.facts).filter((f) => f.population != null).length,
  landArea: Object.values(geo.facts).filter((f) => f.landKm2 != null).length,
  sharedCapitalLabels: shared }, null, 2));
