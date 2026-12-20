// Offline regional views for ערי בירה. Run after quiz_bank.py from the repo root:
// node tools/world-art.mjs <folder with these five public-domain Natural Earth files>
// https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_50m_admin_0_countries.geojson
// https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_50m_lakes.geojson
// https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_admin_0_countries.geojson
// https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_lakes.geojson
// https://naturalearth.s3.amazonaws.com/50m_raster/SR_50M.zip (extract SR_50M.tif)
// Sharp is the same local dependency used by tools/quiz-art.mjs. No network at runtime.
import { mkdirSync, readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import { join } from 'node:path'
import assert from 'node:assert/strict'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const assets = 'android/app/src/main/assets/'
const source = process.argv[2]
const width = 960
const height = 384
const radians = Math.PI / 180
const { data: relief, info } = await sharp(join(source, 'SR_50M.tif')).greyscale().raw().toBuffer({ resolveWithObject: true })
assert.deepEqual([info.width, info.height, info.channels], [10800, 5400, 1])
const bounds = pts => {
  let left = Infinity, right = -Infinity, south = Infinity, north = -Infinity
  for (const [x, y] of pts) {
    left = Math.min(x, left)
    right = Math.max(x, right)
    south = Math.min(y, south)
    north = Math.max(y, north)
  }
  return { left, right, south, north }
}
function polygons (resolution, name) {
  const { features } = JSON.parse(readFileSync(join(source, 'ne_' + resolution + '_' + name + '.geojson'), 'utf8'))
  return features.flatMap(({ properties, geometry }) => {
    const parts = geometry.type === 'Polygon' ? [geometry.coordinates] : geometry.coordinates
    return parts.map(rings => ({ code: properties.ADM0_A3, rings, ...bounds(rings[0]) }))
  })
}
function atlas (resolution) {
  return { land: polygons(resolution, 'admin_0_countries'), water: polygons(resolution, 'lakes') }
}
const regional = atlas('50m')
const local = atlas('10m')
const detailed = new Set('ISR JOR WSM JAM FJI KOR NPL PRT GRC AUT GHA URY SEN'.split(' '))

// Focus on the main landmass and nearby islands. These are geographic locators,
// not political maps. Do not draw any internal administrative or armistice lines.
// Longitude may exceed 180° for a continuous view across the date line.
const focus = {
  USA: [-125, 24, -66, 50], ESP: [-10, 35, 5, 45], PRT: [-10, 35, -5, 45],
  FRA: [-6, 40, 11, 52], NOR: [4, 57, 32, 72], NZL: [166, -48, 179, -34],
  AUS: [112, -44, 154, -10], CHL: [-79, -57, -66, -17], FJI: [176, -19.3, 182, -15],
  JPN: [128, 30, 146, 46], KOR: [124.5, 33, 130, 39]
}
function region (land, code) {
  const [x0, y0, x1, y1] = focus[code] ?? [-180, -90, 180, 90]
  const selected = land.filter(poly => poly.code === code || (code === 'ISR' && poly.code === 'PSX'))
  return selected.filter(poly => poly.rings[0].some(([lon, lat]) => {
    const x = x1 > 180 && lon < 0 ? lon + 360 : lon
    return x > x0 && x < x1 && lat > y0 && lat < y1
  }))
}

function view (code, capital) {
  const { land, water } = detailed.has(code) ? local : regional
  const main = region(land, code)
  // A rounded capital coordinate can fall offshore. Catch it before rendering.
  const onLand = main.some(({ rings }) => rings.reduce((inside, ring) => {
    const [cx, cy] = capital
    for (let i = 1; i < ring.length; ++i) {
      const [ax, ay] = ring[i - 1], [bx, by] = ring[i]
      if ((ay > cy) !== (by > cy) && ax + (bx - ax) * (cy - ay) / (by - ay) < cx) inside = !inside
    }
    return inside
  }, false))
  assert(onLand, code + ' pin outside country')
  const vertices = main.flatMap(poly => poly.rings[0]).map(([lon, lat]) =>
    [code === 'FJI' && lon < 0 ? lon + 360 : lon, lat])
  vertices.push(capital)
  const { left, right, south, north } = bounds(vertices)
  const x = (left + right) / 2, y = (south + north) / 2
  const cosine = Math.cos(y * radians)
  // Use a local equidistant cylindrical projection, with equal scale at the center.
  // Expand the ellipse until every coastal vertex fits. Include space for the pin.
  const halfW = Math.max((right - left) * cosine, (north - south) * 0.56) / 2
  const halfH = Math.max(north - south, halfW * 0.75) / 2
  let factor = 1
  for (const [lon, lat] of vertices) {
    factor = Math.max(factor, Math.hypot((lon - x) * cosine / halfW, (lat - y) / halfH))
  }
  const scale = Math.min((width / 2 - 64) / halfW, (height / 2 - 32) / halfH) / factor
  const rx = halfW * factor * scale + 16, ry = halfH * factor * scale + 16
  const project = (lon, lat) => [width / 2 + (lon - x) * cosine * scale, height / 2 + (y - lat) * scale]
  const [px, py] = project(...capital)
  assert(px >= 32 && px <= width - 32 && py >= 32 && py <= height - 32)
  const dx = width / 2 / (cosine * scale), dy = height / 2 / scale
  // Shift each whole polygon, never individual vertices. This avoids closing
  // an island across the whole map at the antimeridian.
  function outlines (polys) {
    let path = ''
    for (const poly of polys) {
      if (poly.south > y + dy || poly.north < y - dy) continue
      for (const shift of [-360, 0, 360]) {
        if (poly.left + shift > x + dx || poly.right + shift < x - dx) continue
        for (const ring of poly.rings) {
          path += 'M' + ring.map(([lon, lat]) =>
            project(lon + shift, lat).map(v => v.toFixed(2)).join(' ')).join('L') + 'Z'
        }
      }
    }
    return path
  }
  return {
    x, y, scale, cosine, rx, ry, px, py,
    continents: outlines(land), lakes: outlines(water), country: outlines(main)
  }
}

function landscape ({ continents, lakes, country }) {
  return `<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="${width * 2}" height="${height * 2}" viewBox="0 0 ${width} ${height}">
    <defs>
      <linearGradient id="sea" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="60" y2="384">
        <stop stop-color="#c5edea"/><stop offset=".55" stop-color="#8ed8de"/><stop offset="1" stop-color="#73b8d7"/>
      </linearGradient>
      <linearGradient id="land" gradientUnits="userSpaceOnUse" x1="400" y1="0" x2="490" y2="384">
        <stop stop-color="#e7eba9"/><stop offset=".6" stop-color="#b3d888"/><stop offset="1" stop-color="#8cc592"/>
      </linearGradient>
      <linearGradient id="gold" x1=".45" y1="0" x2=".6" y2="1">
        <stop stop-color="#fff190"/><stop offset=".5" stop-color="#ffd149"/><stop offset="1" stop-color="#ffaa29"/>
      </linearGradient>
      <path id="coast" d="${continents}"/><path id="country" d="${country}"/>
    </defs>
    <rect width="${width}" height="${height}" fill="url(#sea)"/>
    <g stroke-linejoin="round">
      <use xlink:href="#coast" fill="none" stroke="#e2fcf0" stroke-width="9" opacity=".52"/>
      <use xlink:href="#coast" fill="none" stroke="#609786" stroke-width="3.2"/>
      <use xlink:href="#coast" fill="url(#land)"/>
      <use xlink:href="#country" fill="none" stroke="#fffae0" stroke-width="11"/>
      <use xlink:href="#country" fill="none" stroke="#ae5820" stroke-width="6"/>
      <use xlink:href="#country" fill="url(#gold)"/>
      <path d="${lakes}" fill="url(#sea)" stroke="#569997" stroke-width=".8"/>
    </g>
  </svg>`
}

function markers ({ rx, ry, px, py }) {
  const ring = `cx="480" cy="192" rx="${rx}" ry="${ry}"`
  // Scale the pin slightly for northern coastal cities, so it never crosses the ring.
  const north = 192 - ry * Math.sqrt(1 - ((px - 480) / rx) ** 2)
  const size = Math.min(1, (py - north - 10) / 46)
  assert(size >= 0.72)
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}">
    <g fill="none">
      <ellipse ${ring} stroke="#fffdee" stroke-width="11" opacity=".95"/>
      <ellipse ${ring} stroke="#bc4116" stroke-width="6"/>
      <ellipse ${ring} stroke="#f7762b" stroke-width="3"/>
    </g>
    <g transform="translate(${px} ${py}) scale(${size})" stroke-linejoin="round">
      <ellipse cx="0" cy=".5" rx="10" ry="4" fill="#562d1c" opacity=".35"/>
      <defs><path id="pin" d="M0 0 C-3 -4 -16 -17 -16 -26 A16 16 0 1 1 16 -26 C16 -17 3 -4 0 0Z"/></defs>
      <use xmlns:xlink="http://www.w3.org/1999/xlink" xlink:href="#pin" fill="#d52836" stroke="#fffdf6" stroke-width="8"/>
      <use xmlns:xlink="http://www.w3.org/1999/xlink" xlink:href="#pin" fill="#e03132" stroke="#8a2331" stroke-width="2"/>
      <circle cy="-26" r="7" fill="white"/>
    </g>
  </svg>`
}

// Bilinear sampling prevents blocky relief over the smaller islands. SR_50M
// stores neutral water as grey 206. The coordinates refer to pixel centers.
function shade (pixels, { x, y, scale, cosine }) {
  const sample = (i, j) => relief[j * info.width + (i + info.width) % info.width]
  for (let row = 0; row < height; row++) {
    const v = (90 - y + (row + 0.5 - height / 2) / scale) * 30 - 0.5
    const j = Math.floor(v), fy = v - j
    if (j < 0 || j + 1 >= info.height) continue
    for (let col = 0; col < width; col++) {
      const u = (180 + x + (col + 0.5 - width / 2) / (scale * cosine)) * 30 - 0.5
      const i = Math.floor(u), fx = u - i
      const interpolate = k => sample(i, k) * (1 - fx) + sample(i + 1, k) * fx
      const tint = (interpolate(j) * (1 - fy) + interpolate(j + 1) * fy - 206) * 0.61
      const offset = (row * width + col) * 3
      for (let c = offset; c < offset + 3; c++) {
        pixels[c] = Math.min(255, Math.max(0, Math.round(pixels[c] + tint)))
      }
    }
  }
}

const cities = readFileSync(assets + 'quiz_capitals.tsv', 'utf8').trim().split(/\r?\n/)
  .map(line => line.split('\t')).filter(fields => fields[2] === 'city')
const seen = new Set()
mkdirSync(assets + 'world', { recursive: true })
for (const row of cities) {
  const [lon, lat, code] = row.at(-1).split(',')
  assert(/^[a-z]{3}$/.test(code) && !seen.has(code), 'Invalid or duplicate country key')
  seen.add(code)
  const scene = view(code.toUpperCase(), [Number(lon), Number(lat)])
  const pixels = await sharp(Buffer.from(landscape(scene))).resize(width, height).removeAlpha().raw().toBuffer()
  shade(pixels, scene)
  const raw = { width, height, channels: 3 }
  await sharp(pixels, { raw }).composite([{ input: Buffer.from(markers(scene)) }])
    .webp({ quality: 88, effort: 5 }).toFile(assets + 'world/world_' + code + '.webp')
}
