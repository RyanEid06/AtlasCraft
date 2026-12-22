import { geoNaturalEarth1 } from 'd3-geo'

/** These scales and rotations must stay equal to the bundled native base map. */
export function atlasProjections() {
  const projection = () => geoNaturalEarth1().scale(1000 / (2 * Math.PI * 0.8707)).translate([500, 260])
  return [projection(), projection().rotate([-165, 0])]
}

export function svgOpenLine(points) {
  return points.map(([x, y], i) => (i ? 'L' : 'M') + x.toFixed(5) + ',' + y.toFixed(5)).join('')
}

/** Project every source line separately; no segment connects different source ways. */
export function projectOpenLines(lines, projection) {
  const paths = lines.map(line => line.map(point => projection(point)))
  const points = paths.flat()
  const xs = points.map(([x]) => x)
  const ys = points.map(([, y]) => y)
  const x = Math.min(...xs)
  const y = Math.min(...ys)
  return {
    bounds: [x, y, Math.max(...xs) - x, Math.max(...ys) - y],
    path: paths.map(svgOpenLine).join(''),
  }
}
