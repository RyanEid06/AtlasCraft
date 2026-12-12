import assert from 'node:assert/strict'
import { createRequire } from 'node:module'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'

const source = process.argv[2]
assert(source && process.env.PLAYWRIGHT_MODULE && process.env.CHROMIUM_EXECUTABLE,
  'Pass the HTML path and set PLAYWRIGHT_MODULE and CHROMIUM_EXECUTABLE to existing installations')
const require = createRequire(import.meta.url)
const { chromium } = require(process.env.PLAYWRIGHT_MODULE)
const countries = JSON.parse(readFileSync(new URL('../app/src/main/assets/countries.json', import.meta.url), 'utf8'))
const idByName = new Map(countries.map(country => [country.name, country.code]))
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_EXECUTABLE })
try {
  const page = await browser.newPage()
  await page.route(/^https?:\/\//, route => route.abort())
  await page.goto(pathToFileURL(source).href)
  const fixtures = []
  for (const scope of ['', 'c:Oceania']) {
    await page.locator('#sc').selectOption(scope)
    const samples = await page.evaluate(() => {
      const dots = [...document.querySelectorAll('#map .dot[data-n]')]
      const dotByName = new Map(dots.map(dot => [dot.dataset.n, dot]))
      const paths = [...document.querySelectorAll('#map path[data-n]')]
        .map(path => ({ path, box: path.getBBox(), name: path.dataset.n }))
      const points = dots.map(dot => [dot.dataset.n, dot.cx.baseVal.value, dot.cy.baseVal.value])
      for (const { path, box, name } of paths) {
        if (dotByName.has(name)) continue
        let interior
        const partBoxes = path.getAttribute('d').split('M').slice(1).map(part => {
          const coordinates = [...part.matchAll(/(-?[\d.]+),(-?[\d.]+)/g)]
          const xs = coordinates.map(match => Number(match[1]))
          const ys = coordinates.map(match => Number(match[2]))
          const x = Math.min(...xs)
          const y = Math.min(...ys)
          return { x, y, width: Math.max(...xs) - x, height: Math.max(...ys) - y }
        })
        for (const area of [box, ...partBoxes]) {
          for (let y = 1; y <= 29 && !interior; y++) {
            for (let x = 1; x <= 29; x++) {
              const point = new DOMPoint(area.x + area.width * x / 30, area.y + area.height * y / 30)
              if (!path.isPointInFill(point)) continue
              const top = paths.findLast(other => point.x >= other.box.x &&
                point.x <= other.box.x + other.box.width && point.y >= other.box.y &&
                point.y <= other.box.y + other.box.height && other.path.isPointInFill(point))
              if (top?.name !== name) continue
              if (points.some(([, dx, dy]) => Math.hypot(point.x - dx, point.y - dy) < 0.04)) continue
              interior = [name, point.x, point.y]
              break
            }
          }
          if (interior) break
        }
        if (!interior) throw new Error(`No reference interior for ${name}`)
        points.push(interior)
      }
      return points
    })
    fixtures.push(samples.map(([name, x, y]) => [idByName.get(name), x, y]))
  }
  assert.deepEqual(fixtures.map(scene => new Set(scene.map(([code]) => code)).size), [197, 14])
  assert(fixtures.flat().every(([code]) => code))
  const target = new URL('../app/src/androidTest/assets/', import.meta.url)
  mkdirSync(target, { recursive: true })
  writeFileSync(new URL('reference-hit-fixtures.json', target), JSON.stringify(fixtures) + '\n')
  console.log('Captured browser-confirmed selection points for 197 world and 14 Pacific countries')
} finally {
  await browser.close()
}
