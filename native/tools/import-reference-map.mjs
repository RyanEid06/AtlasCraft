import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
import {mkdirSync, readFileSync, writeFileSync} from 'node:fs'
import {join, resolve} from 'node:path'
import {fileURLToPath} from 'node:url'
import {geoArea, geoCentroid, geoContains, geoDistance, geoNaturalEarth1, geoPath} from 'd3-geo'

const root = fileURLToPath(new URL('../../', import.meta.url))
const assets = join(root, 'native/app/src/main/assets')
const [sourceDirectory, outputDirectory = assets] = process.argv.slice(2)
assert(sourceDirectory, 'Usage: node native/tools/import-reference-map.mjs <pinned-input-directory> [output-directory]')
const sourceDir = resolve(sourceDirectory)
const outputDir = resolve(outputDirectory)
mkdirSync(outputDir, {recursive:true})
const read = (dir, f) => JSON.parse(readFileSync(join(dir, f), 'utf8'))
const sourceName = 'ne_50m_admin_0_countries.geojson'
const citiesName = 'ne_50m_populated_places_simple.geojson'
const pin = {
  [sourceName]: '3e458fc036ad0a66411f2c1e6cac49c5d7bfb81cb1123bc513b22511a2b7fdeb',
  [citiesName]: '8e70756b39fae9bcdc1e332bfc510c024c5edd3a13203ffd20092ee37b61d978',
}
const sha = bytes => createHash('sha256').update(bytes).digest('hex')
function pinned(name) {
  const bytes = readFileSync(join(sourceDir, name))
  assert.equal(sha(bytes), pin[name], name)
  return JSON.parse(bytes)
}
const round = v => Number(v.toFixed(2))
const polygon = coordinates => ({type:'Polygon',coordinates})
const lower = feature => ({...feature,properties:Object.fromEntries(Object.entries(feature.properties).map(([k,v])=>[k.toLowerCase(),v]))})
const admin = {features:pinned(sourceName).features.map(lower)}
const places = pinned(citiesName).features.map(lower)
const tarawa=places.find(({properties:p})=>p.name==='Tarawa')
assert(tarawa, 'Pinned Tarawa populated place is missing')
const countries = read(assets,'countries.json')
const roster = new Map(countries.map(c => [c.code,c]))
const markerOverrides = { World: ['SB'], Pacific: ['SB'] }  // preserve marker affordance without changing measured area
const overrides = {AUS:'AU',IOA:null,ATC:null,TWN:'TW',KOS:'XK',PSX:'PS'}
const assignment = new Map()
const contexts = []
for (const {geometry, properties:p} of admin.features) {
  const id = Object.hasOwn(overrides,p.adm0_a3) ? overrides[p.adm0_a3]
    : [p.iso_a2,p.iso_a2_eh].find(code => roster.has(code))
  if (!id) { contexts.push({a3:p.adm0_a3, geometry}); continue }
  assert(!assignment.has(id), `Unreviewed duplicate ${id}`)
  assert(geoArea(geometry)<2*Math.PI, `Unexpected spherical polygon winding at ${id}`)
  assignment.set(id,{a3:p.adm0_a3,geometry})
}
assert.equal(assignment.size,197)
assert.equal(countries.filter(c => c.continent==='Oceania').length,14)
function project(rotation) {
  return geoNaturalEarth1().scale(1000/(2*Math.PI*0.8707)).translate([500,260])
    .rotate([rotation,0,0]).clipAngle(null).clipExtent(null).precision(0.12)
}
const world=project(0), pacific=project(-165)
const naturalEarth = 'https://www.naturalearthdata.com/about/terms-of-use/'
const boundaryPolicy = 'https://www.naturalearthdata.com/about/disputed-boundaries-policy/'
const emit = (name,value) => writeFileSync(join(outputDir,name),JSON.stringify(value,null,2)+'\n')
const unsupportedPath=/[^MLZ0-9., +\-]/
function largestPart(g) {
  return g.type === 'Polygon' ? g : g.coordinates.map(polygon).sort((l,r)=>geoArea(r)-geoArea(l))[0]
}
function createScene(proj, members, name) {
  const renderer=geoPath(proj).digits(2)
  const anchors={}
  const countries=members.map(c => {
    const {geometry:g,a3}=assignment.get(c.code)
    // Kiribati's largest land component is Kiritimati, but Tarawa is the historic
    // marker region. The pinned coastal city point lies outside the coarse polygon;
    // select the nearest component and sample its licensed polygon interior.
    const core=largestPart(g)
    const anchorPart=c.code==='KI'
      ? g.coordinates.map(polygon).sort((a,b)=>geoDistance(geoCentroid(a),tarawa.geometry.coordinates)-
        geoDistance(geoCentroid(b),tarawa.geometry.coordinates))[0]
      : core
    const city=places.find(({geometry,properties:p})=>p.adm0cap===1 &&
      (p.adm0_a3===a3 || p.iso_a2===c.code) && geoContains(anchorPart,geometry.coordinates))
    const centroid=geoCentroid(anchorPart)
    let ll=city?.geometry.coordinates
    if (!ll && geoContains(anchorPart,centroid)) ll=centroid
    if (!ll) {
      const [[x0,y0],[x1,y1]]=renderer.bounds(anchorPart)
      for(let n of [12,32,72]) {
        for(let y=1;y<n&&!ll;y++) for(let x=1;x<n&&!ll;x++) {
          const xy=[x0+(x1-x0)*x/n,y0+(y1-y0)*y/n]
          const possible=proj.invert(xy)
          if (possible?.every(Number.isFinite) && geoContains(anchorPart,possible)) ll=possible
        }
        if (ll) break
      }
    }
    if(c.code==='KI')assert(geoDistance(ll??[0,0],tarawa.geometry.coordinates)<.004,'Kiribati anchor moved away from Tarawa')
    assert(ll?.every(Number.isFinite),`No anchor for ${c.code}/${name}`)
    const anchor=proj(ll).map(round), area=round(renderer.area(g))
    const path=renderer(g)
    assert(path && !unsupportedPath.test(path) && path[0]==='M' && path.endsWith('Z'),c.code)
    assert(anchor.every(Number.isFinite) && area>=0,c.code)
    anchors[c.code]={anchor,geometry:g,core}
    return [c.code,path,...anchor,area]
  })
  // Antarctica stays supplied separately by MapCatalog in World. Pacific includes the entire context
  // then lets the camera clip it, so panning beyond Oceania is not an empty blank.
  const ids=new Set(members.map(c=>c.code))
  const context=name==='World' ? contexts.filter(c=>c.a3!=='ATA').map(c=>c.geometry)
    : [...contexts.map(c=>c.geometry),...Array.from(assignment).filter(([id])=>!ids.has(id)).map(([,c])=>c.geometry)]
  const backdrop=context.map(g=>renderer(g))
  assert(backdrop.every(p=>p && !unsupportedPath.test(p)))
  return {scene:{context:backdrop,countries},anchors,renderer}
}

const W=createScene(world,countries,'World'), P=createScene(pacific,countries.filter(c=>c.continent==='Oceania'),'Pacific')
const frames={}
function frame(data, members, label) {
  const points=[]
  for (const c of members) {
    const {core,anchor}=data.anchors[c.code]
    if(label.startsWith('r:Europe|') || label==='c:Europe'){
      if(c.code==='RU') {
        for(const ll of [[27,48],[61,71],[60,49],[31,72]]) points.push(world(ll))
        continue
      }
    }
    // Largest connected mainland/island avoids distant territories creating empty regional crops.
    for(const p of data.renderer.bounds(core)) points.push(p)
    if(c.code==='US' && label.includes('North')) {
      // Include mainland Alaska from licensed US polygons without fitting across far-side Aleutian fragments.
      const alaska=data.anchors.US.geometry.coordinates.map(polygon).filter(g => {
        const [lon,lat]=geoCentroid(g)
        return lon>=-180 && lon<=-130 && lat>=52 && lat<=73 && geoArea(g)>.01
      })
      assert.equal(alaska.length,1,'Expected one mainland Alaska component')
      for(const point of data.renderer.bounds(alaska[0])) points.push(point)
    }
    points.push(anchor)
  }
  const left=Math.min(...points.map(p=>p[0])),right=Math.max(...points.map(p=>p[0]))
  const top=Math.min(...points.map(p=>p[1])),bottom=Math.max(...points.map(p=>p[1]))
  assert([left,right,top,bottom].every(Number.isFinite))
  const x=Math.max(10,(right-left)*.06),y=Math.max(9,(bottom-top)*.07)
  return [left-x,top-y,right-left+2*x,bottom-top+2*y].map(round)
}
const global=geoPath(world).bounds({type:'Sphere'})
frames['']=[global[0][0]-20,global[0][1]-10,global[1][0]-global[0][0]+40,global[1][1]-global[0][1]+20].map(round)
for(const c of countries) {
  for(const [key,members] of [
    [`c:${c.continent}`,countries.filter(row=>row.continent===c.continent)],
    [`r:${c.continent}|${c.subregion}`,countries.filter(row=>row.continent===c.continent && row.subregion===c.subregion)]
  ]) {
    if(frames[key])continue
    frames[key]=frame(c.continent==='Oceania'?P:W,members,key)
  }
}
// There is no independent frame ID for the only South American subregion in the app.
delete frames['r:South America|South America']
assert.equal(Object.keys(frames).length,28)
const projections=[W.scene,P.scene]
const output={frames,markerOverrides,projections}
const d3Geo=read(root,'node_modules/d3-geo/package.json').version
const sourceRecords=Object.entries(pin).map(([f,hash])=>({file:f,sha256:hash,
  url:`https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/${f}`,
  publication:'Natural Earth vector v5.1.2 tag',datasetAuthors:'Tom Patterson, Nathaniel Vaughn Kelso and contributors',terms:naturalEarth,
  treatment:'Projected and rounded; see row/geometry notes.',credit:'Made with Natural Earth (optional).'}))
const report={
  schemaVersion:1,
  dataSources:sourceRecords,
  boundaryPolicy,
  d3GeoVersion:d3Geo,
  transforms:{projection:'Natural Earth 1',worldCentralMeridian:0,pacificCentralMeridian:165,
    scale:1000/(2*Math.PI*0.8707),origin:[500,260],preclip:'d3 geoProjection antimeridian',
    postclip:'none; renderer viewport',precision:.12,coordinateDigits:2},
  geometry:{contexts:projections.map(s=>s.context.length),rows:projections.map(s=>s.countries.length),
    markerOverrides,
    markerCounts:projections.map((s,i)=>s.countries.filter(c=>c[4]<15||markerOverrides[i?'Pacific':'World'].includes(c[0])).length),
    mapSha256:sha(JSON.stringify(output)+'\n'),
    worldAntarctica:'Separate pinned Natural Earth Antarctica-context asset in MapCatalog',
    pacificContext:'non-quiz countries and non-roster polygons in same projection',
    treatment:{AUS:'Australia proper uses the AU roster ID',IOA:'Context only',ATC:'Context only',TWN:'TW',KOS:'XK',PSX:'PS'},
    kiribatiAnchor:'Nearest licensed Tarawa polygon to the pinned Tarawa populated place; point guaranteed inside the coarse polygon, near the historical marker and not on distant Kiritimati.',
    frames:'Derived from local projected bounds; North America includes mainland Alaska; Europe frames European Russia.'}
}
writeFileSync(join(outputDir,'reference-map.json'),JSON.stringify(output)+'\n')
emit('reference-map-provenance.json',report)
console.log(JSON.stringify(report.geometry,null,2))
