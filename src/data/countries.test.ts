import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { COUNTRIES, CONTINENTS, COUNTRY_BY_ISO } from './countries';
import { hasFlag } from 'country-flag-icons';

test('dataset includes all 195 sovereign countries with unique iso and alpha-2 codes', () => {
  assert.equal(COUNTRIES.length, 195);
  const isoSet = new Set(COUNTRIES.map((c) => c.iso));
  const codeSet = new Set(COUNTRIES.map((c) => c.code));
  const nameSet = new Set(COUNTRIES.map((c) => c.name));
  assert.equal(isoSet.size, 195, 'Duplicate ISO numeric codes found');
  assert.equal(codeSet.size, 195, 'Duplicate alpha-2 codes found');
  assert.equal(nameSet.size, 195, 'Duplicate country names found');
});

test('all countries have valid continent, non-empty capital, and offline SVG flag', () => {
  for (const c of COUNTRIES) {
    assert.ok(CONTINENTS.includes(c.continent), `Invalid continent for ${c.name}`);
    assert.ok(c.capital.trim().length > 0, `Missing capital for ${c.name}`);
    assert.ok(hasFlag(c.code), `Missing SVG flag in country-flag-icons for ${c.name} (${c.code})`);
  }
});

test('world-atlas countries-110m.json covers major polygons while tiny island/microstates use pin markers', () => {
  const topo = JSON.parse(
    fs.readFileSync('node_modules/world-atlas/countries-110m.json', 'utf8')
  );
  const topoIds = new Set(
    topo.objects.countries.geometries.map((g: { id: string | null }) => g.id).filter(Boolean)
  );
  const covered = COUNTRIES.filter((c) => topoIds.has(c.iso)).length;
  assert.ok(covered >= 165, `Expected at least 165 polygon countries, got ${covered}`);
  assert.equal(COUNTRY_BY_ISO['840']?.name, 'United States');
});
