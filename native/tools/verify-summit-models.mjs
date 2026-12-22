#!/usr/bin/env node
// Offline source and asset contract. This is not a renderer or visual test.
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';

const assets = new URL('../expedition/game/summit-models/', import.meta.url);
const readJson = (path) => JSON.parse(readFileSync(new URL(path, import.meta.url), 'utf8'));
const manifest = readJson('../expedition/game/summit-models/manifest.json');
const app = readFileSync(new URL('../app/src/main/java/com/ryaneid/atlascraft/nativev2/ui/ExpeditionEntry.kt', import.meta.url), 'utf8');
const allowlist = app.match(/internal val detailedSummitIds = setOf\(([^)]*)\)/)?.[1] ?? '';
const appIds = [...allowlist.matchAll(/"(mountain-peaks-[a-z0-9-]+)"/g)].map((match) => match[1]);
const geo = readJson('../app/src/main/assets/geography.json').features;
const curated = readJson('../app/src/main/assets/curated-landforms.json');
const peaks = readJson("../app/src/main/assets/highest-peaks.json");
const catalog = new Map([...geo, ...curated, ...peaks].map((item) => [item.id, item]));
const expectedNames = ['K2', 'Kangchenjunga', 'Lhotse', 'Makalu', 'Cho Oyu', 'Dhaulagiri I', 'Nanga Parbat', 'Gasherbrum I', 'Gasherbrum II', 'Annapurna I', 'Shishapangma'];
assert.deepEqual(Object.values(manifest).map((row) => row.name), expectedNames);
assert.deepEqual(Object.keys(manifest).sort(), appIds.sort(), 'Android must expose exactly the bundled summit resources');
const framedNames = expectedNames.slice(6);
assert.deepEqual(Object.values(manifest).filter((row) => row.fit_overview === true).map((row) => row.name),
  framedNames, 'The new camera framing must not change original summit entry views');
let total = 0;
for (const [id, row] of Object.entries(manifest)) {
  assert.equal(catalog.get(id)?.name, row.name, id + ' must use its roster identity');
  assert.equal(catalog.get(id)?.category, 'Mountain peaks');
  assert.ok(row.latitude >= -90 && row.latitude <= 90);
  assert.ok(row.longitude >= -180 && row.longitude <= 180);
  assert.equal(row.summit.length, 3);
  assert.ok(row.summit.every(Number.isFinite));
  if (row.raster_url) {
    assert.ok(row.source.includes('NASADEM') && row.source.includes('OpenTopography'));
    assert.ok(/^https:\/\/opentopography\.s3\.sdsc\.edu\/raster\/NASADEM\/NASADEM_be\/NASADEM_HGT_n\d{2}e\d{3}\.tif$/.test(row.raster_url));
    assert.ok(/^[0-9a-f]{64}$/.test(row.raster_sha256));
    assert.equal(row.sourceDOI, 'https://doi.org/10.5067/MEaSUREs/NASADEM/NASADEM_HGT.001');
  } else {
    assert.ok(row.source.includes('U.S. Geological Survey'));
    const files = Object.entries(row.tile_sha256);
    assert.ok(files.length >= 4);
    assert.ok(files.every(([url, sha]) => url.startsWith('https://elevation-tiles-prod.s3.amazonaws.com/terrarium/') &&
        /^[0-9a-f]{64}$/.test(sha)));
  }
  const glb = readFileSync(new URL(id + '.glb', assets));
  assert.equal(glb.toString('ascii', 0, 4), 'glTF');
  assert.equal(glb.readUInt32LE(4), 2);
  assert.equal(glb.readUInt32LE(8), glb.length);
  assert.equal(createHash('sha256').update(glb).digest('hex'), row.glb_sha256, id + ' GLB digest');
  assert.ok(glb.length <= 2 * 1024 * 1024, id + ' exceeds the 2 MiB geometry budget');
  total += glb.length;
}
console.log('PASS: ' + expectedNames.length + ' sourced summit GLBs (' + total + ' bytes), stable roster IDs, and matching Android allowlist.');