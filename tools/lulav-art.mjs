// Draws the pictures of נענוע ארבעת המינים. Run at the repo root with the Sharp install of web/ (bun install) or of ios/.build.
// The boards place the pictures by the numbers of the LULAV lesson in spec.md. Keep them in sync.
import { createRequire } from 'node:module'
import { existsSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'

// Only the bundled fonts, so that every machine draws the same letters.
const temp = mkdtempSync(join(tmpdir(), 'lulav-'))
writeFileSync(join(temp, 'fonts.conf'), `<?xml version="1.0"?><!DOCTYPE fontconfig SYSTEM "fonts.dtd"><fontconfig>
  <dir>${resolve('android/app/src/main/res/font')}</dir><cachedir>${temp}</cachedir></fontconfig>`)
process.env.FONTCONFIG_FILE = join(temp, 'fonts.conf')
const require = createRequire(import.meta.url)
const sharp = require(existsSync('ios/.build/node_modules/sharp') ? '../ios/.build/node_modules/sharp' : '../web/node_modules/sharp')
const ASSETS = 'android/app/src/main/assets/'
const SKIN = '#f2c17d', SHADE = '#d9a05b', HAIR = '#5b3a21', KIPPAH = '#2f4f8a', SHIRT = '#fdfdfb', FOLD = '#cfdbe4', BELT = '#25354f',
  TROUSERS = '#33466a', SHOE = '#3b3b46', GOLD = '#ffc23c', INK = '#25414c', TEAL = '#16786b', WOOD = '#a8703c'

// The room is seen from its south-west corner. North is up and left on the screen, east is up and right.
// Every direction on the floor rises or falls by 26 for 45, so the six ways of the lulav are 60 degrees apart.
const floor = (light, line) => `<path d="M450 430L900 690V1000H0V690Z" fill="${light}"/>` +
  [1, 2, 3, 4, 5, 6, 7, 8, 9].map(i => `<path d="M${450 + i * 90} ${430 + i * 52}L${i * 90 - 450} ${430 + i * 52 + 520}M${450 - i * 90} ${430 + i * 52}L${1350 - i * 90} ${430 + i * 52 + 520}" stroke="${line}" stroke-width="4"/>`).join('')
/** Things on a wall are drawn flat, 450 wide and with the floor at 430, and lean with it. */
const north = d => `<g transform="matrix(1 -.5778 0 1 0 260)">${d}</g>`
const east = d => `<g transform="matrix(1 .5778 0 1 450 0)">${d}</g>`
const pane = (x, y, w, h) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="10" fill="#bfe3f4" stroke="#c7a266" stroke-width="12"/><path d="M${x + w / 2} ${y}V${y + h}M${x} ${y + h / 2}H${x + w}" stroke="#c7a266" stroke-width="7"/>`

const cloth = (fill, fold) => `<rect y="-300" width="450" height="730" fill="${fill}"/>` +
  [30, 90, 150, 210, 270, 330, 390, 440].map(x => `<path d="M${x} -300V430" stroke="${fold}" stroke-width="14"/>`).join('') + `<path d="M0 418H450" stroke="${WOOD}" stroke-width="24"/>`
const fruit = (x, y, long, d) => `<path d="M${x} -300V${y + long}" stroke="#8d6a3c" stroke-width="4"/><g transform="translate(${x} ${y + long})">${d}</g>`
const pomegranate = `<circle cy="24" r="27" fill="#c8393f"/><path d="M-12-2L-9-15 0-6 9-15 12-2Z" fill="#a32a34"/>`
const grapes = [[-18, 8], [0, 6], [18, 8], [-9, 24], [9, 24], [0, 40]].map(([x, y]) => `<circle cx="${x}" cy="${y}" r="12" fill="#75459a"/>`).join('')
const gourd = `<path d="M-8 0Q-24 20-20 44Q0 66 20 44Q24 20 8 0Z" fill="#e79a34"/>`
const branch = (x, y, turn) => `<g transform="translate(${x} ${y}) rotate(${turn})"><path d="M0 0H190" stroke="#4a7a33" stroke-width="7"/>${Array.from({length: 11}, (_, i) =>
  `<path d="M${8 + i * 17} 0q16-34 34-38q-4 26-34 38q16 34 34 38q-4-26-34-38" fill="${i % 2 ? '#5c9440' : '#6fa84c'}"/>`).join('')}</g>`
const covering = Array.from({length: 7}, (_, i) => branch(-20 + i * 140, 26 + (i % 2) * 14, i % 2 ? 8 : -6)).join('') +
  Array.from({length: 6}, (_, i) => branch(60 + i * 150, 4, i % 2 ? -5 : 9)).join('')
const sukkah = `<rect width="900" height="1000" fill="#cfe7f3"/>` +
  north(cloth('#f7e6c4', '#efd9ae') + pane(150, 120, 150, 150)) + east(cloth('#fbeccd', '#f3dfb8') +
    `<rect x="120" y="70" width="230" height="170" rx="12" fill="#fff8e8" stroke="${WOOD}" stroke-width="10"/><path d="M160 210V150Q160 110 190 110Q220 110 220 150V210M250 210V150Q250 110 280 110Q310 110 310 150V210" fill="#e9c98b" stroke="#c98d4e" stroke-width="6"/><path d="M140 212H330" stroke="#c98d4e" stroke-width="8"/>`) +
  `<path d="M450 0V430" stroke="${WOOD}" stroke-width="16"/>` + floor('#dcc08d', '#cbab72') +
  fruit(120, 0, 130, pomegranate) + fruit(255, 0, 90, grapes) + fruit(640, 0, 96, gourd) + fruit(790, 0, 150, pomegranate) + covering
const shelf = `<rect x="110" y="110" width="230" height="312" rx="8" fill="#8a5a2e"/>${[0, 1, 2].map(r => `<rect x="124" y="${124 + r * 98}" width="202" height="84" fill="#5f3b1c"/>` +
  Array.from({length: 9}, (_, i) => `<rect x="${130 + i * 21}" y="${134 + r * 98 + (i * 7 + r * 5) % 13}" width="18" height="${74 - (i * 7 + r * 5) % 13}" rx="2" fill="${['#2f4f8a', '#7c2740', '#3f7d5b', '#b4703f', '#54408a'][(i * 2 + r) % 5]}"/>`).join('')).join('')}`
const plaster = `<rect y="-300" width="450" height="730" fill="#f6ecd8"/><rect y="330" width="450" height="92" fill="#e9d8b8"/><path d="M0 422H450" stroke="#b98a55" stroke-width="16"/>`
const ark = `<path d="M84 430V60Q84-40 225-54Q366-40 366 60V430Z" fill="${WOOD}"/><path d="M116 430V80Q116 0 225-10Q334 0 334 80V430Z" fill="#7c2740"/>
  ${[142, 176, 274, 308].map(x => `<path d="M${x} 20V424" stroke="#96364f" stroke-width="9"/>`).join('')}<path d="M225-6V430" stroke="#5e1a30" stroke-width="6"/><path d="M116 412H334" stroke="${GOLD}" stroke-width="12" stroke-dasharray="6 6"/>
  <path d="M190 150V102Q190 82 207 82Q225 82 225 102Q225 82 243 82Q260 82 260 102V150Z" fill="${GOLD}"/>`
const shul = north(plaster + shelf) + east(plaster + ark) + floor('#ead2a8', '#d6b682')

// He faces east, away from us and to the right. The boards draw the arms. 300 by 460.
const boy = `<path d="M116 300L112 424H146L152 330L164 418H198L192 300Z" fill="${TROUSERS}"/>
  <path d="M108 420H148Q150 446 142 448H104Q98 436 108 420Z" fill="${SHOE}"/><path d="M160 414H198Q222 420 222 438Q220 444 212 444H160Z" fill="${SHOE}"/>
  <path d="M98 190Q100 156 140 152H168Q204 154 206 190L202 312H104Z" fill="${SHIRT}"/><path d="M104 216Q98 262 106 308" stroke="${FOLD}" stroke-width="7" fill="none"/><path d="M103 310H203" stroke="${BELT}" stroke-width="12"/>
  ${[[118, 346], [184, 342]].map(([x, y]) => [-6, -2, 2, 6].map(d => `<path d="M${x} ${y - 30}q${d * .4} 16 ${d} 38" stroke="#fff" stroke-width="3" fill="none"/>`).join('')).join('')}
  <rect x="136" y="128" width="34" height="34" rx="8" fill="${SHADE}"/><path d="M122 158Q150 172 180 156" stroke="${FOLD}" stroke-width="9" fill="none"/>
  <path d="M94 84Q92 22 154 20Q216 22 216 76L222 92Q224 98 215 100Q214 142 160 144Q96 142 94 84Z" fill="${SKIN}"/>
  <path d="M94 86Q90 20 154 18Q200 18 211 50Q196 56 192 70L190 84Q182 74 172 80Q162 90 172 104Q178 110 182 108Q176 138 146 144Q96 138 94 86Z" fill="${HAIR}"/>
  <path d="M168 92q0-12 11-12t11 12q-2 14-11 14t-11-14Z" fill="${SKIN}" stroke="${SHADE}" stroke-width="3"/><path d="M203 82q5-5 9-1" stroke="${INK}" stroke-width="5" fill="none" stroke-linecap="round"/>
  <path d="M104 48Q118 8 160 12Q192 16 200 40Q156 66 104 48Z" fill="${KIPPAH}"/><path d="M106 50Q156 68 198 42" stroke="#7fa0d8" stroke-width="4" fill="none"/>`

// The species as they grow. The hands are at 120, 330 of 240 by 420. The myrtle is on his right and the willow on his left.
const leaf = (x, y, turn, long, wide, fill) => `<path transform="translate(${x} ${y}) rotate(${turn})" d="M0 0Q${wide}-${long * .45} 0-${long}Q-${wide}-${long * .45} 0 0Z" fill="${fill}"/>`
const myrtle = (x, turn) => `<g transform="translate(${x} 318) rotate(${turn})"><path d="M0 0V-172" stroke="#6d5a33" stroke-width="5"/>${Array.from({length: 11}, (_, i) =>
  leaf(0, -24 - i * 14, -48, 26, 11, '#2f7a3d') + leaf(0, -24 - i * 14, 48, 26, 11, '#37894a') + leaf(0, -24 - i * 14, 0, 24, 9, '#2a6c36')).join('')}</g>`
const willow = (x, turn) => `<g transform="translate(${x} 318) rotate(${turn})"><path d="M0 0V-150" stroke="#a2523e" stroke-width="5"/>${Array.from({length: 7}, (_, i) =>
  leaf(0, -22 - i * 19, -34, 46, 9, '#7fae4e') + leaf(0, -30 - i * 19, 34, 46, 9, '#8fbd5b')).join('')}</g>`
const palm = `<path d="M110 340L106 120Q112 40 120 8Q128 40 134 120L130 340Z" fill="#7da23a"/><path d="M120 10V340" stroke="#5a7d25" stroke-width="5"/>
  <path d="M113 340L110 130Q114 60 118 26M127 340L130 130Q126 60 122 26" stroke="#a7c45c" stroke-width="3" fill="none"/>`
const citron = `<path d="M70 300Q66 288 71 280H79Q84 288 80 300Q104 312 100 340Q94 368 75 368Q56 368 50 340Q46 312 70 300Z" fill="#f5cf3a"/><path d="M62 322Q56 340 64 354M84 318Q92 336 86 352" stroke="#d9ab1c" stroke-width="4" fill="none" stroke-linecap="round"/><rect x="70" y="272" width="10" height="10" rx="4" fill="#8a6b2a"/>`
const rings = [212, 300].map(y => `<path d="M105 ${y}H135" stroke="#c9b05a" stroke-width="9"/>`).join('')
const species = willow(112, -9) + willow(108, -17) + myrtle(126, 6) + myrtle(130, 13) + myrtle(134, 20) + palm + rings
const bundle = `${species}<path d="M100 318H142L138 366H104Z" fill="#c9b05a"/><path d="M104 332H140M104 348H139" stroke="#a88d3a" stroke-width="4"/>${citron}
  <path d="M44 336Q42 372 74 378Q98 376 102 352L88 344Q80 356 66 352Q56 346 56 334Z" fill="${SKIN}" stroke="${SHADE}" stroke-width="3"/>
  <path d="M100 326Q124 314 148 326Q156 344 146 360Q122 370 102 358Q94 342 100 326Z" fill="${SKIN}" stroke="${SHADE}" stroke-width="3"/><path d="M108 337H146M107 348H146" stroke="${SHADE}" stroke-width="3"/>`

// The lesson: the six ways with their order.
const ways = {east: [150, -87], south: [150, 87], west: [-150, 87], north: [-150, -87], up: [0, -174], down: [0, 174]}
const names = {east: 'מזרח', south: 'דרום', west: 'מערב', north: 'צפון', up: 'למעלה', down: 'למטה'}
const text = (value, x, y, size, fill) => `<text x="${x}" y="${y}" font-family="Al Heperek Font UI, DejaVu Sans" font-weight="700" font-size="${size}" fill="${fill}" text-anchor="middle">${value}</text>`
const order = list => `<path d="M260 100L480 227L260 354L40 227Z" fill="#ead2a8" stroke="#cbab72" stroke-width="5"/>` + list.map((way, i) => {
  const [x, y] = ways[way], far = Math.hypot(x, y), at = r => `${260 + x / far * r} ${227 + y / far * r}`
  return `<path d="M${at(58)}L${at(122)}" stroke="${TEAL}" stroke-width="13" stroke-linecap="round"/>` +
    `<circle cx="${260 + x}" cy="${227 + y}" r="27" fill="${GOLD}" stroke="#a86a00" stroke-width="4"/>` + text(i + 1, 260 + x, 238 + y, 32, INK) +
    text(names[way], 260 + x + (x ? Math.sign(x) * 70 : 78), y ? 237 + y : 0, 30, INK)
}).join('') + `<g transform="translate(219 118) scale(.34)">${bundle}</g>`

const draw = async (file, w, h, body, scale = 1) => {
  const out = await sharp(Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${w * scale}" height="${h * scale}" viewBox="0 0 ${w} ${h}">${body}</svg>`)).webp({quality: 86, alphaQuality: 92, effort: 6}).toFile(ASSETS + file + '.webp')
  console.log(file, out.width, out.height, out.size)
}
await draw('objects/object_lulav_sukkah', 900, 1000, sukkah)
await draw('objects/object_lulav_shul', 900, 1000, shul)
await draw('objects/object_lulav_boy', 300, 460, boy, 1.5)
await draw('objects/object_lulav_bundle', 240, 420, bundle, 1.5)
await draw('study/study_lulav_species', 240, 380, species + `<path d="M100 318H142L138 366H104Z" fill="#c9b05a"/>` + citron)
await draw('study/study_lulav_ashkenaz', 560, 440, `<g transform="translate(20)">${order(['east', 'south', 'west', 'north', 'up', 'down'])}</g>`)
await draw('study/study_lulav_ari', 560, 440, `<g transform="translate(20)">${order(['south', 'north', 'east', 'up', 'down', 'west'])}</g>`)
