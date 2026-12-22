import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { validateRing } from './validate-sourced-relief.mjs'

const [directory, output] = process.argv.slice(2)
assert(directory && output, 'Usage: node extract-osm-waterfall-maps.mjs RAW_DIRECTORY OUTPUT.json')
const roots = [
  { key: 'niagara', id: 'waterfall-niagara', bbox: [-79.081,43.075,-79.066,43.088],
    sha: '6e2f49c03e92911c35cf2a599ae7d8aca63ccc8ec716337ccb81ed63498cd400',
    label: 'Three waterfall outlines',
    note: 'Mapped waterfall areas for Horseshoe, American and Bridal Veil Falls on the Niagara River, not the shoreline or park boundary.',
    see: 'https://www.niagarafallstourism.com/sites/default/files/2024-06/general-_facts_and_history_2023.pdf',
    segmentation: 'areas', ids: [56539663,217355188,162157664] },
  { key: 'victoria', id: 'waterfall-victoria', bbox: [25.837,-17.931,25.868,-17.915],
    sha: '3da6b02398490c20ecf80efc6fd7f41af0013d08d10e01672496f990a5f19976',
    label: 'Mapped waterfall brink sections',
    note: 'Six mapped sections include Main Falls and Rainbow Falls; gaps are intentional. This is not the UNESCO property boundary.',
    see: 'https://whc.unesco.org/en/list/509/',
    segmentation: 'named-cliffs', ids: [579843538,579843539,579842905,586029274,585168375,584420041] },
  { key: 'yosemite', id: 'waterfall-yosemite', bbox: [-119.606,37.742,-119.590,37.763],
    sha: '27764b67ca3c2c264f06820b4500b6eb8296d2d104b4e01c69e22e27e6f4eaae',
    label: 'Mapped course of Yosemite Creek through the falls',
    note: 'The flow line passes Upper Yosemite Fall, the Middle Cascades and Lower Yosemite Fall. It is not a footprint of the falling water.',
    see: 'https://www.nps.gov/yose/planyourvisit/waterfalls.htm',
    segmentation: 'stream-section', ids: [291680479] },
  { key: 'iguazu', id: 'wonder-iguazu-falls', bbox: [-54.462,-25.706,-54.426,-25.675],
    sha: '009f428801489097455e38e8ac9cb0d6d7248530cca5db15bf0bf3c75b403c95',
    label: 'Mapped waterfall brink fragments',
    note: 'Several brink lines, including the Devil’s Throat and San Martín. Gaps are intentional. This is not the outline of either national park.',
    see: 'https://whc.unesco.org/en/list/303/',
    segmentation: 'waterfall-ways',
    ids: [27995340,27995375,27995445,27995757,27995758,27995762,27995781,27995785,27995790,27995836,
      27995839,27995876,27995884,438444792,438732887,438732888,499986946,542163312,551980154] },
]

const rows = roots.map(({key,id,bbox,sha,label,note,see,segmentation,ids}) => {
  const raw = readFileSync(join(directory, key+'-osm-map.json'))
  assert.equal(createHash('sha256').update(raw).digest('hex'),sha, 'Source response changed: '+key)
  const source = JSON.parse(raw)
  const nodes = new Map(source.elements.filter(e=>e.type==='node').map(e=>[e.id,e]))
  const ways = new Map(source.elements.filter(e=>e.type==='way').map(e=>[e.id,e]))
  const shapes = ids.map(wayId => {
    const way = ways.get(wayId)
    assert(way?.nodes.length>=2)
    let refs = way.nodes
    if (segmentation==='areas') assert(way.tags.area==='yes' && way.tags.waterway==='waterfall')
    if (segmentation==='named-cliffs') assert(way.tags.natural==='cliff' && way.tags.name)
    if (segmentation==='waterfall-ways') assert(way.tags.waterway==='waterfall')
    if (segmentation==='stream-section') {
      assert(way.tags.waterway==='stream' && way.tags.name==='Yosemite Creek')
      const stops = [2389658224,2384221575,2389657981]
      const indexes = stops.map(n=>refs.indexOf(n))
      assert(indexes[0]>=0 && indexes[0]<indexes[1] && indexes[1]<indexes[2])
      assert(stops.every(n=>nodes.get(n)?.tags?.waterway==='waterfall'))
      refs=refs.slice(indexes[0],indexes[2]+1)
    }
    const points=refs.map(n=>{
      const p=nodes.get(n)
      assert(p && Number.isFinite(p.lon) && Number.isFinite(p.lat), 'Missing source node '+n)
      assert(p.lon>=bbox[0] && p.lon<=bbox[2] && p.lat>=bbox[1] && p.lat<=bbox[3], [key,wayId,p.lon,p.lat].join(" "))
      return [p.lon,p.lat]
    })
    const closed = refs[0]===refs.at(-1)
    if (segmentation==='areas') { assert(closed); validateRing(points) }
    else assert(!closed, 'Do not call an area a waterfall line')
    return { wayId, version:way.version, name:way.tags.name??null, closed, points }
  })
  return {id,label,note,see,source:'https://api.openstreetmap.org/api/0.6/map.json?bbox='+bbox.join(','),
    sourceSha256:sha,shapes}
})
writeFileSync(output,JSON.stringify({license:'ODbL-1.0', attribution:'© OpenStreetMap contributors', rows})+String.fromCharCode(10))
console.log('Verified exact OSM geometry for',rows.length,'waterfall maps')
