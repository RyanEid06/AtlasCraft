import assert from 'node:assert/strict'

const pointsEqual = (a, b) => a[0] === b[0] && a[1] === b[1]
const turn = (a, b, c) => Math.sign((b[0]-a[0])*(c[1]-a[1]) - (b[1]-a[1])*(c[0]-a[0]))
function onSegment(a, b, p) {
  return p.every((v, i) => v >= Math.min(a[i], b[i]) && v <= Math.max(a[i], b[i]))
}
function edgesIntersect(a, b, c, d) {
  const p = turn(a, b, c), q = turn(a, b, d), r = turn(c, d, a), s = turn(c, d, b)
  return (p*q < 0 && r*s < 0) || (!p && onSegment(a,b,c)) || (!q && onSegment(a,b,d)) ||
    (!r && onSegment(c,d,a)) || (!s && onSegment(c,d,b))
}
export function validateRing(ring) {
  const n = ring.length - 1
  assert(n >= 3 && pointsEqual(ring[0], ring[n]))
  assert.equal(new Set(ring.slice(0,-1).map(p=>p.join(','))).size, n, 'Repeated contour vertex')
  for (let i=0; i<n; i++) {
    for (let j=i+2; j<n; j++) {
      if (i===0 && j===n-1) continue
      assert(!edgesIntersect(ring[i],ring[i+1],ring[j],ring[j+1]), 'Self-crossing contour')
    }
  }
}
function contains(ring, point) {
  const [x,y] = point
  let inside = false
  for (let i=1; i<ring.length; i++) {
    const [a,b] = ring[i-1], [c,d] = ring[i]
    if ((b>y)!==(d>y) && x < (c-a)*(y-b)/(d-b)+a) inside=!inside
  }
  return inside
}
function validateNested(outer, inner) {
  assert(inner.slice(0,-1).every(p=>contains(outer,p)), 'Higher band extends outside lower band')
  for (let i=1; i<outer.length; i++) {
    for (let j=1; j<inner.length; j++) {
      assert(!edgesIntersect(outer[i-1],outer[i],inner[j-1],inner[j]), 'Contour bands intersect')
    }
  }
}

export function validateSourcedRelief(row) {
  assert(row.featureIds.length && row.bands.length >= 3)
  assert(row.featureIds.every(id=>/^[a-z0-9-]{1,100}$/.test(id)))
  assert(/^https:\/\//.test(row.source) && /^[a-f0-9]{64}$/.test(row.sourceSha256), 'Missing source receipt')
  assert(row.bounds.length===4 && row.bounds.every(Number.isFinite))
  const [west,south,east,north] = row.bounds
  assert(-180<=west && west<east && east<=180 && -90<=south && south<north && north<=90)
  const levels = row.bands.map(b => b.elevationM)
  assert(levels.every((level, i) => Number.isFinite(level) && (!i || level > levels[i-1])))
  for (const {line} of row.bands) {
    assert(line.every(p=>p.length===2 && p.every(Number.isFinite)), "Invalid WGS84 vertex")
    validateRing(line)
    assert.deepEqual(line[0], line.at(-1))
    assert(line.every(([x,y]) => x >= west && x <= east && y >= south && y <= north))
  }
  for (let i=1; i<row.bands.length; i++) validateNested(row.bands[i-1].line, row.bands[i].line)
  const evidence = row.locationEvidence
  if (evidence) {
    assert(/^https:\/\//.test(evidence.source), 'A summit marker must have a source link')
    assert(evidence.lonLat.length === 2 && evidence.lonLat.every(Number.isFinite))
    assert(contains(row.bands.at(-1).line,evidence.lonLat), 'Summit reference must be inside highest band')
  }
  return { levels, evidence }
}
