import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { validateSourcedRelief } from './validate-sourced-relief.mjs'

const snowdon = () => JSON.parse(readFileSync(new URL(
  '../sources/feature-outlines/snowdon-contours-wgs84.json', import.meta.url), 'utf8'))

test('validates the real Snowdon sample without changing its source bands', () => {
  const { levels, evidence } = validateSourcedRelief(snowdon())
  assert.deepEqual(levels, [900, 950, 1000])
  assert.deepEqual(evidence.lonLat, [-4.07674962, 53.06823869])
})

test('refuses a clipped or self-crossing contour instead of drawing it', () => {
  const open = snowdon()
  open.bands[0].line.pop()
  assert.throws(() => validateSourcedRelief(open))
  const crossed = snowdon()
  const ring = crossed.bands[0].line
  ;[ring[8], ring[33]] = [ring[33], ring[8]]
  assert.throws(() => validateSourcedRelief(crossed), /Self-crossing contour/)
})

test('refuses a misplaced reference and a higher band outside its lower one', () => {
  const point = snowdon()
  point.locationEvidence.lonLat = [-4.1, 53.08]
  assert.throws(() => validateSourcedRelief(point), /inside highest band/)
  const outside = snowdon()
  outside.bands[2].line = outside.bands[2].line.map(([x,y]) => [x-0.025,y])
  assert.throws(() => validateSourcedRelief(outside), /extends outside lower band/)
})
