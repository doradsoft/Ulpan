// Figures, berets, tags and pins of the unit games, listed in guides/services.md.
// Run `node tools/insignia-art.mjs <folder>` from the repo root with Sharp in ios/.build. The folder holds
// the original files from Wikimedia Commons under the names in tools/insignia.json.
import { readFileSync, existsSync } from 'node:fs'
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const SIZE = 320
const page = body => Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${SIZE}" height="${SIZE}" stroke-linejoin="round" stroke-linecap="round">
  <defs><linearGradient id="shade" x1=".2" x2=".9" y2="1"><stop stop-color="#fff" stop-opacity=".28"/><stop offset=".5" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".24"/></linearGradient></defs>${body}</svg>`)
const save = (image, name) => image.webp({ quality: 88, alphaQuality: 95, effort: 6 }).toFile(`${destination}${name}.webp`)

// The same person stands from the head for a beret, and from the chest for a tag or a pin.
const uniforms = {
  idf: { cloth: '#8d8f5c', edge: '#5f6139', dark: '#75774a' },
  police: { cloth: '#7f9fce', edge: '#3f5c8c', dark: '#6888ba' }
}
const shaded = (shape, fill, edge, width = 5) => `<path d="${shape}" fill="${fill}"/><path d="${shape}" fill="url(#shade)" stroke="${edge}" stroke-width="${width}"/>`
const head = ({ cloth, edge, dark }) => `
  ${shaded('M22 326C24 262 60 246 118 234H202C260 246 296 262 298 326Z', cloth, edge)}
  <path d="M132 206H188V240L160 262L132 240Z" fill="#e2a67c"/>
  <ellipse cx="94" cy="158" rx="13" ry="18" fill="#eab48c" stroke="#a56d49" stroke-width="4"/><ellipse cx="226" cy="158" rx="13" ry="18" fill="#eab48c" stroke="#a56d49" stroke-width="4"/>
  <path d="M96 128C96 70 224 70 224 128V160C224 204 192 226 160 226S96 204 96 160Z" fill="#f3c39d" stroke="#a56d49" stroke-width="4"/>
  <path d="M94 142C86 62 128 48 160 48S234 62 226 142C218 118 206 108 160 108S102 118 94 142Z" fill="#4a3020"/>
  <ellipse cx="135" cy="154" rx="7" ry="9" fill="#33241b"/><ellipse cx="185" cy="154" rx="7" ry="9" fill="#33241b"/>
  <path d="M122 137Q134 130 146 136M174 136Q186 130 198 137" fill="none" stroke="#4a3020" stroke-width="5"/>
  <path d="M160 158Q152 176 162 178M138 194Q160 212 182 194" fill="none" stroke="#a5603f" stroke-width="5"/>
  <path d="M118 232L160 272L136 300L98 246ZM202 232L160 272L184 300L222 246Z" fill="${dark}" stroke="${edge}" stroke-width="4"/>`
const chest = ({ cloth, edge, dark }) => `
  ${shaded('M-10 330V150C-8 92 36 66 104 46H216C284 66 328 92 330 150V330Z', cloth, edge)}
  <path d="M126 -10H194V44L160 76L126 44Z" fill="#e2a67c"/>
  <path d="M104 34L160 92L128 128L78 58ZM216 34L160 92L192 128L242 58Z" fill="${dark}" stroke="${edge}" stroke-width="4"/>
  <path d="M160 92V330" stroke="${edge}" stroke-width="4"/><g fill="${edge}"><circle cx="160" cy="150" r="6"/><circle cx="160" cy="220" r="6"/><circle cx="160" cy="290" r="6"/></g>
  <path d="M36 214H124V330H36Z" fill="none" stroke="${edge}" stroke-width="4"/><path d="M36 214H124V236L80 254L36 236Z" fill="${dark}" stroke="${edge}" stroke-width="4"/>`

const BERETS = {
  golani: ['#6d4527'], givati: ['#5b2f86'], nahal: ['#6fae3a'], paratroopers: ['#a01f2b'], kfir: ['#6d7a45', ['#4b5a2f', '#7a5a35']],
  border_defense: ['#c9ac78', ['#a88653', '#8a7650']], armor: ['#26262a'], engineering: ['#a9afb6'], artillery: ['#1fa3a6'], signals: ['#3f93c4'],
  military_police: ['#2553ae'], navy: ['#1a2748'], air_force: ['#59616c'], intelligence: ['#1f5a37'], home_front: ['#ea7420']
}
// Seen from the front. The cloth falls to the wearer's right, and the badge sits over the left eye.
const crown = 'M34 190C8 132 40 66 128 50C216 34 292 74 296 142C298 164 294 182 288 196Q162 224 34 190Z'
const spots = ['M60 96C92 78 116 92 104 116S52 128 60 96Z', 'M176 60C212 52 238 72 214 90S146 80 176 60Z', 'M30 150C58 138 84 152 70 174S22 178 30 150Z', 'M118 142C144 122 172 134 160 158S102 164 118 142Z', 'M236 108C262 98 288 118 272 136S222 134 236 108Z']
const beret = ([color, camouflage]) => `<g transform="translate(0 20)">
  <path d="${crown}" fill="${color}"/>${camouflage ? spots.map((d, i) => `<path d="${d}" fill="${camouflage[i % 2]}"/>`).join('') : ''}
  <path d="${crown}" fill="url(#shade)" stroke="#1e1e1e" stroke-opacity=".6" stroke-width="5"/>
  <path d="M34 186Q162 218 288 192V222Q162 250 40 216Z" fill="#26211e"/></g>`

const source = process.argv[2]
const { insignia } = JSON.parse(readFileSync(new URL('insignia.json', import.meta.url)))
for (const [service, colors] of Object.entries(uniforms)) {
  await save(sharp(page(head(colors))), `wear_${service}_head`)
  await save(sharp(page(chest(colors))), `wear_${service}_chest`)
}
/** Removes an even background that touches the edge of the picture. */
async function cut(file, tolerance) {
  const { data, info: { width, height } } = await sharp(file, { density: 300 }).resize(900, 900, { fit: 'inside' }).ensureAlpha().raw().toBuffer({ resolveWithObject: true })
  const edge = []
  for (let x = 0; x < width; x++) edge.push(x, x + (height - 1) * width)
  for (let y = 0; y < height; y++) edge.push(y * width, y * width + width - 1)
  const seen = new Uint8Array(width * height)
  const base = [0, 1, 2].map(c => data[c])
  const far = i => Math.max(...base.map((b, c) => Math.abs(b - data[i * 4 + c])))
  if (tolerance) for (const todo = edge.filter(i => far(i) <= tolerance); todo.length;) {
    const i = todo.pop()
    if (seen[i] || far(i) > tolerance) continue
    seen[i] = 1
    data[i * 4 + 3] = 0
    const x = i % width
    if (x) todo.push(i - 1)
    if (x < width - 1) todo.push(i + 1)
    if (i >= width) todo.push(i - width)
    if (i < width * (height - 1)) todo.push(i + width)
  }
  return sharp(await sharp(data, { raw: { width, height, channels: 4 } }).png().toBuffer()).trim({ background: '#00000000', threshold: 12 }).png().toBuffer()
}
/** Keeps a round part of the picture, without the written name of the unit, on a plate of its own color. */
async function plate(mark, [x, y, r], fill) {
  const { width, height } = await sharp(mark).metadata()
  const radius = Math.round(r * width), size = radius * 2
  const left = Math.round(x * width) - radius, top = Math.round(y * height) - radius
  const inside = { left: Math.max(0, left), top: Math.max(0, top) }
  const part = await sharp(mark).extract({ ...inside, width: Math.min(width, left + size) - inside.left, height: Math.min(height, top + size) - inside.top }).toBuffer()
  const circle = (fill, extra = '') => Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}"><circle cx="${radius}" cy="${radius}" r="${radius * .975}" fill="${fill}" ${extra}/></svg>`)
  const round = await sharp(circle(fill)).composite([{ input: part, left: inside.left - left, top: inside.top - top }]).png().toBuffer()
  const clipped = await sharp(round).composite([{ input: circle('#fff'), blend: 'dest-in' }]).png().toBuffer()
  return sharp(clipped).composite([{ input: circle('none', `stroke="#4b4637" stroke-width="${radius * .05}"`) }]).png().toBuffer()
}
/** Leaves only what is inside a polygon, given in parts of the width and the height. */
async function keep(mark, points) {
  const { width, height } = await sharp(mark).metadata()
  const shape = points.map(([x, y]) => `${x * width},${y * height}`).join(' ')
  const mask = Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><polygon points="${shape}"/></svg>`)
  return sharp(mark).composite([{ input: mask, blend: 'dest-in' }]).png().toBuffer()
}
for (const { art, file, beret: color, cut: tolerance = 0, inside, light, round, plate: fill = '#e9e2cb' } of insignia) {
  const path = `${source}/${file}`
  if (!existsSync(path)) { console.log('missing', file); continue }
  let mark = await cut(path, tolerance)
  if (inside) mark = await keep(mark, inside)
  if (light) mark = await sharp(mark).modulate({ brightness: light }).png().toBuffer()
  if (round) mark = await plate(mark, round, fill)
  if (color) {
    const badge = await sharp(mark).resize(112, 128, { fit: 'inside' }).toBuffer({ resolveWithObject: true })
    await save(sharp(page(beret(BERETS[color]))).composite([{ input: badge.data, left: Math.round(206 - badge.info.width / 2), top: Math.round(166 - badge.info.height / 2) }]), art)
  } else await save(sharp(mark).resize(SIZE - 8, SIZE - 8, { fit: 'contain', background: '#00000000' }).extend({ top: 4, bottom: 4, left: 4, right: 4, background: '#00000000' }), art)
}
// The home cards show a dressed figure, in the places that services.json gives the insignia.
for (const [logo, figure, art, x, y, size] of [['logo_idf_units', 'wear_idf_head', 'insignia_beret_golani', .5, .194, .74], ['logo_police_units', 'wear_police_chest', 'insignia_police_border', .74, .5, .46]]) {
  // A beret rises above the figure, so the figure starts lower on the card.
  const side = 324, room = 60, mark = Math.round(size * side), top = Math.round(room + y * side - mark / 2)
  const badge = await sharp(await sharp(`${destination}${art}.webp`).resize(mark, mark).toBuffer()).extract({ left: 0, top: Math.max(0, -top), width: mark, height: mark + Math.min(0, top) }).toBuffer()
  const body = await sharp(`${destination}${figure}.webp`).resize(side, side).toBuffer()
  const dressed = await sharp({ create: { width: 384, height: 384, channels: 4, background: '#00000000' } })
    .composite([{ input: body, left: 30, top: room }, { input: badge, left: Math.round(30 + x * side - mark / 2), top: Math.max(0, top) }]).png().toBuffer()
  await save(sharp(dressed), logo)
}
