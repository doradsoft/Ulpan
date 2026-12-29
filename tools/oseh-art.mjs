// Draws the pictures of עושה שלום. Run at the repo root with the Sharp install of web/ (bun install) or of ios/.build.
// The boards place the pictures by the numbers of the OSEH_SHALOM lesson in spec.md. Keep them in sync.
import { createRequire } from 'node:module'
import { existsSync } from 'node:fs'

const require = createRequire(import.meta.url)
const sharp = require(existsSync('ios/.build/node_modules/sharp') ? '../ios/.build/node_modules/sharp' : '../web/node_modules/sharp')
const ASSETS = 'android/app/src/main/assets/'
const SKIN = '#f2c17d', SHADE = '#d9a05b', HAIR = '#5b3a21', KIPPAH = '#2f4f8a', SHIRT = '#fdfdfb', FOLD = '#cfdbe4', BELT = '#25354f',
  TROUSERS = '#33466a', SHOE = '#3b3b46', GOLD = '#ffc23c', INK = '#25414c', TEAL = '#16786b'

const fringe = [[100, 388], [200, 388]].map(([x, y]) => [-6, -2, 2, 6].map(d =>
  `<path d="M${x} ${y - 34}q${d * .4} 16 ${d} 38" stroke="#fff" stroke-width="3" fill="none"/>`).join('')).join('')
const hips = `<path d="M94 330H206V372Q206 392 186 392H114Q94 392 94 372Z" fill="${TROUSERS}"/>`
const arm = (side, d) => `<g transform="${side < 0 ? '' : 'translate(300) scale(-1 1)'}">${d}</g>`
const both = d => arm(-1, d) + arm(1, d)

// Standing. The arms are bent and the hands rest together on the chest.
const back = `${both(`<path d="M96 186Q58 214 70 268Q76 290 104 282" stroke="${SHIRT}" stroke-width="36" fill="none" stroke-linecap="round"/>
    <path d="M78 200Q50 232 62 278" stroke="${FOLD}" stroke-width="5" fill="none" stroke-linecap="round"/>`)}${hips}
  <path d="M86 196Q88 164 126 162H174Q212 164 214 196L208 346H92Z" fill="${SHIRT}"/><path d="M150 172V340" stroke="${FOLD}" stroke-width="4"/>
  <path d="M92 344H208" stroke="${BELT}" stroke-width="12"/>${fringe}
  <rect x="134" y="134" width="32" height="38" rx="8" fill="${SHADE}"/><path d="M118 168Q150 184 182 168" stroke="${FOLD}" stroke-width="9" fill="none"/>
  <circle cx="86" cy="92" r="13" fill="${SKIN}"/><circle cx="214" cy="92" r="13" fill="${SKIN}"/>
  <path d="M88 84Q88 20 150 20Q212 20 212 84Q212 146 150 148Q88 146 88 84Z" fill="${HAIR}"/>
  <path d="M106 56Q112 14 150 14Q188 14 194 56Q150 76 106 56Z" fill="${KIPPAH}"/><path d="M108 58Q150 78 192 58" stroke="#7fa0d8" stroke-width="4" fill="none"/>`
// Bent forward, away from us: the back is near and the head is low behind it.
const backBow = `<circle cx="90" cy="150" r="12" fill="${SKIN}"/><circle cx="210" cy="150" r="12" fill="${SKIN}"/>
  <path d="M92 142Q92 84 150 84Q208 84 208 142Q208 200 150 200Q92 200 92 142Z" fill="${HAIR}"/>
  <path d="M112 100Q122 78 150 78Q178 78 188 100Q150 116 112 100Z" fill="${KIPPAH}"/>
  ${both(`<path d="M94 226Q56 244 70 292Q78 312 104 306" stroke="${SHIRT}" stroke-width="38" fill="none" stroke-linecap="round"/>
    <path d="M76 238Q48 264 62 302" stroke="${FOLD}" stroke-width="5" fill="none" stroke-linecap="round"/>`)}${hips}
  <path d="M80 232Q82 184 128 180H172Q218 184 220 232L208 350H92Z" fill="${SHIRT}"/><path d="M150 192V340" stroke="${FOLD}" stroke-width="4"/>
  <path d="M112 186Q150 206 188 186" stroke="${FOLD}" stroke-width="9" fill="none"/><path d="M92 346H208" stroke="${BELT}" stroke-width="10"/>${fringe}`
const hands = y => `<ellipse cx="138" cy="${y}" rx="24" ry="16" transform="rotate(-16 138 ${y})" fill="${SKIN}"/>
  <ellipse cx="162" cy="${y - 3}" rx="24" ry="16" transform="rotate(16 162 ${y - 3})" fill="${SKIN}" stroke="${SHADE}" stroke-width="3"/>`
const sleeves = y => both(`<path d="M98 ${y - 58}Q60 ${y - 30} 78 ${y + 12}Q92 ${y + 26} 122 ${y + 4}" stroke="${FOLD}" stroke-width="40" fill="none" stroke-linecap="round"/>
  <path d="M98 ${y - 58}Q60 ${y - 30} 78 ${y + 12}Q92 ${y + 26} 122 ${y + 4}" stroke="${SHIRT}" stroke-width="34" fill="none" stroke-linecap="round"/>`)
const front = `${hips}<path d="M86 196Q88 164 126 162H174Q212 164 214 196L208 346H92Z" fill="${SHIRT}"/>
  <path d="M150 172V340" stroke="${FOLD}" stroke-width="4"/><path d="M92 344H208" stroke="${BELT}" stroke-width="12"/><rect x="138" y="336" width="24" height="16" rx="3" fill="${GOLD}"/>${fringe}
  ${sleeves(256)}${hands(258)}
  <rect x="134" y="134" width="32" height="34" rx="8" fill="${SHADE}"/><path d="M122 164L150 184L178 164" stroke="${FOLD}" stroke-width="8" fill="none"/>
  <circle cx="86" cy="92" r="13" fill="${SKIN}"/><circle cx="214" cy="92" r="13" fill="${SKIN}"/>
  <path d="M106 50Q112 12 150 12Q188 12 194 50Z" fill="${KIPPAH}"/><circle cx="150" cy="88" r="62" fill="${SKIN}"/>
  <path d="M88 92Q82 26 150 24Q218 26 212 92L204 96Q206 62 184 56Q150 44 116 56Q94 62 96 96Z" fill="${HAIR}"/>
  <path d="M110 40Q124 16 150 16Q176 16 190 40Q150 26 110 40Z" fill="${KIPPAH}"/>
  <path d="M114 94q11 9 22 0M164 94q11 9 22 0" stroke="${INK}" stroke-width="5" fill="none" stroke-linecap="round"/>
  <circle cx="110" cy="112" r="10" fill="#f0a27c" opacity=".7"/><circle cx="190" cy="112" r="10" fill="#f0a27c" opacity=".7"/>
  <path d="M132 120Q150 134 168 120" stroke="#8c3b2a" stroke-width="5" fill="none" stroke-linecap="round"/>`
// Bent toward us: mostly the top of the head is seen.
const frontBow = `${hips}<path d="M80 232Q82 184 128 180H172Q218 184 220 232L208 350H92Z" fill="${SHIRT}"/>
  <path d="M92 346H208" stroke="${BELT}" stroke-width="10"/>${fringe}${sleeves(296)}${hands(300)}
  <circle cx="84" cy="210" r="13" fill="${SKIN}"/><circle cx="216" cy="210" r="13" fill="${SKIN}"/>
  <circle cx="150" cy="200" r="64" fill="${SKIN}"/><path d="M84 208Q80 126 150 124Q220 126 216 208Q212 222 204 222Q196 208 150 206Q104 208 96 222Q88 222 84 208Z" fill="${HAIR}"/>
  <path d="M108 164Q108 130 150 130Q192 130 192 164Q192 188 150 190Q108 188 108 164Z" fill="${KIPPAH}"/><path d="M114 170Q124 184 150 184Q176 184 186 170" stroke="#7fa0d8" stroke-width="4" fill="none"/>
  <path d="M120 232q9 6 18 0M162 232q9 6 18 0" stroke="${INK}" stroke-width="5" fill="none" stroke-linecap="round"/>
  <path d="M140 250Q150 255 160 250" stroke="#8c3b2a" stroke-width="4" fill="none" stroke-linecap="round"/>`

// The left shoe. The boards mirror it for the right one.
const shoeBack = `<path d="M18 78Q10 24 40 12Q60 6 78 14Q100 26 92 78Z" fill="${SHOE}"/><path d="M38 78V32Q55 22 72 32V78" fill="#54545f"/>
  <path d="M14 74H96V84Q96 92 88 92H22Q14 92 14 84Z" fill="#22222a"/>`
const shoeFront = `<path d="M20 60Q22 14 55 12Q88 14 90 60Q98 92 55 92Q12 92 20 60Z" fill="${SHOE}"/><path d="M36 30L74 40M74 30L36 40M34 46L76 54M76 46L34 54" stroke="#d9dde2" stroke-width="4" stroke-linecap="round"/>
  <path d="M15 70Q18 96 55 96Q92 96 95 70Q86 84 55 84Q24 84 15 70Z" fill="#22222a"/>`
// The print of the left foot, with the toes up.
const print = (fill, line) => `<path d="M34 8Q64 -2 78 24Q90 50 76 70Q70 80 34 76Q18 70 16 46Q16 16 34 8Z" fill="${fill}" stroke="${line}" stroke-width="5"/>
  <path d="M34 88Q56 94 72 90Q78 122 52 124Q28 122 34 88Z" fill="${fill}" stroke="${line}" stroke-width="5"/>`

const floor = `<rect y="430" width="900" height="570" fill="#ead2a8"/>${Array.from({length: 7}, (_, i) => `<path d="M0 ${430 + i * i * 9 + i * 30}H900" stroke="#d6b682" stroke-width="4"/>`).join('')}
  ${Array.from({length: 11}, (_, i) => `<path d="M${450 + (i - 5) * 90} 430L${450 + (i - 5) * 190} 1000" stroke="#d6b682" stroke-width="4"/>`).join('')}<rect y="418" width="900" height="16" fill="#b98a55"/>`
const wall = `<rect width="900" height="430" fill="#f6ecd8"/><rect y="330" width="900" height="92" fill="#e9d8b8"/>`
const pane = x => `<path d="M${x} 300V150Q${x} 80 ${x + 60} 80Q${x + 120} 80 ${x + 120} 150V300Z" fill="#bfe3f4" stroke="#c7a266" stroke-width="12"/><path d="M${x + 60} 80V300M${x} 190H${x + 120}" stroke="#c7a266" stroke-width="7"/>`
// The boy faces the ark.
const hall = wall + pane(60) + pane(720) + `<path d="M262 430V150Q262 40 450 26Q638 40 638 150V430Z" fill="#a8703c"/><path d="M300 430V170Q300 84 450 74Q600 84 600 170V430Z" fill="#7c2740"/>
  ${[330, 372, 414, 486, 528, 570].map(x => `<path d="M${x} 104V424" stroke="#96364f" stroke-width="9"/>`).join('')}<path d="M450 78V430" stroke="#5e1a30" stroke-width="6"/>
  <path d="M300 414H600" stroke="${GOLD}" stroke-width="12" stroke-dasharray="6 6"/>
  <path d="M414 226V178Q414 158 432 158Q450 158 450 178Q450 158 468 158Q486 158 486 178V226Z" fill="${GOLD}"/><path d="M450 176V226" stroke="#a8703c" stroke-width="4"/>
  <path d="M230 430V414H670V430Z" fill="#8a5a2e"/>` + floor
// What is behind him: the door and the books.
const shelf = x => `<rect x="${x}" y="110" width="180" height="312" rx="8" fill="#8a5a2e"/>${[0, 1, 2].map(r => `<rect x="${x + 14}" y="${124 + r * 98}" width="152" height="84" fill="#5f3b1c"/>` +
  Array.from({length: 7}, (_, i) => `<rect x="${x + 18 + i * 21}" y="${134 + r * 98 + (i * 7 + r * 5) % 13}" width="18" height="${74 - (i * 7 + r * 5) % 13}" rx="2" fill="${['#2f4f8a', '#7c2740', '#3f7d5b', '#b4703f', '#54408a'][(i * 2 + r) % 5]}"/>`).join('')).join('')}`
const rear = wall + shelf(50) + shelf(670) + `<path d="M330 430V140Q330 60 450 60Q570 60 570 140V430Z" fill="#c7a266"/><path d="M350 430V148Q350 80 450 80Q550 80 550 148V430Z" fill="#9c6236"/>
  <path d="M450 80V430" stroke="#6f4122" stroke-width="6"/><circle cx="432" cy="270" r="9" fill="${GOLD}"/><circle cx="468" cy="270" r="9" fill="${GOLD}"/>` + floor

const put = (body, x, y, s = 1, flip = false, more = '') => `<g transform="translate(${x} ${y}) scale(${flip ? -s : s} ${s}) ${more}">${body}</g>`
const badge = (n, x, y) => `<circle cx="${x}" cy="${y}" r="22" fill="${TEAL}"/><text x="${x}" y="${y + 10}" font-family="DejaVu Sans" font-weight="700" font-size="28" fill="#fff" text-anchor="middle">${n}</text>`
const prints = (list, from) => list.map(([foot, y, n]) => put(print(from ? '#fff8e8' : '#fff1c9', from ? '#c9b48e' : '#c98d1e'), foot === 'R' ? 312 : 88, y, .9, foot === 'R') + (n ? badge(n, foot === 'R' ? 348 : 52, y + 58) : '')).join('')
const card = body => `<rect width="400" height="560" rx="28" fill="#ead2a8"/>${body}`
// The feet of the opening of the lesson, in units of one foot. The tiny step of the right foot is a quarter.
const steps = card(prints([['L', 20], ['R', 20]], true) + prints([['R', 62, 1], ['L', 180, 2], ['R', 340, 3], ['L', 340, 4]].map(([f, y, n]) => [f, y + (f === 'R' && n === 1 ? 40 : 0), n]), false))
const arrow = (d, tip) => `<path d="${d}" stroke="${TEAL}" stroke-width="12" fill="none" stroke-linecap="round"/><path d="${tip}" fill="${TEAL}"/>`
const lean = (deg, number, extra) => `<g transform="translate(20 30)"><g transform="rotate(${deg} 150 385)">${backBow}</g></g>` + badge(number, 40, 40) + extra
const bows = {
  study_oseh_left: lean(-17, 1, arrow('M150 70Q90 60 50 110', 'M30 134L36 92L70 112Z')),
  study_oseh_right: lean(17, 2, arrow('M190 70Q250 60 290 110', 'M310 134L304 92L270 112Z')),
  study_oseh_middle: lean(0, 3, arrow('M170 90V44', 'M170 14L148 48H192Z')),
}

const draw = async (file, w, h, body, scale = 1) => {
  const out = await sharp(Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${w * scale}" height="${h * scale}" viewBox="0 0 ${w} ${h}">${body}</svg>`)).webp({quality: 86, alphaQuality: 92, effort: 6}).toFile(ASSETS + file + '.webp')
  console.log(file, out.width, out.height, out.size)
}
const object = (name, ...rest) => draw('objects/object_oseh_' + name, ...rest)
await object('hall', 900, 1000, hall)
await object('rear', 900, 1000, rear)
await object('back', 300, 400, back, 1.5)
await object('back_bow', 300, 400, backBow, 1.5)
await object('front', 300, 400, front, 1.5)
await object('front_bow', 300, 400, frontBow, 1.5)
await object('shoe_back', 110, 100, shoeBack, 1.5)
await object('shoe_front', 110, 100, shoeFront, 1.5)
await object('print', 100, 130, print('#fff8e8', '#9b7a45'), 1.5)
await object('print_next', 100, 130, print(GOLD, '#a86a00'), 1.5)
await draw('study/study_oseh_steps', 400, 560, steps)
for (const [name, body] of Object.entries(bows)) await draw('study/' + name, 340, 440, body)
