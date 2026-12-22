import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync } from 'node:fs'

export function protectedAreaAliases() {
  const file = new URL('../sources/heritage-boundaries/geometry-aliases.json', import.meta.url)
  const aliases = new Map(Object.entries(JSON.parse(readFileSync(file))))
  const ids = []
  for(const [id, values] of aliases) {
    assert(/^heritage-[0-9]+$/.test(id) && Array.isArray(values) && values.length)
    assert(values.every(value=>/^(?:wonder|place)-[a-z0-9-]+$/.test(value)))
    ids.push(...values)
  }
  assert.equal(ids.length,new Set(ids).size)
  return aliases
}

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
