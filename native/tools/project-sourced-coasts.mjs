import fs from 'node:fs';
import { createHash } from 'node:crypto';
import assert from 'node:assert/strict';
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs';
const [filename, out] = process.argv.slice(2);
assert(filename && out, 'Usage: node native/tools/project-sourced-coasts.mjs INPUT.geojson OUTPUT.json');
const bytes = fs.readFileSync(filename);
const digest = createHash('sha256').update(bytes).digest('hex');
assert.equal(digest,'239eec57ac17f100a11e2536cffc56752c318b50ae765b0918ff7aab4ce8f255');
const collection=JSON.parse(bytes);
const korea=collection.features.find(f=>f.properties.ADM0_A3==='KOR');
assert.equal(korea.geometry.type,'MultiPolygon');
function contains(ring,[lon,lat]){
  let inside=false;
  for(let k=1;k<ring.length;k++){
    const [ax,ay]=ring[k-1], [bx,by]=ring[k];
    if((ay>lat)!==(by>lat) && lon<(bx-ax)*(lat-ay)/(by-ay)+ax) inside=!inside;
  }
  return inside;
}
const inside=[126.53,33.38];
const matches=korea.geometry.coordinates.filter(poly=>contains(poly[0],inside));
assert.equal(matches.length,1);
const [ring]=matches[0]; assert.equal(matches[0].length,1);
assert.deepEqual(ring[0],ring.at(-1));
assert.equal(ring.length,61);
assert(ring.every(([lon,lat])=>lon>=126&&lon<=127&&lat>=33&&lat<=34));
const row={
 id:'wonder-jeju-island',
 label:'Coastline of Jeju’s main island',
 credit:'Natural Earth 1:10m, v5.1.2 (public domain).',
 note:'Generalized outline of the main island, not the boundary of the separate UNESCO World Heritage property.',
 source:'https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/ne_10m_admin_0_countries.geojson',
 sourceSha256:digest,
 maps:atlasProjections().map(projection=>{
   const {bounds,path}=projectOpenLines([ring],projection);
   assert(bounds[2] > 0 && bounds[3] > 0 && bounds[2]<9 && bounds[3]<9);
   assert.equal((path.match(/L/g)??[]).length,60);
   return {bounds,path:path+'Z'};
 })
};
fs.writeFileSync(out,JSON.stringify([row])+'\n');
console.log(row.id,ring.length,row.maps.map(m=>m.bounds),fs.statSync(out).size);
