// The dressed figures, berets, tags and pins of the unit games, listed in guides/services.md.
// Run `node tools/insignia-art.mjs <folder>` from the repo root with Sharp in ios/.build. The folder holds
// the original files from Wikimedia Commons under the names in tools/insignia.json.
import { readFileSync, existsSync } from 'node:fs'
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const SIZE = 320
const save = (image, name) => image.webp({ quality: 88, alphaQuality: 95, effort: 6 }).toFile(`${destination}${name}.webp`)

// A figure is 400 by 440 units and faces the player, so the left side of the wearer is on the right.
const people = [
  { skin: '#f0c19b', shade: '#d79a72', line: '#8f5b3c', hair: '#4b3021', light: '#6d4a34', eye: '#4a3a2a' },
  { skin: '#c98d62', shade: '#a96d45', line: '#6b3f25', hair: '#211712', light: '#3b2b22', eye: '#2a1c14', beard: 1 },
  { skin: '#dda77d', shade: '#bf825a', line: '#7d4c30', hair: '#2f2019', light: '#4d372b', eye: '#3a2a1e' },
]
const cloths = {
  olive: { base: '#8b8358', light: '#a39b6e', dark: '#6b6440', line: '#4b4529', button: '#5d5634' },
  beige: { base: '#cdbb94', light: '#e0d2b0', dark: '#a8966f', line: '#75653f', button: '#8d7a50' },
  police: { base: '#a9c3e0', light: '#c6d9ee', dark: '#86a3c6', line: '#4a658a', button: '#e9eef4', strap: '#1f2b46' },
  border: { base: '#6f7a6c', light: '#87927f', dark: '#525c50', line: '#363e35', button: '#454e44' },
}
const defs = (p, c) => `<defs>
  <linearGradient id="skin" x1="0" x2="1"><stop stop-color="${p.skin}"/><stop offset=".62" stop-color="${p.skin}"/><stop offset="1" stop-color="${p.shade}"/></linearGradient>
  <linearGradient id="torso" x1="0" x2="1" y2=".5"><stop stop-color="${c.light}"/><stop offset=".45" stop-color="${c.base}"/><stop offset="1" stop-color="${c.dark}"/></linearGradient>
  <linearGradient id="sleeveL" x1="0" x2="1"><stop stop-color="${c.base}"/><stop offset=".5" stop-color="${c.light}"/><stop offset="1" stop-color="${c.dark}"/></linearGradient>
  <linearGradient id="sleeveR" x1="0" x2="1"><stop stop-color="${c.dark}"/><stop offset=".45" stop-color="${c.base}"/><stop offset="1" stop-color="${c.dark}"/></linearGradient>
  <linearGradient id="flap" y1="0" x2="0" y2="1"><stop stop-color="${c.light}"/><stop offset="1" stop-color="${c.base}"/></linearGradient></defs>`
const pocket = (x, c) => `
  <path d="M${x - 37} 318V398Q${x - 37} 408 ${x - 28} 408H${x + 28}Q${x + 37} 408 ${x + 37} 398V318Z" fill="${c.base}" stroke="${c.line}" stroke-width="2"/>
  <path d="M${x - 32} 350V396Q${x - 32} 403 ${x - 25} 403H${x + 25}Q${x + 32} 403 ${x + 32} 396V350" fill="none" stroke="${c.line}" stroke-width="1.1" stroke-dasharray="3.2 2.4" opacity=".75"/>
  <path d="M${x - 7} 356V407M${x + 7} 356V407" stroke="${c.line}" stroke-width="1.1" opacity=".5"/>
  <path d="M${x - 39} 316L${x + 39} 316V348L${x + 25} 362H${x - 25}L${x - 39} 348Z" transform="translate(1 4)" fill="#000" opacity=".2"/>
  <path d="M${x - 40} 310H${x + 40}V346L${x + 26} 360H${x - 26}L${x - 40} 346Z" fill="url(#flap)" stroke="${c.line}" stroke-width="2.2"/>
  <path d="M${x - 35.5} 314.500H${x + 35.5}V344L${x + 24} 355.500H${x - 24}L${x - 35.5} 344Z" fill="none" stroke="${c.line}" stroke-width="1.1" stroke-dasharray="3.2 2.4" opacity=".8"/>
  <circle cx="${x}" cy="349" r="4.2" fill="${c.button}" stroke="${c.line}" stroke-width="1.2"/><path d="M${x - 1.3} 349h.1M${x + 1.3} 349h.1" stroke="${c.line}" stroke-width="1.3" stroke-linecap="round"/>`
const strap = (c, flip) => `<g ${flip ? 'transform="translate(400 0) scale(-1 1)"' : ''}>
  <path d="M243 207L332 238Q341 242 337 251Q334 260 325 257L238 227Z" fill="${c.strap ?? c.light}" stroke="${c.line}" stroke-width="2.2"/>
  <path d="M245 212L329 242Q335 245 333 249Q331 254 325 252L241 223" fill="none" stroke="${c.strap ? '#8fa3c4' : c.line}" stroke-width="1" stroke-dasharray="3 2.4" opacity=".7"/>
  <circle cx="254" cy="218" r="3.8" fill="${c.button}" stroke="${c.line}" stroke-width="1.2"/></g>`
const body = (p, c) => `${defs(p, c)}
  <g stroke-linejoin="round" stroke-linecap="round">
  <path d="M66 244C34 256 20 292 14 340L4 450H92L98 300Z" fill="url(#sleeveL)" stroke="${c.line}" stroke-width="2.6"/>
  <path d="M334 244C366 256 380 292 386 340L396 450H308L302 300Z" fill="url(#sleeveR)" stroke="${c.line}" stroke-width="2.6"/>
  <path d="M160 200C132 214 92 230 66 244C78 268 84 300 84 336L80 450H320L316 336C316 300 322 268 334 244C308 230 268 214 240 200Z" fill="url(#torso)" stroke="${c.line}" stroke-width="2.6"/>
  <path d="M84 300Q92 350 86 448M316 300Q308 350 314 448" fill="none" stroke="${c.line}" stroke-width="1.6" opacity=".55"/>
  <path d="M94 262Q112 276 122 298M306 262Q288 276 278 298M36 330Q52 344 74 346M364 330Q348 344 326 346" fill="none" stroke="${c.line}" stroke-width="1.8" opacity=".3"/>
  <path d="M168 176V214Q200 246 232 214V176Z" fill="${p.shade}"/><path d="M168 208Q200 226 232 208L226 236L200 256L174 236Z" fill="#f7f5ee" stroke="#cfcabb" stroke-width="1.5"/>
  <path d="M176 216Q200 232 224 216" fill="none" stroke="#cfcabb" stroke-width="1.5"/>
  <path d="M190 256V450H210V256L200 250Z" fill="${c.base}" stroke="${c.line}" stroke-width="1.8"/>
  ${[284, 330, 376, 422].map(y => `<circle cx="200" cy="${y}" r="4.2" fill="${c.button}" stroke="${c.line}" stroke-width="1.2"/>`).join('')}
  ${strap(c, true)}${strap(c)}
  <path d="M164 188Q156 200 150 214L160 262L199 254Q176 232 168 200Z" fill="${c.light}" stroke="${c.line}" stroke-width="2.4"/>
  <path d="M236 188Q244 200 250 214L240 262L201 254Q224 232 232 200Z" fill="${c.light}" stroke="${c.line}" stroke-width="2.4"/>
  <path d="M156 216L164 256L190 251M244 216L236 256L210 251" fill="none" stroke="${c.line}" stroke-width="1" stroke-dasharray="3 2.4" opacity=".7"/>
  ${pocket(138, c)}${pocket(262, c)}</g>`
const face = p => `<g stroke-linejoin="round" stroke-linecap="round">
  <path d="M150 118C142 112 137 120 140 132C142 142 147 148 153 146ZM250 118C258 112 263 120 260 132C258 142 253 148 247 146Z" fill="${p.skin}" stroke="${p.line}" stroke-width="2.2"/>
  <path d="M150 96C150 62 170 48 200 48S250 62 250 96C251 128 248 150 236 168C226 183 213 190 200 190S174 183 164 168C152 150 149 128 150 96Z" fill="url(#skin)" stroke="${p.line}" stroke-width="2.4"/>
  ${p.beard ? `<path d="M151 122C152 146 156 160 166 172C177 187 190 192 200 192S223 187 234 172C244 160 248 146 249 122C244 140 240 150 228 151C214 146 186 146 172 151C160 150 156 140 151 122Z" fill="${p.hair}" opacity=".9"/><path d="M186 160Q200 168 214 160Q200 158 186 160Z" fill="#b5614d"/>`
    : `<path d="M182 160Q200 174 218 160Q200 166 182 160Z" fill="#fff" stroke="#a5533f" stroke-width="2.2"/>`}
  <path d="M148 112C142 70 160 38 202 36C244 36 260 68 252 112C249 96 246 88 238 80C216 88 184 84 168 76C156 86 151 96 148 112Z" fill="${p.hair}"/>
  <path d="M164 66C176 50 200 46 222 54" fill="none" stroke="${p.light}" stroke-width="5" opacity=".7"/>
  <g fill="#fff" stroke="${p.line}" stroke-width="1.4"><path d="M168 122Q179 111 190 122Q179 131 168 122ZM210 122Q221 111 232 122Q221 131 210 122Z"/></g>
  <g fill="${p.eye}"><circle cx="179.5" cy="121" r="5"/><circle cx="220.5" cy="121" r="5"/></g><g fill="#fff"><circle cx="181.3" cy="119" r="1.5"/><circle cx="222.3" cy="119" r="1.5"/></g>
  <path d="M166 109Q178 102 191 108M209 108Q222 102 234 109" fill="none" stroke="${p.hair}" stroke-width="4.4"/>
  <path d="M199 124C196 134 193 141 195 145Q200 149 206 145" fill="none" stroke="${p.line}" stroke-width="2.4" opacity=".8"/></g>`
// The band sits level above the brows. The cloth is pulled down over the wearer's right ear, and the badge stands over the left eye.
const beret = ([color, camouflage]) => {
  const crown = 'M146 97C132 92 130 72 140 56C150 40 172 32 196 30C214 28 234 26 246 36C258 48 260 72 254 95C220 86 180 87 146 97Z'
  return `<defs><clipPath id="c"><path d="${crown}"/></clipPath><linearGradient id="b" x1=".8" y1="0" x2=".1" y2="1"><stop stop-color="#fff" stop-opacity=".26"/><stop offset=".45" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".36"/></linearGradient></defs>
  <g stroke-linejoin="round" stroke-linecap="round"><path d="${crown}" fill="${color}"/>
  ${camouflage ? `<g clip-path="url(#c)">${['M140 60Q156 46 170 58T160 82T136 76Z', 'M186 34Q206 26 216 40T200 58T182 48Z', 'M178 74Q194 62 208 74T196 94T172 90Z', 'M232 30Q252 32 254 48T236 56T226 42Z', 'M230 74Q246 66 260 78T244 98T224 90Z'].map((d, i) => `<path d="${d}" fill="${camouflage[i % 2]}"/>`).join('')}</g>` : ''}
  <path d="${crown}" fill="url(#b)" stroke="#1c1a17" stroke-opacity=".75" stroke-width="2.6"/>
  <path d="M138 66C150 74 168 74 190 64M134 82C150 86 168 82 186 74M206 34C200 42 196 50 196 58" fill="none" stroke="#000" stroke-opacity=".28" stroke-width="2.2"/>
  <path d="M146 94C180 83 222 83 254 92L253.5 102C222 93 180 93 147 104Z" fill="#1d1a18" stroke="#0e0c0b" stroke-width="1.4"/>
  <path d="M150 95.500C182 86 222 86 251 94" fill="none" stroke="#fff" stroke-opacity=".22" stroke-width="1.4"/></g>`
}
const svg = (inner, box = '0 0 400 440', w = 800, h = 880) => Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="${box}" width="${w}" height="${h}">${inner}</svg>`)
const image = (uri, x, y, w, h) => `<image href="${uri}" x="${x}" y="${y}" width="${w}" height="${h}" preserveAspectRatio="xMidYMid meet"/>`
/** A beret that is carried lies folded under the left shoulder strap, with the badge in front. */
const folded = ([color, camouflage], c, badge) => {
  const cloth = 'M279 203C290 188 320 194 338 208C352 219 357 236 349 249C343 260 334 263 325 268C312 275 300 262 288 250C276 238 268 218 279 203Z'
  return `<defs><clipPath id="c"><path d="${cloth}"/></clipPath><linearGradient id="b" x1=".2" y1="0" x2=".7" y2="1"><stop stop-color="#fff" stop-opacity=".25"/><stop offset=".5" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".4"/></linearGradient></defs>
  <g stroke-linejoin="round" stroke-linecap="round"><path d="${cloth}" fill="${color}"/>
  ${camouflage ? `<g clip-path="url(#c)"><path d="M280 200Q300 190 308 206T288 216Z" fill="${camouflage[0]}"/><path d="M322 200Q346 206 340 224T320 216Z" fill="${camouflage[1]}"/><path d="M296 246Q316 240 322 256T300 264Z" fill="${camouflage[0]}"/></g>` : ''}
  <path d="${cloth}" fill="url(#b)" stroke="#1c1a17" stroke-opacity=".75" stroke-width="2.4"/>
  <path d="M288 250C300 262 312 275 325 268C334 263 343 260 349 249" fill="none" stroke="#1d1a18" stroke-width="5"/>
  <path d="M284 206C300 200 322 206 340 222" fill="none" stroke="#000" stroke-opacity=".25" stroke-width="2"/>
  <path d="M243 207L332 238Q341 242 337 251Q334 260 325 257L238 227Z" fill="${c.light}" stroke="${c.line}" stroke-width="2.2"/>
  <path d="M245 212L329 242Q335 245 333 249Q331 254 325 252L241 223" fill="none" stroke="${c.line}" stroke-width="1" stroke-dasharray="3 2.4" opacity=".7"/>
  <circle cx="254" cy="218" r="3.8" fill="${c.button}" stroke="${c.line}" stroke-width="1.2"/></g>${badge ? `<g transform="rotate(18 306 252)">${image(badge, 293, 239, 26, 24)}</g>` : ''}`
}
/** The tag hangs from the shoulder strap on a strip of cloth, with the emblem at its lower end. */
const strip = 'M5 4H45V80Q45 106 25 107Q5 106 5 80Z'
const tag = emblem => `<defs><clipPath id="s"><path d="${strip}"/></clipPath><linearGradient id="t" x1="0" x2="1"><stop stop-color="#fff" stop-opacity=".16"/><stop offset=".5" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".3"/></linearGradient></defs>
  <path d="${strip}" fill="#3e4030"/><path d="${strip}" fill="url(#t)"/><path d="M5 12H45M5 16H45" stroke="#1f2018" stroke-width="1.2" opacity=".7"/>
  <g clip-path="url(#s)">${image(emblem, 5, 55, 40, 49)}</g><path d="${strip}" fill="none" stroke="#1f2018" stroke-width="2"/>`
const cap = `<defs><linearGradient id="k" y1="0" x2="0" y2="1"><stop stop-color="#33456e"/><stop offset="1" stop-color="#16213c"/></linearGradient></defs><g stroke-linejoin="round" stroke-linecap="round">
  <path d="M138 62C124 56 128 40 146 34C178 22 222 22 254 34C272 40 276 56 262 62L252 88H148Z" fill="url(#k)" stroke="#0d1426" stroke-width="2.6"/>
  <path d="M134 56Q200 40 266 56" fill="none" stroke="#5b70a0" stroke-width="1.6" opacity=".7"/>
  <path d="M147 72Q200 58 253 72V94Q200 82 147 94Z" fill="#0f1830" stroke="#0a1020" stroke-width="2"/>
  <path d="M148 91Q200 78 252 91Q254 104 240 110Q200 96 160 110Q146 104 148 91Z" fill="#10131c" stroke="#05070c" stroke-width="2"/><path d="M160 98Q200 86 240 98" fill="none" stroke="#fff" stroke-width="2" opacity=".3"/>
  <circle cx="152" cy="88" r="2.5" fill="#d7dce5"/><circle cx="248" cy="88" r="2.5" fill="#d7dce5"/>${star(200, 58, 15, '#e8edf5', '#34466e')}</g>`
function star(x, y, r, fill, line) {
  const points = Array.from({ length: 16 }, (_, i) => { const a = Math.PI * i / 8 - Math.PI / 2, q = r * (i % 2 ? .48 : i % 4 ? .72 : 1); return `${x + q * Math.cos(a)},${y + q * Math.sin(a)}` }).join(' ')
  return `<polygon points="${points}" fill="${fill}" stroke="${line}" stroke-width="${r / 12}"/><circle cx="${x}" cy="${y}" r="${r * .34}" fill="${line}"/><text x="${x}" y="${y + r * .17}" font-family="DejaVu Sans" font-weight="bold" font-size="${r * .5}" fill="${fill}" text-anchor="middle">מ</text>`
}
const patch = `<path d="M30 3Q44 10 57 8C60 34 54 56 30 69C6 56 0 34 3 8Q16 10 30 3Z" fill="#18233f" stroke="#0b1120" stroke-width="1.5"/><path d="M30 7Q43 13 53.5 12C55.5 35 50 53 30 64.500C10 53 4.5 35 6.5 12Q17 13 30 7Z" fill="none" stroke="#e8edf5" stroke-width="1.8"/>
  <text x="30" y="20" font-family="DejaVu Sans" font-weight="bold" font-size="6.2" fill="#fff" text-anchor="middle">משטרת ישראל</text><path d="M19 23H41V36H19Z" fill="#fff"/><path d="M19 25H41M19 34H41" stroke="#2b63b8" stroke-width="2"/><path d="M30 26.800L32.4 31H27.600ZM30 32.200L27.6 28H32.400Z" fill="none" stroke="#2b63b8" stroke-width=".7"/>${star(30, 48, 10, '#e8edf5', '#18233f')}`
const plate = `<defs><linearGradient id="m" y1="0" x2="0" y2="1"><stop stop-color="#fbfcfe"/><stop offset=".5" stop-color="#ccd3dd"/><stop offset="1" stop-color="#98a3b3"/></linearGradient></defs><rect x="2" y="4" width="84" height="18" rx="3" fill="url(#m)" stroke="#5c6778" stroke-width="1.5"/><circle cx="86" cy="13" r="12" fill="url(#m)" stroke="#5c6778" stroke-width="1.5"/>${star(86, 13, 9, '#fff', '#3e5077')}<text x="38" y="16.6" font-family="DejaVu Sans" font-weight="bold" font-size="8.6" fill="#1d2a45" text-anchor="middle">ישראל ישראלי</text>`

const BERETS = {
  golani: ['#6d4527'], givati: ['#5b2f86'], nahal: ['#6fae3a'], paratroopers: ['#a01f2b'], kfir: ['#6d7a45', ['#4b5a2f', '#7a5a35']],
  border_defense: ['#c9ac78', ['#a88653', '#8a7650']], armor: ['#26262a'], engineering: ['#a9afb6'], artillery: ['#1fa3a6'], signals: ['#3f93c4'],
  military_police: ['#2553ae'], navy: ['#1a2748'], air_force: ['#59616c'], intelligence: ['#1f5a37'], home_front: ['#ea7420'],
  general: ['#5f6440']
}

const { insignia, spots } = JSON.parse(readFileSync(new URL('insignia.json', import.meta.url)))
const png = async image => `data:image/png;base64,${(await sharp(image).png().toBuffer()).toString('base64')}`
/** Draws [inner], whose own size is [w, h], in the middle of a place on the uniform. */
const at = ([x, y, width, height, turn], [w, h], inner) =>
  `<g transform="translate(${x} ${y}) rotate(${turn}) translate(${-width / 2} ${-height / 2}) scale(${width / w} ${height / h})">${inner}</g>`
const box = ([x, y, w, h]) => `${x - w / 2} ${y - h / 2} ${w} ${h}`

for (const [name, cloth] of Object.entries(cloths)) for (const [i, person] of people.entries())
  await save(sharp(svg(body(person, cloth) + face(person))), `figure_${name}_${i}`)
await save(sharp(svg(cap, box(spots.cap[0]), 364, 224)), 'uniform_police_cap')
await save(sharp(svg(patch, '0 0 60 72', 240, 288)), 'uniform_police_patch')
await save(sharp(svg(plate, '0 0 100 26', 400, 104)), 'uniform_police_name')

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
/** Keeps a round part of the picture, without the written name of the unit. A plate of its own color can fill the circle. */
async function disc(mark, [x, y, r], fill = 'none') {
  const { width, height } = await sharp(mark).metadata()
  const radius = Math.round(r * width), size = radius * 2
  const left = Math.round(x * width) - radius, top = Math.round(y * height) - radius
  const inside = { left: Math.max(0, left), top: Math.max(0, top) }
  const part = await sharp(mark).extract({ ...inside, width: Math.min(width, left + size) - inside.left, height: Math.min(height, top + size) - inside.top }).toBuffer()
  const circle = (fill, extra = '') => Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}"><circle cx="${radius}" cy="${radius}" r="${radius * .975}" fill="${fill}" ${extra}/></svg>`)
  const round = await sharp(circle(fill)).composite([{ input: part, left: inside.left - left, top: inside.top - top }]).png().toBuffer()
  const clipped = await sharp(round).composite([{ input: circle('#fff'), blend: 'dest-in' }]).png().toBuffer()
  if (fill === 'none') return clipped
  return sharp(clipped).composite([{ input: circle('none', `stroke="#4b4637" stroke-width="${radius * .05}"`) }]).png().toBuffer()
}
/** Leaves only what is inside a polygon, given in parts of the width and the height. */
async function keep(mark, points) {
  const { width, height } = await sharp(mark).metadata()
  const shape = points.map(([x, y]) => `${x * width},${y * height}`).join(' ')
  const mask = Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><polygon points="${shape}"/></svg>`)
  return sharp(mark).composite([{ input: mask, blend: 'dest-in' }]).png().toBuffer()
}

const source = process.argv[2]
if (!source) process.exit()
await save(sharp(svg(beret(BERETS.general), box(spots.beret[0]), 364, 229)), 'insignia_beret_general')
for (const { art, file, beret: color, tag: hangs, cut: tolerance = 0, inside, light, round, plate: fill } of insignia) {
  const path = `${source}/${file}`
  if (!existsSync(path)) { console.log('missing', file); continue }
  let mark = await cut(path, tolerance)
  if (inside) mark = await keep(mark, inside)
  if (light) mark = await sharp(mark).modulate({ brightness: light }).png().toBuffer()
  if (round) mark = await disc(mark, round, fill)
  // The badge stands over the left eye.
  if (color) await save(sharp(svg(beret(BERETS[color]) + image(await png(mark), 209, 44, 38, 36), box(spots.beret[0]), 364, 229)), art)
  else if (hangs === 'whole') await save(sharp(mark).resize(145, 320, { fit: 'fill' }), art)
  else if (hangs) await save(sharp(svg(tag(await png(mark)), '0 0 50 110', 145, 320)), art)
  else await save(sharp(mark).resize(SIZE - 8, SIZE - 8, { fit: 'contain', background: '#00000000' }).extend({ top: 4, bottom: 4, left: 4, right: 4, background: '#00000000' }), art)
}
// The study section and the home cards show the whole uniform.
const own = name => png(`${destination}${name}.webp`)
const wear = async (spot, name) => (await Promise.all(spots[spot].map(async place => at(place, place.slice(2, 4), image(await own(name), 0, 0, place[2], place[3]))))).join('')
const dressed = {
  idf: body(people[0], cloths.olive) + face(people[0]) + await wear('beret', 'insignia_beret_golani') + await wear('rank', 'rank_idf_officers_2')
    + await wear('tag', 'insignia_brigade_golani') + await wear('pin', 'insignia_pin_golani'),
  carried: body(people[2], cloths.olive) + face(people[2]) + folded(BERETS.paratroopers, cloths.olive, await png(`${source}/IDF_Infantry_Corps_Hat_Badge.png`)) + await wear('tag', 'insignia_brigade_paratroopers'),
  police: body(people[1], cloths.police) + face(people[1]) + await wear('cap', 'uniform_police_cap') + await wear('rank', 'rank_police_officers_2')
    + await wear('patch', 'uniform_police_patch') + await wear('unit', 'insignia_police_bombs') + await wear('name', 'uniform_police_name')
}
for (const [name, drawing] of Object.entries(dressed)) await save(sharp(svg(drawing)), `uniform_${name}_dressed`)
await save(sharp(svg(dressed.idf, '6 12 388 388', 384, 384)), 'logo_idf_units')
await save(sharp(svg(dressed.police, '6 12 388 388', 384, 384)), 'logo_police_units')
