#!/usr/bin/env node
// Static route contract, not an Android or visual test. Run from any directory.
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { createHash } from "node:crypto";
import { readExpeditionDestinations } from "./expedition-route-contract.mjs";

const read = path => readFileSync(new URL(path, import.meta.url), "utf8");
const root = "../app/src/main/";
const host = read(root + "java/com/ryaneid/atlascraft/nativev2/ui/ExpeditionEntry.kt");
const game = read("../expedition/game/Main.gd");
const manifest = read("../expedition/src/main/AndroidManifest.xml");
const rows = {
  range: "mountain-ranges-1159104307", everest: "mountain-peaks-1159105715",
  nile: "rivers-c703ffe1ee35", dubai: "cities-1159151497",
  hagia: "place-hagia", baalbek: "place-baalbek",
  london: "place-london", paris: "place-paris",
  antarctica: "polar-regions-1159320335", kilauea: "volcano-332010",
  rainier: "volcano-321030", "great-wall": "wonder-great-wall", karakoram: "mountain-ranges-1159104185", "mont-blanc": "mountain-ranges-1159104297", "aconcagua-range": "mountain-ranges-1159104309", "columbia-icefield": "mountain-ranges-1159104311", "high-atlas": "mountain-ranges-1159103879", "southern-alps": "mountain-ranges-1159104623", "ellsworth": "mountain-ranges-1159104437", "drakensberg": "mountain-ranges-1159103881", "broad-peak": "mountain-peaks-broad-peak", "aconcagua-peak": "mountain-peaks-1159108719", kilimanjaro: "mountain-peaks-1159105301", "fujisan-peak": "mountain-peaks-1159105623", "mont-blanc-peak": "mountain-peaks-1159105949", "denali": "mountain-peaks-1159106297", "toubkal-peak": "mountain-peaks-1159105269", "aoraki-peak": "mountain-peaks-1159107729", "vinson-peak": "mountain-peaks-1159105413", elbrus: "mountain-peaks-1159105953", manaslu: "mountain-peaks-manaslu", "puncak-jaya": "mountain-peaks-1159107539", kosciuszko: "mountain-peaks-1159106753", "rainier-peak": "mountain-peaks-1159106339", "mount-kenya": "mountain-peaks-1159105297", "mount-stanley": "mountain-peaks-1159105299",
};
const enums = readExpeditionDestinations(host);
assert.deepEqual([...enums.keys()].sort(), Object.keys(rows).sort());
const highPeaks = JSON.parse(read(root + "assets/highest-peaks.json"));
const geography = JSON.parse(read(root + "assets/geography.json")).features;
const volcanoes = JSON.parse(read(root + "assets/volcano-reference.json")).features;
const wonders = JSON.parse(read(root + "assets/wonders.json"));
const heritage = JSON.parse(read(root + "assets/world-heritage.json")).features;
const curated = JSON.parse(read(root + "assets/curated-landforms.json"));
const places = JSON.parse(read(root + "assets/places-to-visit.json"));
assert.match(manifest, /android:exported="false"/);
assert.match(manifest, /android:process=":expedition"/);
assert.ok(host.includes('id.removePrefix("place-")'), "Reviewed place routing removed");
assert.ok(host.includes("startActivity(intent)"), "Renderer launch removed");
for (const [key, id] of Object.entries(rows)) {
  assert.match(game, new RegExp('"' + key + '": return \\[[^\\n]+\\]'), key + " lacks flight stops");
  if (id.startsWith("place-")) {
    assert.ok(places.some(row => row.focus === key), key + " lacks a reviewed guide");
  } else {
    const mapping = key === "great-wall"
      ? '"wonder-great-wall", "heritage-438" -> ExpeditionDestination.GreatWall'
      : '"' + id + '" -> ExpeditionDestination.' + enums.get(key);
    assert.ok(host.includes(mapping), key + " host mapping");
    assert.ok([...geography, ...volcanoes, ...curated, ...wonders, ...highPeaks].some(row => row.id === id), id + " is missing from catalog assets");
  }
}
assert.ok(places.some(row => row.code === "LB" && row.focus === "baalbek"));
assert.ok(places.some(row => row.code === "AE" && row.focus === "dubai"));
assert.ok(heritage.some(row => row.id === "heritage-438"));
const localWall = JSON.parse(read(root + "assets/mutianyu-traces-odbl.json"));
const widerWall = JSON.parse(read(root + "assets/wall-overview-odbl.json"));
const wallSource = JSON.parse(read("../sources/mutianyu/great-wall-overview.geojson"));
const towerView = JSON.parse(read("../expedition/game/great-wall-mutianyu-view.json"));
assert.deepEqual(localWall.ids, ["wonder-great-wall", "heritage-438"]);
assert.match(localWall.credit, /OpenStreetMap contributors.*ODbL/);
assert.equal(widerWall.maps.length, 2);
assert.equal(localWall.maps.length, 2);
assert.equal(widerWall.relationVersion, wallSource.relationVersion);
assert.equal(widerWall.fragmentCount, wallSource.features.length);
assert.equal(wallSource.license, "ODbL-1.0");
assert.deepEqual(towerView.towers.map(tower => tower.name), ["Tower 8", "Tower 9", "Tower 10"]);
assert.equal(towerView.illustrative, true);
for (const [national, local] of widerWall.maps.map((map, index) => [map, localWall.maps[index]])) {
  assert.equal(national.path.match(/M/g).length, widerWall.fragmentCount);
  assert.equal(local.path.match(/M/g).length, localWall.wayIds.length);
  assert.equal(local.sectionPath.match(/M/g).length, 1);
  assert(![national.path, local.path, local.sectionPath].some(path => path.includes("Z")));
  assert(local.path.includes(local.sectionPath.replace(/^M/, "L").slice(1)));
}
console.log(`PASS: ${Object.keys(rows).length} authored route keys, stable feature/guide mappings, flight stops, private renderer.`);
const measuredGridRegistry = JSON.parse(read(root+"assets/measured-grid-fields.json"));
// Reject a registered texture that the real renderer refuses before building an APK.
const measuredTextureCap = Number(read("../expedition/game/FieldSurfaceTexture.gd").match(/const MAX_BYTES := (\d+)/)?.[1]);
assert(Number.isSafeInteger(measuredTextureCap) && measuredTextureCap > 0);
for(const [id,key] of Object.entries(measuredGridRegistry)) {
  assert.match(id,/^mountain-(peaks|ranges)-[a-z0-9-]+$/);
  assert.match(key,/^[a-z0-9-]{1,60}$/);
  assert(!Object.values(rows).includes(id),"Measured grid must not replace an authored route");
  const record=geography.find(f=>f.id===id);
  assert(record && record.category===(id.startsWith("mountain-ranges-")?"Mountain ranges":"Mountain peaks"));
  const field=JSON.parse(read("../expedition/game/field-"+key+".json"));
  const map=JSON.parse(read(root+"assets/"+key+"-field-section.json"));
  assert.equal(field.id,id);
  assert.equal(map.rangeId,id);
  let assetKey=key, referenceRecord=record;
  if (field.sharedSourceId) {
    assert.equal(record.category,"Mountain ranges");
    assert.match(field.sharedSourceId,/^mountain-peaks-[a-z0-9-]+$/);
    assetKey=measuredGridRegistry[field.sharedSourceId];
    assert.match(assetKey,/^[a-z0-9-]{1,60}$/);
    assert.notEqual(assetKey,key);
    const canonical=JSON.parse(read("../expedition/game/field-"+assetKey+".json"));
    assert.equal(canonical.id,field.sharedSourceId);
    assert(!canonical.sharedSourceId && !field.detailSection && !field.trailOverlay && !field.contextFeature);
    referenceRecord=geography.find(f=>f.id===canonical.id);
    assert.equal(referenceRecord?.category,"Mountain peaks");
    for(const property of ["heightGrid","reliefTexture","gridSha256","heightSha256","reliefTextureSha256","boundsWgs84","sampleSize","elevationM","spanX","spanZ","yScale","pins"]) {
      assert.deepEqual(field[property],canonical[property],key+" shared "+property);
    }
    // The paired map must show the exact same surveyed terrain contours and
    // framed bounds as the canonical section, not a merely nearby peak.
    const canonicalMap=JSON.parse(read(root+"assets/"+assetKey+"-field-section.json"));
    assert.equal(canonicalMap.rangeId,canonical.id);
    assert.equal(map.maps.length,canonicalMap.maps.length);
    for (const [i,projection] of map.maps.entries()) {
      for (const property of ["summit","bounds","section","contours"]) {
        assert.deepEqual(projection[property],canonicalMap.maps[i][property],key+" shared map "+property);
      }
      assert(!projection.trailContext,key+" unexpected peak-specific trail");
    }
    assert(!existsSync(new URL("../expedition/game/field-"+key+"-grid.bin",import.meta.url)));
    assert(!existsSync(new URL("../expedition/game/field-"+key+"-relief.bin",import.meta.url)));
  } else assert.equal(record.category,"Mountain peaks");
  assert.equal(field.heightGrid,"field-"+assetKey+"-grid.bin");
  assert.equal(field.reliefTexture,"field-"+assetKey+"-relief.bin");
  for (const label of ["compactTitle","compactNotice","compactCredit"]) {
    assert.ok(typeof field[label] === "string" && field[label].trim(), key + " missing compact large-text copy: " + label);
  }
  if (field.contextFeature) assert.ok(field.contextFeature.compactCaption?.trim(), key + " missing compact feature caption");
  for(const [name,digest] of [[field.heightGrid,field.gridSha256],[field.reliefTexture,field.reliefTextureSha256]]) {
    const bytes = readFileSync(new URL("../expedition/game/"+name,import.meta.url));
    assert.equal(createHash("sha256").update(bytes).digest("hex"),digest);
    if(name===field.reliefTexture) {
      assert.equal(bytes.toString("ascii",8,12),"WEBP",key+" relief texture format");
      assert(bytes.length <= measuredTextureCap,key+" relief texture exceeds live renderer byte limit");
    }
  }
  assert.equal(field.pins[0].referenceHeightM,referenceRecord.elevationM);
  if (field.detailSection) {
    const detailKey = key+"-detail";
    assert.equal(field.detailSection,detailKey);
    const d = JSON.parse(read("../expedition/game/field-"+detailKey+".json"));
    assert.equal(d.id,id);
    assert.equal(d.parentKey,key);
    assert.equal(d.pins[0].referenceHeightM,record.elevationM);
    assert.equal(d.heightGrid,"field-"+detailKey+"-grid.bin");
    assert.equal(d.reliefTexture,"field-"+detailKey+"-relief.bin");
    assert(d.boundsWgs84[0]>=field.boundsWgs84[0]&&d.boundsWgs84[1]>=field.boundsWgs84[1]&&
       d.boundsWgs84[2]<=field.boundsWgs84[2]&&d.boundsWgs84[3]<=field.boundsWgs84[3],key+" focus extent escapes broad source field");
    for(const [name,digest] of [[d.heightGrid,d.gridSha256],[d.reliefTexture,d.reliefTextureSha256]]) {
      const bytes=readFileSync(new URL("../expedition/game/"+name,import.meta.url));
      assert.equal(createHash("sha256").update(bytes).digest("hex"),digest);
      if(name===d.reliefTexture){assert.equal(bytes.toString("ascii",8,12),"WEBP");assert(bytes.length<=measuredTextureCap);}
    }
  }

  assert(map.maps.every(m=>m.contours.length>0));
  if (field.trailOverlay) {
    const trail = field.trailOverlay;
    assert(trail.name?.trim() && trail.caption?.trim() && trail.compactCaption?.trim(),key+" incomplete trail labels");
    assert(Array.isArray(trail.segments) && trail.segments.length>0 && trail.segments.length<=16);
    assert(trail.segments.every(seg=>Array.isArray(seg)&&seg.length>=2&&seg.every(p=>p.length===3&&p.every(Number.isFinite))));
    assert(trail.segments.reduce((sum,seg)=>sum+seg.length,0)<=6000);
    assert(map.maps.every(m=>typeof m.trailContext==="string"&&!m.trailContext.includes("Z")&&
      (m.trailContext.match(/M/g)||[]).length===trail.segments.length),key+" source segments differ between map and 3D");
  } else {
    assert(map.maps.every(m=>!m.trailContext),key+" map shows trail without paired model");
  }

  if (map.localBorderSource) {
    const border = JSON.parse(read("../sources/" + key + "/border-source.json"));
    assert.equal(border.segmentCount, map.localBorderSource.segmentCount);
    assert.equal(border.sourceCredit, map.localBorderSource.credit);
    assert.equal(border.completeQuerySHA256, map.localBorderSource.querySha256);
    assert(border.receipts.every(r => r.count < 201));
    assert.equal(border.segments.reduce((sum, r) => sum + r.mappedSegmentsWgs84.length, 0), border.segmentCount);
    assert(border.segments.every(r => r.legalStatus === "rechtskraeftig" && r.mappedSegmentsWgs84.every(line => line.length === 2)));
    assert(map.maps.every(row => row.localBorder.split("M").length - 1 === border.segmentCount && !row.localBorder.includes("Z")));
  }
}
// Mount Baker's optional crater is a named, separately sourced GNIS point
// on the measured local surface, not an invented climbing waypoint.
const bakerMap=JSON.parse(read(root+"assets/mount-baker-field-section.json"));
const baker=JSON.parse(read("../expedition/game/field-mount-baker.json"));
const bakerSource=JSON.parse(read("../sources/mount-baker/source-manifest.json"));
assert.equal(baker.id,"mountain-peaks-1159106239");
assert.equal(bakerMap.rangeId,baker.id);
assert.equal(baker.contextFeature.name,"Sherman Crater");
assert.equal(bakerSource.craterReference.gnisId,1525671);
assert.deepEqual(baker.contextFeature.sourceCoordinate,[bakerSource.craterReference.longitude,bakerSource.craterReference.latitude]);
assert.equal(baker.contextFeature.source,bakerSource.craterReference.source);
assert.deepEqual(baker.contextFeature,bakerSource.sourceGeometry.namedFeature);
assert.equal(baker.reliefTextureSha256,bakerSource.sourceGeometry.reliefTextureSha256);
assert.equal(baker.heightSha256,bakerSource.sourceGeometry.heightSha256);
assert.equal(bakerSource.sourceGeometry.aerialShading.strength,.34);
assert(baker.fieldNotice.includes("measured relief shading"));
assert(bakerMap.maps.every(m=>m.contours.map(c=>c.elevationM).join(",")==="2200,2600,3000,3200"));
assert(bakerSource["naip-records.json"].features.length===12 && bakerSource["naip-records.json"].features.every(r=>r.attributes.acquisition_date===1506470400000));
console.log("PASS: Mount Baker official crest height, GNIS crater, source-aligned dated imagery and disclosed relief shading.");
// Grand Teton retains its original peak ID and USGS answer, with an
// independent finer measured summit and official neighboring summit context.
const teton=JSON.parse(read("../expedition/game/field-grand-teton.json"));
const tetonDetail=JSON.parse(read("../expedition/game/field-grand-teton-detail.json"));
const tetonMap=JSON.parse(read(root+"assets/grand-teton-field-section.json"));
const tetonSource=JSON.parse(read("../sources/grand-teton/source-manifest.json"));
assert.equal(teton.id,"mountain-peaks-1159106281");
assert.equal(tetonDetail.id,teton.id);
assert.equal(teton.pins[0].referenceHeightM,4199);
assert.deepEqual(teton.pins[0].coord,tetonDetail.pins[0].coord);
assert.equal(teton.pins[0].meshElevationM,tetonDetail.pins[0].meshElevationM);
assert.equal(tetonSource.middleReference.gnisId,1601431);
assert.deepEqual(teton.contextFeature.sourceCoordinate,[tetonSource.middleReference.longitude,tetonSource.middleReference.latitude]);
assert.equal(teton.contextFeature.source,tetonSource.middleReference.source);
assert.deepEqual(teton.contextFeature,tetonSource.sourceGeometry.namedFeature);
assert.equal(teton.heightSha256,tetonSource.sourceGeometry.heightSha256);
assert.equal(tetonDetail.heightSha256,tetonSource.detailSourceGeometry.heightSha256);
assert.equal(tetonDetail.reliefTextureSha256,tetonSource.detailSourceGeometry.reliefTextureSha256);
assert(tetonSource.detailSourceGeometry.sourceImageryOutputSpacingM.every(v=>v<4));
assert(tetonMap.maps.every(m=>m.contours.map(c=>c.elevationM).join(",")==="3400,3600,3800,4000" &&
    m.contours.map(c=>(c.path.match(/Z/g)||[]).length).join(",")==="1,2,2,1"));
assert(tetonSource["naip-records.json"].features.length===6 && tetonSource["naip-records.json"].features.every(r=>r.attributes.acquisition_date===1658188800000));
console.log("PASS: Grand Teton exact dense summit detail, GNIS Middle Teton context, actual near-view aerial crop and closed contour pairs.");
assert(host.includes('expeditionAction("measured-grid", it.id)'));
assert(game.includes('"measured-grid": _show_measured_range(target)'));
console.log("PASS: grounded measured-grid registry, exact stable IDs, hashes and paired maps.");
console.log("Runtime Android launch, camera framing, gesture response and return remain separate checks.");

const rangeMap = JSON.parse(read(root + "assets/baltoro-field-section.json"));
const rangeView = JSON.parse(read("../expedition/game/field-karakoram.json"));
const rangeMesh = readFileSync(new URL("../expedition/game/field-karakoram.glb", import.meta.url));
assert.equal(rangeMap.rangeId, rows.karakoram);
assert.equal(rangeView.id, rows.karakoram);
assert.equal(rangeMap.outlineDate, "2002-07-10");
assert.match(rangeMap.credit, /RGI.*CC BY 4.0/);
assert.equal(rangeMap.maps.length, 2);
assert.deepEqual(rangeView.pins.map(pin => pin.name), ["K2", "Gasherbrum I", "Gasherbrum II"]);
assert.deepEqual(geography.find(row => row.id === rows.karakoram).maps.map(m => m[4].length), [731, 735]);
for (const map of rangeMap.maps) {
  assert.equal(map.fillRule, "evenodd");
  assert.equal(map.shape.match(/Z/g)?.length, 366);
  assert.equal(map.section.match(/Z/g)?.length, 1);
}
assert.equal(createHash("sha256").update(rangeMesh).digest("hex"), rangeView.glbSha256);
console.log("PASS: Karakoram stable range, historical ice overlay, and measured range model.");

const alpsMap = JSON.parse(read(root + "assets/mont-blanc-field-section.json"));
const alpsView = JSON.parse(read("../expedition/game/field-mont-blanc.json"));
const alpsMesh = readFileSync(new URL("../expedition/game/field-mont-blanc.glb", import.meta.url));
assert.equal(alpsMap.rangeId, rows["mont-blanc"]);
assert.equal(alpsView.id, rows["mont-blanc"]);
assert.equal(alpsMap.outlineDate, "2003-08-13");
assert.equal(alpsMap.glacierName, "Mer de Glace");
assert.equal(rangeMap.glacierName, "Baltoro Glacier");
assert.equal(alpsMap.maps.length, 2);
for (const map of alpsMap.maps) {
  assert.equal(map.fillRule, "evenodd");
  assert.equal(map.shape.match(/Z/g)?.length, 25);
}
assert.deepEqual(alpsView.pins.map(x => x.name), ["Mont Blanc", "Chamonix", "Mer de Glace"]);
assert.deepEqual(alpsView.pins[0].coord, [6.86374, 45.83322]);
assert.equal(createHash("sha256").update(alpsMesh).digest("hex"), alpsView.glbSha256);
assert.match(game, /"karakoram", "mont-blanc", "aconcagua-range", "columbia-icefield", "high-atlas", "southern-alps", "ellsworth", "drakensberg", "broad-peak", "aconcagua-peak", "kilimanjaro", "fujisan-peak", "mont-blanc-peak", "denali", "toubkal-peak", "aoraki-peak", "vinson-peak", "elbrus", "manaslu", "puncak-jaya", "kosciuszko", "rainier-peak", "mount-kenya", "mount-stanley": _show_measured_range\(target\)/);
console.log("PASS: Alps and Karakoram reuse measured sections; separate historic outlines and stable anchors.");

const andesMap = JSON.parse(read(root + "assets/aconcagua-field-section.json"));
const andesView = JSON.parse(read("../expedition/game/field-aconcagua-range.json"));
const andesMesh = readFileSync(new URL("../expedition/game/field-aconcagua-range.glb", import.meta.url));
const sites = JSON.parse(read(root + "assets/regional-terrain-sites.json"));
assert.equal(andesMap.rangeId, rows["aconcagua-range"]);
assert.equal(andesView.id, rows["aconcagua-range"]);
assert.equal(andesMap.glacierId, "RGI2000-v7.0-G-17-26638");
assert.equal(andesMap.outlineDate, "2010-03-27");
assert.deepEqual(sites["mountain-peaks-1159108719"].slice(1), andesView.retainedCatalogPin);
assert.notDeepEqual(andesView.pins[0].coord, andesView.retainedCatalogPin);
assert.match(andesView.pins[0].source, /iugs-geoheritage[.]org/);
assert.equal(andesMap.maps.length, 2);
assert.ok(andesMap.maps.every(m => m.fillRule === "evenodd" && m.shape.match(/Z/g)?.length === 1));
assert.equal(createHash("sha256").update(andesMesh).digest("hex"), andesView.glbSha256);
console.log("PASS: Andes model uses the separately sourced in-lesson summit and preserves the catalog pin.");

const rockiesMap = JSON.parse(read(root + "assets/columbia-icefield-field-section.json"));
const rockiesView = JSON.parse(read("../expedition/game/field-columbia-icefield.json"));
const rockiesMesh = readFileSync(new URL("../expedition/game/field-columbia-icefield.glb", import.meta.url));
assert.equal(rockiesMap.rangeId, rows["columbia-icefield"]);
assert.equal(rockiesView.id, rockiesMap.rangeId);
assert.equal(rockiesMap.glacierId, "RGI2000-v7.0-G-02-12982");
assert.equal(rockiesMap.outlineDate, "2006-08-26");
assert.equal(rockiesMap.glacierName, "Athabasca Glacier");
assert.deepEqual(rockiesView.pins.map(({name,coord}) => [name,coord]), [
  ["Snow Dome", [-117.3169444,52.1880556]], ["Athabasca Glacier", [-117.2436111,52.1986111]],
]);
assert.equal(rockiesMap.maps.length, 2);
assert.ok(rockiesMap.maps.every(m => m.fillRule === "evenodd" && m.shape.match(/Z/g)?.length === 2));
assert.equal(createHash("sha256").update(rockiesMesh).digest("hex"), rockiesView.glbSha256);
console.log("PASS: Rocky Mountains route preserves its range ID and both dated Athabasca rings.");

const atlasMap = JSON.parse(read(root + "assets/high-atlas-field-section.json"));
const atlasView = JSON.parse(read("../expedition/game/field-high-atlas.json"));
const atlasMesh = readFileSync(new URL("../expedition/game/field-high-atlas.glb", import.meta.url));
assert.equal(atlasMap.rangeId, rows["high-atlas"]);
assert.equal(atlasView.id, atlasMap.rangeId);
assert.equal(atlasMap.kind, "elevation-contours");
assert.deepEqual(sites[atlasView.retainedPeakId].slice(1), atlasView.retainedCatalogPin);
assert.notDeepEqual(atlasView.pins[0].coord, atlasView.retainedCatalogPin);
assert.ok(atlasView.sourceReferenceDistanceM < 100);
assert.equal(atlasMap.maps.length, 2);
for (const m of atlasMap.maps) {
  assert.deepEqual(m.contours.map(c => c.elevationM), [3500,3750,4000]);
  assert.ok(m.contours.every(c => c.path.endsWith('Z')));
}
assert.equal(createHash("sha256").update(atlasMesh).digest("hex"), atlasView.glbSha256);
console.log("PASS: High Atlas uses measured contours and keeps the original Toubkal quiz pin.");

const nzMap = JSON.parse(read(root + "assets/southern-alps-field-section.json"));
const nzView = JSON.parse(read("../expedition/game/field-southern-alps.json"));
const nzMesh = readFileSync(new URL("../expedition/game/field-southern-alps.glb", import.meta.url));
assert.equal(nzMap.rangeId, rows["southern-alps"]);
assert.equal(nzView.id, nzMap.rangeId);
assert.equal(nzMap.glacierId, "RGI2000-v7.0-G-18-01871");
assert.equal(nzMap.outlineDate, "2000-04-13");
assert.equal(nzMap.glacierName, "Haupapa / Tasman Glacier");
assert.equal(nzMap.maps.length, 2);
assert.ok(nzMap.maps.every(m => m.fillRule === "evenodd" && m.shape.match(/Z/g)?.length === 104));
assert.ok(nzView.lakeOverlapSamples > 0 && nzView.lakeOverlapSamples < nzView.lakeSamples);
assert.equal(nzView.lakeFeatureId, 5002933);
assert.deepEqual(nzView.pins.map(x => new URL(x.source).pathname), ["/place/7297","/place/54358","/place/5823"]);
assert.deepEqual(sites[nzView.retainedPeakId].slice(1), nzView.retainedCatalogPin);
assert.notDeepEqual(nzView.pins[0].coord, nzView.retainedCatalogPin);
assert.equal(createHash("sha256").update(nzMesh).digest("hex"), nzView.glbSha256);
console.log("PASS: Southern Alps historic ice, mapped lake and retained Aoraki quiz coordinate.");

const vinsonMap = JSON.parse(read(root + "assets/ellsworth-field-section.json"));
const vinsonView = JSON.parse(read("../expedition/game/field-ellsworth.json"));
const vinsonMesh = readFileSync(new URL("../expedition/game/field-ellsworth.glb", import.meta.url));
assert.equal(vinsonMap.rangeId, rows.ellsworth);
assert.equal(vinsonView.id, vinsonMap.rangeId);
assert.equal(vinsonMap.kind, "elevation-contours");
assert.equal(vinsonView.elevationDatum, "EGM96 orthometric");
assert.deepEqual(sites[vinsonView.retainedPeakId].slice(1), vinsonView.retainedCatalogPin);
assert.notDeepEqual(vinsonView.pins[0].coord, vinsonView.retainedCatalogPin);
assert.ok(vinsonView.sourceReferenceDistanceM < 40);
assert.equal(vinsonMap.maps.length, 2);
for (const m of vinsonMap.maps) {
  assert.deepEqual(m.contours.map(c => c.elevationM), [4000,4250,4500]);
  assert.ok(m.contours.every(c => c.path.endsWith('Z')));
}
assert.equal(createHash("sha256").update(vinsonMesh).digest("hex"), vinsonView.glbSha256);
console.log("PASS: Vinson contours and new Ellsworth field preserve separate original Antarctica and quiz routes.");

const cliff = JSON.parse(read(root + "assets/drakensberg-field-section.json"));
const drakView = JSON.parse(read("../expedition/game/field-drakensberg.json"));
const drakMesh = readFileSync(new URL("../expedition/game/field-drakensberg.glb", import.meta.url));
assert.equal(cliff.rangeId, rows.drakensberg);
assert.equal(drakView.id, cliff.rangeId);
assert.equal(cliff.kind, "mapped-cliff");
assert.equal(cliff.maps.length, 2);
assert.ok(cliff.maps.every(m => !m.shape.endsWith("Z") && (m.shape.match(/L/g)||[]).length===22));
assert.deepEqual(drakView.pins[0].coord, [28.8907222,-28.7414444]);
assert.equal(createHash("sha256").update(drakMesh).digest("hex"), drakView.glbSha256);
const photo = JSON.parse(read(root + "assets/field-study-photos.json")).places[0];
const drakPhoto = readFileSync(new URL(root + "assets/" + photo.photo.asset, import.meta.url));
assert.equal(photo.id, cliff.rangeId);
assert.equal(photo.photo.license,"Public domain");
assert.equal(createHash("sha256").update(drakPhoto).digest("hex"),"49ab4d85afcd9f9b445cc5da12df79baa74117c7cb5c8b68696051f72a8fe417");
console.log("PASS: Drakensberg open cliff trace, sourced Sentinel, and public-domain offline photo.");

const broadMap = JSON.parse(read(root + "assets/broad-peak-field-section.json"));
const broadView = JSON.parse(read("../expedition/game/field-broad-peak.json"));
assert.equal(broadMap.rangeId, "mountain-peaks-broad-peak");
assert.equal(broadView.id, broadMap.rangeId);
assert.equal(broadMap.kind, "massif-contours");
assert.deepEqual(broadView.pins, []);
assert.deepEqual(sites[broadView.id], ["Broad Peak", 76.57131, 35.80675]);
assert(!Object.hasOwn(JSON.parse(read("../expedition/game/summit-models/manifest.json")), broadView.id));
assert.equal(broadMap.maps.length, 2);
for (const projected of broadMap.maps) {
  assert(!("summit" in projected));
  assert.deepEqual(projected.contours.map(line => line.elevationM), [6500, 6500, 6500, 7000, 7500]);
  assert(projected.contours.every(line => line.path.startsWith("M") && !line.path.includes("Z")));
}
const broadMesh = readFileSync(new URL("../expedition/game/field-broad-peak.glb", import.meta.url));
assert.equal(createHash("sha256").update(broadMesh).digest("hex"), broadView.glbSha256);
console.log("PASS: Broad Peak field contours have no surveyed pin and retain the original regional entry.");

const aconcaguaMap = JSON.parse(read(root + "assets/aconcagua-peak-field-section.json"));
const aconcaguaPeak = JSON.parse(read("../expedition/game/field-aconcagua-peak.json"));
assert.equal(aconcaguaMap.rangeId, rows["aconcagua-peak"]);
assert.equal(aconcaguaPeak.id, rows["aconcagua-peak"]);
assert.notEqual(aconcaguaPeak.id, andesView.id);
assert.equal(aconcaguaPeak.sharedMesh, "field-aconcagua-range.glb");
assert.equal(aconcaguaPeak.glbSha256, andesView.glbSha256);
assert.deepEqual(aconcaguaPeak.pins[0].coord, andesView.pins[0].coord);
assert.notDeepEqual(aconcaguaPeak.pins[0].coord, andesView.retainedCatalogPin);
assert.equal(aconcaguaMap.maps.length, 2);
assert(aconcaguaMap.maps.every(m => m.contours.map(x => x.elevationM).join(",") === "5500,6000,6500"));
console.log("PASS: Aconcagua peak contours and focused scene reuse exact Andes mesh without replacing the quiz anchor or range visit.");
const kiboView = JSON.parse(read("../expedition/game/field-kilimanjaro.json"));
const kiboMap = JSON.parse(read(root + "assets/kilimanjaro-field-section.json"));
assert.equal(kiboView.id, rows.kilimanjaro);
assert.equal(kiboView.id, kiboMap.rangeId);
assert.deepEqual(sites[kiboView.id].slice(1), kiboView.legacyCoord);
assert.deepEqual(kiboView.pins[0].coord, [37.3539608, -3.0763586]);
assert(kiboMap.maps.every(m => m.contours.map(c => c.elevationM).join(",") === "4500,5000,5500"));
assert(heritage.find(feature => feature.id === "heritage-403").name === "Kilimanjaro National Park");
assert(!host.includes('"heritage-403" -> ExpeditionDestination.Kilimanjaro'));
const kiboMesh = readFileSync(new URL("../expedition/game/field-kilimanjaro.glb", import.meta.url));
assert.equal(createHash("sha256").update(kiboMesh).digest("hex"), kiboView.glbSha256);
console.log("PASS: Kibo measured terrain, separately sourced Uhuru marker, peak and World Heritage IDs kept distinct.");
const fujiView = JSON.parse(read("../expedition/game/field-fujisan-peak.json"));
const fujiMap = JSON.parse(read(root + "assets/fujisan-peak-field-section.json"));
assert.equal(fujiView.id, rows["fujisan-peak"]);
assert.equal(fujiView.id, fujiMap.rangeId);
assert.deepEqual(sites[fujiView.id].slice(1), fujiView.legacyCoord);
assert.deepEqual(fujiView.pins[0].coord, [138.7275, 35.36083333333333]);
assert(fujiMap.maps.every(m => m.contours.map(c => c.elevationM).join(",") === "2000,2500,3000"));
assert(heritage.some(feature => feature.id === "heritage-1418"));
assert(volcanoes.some(feature => feature.id === "volcano-283030"));
assert(!host.includes('"heritage-1418" -> ExpeditionDestination.FujisanPeak'));
assert(!host.includes('"volcano-283030" -> ExpeditionDestination.FujisanPeak'));
const fujiMesh = readFileSync(new URL("../expedition/game/field-fujisan-peak.glb", import.meta.url));
assert.equal(createHash("sha256").update(fujiMesh).digest("hex"), fujiView.glbSha256);
console.log("PASS: Fujisan measured cone and separately sourced Kengamine, mountain/volcano/heritage not merged.");
const montPeakMap = JSON.parse(read(root + "assets/mont-blanc-peak-field-section.json"));
const montPeakView = JSON.parse(read("../expedition/game/field-mont-blanc-peak.json"));
const montRangeView = JSON.parse(read("../expedition/game/field-mont-blanc.json"));
assert.equal(montPeakMap.rangeId, rows["mont-blanc-peak"]);
assert.equal(montPeakView.id, rows["mont-blanc-peak"]);
assert.notEqual(montPeakView.id, montRangeView.id);
assert.equal(montPeakView.sharedMesh, "field-mont-blanc.glb");
assert.equal(montPeakView.glbSha256, montRangeView.glbSha256);
assert.deepEqual(montPeakView.pins[0].coord, montRangeView.pins[0].coord);
assert.equal(montPeakMap.maps.length, 2);
assert(montPeakMap.maps.every(m => m.contours.map(x => x.elevationM).join(",") === "3500,4000,4500"));
console.log("PASS: Mont Blanc summit section shares exact Alps mesh; original geographic reference and 2003 glacier visit retained.");
const denaliMap = JSON.parse(read(root + "assets/denali-field-section.json"));
const denaliScene = JSON.parse(read("../expedition/game/field-denali.json"));
assert.equal(denaliMap.rangeId, rows.denali);
assert.equal(denaliScene.id, rows.denali);
assert.notDeepEqual(denaliScene.pins[0].coord, denaliScene.legacyCoord);
assert.equal(denaliMap.maps.length, 2);
assert(denaliMap.maps.every(m => m.contours.map(x => x.elevationM).join(",") === "4250,4750,5250,5750"));
for (const credit of ["produced using Copernicus WorldDEM-30", "do not incur any liability"]) {
  assert(denaliMap.credit.includes(credit) && read(root + "assets/geography-NOTICE.txt").includes(credit));
}
console.log("PASS: Denali south summit separate from legacy pin; both projections and offline attribution checked.");
const toubkalMap = JSON.parse(read(root + "assets/toubkal-peak-field-section.json"));
const toubkalScene = JSON.parse(read("../expedition/game/field-toubkal-peak.json"));
const highAtlasScene = JSON.parse(read("../expedition/game/field-high-atlas.json"));
const originalHighAtlasMap = JSON.parse(read(root + "assets/high-atlas-field-section.json"));
assert.equal(toubkalScene.id, rows["toubkal-peak"]);
assert.equal(toubkalMap.rangeId, toubkalScene.id);
assert.notEqual(highAtlasScene.id, toubkalScene.id);
assert.deepEqual(toubkalMap.maps, originalHighAtlasMap.maps);
assert.equal(toubkalScene.sharedMesh, "field-high-atlas.glb");
assert.deepEqual(toubkalScene.pins[0].coord, highAtlasScene.pins[0].coord);
assert(game.includes('field.get("sharedMesh", "")'));
const aorakiMap = JSON.parse(read(root + "assets/aoraki-peak-field-section.json"));
const aorakiScene = JSON.parse(read("../expedition/game/field-aoraki-peak.json"));
const originalSouthAlps = JSON.parse(read("../expedition/game/field-southern-alps.json"));
assert.equal(aorakiScene.id, rows["aoraki-peak"]);
assert.equal(aorakiMap.rangeId, aorakiScene.id);
assert.equal(aorakiScene.sharedMesh, "field-southern-alps.glb");
assert.notEqual(aorakiScene.id, originalSouthAlps.id);
assert.deepEqual(aorakiScene.pins[0].coord, originalSouthAlps.pins[0].coord);
assert.notDeepEqual(aorakiScene.pins[0].coord, originalSouthAlps.retainedCatalogPin);
assert.equal(aorakiMap.maps.length, 2);
assert(aorakiMap.maps.every(m => m.contours.map(x => x.elevationM).join(",") === "2600,3000,3400"));
const vinsonField = JSON.parse(read(root + "assets/vinson-peak-field-section.json"));
const vinsonScene = JSON.parse(read("../expedition/game/field-vinson-peak.json"));
const originalEllsworth = JSON.parse(read("../expedition/game/field-ellsworth.json"));
const oldVinsonMap = JSON.parse(read(root + "assets/ellsworth-field-section.json"));
assert.equal(vinsonField.rangeId, rows["vinson-peak"]);
assert.equal(vinsonField.rangeId, vinsonScene.id);
assert.notEqual(vinsonScene.id, originalEllsworth.id);
assert.equal(vinsonScene.sharedMesh, "field-ellsworth.glb");
assert.deepEqual(vinsonScene.pins[0].coord, originalEllsworth.pins[0].coord);
assert.notDeepEqual(vinsonScene.pins[0].coord, originalEllsworth.retainedCatalogPin);
assert.deepEqual(vinsonField.maps, oldVinsonMap.maps);
const elbrus = JSON.parse(read(root + "assets/elbrus-field-section.json"));
const elbrusScene = JSON.parse(read("../expedition/game/field-elbrus.json"));
assert.equal(elbrus.rangeId, rows.elbrus);
assert(read(root + "assets/geography-NOTICE.txt").includes("Denali, Mount Elbrus, Manaslu, Puncak Jaya, Mount Kosciuszko, Mount Kenya and Mount Stanley summit models and contours:"));
assert.equal(elbrusScene.id, rows.elbrus);
assert.deepEqual(elbrusScene.pins.map(pin => pin.referenceHeightM), [5642, 5621]);
assert(elbrusScene.pins.every(pin => pin.source === "https://volcano.si.edu/volcano.cfm?vn=214010"));
assert(elbrusScene.pins[0].coord[0] < elbrusScene.pins[1].coord[0]);
assert(elbrus.maps.every(item => item.contours.length === 5 &&
    item.contours.filter(r => r.elevationM === 5500).length === 2 &&
    item.contours[3].path !== item.contours[4].path));
assert.equal(elbrusScene.glbSha256,
    createHash("sha256").update(readFileSync(new URL("../expedition/game/field-elbrus.glb", import.meta.url))).digest("hex"));
const manaslu = JSON.parse(read(root + "assets/manaslu-field-section.json"));
const manasluScene = JSON.parse(read("../expedition/game/field-manaslu.json"));
const manasluRoster = highPeaks.find(feature => feature.id === rows.manaslu);
assert.equal(manaslu.rangeId, rows.manaslu);
assert.equal(manasluScene.id, rows.manaslu);
assert.equal(manasluRoster.elevationM, 8163);
assert.equal(manasluScene.pins[0].referenceHeightM, manasluRoster.elevationM);
assert(manasluScene.pins[0].meshElevationM < manasluRoster.elevationM);
assert.notDeepEqual(manasluScene.pins[0].coord, manasluScene.pins[0].sourceCoordinate);
assert(manaslu.maps.every(m => m.contours.map(p => p.elevationM).join(",") === "6750,7250,7750"));
assert.equal(manasluScene.glbSha256, createHash("sha256")
   .update(readFileSync(new URL("../expedition/game/field-manaslu.glb", import.meta.url))).digest("hex"));
const puncak = JSON.parse(read(root + "assets/puncak-jaya-field-section.json"));
const puncakField = JSON.parse(read("../expedition/game/field-puncak-jaya.json"));
assert.equal(puncak.rangeId, rows["puncak-jaya"]);
assert.equal(puncakField.id, rows["puncak-jaya"]);
assert.equal(puncakField.pins[0].referenceHeightM, 4884);
assert.equal(puncakField.iceComparison.defaultYear, "2024");
assert.equal(puncakField.iceComparison.source, puncak.iceReference.url);
assert.deepEqual(Object.values(puncakField.iceComparison.observations).map(o => [o.areaKm2, o.rings.length]),
    [[.468, 6], [.165, 5]]);
assert(puncak.maps.every(m => m.datedIce.earlier !== m.datedIce.later &&
    m.contours.map(p => p.elevationM).join(",") === "4500,4600,4700"));
assert.equal(puncakField.glbSha256, createHash("sha256")
    .update(readFileSync(new URL("../expedition/game/field-puncak-jaya.glb", import.meta.url))).digest("hex"));
assert(read(root + "assets/geography-NOTICE.txt").includes("https://doi.org/10.1594/PANGAEA.979847"));
const rainierField = JSON.parse(read("../expedition/game/field-rainier-peak.json"));
const stanley = JSON.parse(read("../expedition/game/field-mount-stanley.json"));
const stanleyMap = JSON.parse(read(root+"assets/mount-stanley-field-section.json"));
assert.equal(stanley.id, rows["mount-stanley"]);
assert.equal(stanleyMap.rangeId, stanley.id);
assert.equal(stanley.pins[0].referenceHeightM,5109);
assert.equal(stanley.historicalIce.date,"2022-01");
assert.equal(stanley.historicalIce.polygons,46);
assert.equal(stanley.historicalIce.rings,49);
// Focus must actually pass the renderer camera gate; a moving label alone is insufficient.
assert(stanley.contextFeature.focus[3]>=2.5 && stanley.contextFeature.focus[3]<=8);
assert(stanley.contextFeature.focus[4]>=0.4 && stanley.contextFeature.focus[4]<=1.0);

assert(stanleyMap.maps.every(m=>m.iceContext.split("Z").length===50 && m.contours.map(c=>c.elevationM).join(",")==="4400,4600,4800,5000"));
for(const [n,h] of [["field-mount-stanley.glb",stanley.glbSha256],[stanley.reliefTexture,stanley.reliefTextureSha256]]) {
  assert.equal(createHash("sha256").update(readFileSync(new URL("../expedition/game/"+n,import.meta.url))).digest("hex"),h);
}
assert(read(root+"assets/geography-NOTICE.txt").includes("https://doi.org/10.1594/PANGAEA.963210"));
const kenya = JSON.parse(read("../expedition/game/field-mount-kenya.json"));
const kenyaMap = JSON.parse(read(root+"assets/mount-kenya-field-section.json"));
assert.equal(kenya.id, rows["mount-kenya"]);
assert.equal(kenyaMap.rangeId, kenya.id);
assert.deepEqual(kenya.pins.map(p=>[p.name,p.referenceHeightM]), [["Batian",5199],["Nelion",5188],["Point Lenana",4984]]);
assert.equal(new Set(kenya.pins.map(p=>p.coord.join(","))).size,3);
assert(kenyaMap.maps.every(m=>m.contours.map(c=>c.elevationM).join(",")==="4600,4800,4900,4900,5100"));
for(const [n,h] of [["field-mount-kenya.glb",kenya.glbSha256],[kenya.reliefTexture,kenya.reliefTextureSha256]]) {
  assert.equal(createHash("sha256").update(readFileSync(new URL("../expedition/game/"+n,import.meta.url))).digest("hex"),h);
}
const rainierSection = JSON.parse(read(root+"assets/rainier-field-section.json"));
assert.equal(rainierField.id, rows["rainier-peak"]);
assert.equal(rainierSection.rangeId, rainierField.id);
assert.equal(rainierField.historicalIce.date, "1970-09-09");
assert.equal(rainierField.historicalIce.ids.length, 2);
assert(rainierSection.maps.every(m => m.iceContext.split("Z").length === 16 &&
  m.contours.map(c => c.elevationM).join(",") === "2500,3000,3500,4000"));
for (const [n, h] of [["field-rainier-peak.glb", rainierField.glbSha256], [rainierField.reliefTexture, rainierField.reliefTextureSha256]]) {
    assert.equal(createHash("sha256").update(readFileSync(new URL("../expedition/game/" + n, import.meta.url))).digest("hex"), h);
}
const kosciuszko = JSON.parse(read(root + "assets/kosciuszko-field-section.json"));
const kosciuszkoField = JSON.parse(read("../expedition/game/field-kosciuszko.json"));
assert.equal(kosciuszko.rangeId, rows.kosciuszko);
assert.equal(kosciuszkoField.id, rows.kosciuszko);
assert.equal(kosciuszkoField.pins[0].referenceHeightM, 2228);
assert.equal(kosciuszkoField.mappedLake.id, 504987958);
assert.equal(kosciuszkoField.mappedLake.source, kosciuszko.contextualReference.url);
assert.equal(kosciuszkoField.reliefTexture, "field-kosciuszko-relief.bin");
assert.equal(kosciuszkoField.reliefTextureSha256, createHash("sha256").update(
    readFileSync(new URL("../expedition/game/" + kosciuszkoField.reliefTexture, import.meta.url))).digest("hex"));
assert(kosciuszko.maps.every(m => m.waterContext.startsWith("M") && m.waterContext.endsWith("Z") &&
    m.contours.map(p => p.elevationM).join(",") === "2100,2150,2200"));
assert.equal(kosciuszkoField.glbSha256, createHash("sha256")
    .update(readFileSync(new URL("../expedition/game/field-kosciuszko.glb", import.meta.url))).digest("hex"));
for (const scene of [aconcaguaPeak, montPeakView, toubkalScene, aorakiScene, vinsonScene]) {
  assert.match(scene.sharedMesh, /^field-[a-z-]+[.]glb$/);
  const asset = readFileSync(new URL("../expedition/game/" + scene.sharedMesh, import.meta.url));
  assert.equal(createHash("sha256").update(asset).digest("hex"), scene.glbSha256, scene.title);
}
console.log("PASS: Toubkal, Aoraki and Vinson have separate focused lessons; every alias reuses its pinned range mesh without changing the range route.");
