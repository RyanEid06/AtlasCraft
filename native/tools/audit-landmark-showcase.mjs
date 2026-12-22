#!/usr/bin/env node
// Verify the offline showcase's reference contract. Credit/accuracy review is still manual.
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { readExpeditionDestinations } from './expedition-route-contract.mjs';

const app = new URL('../app/src/main/', import.meta.url);
const assets = new URL('assets/', app);
const json = name => JSON.parse(readFileSync(new URL(name + '.json', assets), 'utf8'));
const ids = new Set(json('countries').map(row => row.code));
const sites = new Map(json('world-heritage').features.map(row => [row.id, row]));
const reviewed = new Map(json('places-to-visit').map(row =>
  ['place-' + (row.focus || row.code.toLowerCase()), row]));
const android = readFileSync(new URL('java/com/ryaneid/atlascraft/nativev2/ui/ExpeditionEntry.kt', app), 'utf8');
const routes = readExpeditionDestinations(android);
const bundle = json('country-landmark-showcase');
assert.equal(bundle.schemaVersion, 1);
const allFeaturedIds = new Set();
const referencedPhotos = new Set();
const photoPlaces = new Set();
const notice = readFileSync(new URL('country-landmark-showcase-NOTICE.txt', assets), 'utf8');
const photoRequirements = process.argv.slice(2);
assert.ok(photoRequirements.every(id => /^[-a-z0-9]{1,90}$/.test(id)), 'expected feature IDs');
const https = str => typeof str === 'string' && /^https:\/\/[^\s]+$/.test(str);
function verifyPhoto(row, requiresSeparateNotice) {
  if (!row.photo) return;
  const photo = row.photo;
  assert.match(photo.asset, /^landmark-photos\/[a-z0-9-]+\.(webp|jpg)$/);
  assert.ok(photo.alt.trim() && photo.author.trim() && photo.license.trim(), row.id + ' incomplete credit');
  assert.ok(https(photo.sourceUrl) && https(photo.licenseUrl), row.id + ' missing license/source URL');
  const image = readFileSync(new URL(photo.asset, assets));
  assert.ok(image.length > 1024 && image.length < 1024 * 1024, photo.asset + ' file budget');
  if (photo.asset.endsWith('.webp')) assert.equal(image.toString('ascii', 8, 12), 'WEBP', photo.asset);
  else assert.equal(image.readUInt16BE(0), 0xffd8, photo.asset);
  if (requiresSeparateNotice) {
    assert.ok(notice.includes(photo.asset) && notice.includes(photo.sourceUrl) &&
      notice.includes(photo.licenseUrl), row.id + ' missing bundled license notice');
  }
  assert.ok(!referencedPhotos.has(photo.asset.split('/').pop()), row.id + ' duplicate photo asset');
  referencedPhotos.add(photo.asset.split('/').pop());
  photoPlaces.add(row.id);
}
let count = 0;
for (const [code, rows] of Object.entries(bundle.countries)) {
  assert.ok(ids.has(code), 'unknown country ' + code);
  assert.ok(rows.length > 0 && rows.length <= 7, code + ' shortlist size');
  const names = new Set();
  for (const row of rows) {
    for (const id of [row.id, ...(row.aliases ?? [])]) {
      assert.match(id, /^[-a-z0-9]{1,90}$/);
      assert.ok(!allFeaturedIds.has(id), 'duplicate showcase feature or alias: ' + id);
      allFeaturedIds.add(id);
    }
    const norm = row.name.normalize('NFKD').toLowerCase().replace(/\p{M}/gu, '').replace(/[^\p{L}\p{N}]+/gu, ' ').trim();
    assert.ok(norm.length && !names.has(norm), code + ' duplicate or empty landmark name');
    names.add(norm);
    assert.ok(row.description.trim() && row.sourceName.trim() && https(row.sourceUrl), row.id + ' missing factual source');
    assert.ok(row.latitude >= -90 && row.latitude <= 90 && row.longitude >= -180 && row.longitude <= 180, row.id + ' coordinates');
    switch (row.presentation) {
      case 'AUTHORED_3D': {
        const item = reviewed.get(row.id);
        assert.ok(item && item.code === code && routes.has(item.focus), row.id + ' missing same-country authored path');
        break;
      }
      case 'MAP': {
        const site = sites.get(row.id);
        const item = reviewed.get(row.id);
        assert.ok(site?.codes?.includes(code) || (item?.code === code && Array.isArray(item.maps)),
          row.id + ' missing same-country map feature');
        break;
      }
      case 'REFERENCE':
        assert.ok(!sites.has(row.id) && !reviewed.has(row.id), row.id + ' collides with an existing visit');
        break;
      default:
        assert.fail('unknown presentation ' + row.presentation);
    }
    verifyPhoto(row, true);
    count++;
  }
}
// Field-study photos use the same image directory, but never change a country's shortlist.
const fields = json('field-study-photos');
assert.equal(fields.schemaVersion, 1);
assert.ok(Array.isArray(fields.places));
const geographyIds = new Set([...json('geography').features, ...json('highest-peaks')].map(row => row.id));
const directRoutes = new Map([...android.matchAll(/"([a-z0-9-]+)"\s*->\s*ExpeditionDestination\.(\w+)/g)]
  .map(([, id, destination]) => [id, destination]));
const declaredDestinations = new Set(routes.values());
const measuredFields = json('measured-grid-fields');
for (const row of fields.places) {
  assert.match(row.id, /^[-a-z0-9]{1,90}$/);
  assert.ok(!allFeaturedIds.has(row.id), 'field photo conflicts with a country showcase: ' + row.id);
  allFeaturedIds.add(row.id);
  const compactKey = Object.hasOwn(measuredFields, row.id) ? measuredFields[row.id] : null;
  const hasCompactLesson = /^mountain-peaks-[-a-z0-9]+$/.test(row.id) &&
    typeof compactKey === 'string' && /^[a-z0-9-]{1,60}$/.test(compactKey) &&
    json(compactKey + '-field-section').rangeId === row.id;
  assert.ok(geographyIds.has(row.id) && (declaredDestinations.has(directRoutes.get(row.id)) || hasCompactLesson),
    row.id + ' missing its own offline geography lesson');
  assert.equal(row.presentation, 'AUTHORED_3D', row.id);
  assert.ok(row.name.trim() && row.description.trim() && row.sourceName.trim() && https(row.sourceUrl),
    row.id + ' missing factual source');
  assert.ok(row.latitude >= -90 && row.latitude <= 90 && row.longitude >= -180 && row.longitude <= 180, row.id + ' coordinates');
  assert.ok(row.photo?.changes?.trim(), row.id + ' missing photo or editing disclosure');
  // The field photo's full author and license are bundled in its displayed lesson record.
  verifyPhoto(row, false);
}
assert.deepEqual(readdirSync(new URL('landmark-photos/', assets)).sort(), [...referencedPhotos].sort(),
  'Keep APK media tied to attributed country showcase or field-study records');
for (const id of photoRequirements) assert.ok(photoPlaces.has(id), id + ' missing offline photo');
console.log('PASS: ' + count + ' showcased places across ' + Object.keys(bundle.countries).length +
  ' countries; ' + fields.places.length + ' separately linked field ' + (fields.places.length === 1 ? 'photo' : 'photos') + '; ' + referencedPhotos.size + ' attributed offline photos total.');