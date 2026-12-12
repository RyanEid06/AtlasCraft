import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { createRequire } from 'node:module'

const source = process.argv[2]
assert(source && process.env.PLAYWRIGHT_MODULE && process.env.CHROMIUM_EXECUTABLE,
  'Pass the HTML path and set PLAYWRIGHT_MODULE and CHROMIUM_EXECUTABLE to existing installations')
const html = readFileSync(source)
assert.equal(createHash('sha256').update(html).digest('hex'),
  '921c2db939feb4db0d98b50a3f7593b40ca534db0f4a650d0323950f7ed3f3c9',
  'Review the HTML before accepting a different reference revision')

const declaration = html.toString('utf8').match(/^const DATA=(.+);$/m)?.[1]
assert(declaration, 'Reference DATA declaration is missing')
const { F: referenceFlags } = JSON.parse(declaration)
const roster = JSON.parse(readFileSync(new URL('../app/src/main/assets/countries.json', import.meta.url), 'utf8'))
const expected = new Map(roster.map(({ code, name }) => [name, code.toLowerCase()]))
assert.equal(expected.size, 197)
assert.equal(new Set(expected.values()).size, 197)
assert.deepEqual(Object.keys(referenceFlags).sort(), [...expected.keys()].sort())
const inputs = [...expected.entries()].map(([name, code]) => {
  assert.match(code, /^[a-z]{2}$/)
  return { code, svg: referenceFlags[name] }
})

const require = createRequire(import.meta.url)
const { chromium } = require(process.env.PLAYWRIGHT_MODULE)
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_EXECUTABLE })
try {
  const context = await browser.newContext({ offline: true })
  const page = await context.newPage()
  const flags = await page.evaluate(async inputs => {
    const canvas = document.createElement('canvas')
    const painter = canvas.getContext('2d')
    const results = []
    for (const { code, svg } of inputs) {
      const root = new DOMParser().parseFromString(svg, 'image/svg+xml').documentElement
      if (root.localName !== 'svg') throw new Error(`Invalid SVG: ${code}`)
      const { width, height } = root.viewBox.baseVal
      if (!(width > 0 && height > 0)) throw new Error(`Invalid viewBox: ${code}`)
      const scale = 480 / Math.max(width, height)
      canvas.width = Math.round(width * scale)
      canvas.height = Math.round(height * scale)
      const source = URL.createObjectURL(new Blob([svg], { type: 'image/svg+xml' }))
      try {
        const image = new Image()
        image.src = source
        await image.decode()
        painter.drawImage(image, 0, 0, canvas.width, canvas.height)
        const pixels = painter.getImageData(0, 0, canvas.width, canvas.height).data
        if (!pixels.some((value, index) => index % 4 === 3 && value > 0)) {
          throw new Error(`Flag rendered blank: ${code}`)
        }
        const png = canvas.toDataURL('image/png').split(',')[1]
        results.push({ code, png })
      } finally {
        URL.revokeObjectURL(source)
      }
    }
    return results
  }, inputs)
  const target = new URL('../app/src/main/res/drawable-nodpi/', import.meta.url)
  mkdirSync(target, { recursive: true })
  for (const { code, png } of flags) {
    writeFileSync(new URL(`flag_${code}.png`, target), Buffer.from(png, 'base64'))
  }
  const actual = readdirSync(target).filter(name => /^flag_[a-z]{2}\.png$/.test(name)).sort()
  assert.deepEqual(actual, [...expected.values()].map(code => `flag_${code}.png`).sort())
  console.log(`Rendered and verified ${actual.length} lossless flags without network access`)
} finally {
  await browser.close()
}
