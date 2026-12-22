import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync } from 'node:fs'

export function protectedAreaCohorts(
  manifest = new URL('../sources/heritage-boundaries/cohorts.json', import.meta.url),
) {
  const files = JSON.parse(readFileSync(manifest))
  assert(Array.isArray(files) && files.length && new Set(files).size === files.length)
  return files.map(file => {
    assert(/^protected-areas(?:-wave-[0-9]+|-refined)?-wgs84[.]json$/.test(file))
    const bytes = readFileSync(new URL(file, manifest))
    const data = JSON.parse(bytes)
    assert.equal(data.license, 'ODbL-1.0')
    assert(Array.isArray(data.rows) && data.rows.length)
    return { data, digest: createHash('sha256').update(bytes).digest('hex') }
  })
}
