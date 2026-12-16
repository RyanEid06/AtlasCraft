import assert from 'node:assert/strict'
import { readFileSync, writeFileSync } from 'node:fs'
import { geoNaturalEarth1 } from 'd3-geo'

const world = geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
const pacific = geoNaturalEarth1().scale(world.scale()).translate(world.translate()).rotate([-165, 0])
const assets = new URL('../app/src/main/assets/', import.meta.url)
function markers(longitude, latitude) {
  assert(Math.abs(longitude) <= 180 && Math.abs(latitude) <= 90)
  return [world, pacific].map(projection => {
    const [x, y] = projection([longitude, latitude]).map(value => Number(value.toFixed(1)))
    return [x, y, 30, 23, '']
  })
}

// Share accurate projected pins with the Android atlas and the Godot visits.
const visits = new URL('places-to-visit.json', assets)
const projectedVisits = JSON.parse(readFileSync(visits, 'utf8')).map(place => ({
  ...place,
  maps: markers(place.longitude, place.latitude),
}))
writeFileSync(visits, JSON.stringify(projectedVisits, null, 2) + '\n')

// Points for extensive sites are representative reference locations.
// The Babylon point marks the traditional association, not an established garden site.
const groups = [
  ['New Seven Wonders of the World', 'https://world.new7wonders.com/lisbon-on-07-07-2007/', [
    ['great-wall', 'Great Wall of China', 'China', 'Asia', 116.57, 40.43, 'A system of fortifications built and rebuilt across several dynasties. The marker is at Mutianyu.'],
    ['petra', 'Petra', 'Jordan', 'Asia', 35.44, 30.33, 'An ancient Nabataean city with monumental buildings carved into rock.'],
    ['chichen-itza', 'Chichén Itzá', 'Mexico', 'North America', -88.57, 20.68, 'The Maya city includes the stepped pyramid known as El Castillo.'],
    ['christ-redeemer', 'Christ the Redeemer', 'Brazil', 'South America', -43.21, -22.95, 'The statue stands on Corcovado above Rio de Janeiro.'],
    ['colosseum', 'Colosseum', 'Italy', 'Europe', 12.49, 41.89, 'The Roman amphitheatre was used for public spectacles.'],
    ['machu-picchu', 'Machu Picchu', 'Peru', 'South America', -72.55, -13.16, 'The Inca site occupies a ridge in the Andes.'],
    ['taj-mahal', 'Taj Mahal', 'India', 'Asia', 78.04, 27.17, 'The marble mausoleum stands on the Yamuna River in Agra.'],
  ]],
  ['New7Wonders of Nature', 'https://nature.new7wonders.com/wonders/', [
    ['amazon', 'Amazon', 'South America', 'South America', -60.03, -3.12, 'The Amazon’s river and rainforest span a large basin across South America. The marker is near Manaus.'],
    ['ha-long-bay', 'Ha Long Bay', 'Vietnam', 'Asia', 107.05, 20.91, 'Limestone islands and towers rise from the bay.'],
    ['iguazu-falls', 'Iguazu Falls', 'Argentina and Brazil', 'South America', -54.44, -25.69, 'A series of waterfalls straddles the border on the Iguazu River.'],
    ['jeju-island', 'Jeju Island', 'South Korea', 'Asia', 126.53, 33.36, 'The volcanic island includes Hallasan and lava tubes.'],
    ['komodo', 'Komodo National Park', 'Indonesia', 'Asia', 119.49, -8.58, 'The park protects islands that are home to Komodo dragons.'],
    ['puerto-princesa', 'Puerto Princesa Underground River', 'Philippines', 'Asia', 118.92, 10.19, 'This river flows through a limestone cave toward the sea.'],
    ['table-mountain', 'Table Mountain', 'South Africa', 'Africa', 18.41, -33.96, 'The flat-topped mountain overlooks Cape Town.'],
  ]],
  ['Seven Wonders of the Ancient World', 'https://education.nationalgeographic.org/resource/seven-wonders-ancient-world/', [
    ['giza', 'Great Pyramid of Giza', 'Egypt', 'Africa', 31.13, 29.98, 'The pyramid was built for Khufu and is the only ancient wonder still standing.'],
    ['babylon', 'Hanging Gardens of Babylon', 'Iraq (traditional association)', 'Asia', 44.42, 32.54, 'The gardens are described in ancient accounts. Their existence and location remain uncertain.'],
    ['olympia', 'Statue of Zeus at Olympia', 'Greece', 'Europe', 21.63, 37.64, 'The statue once stood inside the Temple of Zeus at Olympia.'],
    ['artemis', 'Temple of Artemis at Ephesus', 'Türkiye', 'Asia', 27.36, 37.95, 'The sanctuary was dedicated to Artemis. Ruins remain at the site.'],
    ['halicarnassus', 'Mausoleum at Halicarnassus', 'Türkiye', 'Asia', 27.42, 37.04, 'The monument housed the tomb of Mausolus at what is now Bodrum.'],
    ['rhodes', 'Colossus of Rhodes', 'Greece', 'Europe', 28.23, 36.45, 'The bronze statue represented Helios. The island marker does not locate the lost statue precisely.'],
    ['alexandria', 'Lighthouse of Alexandria', 'Egypt', 'Africa', 29.89, 31.21, 'The Pharos lighthouse guided ships into the ancient Egyptian port.'],
  ]],
]

const result = groups.flatMap(([collection, source, rows]) => {
  assert.equal(rows.length, 7)
  return rows.map(([id, name, region, continent, longitude, latitude, fact]) => {
    return {
      id: 'wonder-' + id, name, category: 'Wonders', region, continent, collection, source, fact,
      maps: markers(longitude, latitude),
    }
  })
})
assert.equal(new Set(result.map(feature => feature.id)).size, 21)
writeFileSync(new URL('wonders.json', assets), JSON.stringify(result, null, 2) + '\n')

// UIAA defines the classic membership. Summit positions and reference elevations
// follow the geographical table at 8000ers.com. Five matching records keep their atlas IDs.
const peaks = [
  // Nepal/China's 2020 joint result is 8,848.86 m; the quiz uses whole metres.
  ['1159105715', 'Mount Everest', 'Nepal and China', 8849, [86, 55, 33], [27, 59, 18]],
  ['1159105729', 'K2', 'Pakistan and China', 8611, [76, 30, 48], [35, 52, 51]],
  ['1159105823', 'Kangchenjunga', 'Nepal and India', 8586, [88, 8, 54], [27, 42, 9]],
  ['lhotse', 'Lhotse', 'Nepal and China', 8516, [86, 56, 0], [27, 57, 42]],
  ['makalu', 'Makalu', 'Nepal and China', 8485, [87, 5, 18], [27, 53, 24]],
  ['cho-oyu', 'Cho Oyu', 'Nepal and China', 8188, [86, 39, 39], [28, 5, 39]],
  ['1159105705', 'Dhaulagiri I', 'Nepal', 8167, [83, 29, 39], [28, 41, 48]],
  ['manaslu', 'Manaslu', 'Nepal', 8163, [84, 33, 39], [28, 33, 0]],
  ['1159105791', 'Nanga Parbat', 'Pakistan', 8125, [74, 35, 21], [35, 14, 19]],
  ['annapurna-i', 'Annapurna I', 'Nepal', 8091, [83, 49, 15], [28, 35, 45]],
  ['gasherbrum-i', 'Gasherbrum I', 'Pakistan and China', 8080, [76, 41, 48], [35, 43, 27]],
  ['broad-peak', 'Broad Peak', 'Pakistan and China', 8051, [76, 34, 6], [35, 48, 39]],
  ['gasherbrum-ii', 'Gasherbrum II', 'Pakistan and China', 8034, [76, 39, 15], [35, 45, 27]],
  ['shishapangma', 'Shishapangma', 'China', 8027, [85, 46, 45], [28, 21, 9]],
]
const decimal = ([degrees, minutes, seconds]) => degrees + minutes / 60 + seconds / 3600
const peakRows = peaks.map(([id, name, region, elevationM, longitude, latitude]) => ({
  id: 'mountain-peaks-' + id, name, category: 'Mountain peaks', region, continent: 'Asia', elevationM,
  collection: 'The 14 eight-thousanders', source: 'https://8000ers.com/cms/en/8000ers-mainmenu-205.html',
  maps: markers(decimal(longitude), decimal(latitude)),
}))
assert.equal(new Set(peakRows.map(peak => peak.id)).size, 14)
assert(peakRows.every((row, index) => row.elevationM > 8000 && (!index || row.elevationM < peakRows[index - 1].elevationM)))
writeFileSync(new URL('highest-peaks.json', assets), JSON.stringify(peakRows, null, 2) + '\n')


// Curated factual reference points only; no copied photos, text, or geometry.
const landforms = [
  ['volcano-211020', 'Vesuvius', 'Volcanoes', 'Italy', 'Europe', 14.426, 40.821,
    'https://volcano.si.edu/volcano.cfm?vn=211020', 'A stratovolcano beside the Bay of Naples.'],
  ['volcano-332010', 'Kīlauea', 'Volcanoes', 'United States', 'Oceania', -155.287, 19.421,
    'https://volcano.si.edu/volcano.cfm?vn=332010', 'An active shield volcano on Hawaiʻi. Active does not mean continuously erupting.', 'Active volcano examples'],
  ['volcano-321030', 'Mount Rainier', 'Volcanoes', 'United States', 'North America', -121.760, 46.853,
    'https://www.usgs.gov/publications/volcano-hazards-mount-rainier-washington',
    'A glacier-covered volcano that USGS describes as dormant. Dormant does not mean extinct.', 'Dormant volcano examples'],
  ['volcano-321050', 'Mount St. Helens', 'Volcanoes', 'United States', 'North America', -122.18, 46.2,
    'https://volcano.si.edu/volcano.cfm?vn=321050', 'A Cascade volcano in Washington state.'],
  ['waterfall-niagara', 'Niagara Falls', 'Waterfalls', 'Canada and United States', 'North America', -79.07472, 43.07945,
    'https://geonames.nrcan.gc.ca/search-place-names/unique?id=FDOSE', 'The marker is on the Niagara River at the Ontario–New York border.'],
  ['waterfall-yosemite', 'Yosemite Falls', 'Waterfalls', 'United States', 'North America', -119.5951658, 37.7582583,
    'https://edits.nationalmap.gov/apps/gaz-domestic/public/summary/252230', 'Yosemite Creek drops from the north wall of Yosemite Valley.'],
  ['waterfall-victoria', 'Mosi-oa-Tunya / Victoria Falls', 'Waterfalls', 'Zambia and Zimbabwe', 'Africa', 25.85539, -17.92453,
    'https://whc.unesco.org/en/list/509/maps', 'The falls are on the Zambezi. The marker is UNESCO’s reference point for the shared World Heritage site.'],
].map(([id, name, category, region, continent, longitude, latitude, source, fact, collection]) => ({
  id, name, category, region, continent, source, fact,
  collection: collection ?? (category === 'Volcanoes' ? 'Notable volcanoes' : 'Notable waterfalls'),
  maps: markers(longitude, latitude),
}))
assert.equal(new Set(landforms.map(feature => feature.id)).size, landforms.length)
writeFileSync(new URL('curated-landforms.json', assets), JSON.stringify(landforms, null, 2) + '\n')
