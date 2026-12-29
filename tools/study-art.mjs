// Draws the pictures of the study units that no game owns yet. Run at the repo root with the
// Sharp install of ios/.build (see ios/setup.sh). Pass names to draw only these.
import { createRequire } from 'node:module'
import { existsSync, mkdirSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'

const MAIN = 'android/app/src/main/'
const OUT = MAIN + 'assets/study/'
// Only the bundled fonts, so that every machine draws the same letters.
const temp = mkdtempSync(join(tmpdir(), 'study-'))
writeFileSync(join(temp, 'fonts.conf'), `<?xml version="1.0"?><!DOCTYPE fontconfig SYSTEM "fonts.dtd"><fontconfig>
  <dir>${resolve(MAIN + 'res/font')}</dir><cachedir>${temp}</cachedir></fontconfig>`)
process.env.FONTCONFIG_FILE = join(temp, 'fonts.conf')
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')

const HEBREW = 'Al Heperek Font UI'
// The pictures were laid out for smaller Hebrew letters and for a font with fraction signs.
const FRACTIONS = {'¼': '1/4', '⅓': '1/3', '½': '1/2', '¾': '3/4'}
const fit = (value, size) => /[א-ת]/.test(value) ? size * .9 : value in FRACTIONS ? size * .75 : size
const INK = '#25414c', TEAL = '#16786b', MINT = '#d8f3ed', GOLD = '#ffbc27', RED = '#d9473a', BLUE = '#2f7fd6',
  WOOD = '#c98d4e', PAPER = '#fff8e8', GREEN = '#3fa34d', PURPLE = '#8656c9', GREY = '#9aa8ad'

const at = (cx, cy, r, degrees) => {
  const a = degrees * Math.PI / 180
  return [cx + r * Math.sin(a), cy - r * Math.cos(a)].map(n => +n.toFixed(2))
}
const line = (x1, y1, x2, y2, color = INK, width = 5, more = '') =>
  `<path d="M${x1} ${y1}L${x2} ${y2}" stroke="${color}" stroke-width="${width}" fill="none" ${more}/>`
const path = (d, color = INK, width = 5, fill = 'none', more = '') =>
  `<path d="${d}" stroke="${color}" stroke-width="${width}" fill="${fill}" ${more}/>`
const rect = (x, y, w, h, fill, stroke = INK, width = 3, r = 6) =>
  `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}" stroke="${stroke}" stroke-width="${width}"/>`
const dot = (x, y, r, fill, stroke = 'none', width = 0) =>
  `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}" stroke="${stroke}" stroke-width="${width}"/>`
const text = (value, x, y, size = 34, color = INK, more = '') =>
  `<text x="${x}" y="${y}" font-family="${HEBREW}" font-weight="700" font-size="${fit(value, size)}" fill="${color}" text-anchor="middle" ${more}>${FRACTIONS[value] ?? value}</text>`
function arrow(x1, y1, x2, y2, color = TEAL, width = 6) {
  const a = Math.atan2(y2 - y1, x2 - x1), h = width * 2.6
  const wing = turn => `${(x2 - h * Math.cos(a + turn)).toFixed(1)} ${(y2 - h * Math.sin(a + turn)).toFixed(1)}`
  return line(x1, y1, x2, y2, color, width) + path(`M${wing(.6)}L${x2} ${y2}L${wing(-.6)}`, color, width)
}
/** An arc with an arrow head. Angles are clockwise from the top. */
function bend(cx, cy, r, from, to, color = TEAL, width = 6) {
  const [x1, y1] = at(cx, cy, r, from), [x2, y2] = at(cx, cy, r, to), way = to > from ? 1 : -1
  const back = at(cx, cy, r, to - way * width * 150 / r)
  const out = at(back[0], back[1], width * 1.6, to), into = at(back[0], back[1], -width * 1.6, to)
  return path(`M${x1} ${y1}A${r} ${r} 0 ${Math.abs(to - from) > 180 ? 1 : 0} ${way > 0 ? 1 : 0} ${x2} ${y2}`, color, width) +
    path(`M${out}L${x2} ${y2}L${into}`, color, width)
}
const slice = (cx, cy, r, from, to, fill, stroke = PAPER, width = 3) => {
  const [x1, y1] = at(cx, cy, r, from), [x2, y2] = at(cx, cy, r, to)
  return path(`M${cx} ${cy}L${x1} ${y1}A${r} ${r} 0 ${to - from > 180 ? 1 : 0} 1 ${x2} ${y2}Z`, stroke, width, fill)
}
const pie = (cx, cy, r, n, d) => dot(cx, cy, r + 6, '#fff', '#c9b48e', 3) + Array.from({length: d}, (_, i) =>
  slice(cx, cy, r, i * 360 / d, (i + 1) * 360 / d, i < n ? '#ff9d5c' : '#f5ead4', '#b8693a')).join('')
const fraction = (n, d, x, y, size = 34) => text(n, x, y - size * .28, size) +
  line(x - size * .5, y, x + size * .5, y, INK, 4) + text(d, x, y + size * .95, size)
const image = async (name, x, y, w, h = w, turn = 0, flip = false) => {
  const file = [MAIN + `res/drawable-nodpi/${name}.webp`, MAIN + `assets/objects/${name}.webp`,
    MAIN + `assets/organisms/${name}.webp`].find(existsSync)
  if (!file) throw new Error('No picture ' + name)
  const data = (await sharp(file).resize(Math.round(w * 2), Math.round(h * 2), {fit: 'contain', background: '#00000000'})
    .png().toBuffer()).toString('base64')
  return `<g transform="translate(${x + w / 2} ${y + h / 2}) rotate(${turn}) scale(${flip ? -1 : 1} 1)">
    <image x="${-w / 2}" y="${-h / 2}" width="${w}" height="${h}" href="data:image/png;base64,${data}"/></g>`
}
const dial = (cx, cy, r, minutes, {numbers = true, hands = true, extra = ''} = {}) => {
  const ticks = Array.from({length: 12}, (_, i) => line(...at(cx, cy, r * .9, i * 30), ...at(cx, cy, r * .98, i * 30), INK, 3)).join('')
  const digits = numbers ? Array.from({length: 12}, (_, i) => {
    const [x, y] = at(cx, cy, r * .74, (i + 1) * 30)
    return text(i + 1, x, y + r * .08, r * .22)
  }).join('') : ''
  return dot(cx, cy, r, '#fff', INK, 5) + extra + ticks + digits + (hands ?
    line(cx, cy, ...at(cx, cy, r * .48, minutes / 2), GREEN, r * .09) +
    line(cx, cy, ...at(cx, cy, r * .72, minutes * 6), '#f07f1e', r * .06) : '') + dot(cx, cy, r * .07, INK)
}
/** Rows of cells. A cell is a color, or null for an empty one. */
const cells = (rows, x, y, s, draw = () => '') => rows.map((row, r) => row.map((fill, c) =>
  rect(x + c * s, y + r * s, s, s, fill ?? '#fff', '#8a9aa0', 2, 0) + draw(r, c, x + (c + .5) * s, y + (r + .5) * s)).join('')).join('')

const pictures = {}
const add = (name, w, h, body) => { pictures[name] = {w, h, body} }

// Fractions
add('fraction', 480, 200, () => pie(120, 100, 84, 3, 4) + fraction(3, 4, 330, 100, 60) +
  arrow(445, 62, 375, 72, '#f07f1e') + arrow(445, 142, 375, 132))
add('denominator', 220, 200, () => pie(110, 100, 84, 0, 4) + [45, 135, 225, 315].map((a, i) => {
  const [x, y] = at(110, 100, 50, a); return text(i + 1, x, y + 12)}).join(''))
add('numerator', 220, 200, () => pie(110, 100, 84, 3, 4) + [45, 135, 225].map((a, i) => {
  const [x, y] = at(110, 100, 50, a); return text(i + 1, x, y + 12)}).join(''))
const compare = (a, b, sign) => () => pie(90, 85, 70, ...a) + pie(350, 85, 70, ...b) + text(sign, 220, 105, 60, TEAL) +
  fraction(...a, 90, 205, 28) + fraction(...b, 350, 205, 28)
add('same_denominator', 440, 240, compare([3, 5], [2, 5], '&gt;'))
add('same_numerator', 440, 240, compare([1, 3], [1, 5], '&gt;'))
add('equal_fractions', 440, 240, compare([1, 2], [2, 4], '='))
const thirds = async taken => {
  let all = ''
  for (let g = 0; g < 3; g++) {
    all += rect(10 + g * 160, 10, 145, 150, g < taken ? MINT : '#fff', g < taken ? TEAL : GREY, g < taken ? 5 : 3, 18)
    for (let i = 0; i < 4; i++) all += await image('color_red', 18 + g * 160 + (i % 2) * 64, 18 + (i >> 1) * 68, 64)
  }
  return all
}
add('basket_groups', 490, 170, () => thirds(0))
add('basket_taken', 490, 170, () => thirds(2))
add('one_sixth', 220, 200, () => pie(110, 100, 84, 1, 6))
add('build_fraction', 500, 200, () => pie(95, 100, 74, 1, 6) + arrow(190, 100, 235, 100) + pie(330, 100, 74, 5, 6) + fraction(5, 6, 455, 100, 44))

// Angles and triangles
const corner = (turn, color, label) => () => {
  const [x, y] = at(110, 165, 150, 90 - turn), [ax, ay] = at(110, 165, 50, 90 - turn)
  return (turn === 90 ? path('M110 129H146V165', color, 6) : path(`M160 165A50 50 0 0 0 ${ax} ${ay}`, color, 7)) +
    line(110, 165, 285, 165, INK, 7) + line(110, 165, x, y, INK, 7) + dot(110, 165, 7, INK) + text(label, 238, 118, 34, color)
}
add('angle_acute', 300, 190, corner(45, GREEN, '45°'))
add('angle_right', 300, 190, corner(90, BLUE, '90°'))
add('angle_obtuse', 300, 190, corner(125, RED, '125°'))
/** The two crossings share a slant. Sectors 0-3 and 4-7 run clockwise from the right end of each parallel. */
const crossing = (...pairs) => () => {
  const tops = [[262, 62], [218, 158]], lean = 65
  const edges = [0, 180 - lean, 180, 360 - lean, 360].map(a => a + 90)
  let all = ''
  pairs.forEach(([sector, color]) => {
    const [x, y] = tops[sector >> 2], i = sector % 4
    all += slice(x, y, 38, edges[i], edges[i + 1], color, '#fff', 2)
  })
  return all + line(60, 62, 420, 62) + line(60, 158, 420, 158) + line(290, 2, 190, 218, TEAL, 5)
}
add('parallel_angles', 480, 220, crossing([0, '#ffc766'], [2, '#ffc766'], [4, '#8fd6c6'], [6, '#8fd6c6']))
add('vertical_angles', 480, 220, crossing([0, '#ffb347'], [2, '#ffb347']))
add('corresponding_angles', 480, 220, crossing([0, '#ffb347'], [4, '#ffb347']))
add('alternate_angles', 480, 220, crossing([0, '#ffb347'], [6, '#ffb347']))
add('same_side_angles', 480, 220, crossing([0, '#ffb347'], [7, '#8fc7f5']))
const tick = (a, b, n, color = RED) => {
  const mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2, l = Math.hypot(b[0] - a[0], b[1] - a[1])
  const ux = (b[0] - a[0]) / l, uy = (b[1] - a[1]) / l
  return Array.from({length: n}, (_, i) => {
    const s = (i - (n - 1) / 2) * 9, x = mx + ux * s, y = my + uy * s
    return line(+(x - uy * 11).toFixed(1), +(y + ux * 11).toFixed(1), +(x + uy * 11).toFixed(1), +(y - ux * 11).toFixed(1), color, 4)
  }).join('')
}
const triangle = (points, marks, fill = MINT) => path(`M${points.map(p => p.join(' ')).join('L')}Z`, INK, 6, fill) +
  marks.map((n, i) => n ? tick(points[i], points[(i + 1) % 3], n) : '').join('')
add('triangle_equilateral', 240, 190, () => triangle([[120, 14], [218, 176], [22, 176]].map(([x, y]) => [x, y === 14 ? 6.3 : y]), [1, 1, 1]))
add('triangle_isosceles', 240, 190, () => triangle([[120, 10], [180, 176], [60, 176]], [1, 0, 1]))
add('triangle_scalene', 240, 190, () => triangle([[60, 24], [228, 176], [16, 176]], [1, 2, 3]))
add('triangle_angles', 560, 180, () => triangle([[90, 14], [165, 160], [15, 160]], [0, 0, 0], '#dff3df') +
  triangle([[215, 14], [345, 160], [215, 160]], [0, 0, 0], '#dcebfb') + path('M215 134H241V160', RED, 5) +
  triangle([[385, 40], [550, 160], [455, 160]], [0, 0, 0], '#fde4df') +
  path('M479.4 160A24 24 0 0 0 441 139.6', RED, 5))
add('triangle_sides', 560, 180, () => triangle([[90, 20], [170, 158.6], [10, 158.6]], [1, 1, 1]) +
  triangle([[275, 14], [325, 160], [225, 160]], [1, 0, 1]) + triangle([[400, 30], [550, 160], [370, 160]], [1, 2, 3]))

// Clocks
add('clock_hours', 220, 220, () => dial(110, 110, 100, 180, {}).replaceAll('#f07f1e', '#e5d9c4'))
add('clock_minutes', 260, 260, () => dial(130, 130, 88, 0, {hands: false}) + Array.from({length: 12}, (_, i) => {
  const [x, y] = at(130, 130, 111, i * 30); return text(String(i * 5).padStart(2, '0'), x, y + 8, 22, '#d9660b')}).join('') +
  line(130, 130, ...at(130, 130, 62, 90), '#f07f1e', 7))
add('clock_parts', 620, 210, () => [[15, 105], [30, 310], [45, 515]].map(([m, x]) =>
  dial(x, 105, 95, 180 + m, {extra: slice(x, 105, 92, 0, m * 6, '#ffe3bd', '#ffe3bd', 0)})).join(''))
add('dial_length', 480, 220, () => dial(110, 110, 100, 240) + arrow(228, 110, 262, 110) +
  dial(370, 110, 100, 270, {extra: slice(370, 110, 97, 0, 180, '#ffd08a', '#ffd08a', 0)}))
add('dial_back', 480, 220, () => dial(110, 110, 100, 300) + bend(110, 110, 56, -4, -86, RED, 5) + arrow(228, 110, 262, 110, RED) +
  dial(370, 110, 100, 285, {extra: slice(370, 110, 97, 270, 360, '#ffc4bb', '#ffc4bb', 0)}))
add('dial_long', 240, 220, () => dial(120, 110, 100, 255, {extra: slice(120, 110, 97, 0, 359.9, '#ffe9c7', '#ffe9c7', 0) +
  slice(120, 110, 60, 0, 90, '#ffbb5c', '#ffbb5c', 0)}))
const SEGMENTS = {0: 'abcdef', 1: 'bc', 2: 'abged', 3: 'abgcd', 4: 'fgbc', 5: 'afgcd', 6: 'afgedc', 7: 'abc', 8: 'abcdefg', 9: 'abcdfg'}
function digit(n, x, y, w = 44, off = '#29434d', on = '#7dffc4') {
  const h = w * 1.9, m = h / 2, g = 4
  const place = {a: [g, 0, w - g, 0], b: [w, g, w, m - g], c: [w, m + g, w, h - g], d: [g, h, w - g, h],
    e: [0, m + g, 0, h - g], f: [0, g, 0, m - g], g: [g, m, w - g, m]}
  return Object.entries(place).map(([k, [a, b, c, d]]) =>
    line(x + a, y + b, x + c, y + d, SEGMENTS[n].includes(k) ? on : off, 8)).join('')
}
const digital = (value, x, y, on) => rect(x, y, 290, 128, '#122a33', '#0b1a20', 5, 20) +
  [...value].map((n, i) => n === ':' ? dot(x + 145, y + 46, 6, on ?? '#7dffc4') + dot(x + 145, y + 84, 6, on ?? '#7dffc4')
    : digit(+n, x + [22, 82, 0, 164, 224][i], y + 22, 44, undefined, on)).join('')
add('digital_clock', 320, 140, () => digital('08:30', 15, 6))
add('digital_24', 640, 140, () => digital('20:15', 335, 6) + text('=', 320, 88, 44, TEAL) + digital('08:15', 15, 6))
add('digital_midnight', 640, 140, () => digital('23:59', 6, 6) + arrow(302, 70, 338, 70) + digital('00:00', 344, 6, '#ffd66b'))
add('digital_segments', 440, 130, () => rect(5, 5, 430, 120, '#122a33', '#0b1a20', 4, 18) +
  [2, 5, 6, 8, 9].map((n, i) => digit(n, 32 + i * 82, 23)).join(''))
const road = (marks, from, to, more = '') => line(20, 120, 540, 120, INK, 8) + rect(40 + from * 80, 98, (to - from) * 80, 22, '#ffd08a', '#f07f1e', 3, 4) +
  marks.map((m, i) => line(40 + i * 80, 108, 40 + i * 80, 132, INK, 5) + text(m, 40 + i * 80, 162, 25)).join('') + more
const quarters = ['8:00', '8:15', '8:30', '8:45', '9:00', '9:15', '9:30']
add('time_road', 560, 175, async () => road(quarters, 3, 5, await image('object_train', 250, 28, 70) + arrow(335, 62, 425, 62)))
add('time_back', 560, 175, async () => road(quarters, 2, 5, await image('object_bus_side', 400, 32, 80, 60) + arrow(392, 62, 215, 62, RED)))
add('time_length', 560, 175, async () => road(quarters, 1, 5, await image('object_flag', 418, 40, 52) + text('?', 280, 80, 52, RED)))

// Shapes, quantities and arithmetic
const polygon = (n, cx, cy, r, turn = 0) => 'M' + Array.from({length: n}, (_, i) => at(cx, cy, r, turn + i * 360 / n).join(' ')).join('L') + 'Z'
add('shapes_sides', 520, 130, () => [[3, RED, 0], [4, PURPLE, 45], [5, GREEN, 0], [6, BLUE, 30]].map(([n, color, turn], i) =>
  path(polygon(n, 65 + i * 130, 66, 56, turn), INK, 4, color) + text(n, 65 + i * 130, 78, 34, '#fff')).join(''))
add('shapes_round', 380, 130, () => dot(70, 65, 52, BLUE, INK, 4) + `<ellipse cx="250" cy="65" rx="105" ry="48" fill="${GOLD}" stroke="${INK}" stroke-width="4"/>`)
add('shapes_rhombus', 420, 130, () => rect(20, 15, 100, 100, PURPLE, INK, 4, 0) + rect(155, 25, 120, 80, GREEN, INK, 4, 0) +
  path('M355 10L405 65L355 120L305 65Z', INK, 4, '#ff8a3c'))
add('shapes_turned', 450, 130, () => rect(20, 25, 90, 80, RED, INK, 4, 0) + arrow(130, 65, 165, 65) +
  `<g transform="rotate(35 230 65)">${rect(185, 25, 90, 80, RED, INK, 4, 0)}</g>` + arrow(300, 65, 325, 65) +
  `<g transform="rotate(80 390 65)">${rect(345, 25, 90, 80, RED, INK, 4, 0)}</g>`)
const frame = (full, more, x = 10, y = 8, s = 52) => Array.from({length: 10}, (_, i) => {
  const cx = x + (i % 5 + .5) * s, cy = y + (Math.floor(i / 5) + .5) * s
  return rect(x + (i % 5) * s, y + Math.floor(i / 5) * s, s, s, '#fff', GREY, 3, 0) +
    (i < full ? dot(cx, cy, s * .36, RED) : i < full + more ? dot(cx, cy, s * .36, BLUE) : '')}).join('')
add('ten_frame', 280, 122, () => frame(7, 0))
add('ten_missing', 280, 122, () => frame(7, 0) + [7, 8, 9].map(i => dot(10 + (i % 5 + .5) * 52, 86, 18, '#fff', BLUE, 4)).join(''))
add('add_to_ten', 580, 122, () => frame(8, 2) + text('+', 292, 78, 44, TEAL) + frame(0, 3, 310))
add('subtract', 460, 110, () => Array.from({length: 7}, (_, i) => dot(45 + i * 62, 55, 24, i < 4 ? RED : '#f3c6c0') +
  (i > 3 ? line(27 + i * 62, 73, 63 + i * 62, 37, INK, 5) : '')).join(''))
const array = (rows, columns, x, y, s, color) => Array.from({length: rows * columns}, (_, i) =>
  dot(x + (i % columns + .5) * s, y + (Math.floor(i / columns) + .5) * s, s * .36, color)).join('')
add('multiply', 260, 170, () => [0, 1, 2].map(r => rect(8, 8 + r * 52, 244, 46, MINT, TEAL, 2, 20)).join('') + array(3, 4, 24, 5, 53, RED))
add('multiply_turned', 480, 220, () => array(3, 4, 10, 30, 52, RED) + text('=', 265, 125, 50, TEAL) + array(4, 3, 310, 6, 52, BLUE))
add('square_power', 200, 170, () => cells(Array(3).fill(Array(3).fill('#ffcf6b')), 25, 10, 50))
add('cube_power', 240, 210, () => {
  const u = 34, all = []
  const p = (x, y, z) => `${120 + (x - z) * u * .87} ${88 + (x + z) * u * .5 - y * u}`
  for (let a = 0; a < 3; a++) for (let b = 0; b < 3; b++) {
    all.push(path(`M${p(a, 2, b)}L${p(a + 1, 2, b)}L${p(a + 1, 2, b + 1)}L${p(a, 2, b + 1)}Z`, INK, 3, '#ffe3a1'),
      path(`M${p(3, a - 1, b)}L${p(3, a, b)}L${p(3, a, b + 1)}L${p(3, a - 1, b + 1)}Z`, INK, 3, '#e39a2d'),
      path(`M${p(a, b - 1, 3)}L${p(a + 1, b - 1, 3)}L${p(a + 1, b, 3)}L${p(a, b, 3)}Z`, INK, 3, '#ffc24d'))
  }
  return all.join('')
})
const hops = (values, x0, gap, label, color = TEAL) => line(10, 110, x0 + gap * (values.length - 1) + 40, 110, INK, 5) + values.map((v, i) => {
  const x = x0 + i * gap
  return dot(x, 110, 7, INK) + text(v, x, 152, 32) + (i ? path(`M${x - gap} 98Q${x - gap / 2} 28 ${x - 6} 94`, color, 5) +
    path(`M${x - 20} 86L${x - 4} 98L${x - 2} 78`, color, 5) + text(label, x - gap / 2, 48, 26, color) : '')}).join('')
add('series_up', 480, 165, () => hops([3, 7, 11, 15], 50, 120, '+4'))
add('series_down', 480, 165, () => hops([20, 17, 14, 11], 50, 120, '−3', RED))
add('series_negative', 480, 165, () => hops([4, '−1', '−6', '−11'], 50, 120, '−5', RED))
add('figure_sum', 420, 160, () => [[3, 5, 8, 10], [4, 6, 10, 220]].map(([a, b, c, x]) => path(`M${x + 95} 12L${x + 180} 148H${x + 10}Z`, INK, 5, PAPER) +
  text(a, x + 50, 138, 28) + text(b, x + 140, 138, 28) + text(c, x + 95, 88, 38, RED)).join(''))
add('hidden_column', 200, 190, () => ['2?', '14', '41'].map((row, i) => [...row].map((v, c) =>
  text(v, 105 + c * 38, 48 + i * 54 + (i > 1 ? 14 : 0), 46, v === '?' ? RED : INK)).join('')).join('') + text('+', 55, 100, 46, TEAL) + line(40, 124, 170, 124))
const coin = (label, x, y, r, fill = '#f2c14e', unit = '') => dot(x, y, r, fill, '#8d6a1f', 4) + dot(x, y, r * .82, 'none', '#ffffff', 2) +
  text(label, x, y + r * .33, r * .95, '#3d2f10')
add('coins', 540, 130, () => coin('1', 55, 65, 34, '#d5dadd') + coin('2', 145, 65, 40, '#d5dadd') + coin('5', 245, 65, 46, '#d5dadd') + coin('10', 355, 65, 48) + coin('½', 465, 65, 50))
add('agorot', 540, 120, () => Array.from({length: 10}, (_, i) => coin('10', 32 + (i % 5) * 58, 32 + (i > 4 ? 58 : 0), 25, '#d9a066')).join('') +
  text('=', 335, 74, 46, TEAL) + coin('1', 420, 60, 42, '#d5dadd'))
add('change', 540, 120, () => coin('10', 60, 60, 44) + text('−', 140, 76, 50, TEAL) + rect(180, 30, 100, 60, '#fff', RED, 4, 10) +
  text('7 ₪', 230, 72, 34, RED) + text('=', 320, 76, 46, TEAL) + coin('1', 390, 60, 32, '#d5dadd') + coin('2', 475, 60, 38, '#d5dadd'))

// Patterns
const sequence = (parts, size = 100) => parts.map((p, i) => `<g transform="translate(${i * (size + 12)} 0)">${p}</g>`).join('')
const badge = (x = 50, y = 55) => rect(x - 45, y - 45, 90, 90, '#fff', RED, 4, 14) + text('?', x, y + 19, 54, RED)
add('pattern_repeat', 670, 110, () => sequence([0, 1, 0, 1, 0].map(k => k ? path(polygon(3, 50, 62, 46), INK, 4, GREEN) : dot(50, 55, 40, BLUE, INK, 4)).concat(badge())))
add('pattern_grow', 560, 110, () => sequence([1, 2, 3, 4].map(n => Array.from({length: n}, (_, i) =>
  dot(28 + (i % 2) * 44, 34 + (i >> 1) * 44, 18, GOLD, INK, 3)).join('')).concat(badge())))
add('pattern_turn', 560, 110, () => sequence([0, 90, 180, 270].map(a => dot(50, 55, 44, '#fff', GREY, 3) + arrow(...at(50, 55, 32, a + 180), ...at(50, 55, 32, a), BLUE, 8)).concat(badge())))
add('pattern_move', 560, 110, () => sequence([0, 1, 2, 3].map(k => cells([[null, null], [null, null]], 10, 14, 40) +
  dot(30 + [0, 1, 1, 0][k] * 40, 34 + (k >> 1) * 40, 14, RED)).concat(badge())))
const shape = (kind, x, y, fill) => kind === 0 ? dot(x, y, 24, fill, INK, 3) : kind === 1 ? rect(x - 22, y - 22, 44, 44, fill, INK, 3, 2)
  : path(polygon(3, x, y + 5, 28), INK, 3, fill)
add('matrix', 260, 250, () => cells(Array(3).fill([null, null, null]), 10, 5, 80, (r, c, x, y) =>
  r === 2 && c === 2 ? text('?', x, y + 18, 50, RED) : shape((r + c) % 3, x, y, [RED, BLUE, GOLD][r])))
add('matrix_add', 400, 110, () => `<g transform="translate(5 10)">${rect(0, 0, 90, 90, '#fff', GREY, 3)}${line(45, 12, 45, 78)}</g>` + text('+', 118, 72, 40, TEAL) +
  `<g transform="translate(142 10)">${rect(0, 0, 90, 90, '#fff', GREY, 3)}${line(12, 45, 78, 45)}</g>` + text('=', 258, 72, 40, TEAL) +
  `<g transform="translate(284 10)">${rect(0, 0, 90, 90, '#fff', GREY, 3)}${line(45, 12, 45, 78)}${line(12, 45, 78, 45)}</g>`)
const half = (x, a, b) => slice(x, 55, 42, 0, 180, a, INK, 4) + slice(x, 55, 42, 180, 360, b, INK, 4)
add('analogy', 560, 110, () => half(505, RED, '#fff') + arrow(445, 55, 405, 55) + half(355, '#fff', RED) + line(280, 10, 280, 100, GREY, 3) +
  `<g transform="rotate(0)">${path('M205 13V97H165A42 42 0 0 1 205 13Z', INK, 4, BLUE)}</g>` + arrow(150, 55, 112, 55) + badge(55, 55))
add('odd_one', 480, 110, () => [0, 0, 1, 0].map((k, i) => k ? rect(20 + i * 120, 15, 80, 80, GOLD, INK, 4, 4) : path(polygon(3, 60 + i * 120, 66, 50), INK, 4, GOLD)).join(''))
add('odd_fill', 480, 110, () => [0, 1, 0, 0].map((k, i) => dot(60 + i * 120, 55, 42, k ? '#fff' : BLUE, INK, 5)).join(''))
add('patch', 330, 170, () => {
  let all = ''
  for (let r = 0; r < 4; r++) for (let c = 0; c < 8; c++) all += rect(5 + c * 40, 5 + r * 40, 40, 40, (r + c) % 2 ? '#8fd6c6' : '#fff', GREY, 1, 0) +
    dot(25 + c * 40, 25 + r * 40, 9, (r + c) % 2 ? '#fff' : '#f07f1e')
  return all + rect(125, 45, 80, 80, '#fff', RED, 5, 2) + text('?', 165, 103, 54, RED)
})
const sheet = (x, w = 130) => rect(x, 15, w, 130, '#fffdf4', INK, 4, 2)
add('fold', 620, 160, () => sheet(480) + line(545, 15, 545, 145, TEAL, 4, 'stroke-dasharray="10 9"') + bend(545, 80, 38, 80, -70, TEAL, 5) + arrow(462, 80, 425, 80) +
  sheet(330, 65) + dot(362, 50, 9, INK) + arrow(305, 80, 268, 80) +
  sheet(110) + line(175, 15, 175, 145, TEAL, 4, 'stroke-dasharray="10 9"') + dot(142, 50, 9, INK) + dot(208, 50, 9, INK))
add('fold_twice', 460, 160, () => rect(385, 15, 65, 65, '#fffdf4', INK, 4, 2) + dot(417, 47, 9, INK) + text('×4', 330, 62, 34, TEAL) + arrow(290, 80, 240, 80) +
  sheet(80) + line(145, 15, 145, 145, TEAL, 4, 'stroke-dasharray="10 9"') + line(80, 80, 210, 80, TEAL, 4, 'stroke-dasharray="10 9"') +
  [112, 178].map(x => dot(x, 47, 9, INK) + dot(x, 113, 9, INK)).join(''))

// Puzzles
const tower = (x, pegs, scale = 1) => rect(x, 130, 330 * scale, 14, WOOD, '#8a5a2b', 3) + pegs.map((rings, p) => {
  const cx = x + (55 + p * 110) * scale
  return rect(cx - 5, 40, 10, 90, WOOD, '#8a5a2b', 2, 4) + rings.map((n, i) =>
    rect(cx - n * 15 * scale - 4, 108 - i * 22, n * 30 * scale + 8, 21, ['', GOLD, GREEN, BLUE, RED][n], INK, 3, 10)).join('')}).join('')
add('hanoi_rule', 350, 155, () => tower(10, [[3], [2, 1], []]))
add('hanoi_bad', 350, 155, () => tower(10, [[], [1, 3], []]) + line(120, 30, 225, 125, RED, 9) + line(225, 30, 120, 125, RED, 9))
add('hanoi_three', 350, 155, () => tower(10, [[3], [2, 1], []]) + path('M65 95Q170 -40 285 28', TEAL, 6) + path('M262 34L287 30L276 8', TEAL, 6))
const square = [[2, 7, 6], [9, 5, 1], [4, 3, 8]]
add('magic_square', 300, 240, () => cells(square.map(r => r.map(() => PAPER)), 10, 10, 70, (r, c, x, y) => text(square[r][c], x, y + 14, 40)) +
  [45, 115, 185].map(y => text('15', 262, y + 10, 30, '#c77f00')).join(''))
add('magic_missing', 240, 90, () => cells([['#ffe9b8', '#ffe9b8', '#fff']], 10, 10, 70, (r, c, x, y) => text(['2', '7', '?'][c], x, y + 14, 40, c === 2 ? RED : INK)))
const match = (x1, y1, x2, y2, color = WOOD) => line(x1, y1, x2, y2, '#7d5226', 13) + line(x1, y1, x2, y2, color === WOOD ? '#f0c98d' : color, 8) + dot(x1, y1, 8, RED)
const sticks = (n, x, y, w = 50, spare = '') => {
  const h = w, place = {a: [0, 0, w, 0], b: [w, 0, w, h], c: [w, h, w, 2 * h], d: [0, 2 * h, w, 2 * h], e: [0, h, 0, 2 * h], f: [0, 0, 0, h], g: [0, h, w, h]}
  return [...SEGMENTS[n]].map(k => { const [a, b, c, d] = place[k], u = Math.sign(c - a) * 9, v = Math.sign(d - b) * 9
    return match(x + a + u, y + b + v, x + c - u, y + d - v, spare.includes(k) ? GOLD : WOOD)}).join('')
}
const plus = (x, y) => match(x - 22, y, x + 22, y) + match(x, y - 22, x, y + 22)
const equals = (x, y) => match(x - 22, y - 10, x + 22, y - 10) + match(x - 22, y + 12, x + 22, y + 12)
add('stick_digits', 470, 130, () => [2, 3, 6, 9, 8].map((n, i) => sticks(n, 20 + i * 92, 15)).join(''))
add('stick_fix', 330, 270, () => [[6, 10, 'g'], [0, 150, 'b']].map(([n, y, spare]) => sticks(n, 25, y, 45, spare) + plus(115, y + 45) + sticks(4, 160, y, 45) +
  equals(238, y + 45) + sticks(4, 275, y, 45)).join('') + arrow(165, 108, 165, 138, RED))
add('stick_squares', 330, 105, () => [[20, 20, 80, 20], [90, 20, 150, 20], [20, 90, 80, 90], [90, 90, 150, 90], [15, 27, 15, 83], [85, 27, 85, 83], [155, 27, 155, 83]]
  .map(s => match(...s)).join('') + text('7', 235, 72, 60, TEAL) + match(262, 25, 262, 80))
const HEART = ['.XX.', 'XXXX', 'XXXX', '.XXX', '..XX', '...X']
add('mirror_line', 330, 200, () => {
  const rows = HEART.map(r => [...r].map(c => c === 'X' ? RED : null))
  return cells(rows, 40, 10, 30) + cells(rows.map(r => r.toReversed().map(c => c && '#f3aaa2')), 160, 10, 30) + line(160, 2, 160, 198, TEAL, 7, 'stroke-dasharray="14 10"')
})
add('mirror_distance', 330, 110, () => cells([[null, RED, null, null, null, null, RED, null]], 25, 35, 35) + line(165, 8, 165, 100, TEAL, 7, 'stroke-dasharray="14 10"') +
  arrow(160, 24, 80, 24, INK, 4) + arrow(170, 24, 250, 24, INK, 4))
add('mirror_axes', 450, 130, () => rect(15, 15, 100, 100, '#cfe3fa', INK, 4, 0) + [[65, 5, 65, 125], [5, 65, 125, 65], [8, 8, 122, 122], [122, 8, 8, 122]].map(p =>
  line(...p, RED, 3, 'stroke-dasharray="8 6"')).join('') + path(polygon(3, 215, 78, 62), INK, 4, '#dff3df') +
  [0, 120, 240].map(a => line(...at(215, 78, 70, a), ...at(215, 78, 42, a + 180), RED, 3, 'stroke-dasharray="8 6"')).join('') +
  path('M310 110L340 20H430L400 110Z', INK, 4, '#fde4df'))
const MAZE = 'M20 20H100M140 20H220V220H140M100 220H20V20M60 20V60M60 100H20M60 100V140H100M100 60V100H140M140 60H180M180 100V180H140M60 180H100V220M140 100V140'
add('maze_path', 240, 240, () => path(MAZE, INK, 7) + path('M120 14V40H200V200H120V226', TEAL, 6, 'none', 'stroke-dasharray="2 13"'))
add('maze_back', 240, 240, () => path(MAZE, INK, 7) + path('M120 14V40H80V80H40V44', '#f07f1e', 6, 'none', 'stroke-dasharray="2 13"') + line(28, 28, 52, 52, RED, 7) + line(52, 28, 28, 52, RED, 7))
const phone = (turn, x) => `<g transform="rotate(${turn} ${x} 80)">${rect(x - 75, 35, 150, 90, '#e8f6f2', INK, 7, 16)}</g>`
add('tilt', 440, 160, () => phone(-14, 105) + dot(62, 101, 17, RED, INK, 3) + arrow(100, 85, 85, 90, TEAL, 5) + phone(14, 330) + dot(373, 101, 17, RED, INK, 3) + arrow(335, 85, 350, 90, TEAL, 5))
add('tilt_flat', 220, 160, () => phone(0, 110) + dot(110, 80, 17, RED, INK, 3))
const board = (n, x, y, s, a = '#c08a55', b = '#f6e3bf') => cells(Array.from({length: n}, (_, r) => Array.from({length: n}, (_, c) => (r + c) % 2 ? b : a)), x, y, s)
const moves = (piece, spots, n = 5) => async () => {
  const s = 44, m = 2
  return board(n, 5, 5, s) + spots.map(([c, r]) => dot(5 + (c + .5) * s, 5 + (r + .5) * s, 10, TEAL)).join('') + await image('object_chess_white_' + piece, 5 + m * s + 3, 5 + m * s + 3, s - 6)
}
const rays = steps => steps.flatMap(([x, y]) => [1, 2].map(k => [2 + x * k, 2 + y * k]))
const straight = [[1, 0], [-1, 0], [0, 1], [0, -1]], diagonal = [[1, 1], [1, -1], [-1, 1], [-1, -1]]
add('chess_rook', 230, 230, moves('rook', rays(straight)))
add('chess_bishop', 230, 230, moves('bishop', rays(diagonal)))
add('chess_queen', 230, 230, moves('queen', rays([...straight, ...diagonal])))
add('chess_knight', 230, 230, moves('knight', [[0, 1], [0, 3], [4, 1], [4, 3], [1, 0], [3, 0], [1, 4], [3, 4]]))
add('chess_king', 230, 230, moves('king', [...straight, ...diagonal].map(([x, y]) => [2 + x, 2 + y])))
add('chess_pawn', 230, 230, async () => board(5, 5, 5, 44) + dot(115, 71, 10, TEAL) + dot(115, 27, 10, TEAL) +
  await image('object_chess_white_pawn', 96, 96, 38) + await image('object_chess_black_pawn', 52, 52, 38) + rect(49, 49, 44, 44, 'none', RED, 5, 0))
add('chess_mate', 230, 230, async () => board(5, 5, 5, 44) + await image('object_chess_black_king', 8, 8, 38) + await image('object_chess_white_rook', 184, 8, 38) +
  await image('object_chess_white_rook', 140, 52, 38) + arrow(178, 27, 55, 27, RED, 5) + arrow(134, 71, 14, 71, RED, 5))
const man = (c, r, color, crown = false) => dot(5 + (c + .5) * 44, 5 + (r + .5) * 44, 17, color, INK, 3) + (crown ?
  path(`M${17 + c * 44} ${35 + r * 44}V${20 + r * 44}L${22 + c * 44} ${27 + r * 44}L${27 + c * 44} ${17 + r * 44}L${32 + c * 44} ${27 + r * 44}L${37 + c * 44} ${20 + r * 44}V${35 + r * 44}Z`, INK, 2, GOLD) : '')
add('checkers_move', 230, 230, () => board(5, 5, 5, 44) + man(2, 4, '#fff') + dot(71, 159, 9, TEAL) + dot(159, 159, 9, TEAL))
add('checkers_jump', 230, 230, () => board(5, 5, 5, 44) + man(0, 4, '#fff') + man(1, 3, RED) + man(3, 1, RED) +
  path('M27 185Q55 110 108 118', TEAL, 5) + path('M122 108Q150 25 203 27', TEAL, 5) + path('M186 14L205 27L188 40', TEAL, 5))
add('checkers_queen', 230, 230, () => board(5, 5, 5, 44) + man(2, 2, '#fff', true) + rays(diagonal).map(([c, r]) => dot(27 + c * 44, 27 + r * 44, 9, TEAL)).join(''))
const pegs = (states, x) => states.map((s, i) => dot(x + 30 + i * 52, 45, 20, '#8a5a2b') + (s ? dot(x + 30 + i * 52, 43, 17, s === 2 ? RED : BLUE, INK, 2) : '')).join('')
add('peg_jump', 480, 90, () => rect(5, 12, 176, 66, WOOD, '#8a5a2b', 3, 30) + pegs([2, 1, 0], 12) + arrow(200, 45, 262, 45) + rect(290, 12, 176, 66, WOOD, '#8a5a2b', 3, 30) + pegs([0, 0, 2], 297))
add('peg_board', 230, 230, () => dot(115, 115, 110, WOOD, '#8a5a2b', 5) + Array.from({length: 49}, (_, i) => [i % 7, Math.floor(i / 7)])
  .filter(([c, r]) => (c > 1 && c < 5) || (r > 1 && r < 5)).map(([c, r]) => dot(28 + c * 29, 28 + r * 29, 10, c === 3 && r === 3 ? '#6b431d' : BLUE, INK, 2)).join(''))
const four = [[1, 2, 3, 4], [3, 4, 1, 2], [2, 1, 4, 3], [4, 3, 2, 0]]
const sudoku = paint => () => cells(four.map((row, r) => row.map((_, c) => paint(r, c))), 10, 10, 50, (r, c, x, y) =>
  text(four[r][c] || '?', x, y + 12, 34, four[r][c] ? INK : RED)) + path('M10 10H210V210H10ZM110 10V210M10 110H210', INK, 6)
add('sudoku_lines', 220, 220, sudoku((r, c) => r === 3 || c === 3 ? '#ffe9b8' : '#fff'))
add('sudoku_box', 220, 220, sudoku((r, c) => r > 1 && c > 1 ? '#cdeee5' : '#fff'))
add('river', 480, 160, async () => rect(0, 20, 110, 130, '#9ccf7a', '#5d8f45', 3, 14) + rect(370, 20, 110, 130, '#9ccf7a', '#5d8f45', 3, 14) + rect(110, 30, 260, 110, '#8fcdf2', '#8fcdf2', 0, 0) +
  await image('object_boat', 205, 36, 90) + await image('object_wolf', 385, 20, 60) + await image('object_cabbage', 410, 85, 55) + await image('object_goat', 20, 45, 75) + arrow(195, 85, 145, 85, '#fff'))

// Hebrew
const letter = (value, x, y, size, color = INK, family = HEBREW) =>
  `<text x="${x}" y="${y}" font-family="${family}" font-size="${family === HEBREW ? fit(value, size) : size}" fill="${color}" text-anchor="middle">${value}</text>`
add('letter_lines', 480, 170, () => line(10, 40, 470, 40, '#b9d5e8', 3) + line(10, 118, 470, 118, '#b9d5e8', 3) +
  ['א', 'ל', 'ק', 'ן'].map((v, i) => letter(v, 420 - i * 115, 118, 118)).join(''))
add('letter_direction', 480, 130, () => letter('ש', 430, 98, 100) + letter('ל', 335, 98, 100) + letter('ו', 250, 98, 100) + letter('ם', 165, 98, 100) + arrow(95, 70, 25, 70))
add('letter_finals', 560, 130, () => [['כ', 'ך'], ['מ', 'ם'], ['נ', 'ן'], ['פ', 'ף'], ['צ', 'ץ']].map(([a, b], i) =>
  letter(a, 535 - i * 112, 88, 62) + letter(b, 485 - i * 112, 88, 62, '#d9660b')).join(''))
const cursive = letters => () => [...letters].map((v, i) => letter(v, 445 - i * 118, 70, 74) + letter(v, 445 - i * 118, 180, 96, BLUE, 'Gveret Levin')).join('')
add('cursive_same', 500, 215, cursive('ורחן'))
add('cursive_other', 500, 215, cursive('אצשמ'))
add('cursive_lines', 480, 180, () => line(10, 60, 470, 60, '#b9d5e8', 3) + line(10, 118, 470, 118, '#b9d5e8', 3) +
  [...'בלקן'].map((v, i) => letter(v, 420 - i * 115, 118, 96, BLUE, 'Gveret Levin')).join(''))
const keys = ['קראטוןםפ', 'שדגכעיחלךף', 'זסבהנמצתץ']
add('keyboard', 520, 170, () => keys.map((row, r) => [...row].reverse().map((k, i) => {
  // The physical order of the Hebrew keyboard runs from left to right.
  const key = [...row][i], x = 8 + i * 50 + [20, 0, 14][r]
  return rect(x, 6 + r * 54, 45, 48, '#fff', GREY, 3, 9) + letter(key, x + 22, 40 + r * 54, 30, 'ךםןףץ'.includes(key) ? '#d9660b' : INK)}).join('')).join(''))
add('cipher_wheel', 240, 240, async () => {
  const animals = ['object_face_lion', 'object_face_fox', 'object_face_bear', 'object_face_cow', 'object_face_mouse', 'object_face_dog', 'object_face_horse', 'object_face_rabbit']
  let all = dot(120, 120, 114, '#f3d9a6', '#8a5a2b', 5) + dot(120, 120, 68, PAPER, '#8a5a2b', 4)
  for (let i = 0; i < 8; i++) {
    const [x, y] = at(120, 120, 91, i * 45), [u, v] = at(120, 120, 48, i * 45)
    all += await image(animals[i], x - 19, y - 19, 38) + letter('אבגדהוזח'[i], u, v + 9, 28)
  }
  return all + bend(120, 120, 20, 20, 300)
})

// The world of the mitzvot
const doorway = (more, w = 300) => rect(5, 5, w - 10, 230, '#f3e3c4', '#d8c194', 3, 10) + rect(80, 40, 140, 195, '#7a5230', '#7a5230', 0, 0) + rect(62, 22, 176, 20, WOOD, '#7d5226', 3, 3) +
  rect(62, 40, 24, 195, WOOD, '#7d5226', 3, 0) + rect(214, 40, 24, 195, WOOD, '#7d5226', 3, 0) + more
add('mezuzah_side', 300, 240, async () => doorway(await image('object_boy_back_0', 100, 90, 100, 145) + rect(221, 100, 10, 34, '#1f5fae', '#123c70', 2, 4) + arrow(285, 117, 250, 117, RED)))
add('mezuzah_height', 300, 240, () => doorway([105, 170].map(y => line(200, y, 262, y, RED, 4, 'stroke-dasharray="8 6"')).join('') +
  rect(221, 70, 10, 34, '#1f5fae', '#123c70', 2, 4) + [77, 142, 208].map((y, i) => text(['⅓', '⅓', '⅓'][i], 274, y + 8, 26)).join('')))
const post = (x, turn, name) => rect(x, 10, 90, 170, WOOD, '#7d5226', 3, 4) + `<g transform="rotate(${turn} ${x + 45} 85)">${rect(x + 36, 50, 18, 70, '#1f5fae', '#123c70', 3, 7)}</g>` +
  text('חדר', x + 125, 95, 24, TEAL) + text('חוץ', x - 32, 95, 24, GREY)
add('mezuzah_tilt', 540, 190, () => post(70, 25) + post(345, 0))
add('tzitzit_corner', 480, 170, () => rect(300, 5, 170, 130, '#fff', '#3a63a8', 4, 6) + line(300, 30, 470, 30, '#3a63a8', 7) + dot(330, 105, 9, '#6b7f88', INK, 3) +
  path('M330 105Q300 120 292 125', '#e8dcc0', 8) + rect(180, 118, 112, 16, '#efe3c6', '#9b8a63', 3, 6) + Array.from({length: 13}, (_, i) => line(188 + i * 8, 119, 185 + i * 8, 133, '#9b8a63', 2)).join('') +
  Array.from({length: 8}, (_, i) => path(`M180 126Q100 ${126 + (i - 3.5) * 5} 10 ${126 + (i - 3.5) * 10}`, i % 2 ? '#d9c99f' : '#b8a678', 4)).join(''))
add('tzitzit_strings', 480, 150, () => dot(400, 75, 14, '#6b7f88', INK, 3) + [0, 1, 2, 3].map(i => path(`M20 ${30 + i * 12}C250 ${30 + i * 10} 380 ${40 + i * 4} 400 75C380 ${110 - i * 4} 250 ${120 - i * 10} 20 ${120 - i * 12}`,
  [RED, BLUE, GREEN, PURPLE][i], 5)).join(''))
add('tzitzit_windings', 700, 110, () => {
  let x = 640, all = Array.from({length: 8}, (_, i) => line(8, 14 + i * 11, 420, 40 + i * 4, i % 2 ? '#d9c99f' : '#b8a678', 4)).join('')
  const knot = () => { all += rect(x - 14, 34, 16, 38, '#d7a94b', '#6d5316', 3, 7); x -= 16 }
  knot()
  for (const n of [7, 8, 11, 13]) {
    for (let i = 0; i < n; i++) { all += rect(x - 4, 40, 4, 26, '#fff7e2', '#a18f63', 1.5, 3); x -= 4 }
    all += text(n, x + n * 2, 26, 32, TEAL); knot()
  }
  return all
})
const dressed = (...worn) => async () => {
  let all = ''
  for (const name of ['object_tefillin_boy', ...worn]) all += await image(name, 0, 0, 230)
  return all
}
add('tefillin_arm', 230, 230, dressed('object_tefillin_yad_worn'))
add('tefillin_both', 230, 230, dressed('object_tefillin_yad_worn', 'object_tefillin_rosh_worn'))
add('tefillin_boxes', 420, 150, () => rect(20, 40, 150, 100, '#22282b', '#000', 3, 4) + [0, 1, 2, 3].map(i => rect(28 + i * 34, 48, 30, 84, PAPER, '#a98d55', 3, 4) +
  [0, 1, 2, 3].map(k => line(34 + i * 34, 62 + k * 18, 52 + i * 34, 62 + k * 18, INK, 3)).join('')).join('') + rect(270, 40, 120, 100, '#22282b', '#000', 3, 4) + rect(285, 48, 90, 84, PAPER, '#a98d55', 3, 4) +
  [0, 1, 2, 3].map(k => line(296, 62 + k * 18, 364, 62 + k * 18, INK, 3)).join('') + text('4', 95, 32, 32, TEAL) + text('1', 330, 32, 32, TEAL))
const menorah = (lit, more = '') => {
  const x = i => 40 + i * 48
  const flame = (cx, y) => path(`M${cx} ${y}C${cx - 11} ${y - 10} ${cx - 3} ${y - 18} ${cx} ${y - 28}C${cx + 4} ${y - 18} ${cx + 11} ${y - 10} ${cx} ${y}Z`, '#e06a10', 2, GOLD)
  return rect(20, 142, 376, 12, GOLD, '#8d6a1f', 3) + rect(180, 154, 56, 30, GOLD, '#8d6a1f', 3) + Array.from({length: 8}, (_, i) => rect(x(i) - 11, 126, 22, 16, GOLD, '#8d6a1f', 3, 4)).join('') +
    lit.map(i => rect(x(i) - 6, 78, 12, 48, '#7db7f0', INK, 2, 3) + flame(x(i), 74)).join('') + rect(424, 60, 12, 48, RED, INK, 2, 3) + flame(430, 56) + path('M430 108V146H396', '#8d6a1f', 8) + more
}
add('hanukkah_third', 460, 190, () => menorah([5, 6, 7]))
add('hanukkah_light', 460, 190, () => menorah([5, 6, 7], arrow(270, 30, 390, 30, RED)))
add('hanukkah_line', 460, 190, () => menorah([0, 1, 2, 3, 4, 5, 6, 7]))
const tenth = marked => () => Array.from({length: 10}, (_, i) => dot(28 + i * 48, 30, 19, i < marked ? RED : '#f7cf7c', INK, 3)).join('')
add('tenth', 490, 60, tenth(1))
add('shmita', 260, 260, () => Array.from({length: 7}, (_, i) => {
  const [x, y] = at(130, 130, 80, (i + .5) * 360 / 7)
  return slice(130, 130, 122, i * 360 / 7, (i + 1) * 360 / 7, i === 6 ? '#8fd08a' : [2, 5].includes(i) ? '#ffc4a3' : '#ffe9a8', INK, 3) + text('אבגדהוז'[i] + '׳', x, y + 12, 34)}).join(''))
add('calendar_month', 380, 260, () => {
  let all = rect(5, 5, 370, 250, '#fff', INK, 4, 12)
  ;['א', 'ב', 'ג', 'ד', 'ה', 'ו', 'ש'].forEach((d, c) => { all += text(d + (c < 6 ? '׳' : ''), 347 - c * 52, 42, 24, TEAL) })
  for (let i = 0; i < 29; i++) {
    const c = (i + 2) % 7, r = Math.floor((i + 2) / 7), x = 347 - c * 52, y = 82 + r * 38
    if (i === 0 || c === 6) all += rect(x - 23, y - 25, 46, 34, i === 0 ? '#ffd98a' : MINT, 'none', 0, 8)
    all += text(['א', 'ב', 'ג', 'ד', 'ה', 'ו', 'ז', 'ח', 'ט', 'י', 'יא', 'יב', 'יג', 'יד', 'טו', 'טז', 'יז', 'יח', 'יט', 'כ', 'כא', 'כב', 'כג', 'כד', 'כה', 'כו', 'כז', 'כח', 'כט'][i], x, y, 21)
  }
  return all
})
add('week_row', 560, 90, () => ['א׳', 'ב׳', 'ג׳', 'ד׳', 'ה׳', 'ו׳', 'שבת'].map((d, i) => rect(484 - i * 80, 12, 70, 60, i === 6 ? '#ffd98a' : MINT, TEAL, 3, 14) + text(d, 519 - i * 80, 53, i === 6 ? 25 : 32)).join(''))
add('week_circle', 260, 260, () => ['א׳', 'ב׳', 'ג׳', 'ד׳', 'ה׳', 'ו׳', 'שבת'].map((d, i) => {
  const [x, y] = at(130, 130, 92, -i * 360 / 7); return dot(x, y, 32, i === 6 ? '#ffd98a' : MINT, TEAL, 3) + text(d, x, y + 10, i === 6 ? 22 : 28)}).join('') + bend(130, 130, 42, 60, -230))

// Measuring
const ruler = (x, y, n, s, from = 0) => rect(x - 14, y, n * s + 28, 62, '#ffe49b', '#a87a1c', 3, 4) + Array.from({length: n * 10 + 1}, (_, i) =>
  line(x + i * s / 10, y, x + i * s / 10, y + (i % 10 ? i % 5 ? 11 : 17 : 24), INK, i % 10 ? 1.5 : 3)).join('') + Array.from({length: n + 1}, (_, i) => text(i + from, x + i * s, y + 50, 22)).join('')
add('ruler_zero', 460, 150, async () => ruler(30, 75, 8, 50) + rect(30, 38, 250, 24, '#ff9d5c', INK, 3, 4) + line(30, 20, 30, 80, RED, 3, 'stroke-dasharray="6 5"') + line(280, 20, 280, 80, RED, 3, 'stroke-dasharray="6 5"') + text('5', 155, 28, 26, RED))
add('ruler_broken', 460, 150, () => ruler(30, 75, 6, 65, 3) + rect(95, 38, 260, 24, '#ff9d5c', INK, 3, 4) + text('8 − 4 = 4', 225, 28, 26, RED))
add('ruler_mm', 300, 120, () => ruler(25, 45, 2, 120) + arrow(25, 28, 145, 28, RED, 4) + arrow(145, 28, 25, 28, RED, 4) + text('10', 85, 20, 22, RED))
const cup = (x, fill, marks) => path(`M${x} 15L${x + 14} 185H${x + 116}L${x + 130} 15`, INK, 6, '#eef8fd') + path(`M${x + 14 - 14 * fill * .94} ${185 - 170 * fill * .94}L${x + 14} 182H${x + 116}L${x + 116 + 14 * fill * .94} ${185 - 170 * fill * .94}Z`, BLUE, 2, '#8fcdf2') +
  marks.map(([at, label]) => line(x + 16, 185 - 160 * at, x + 46, 185 - 160 * at, INK, 4) + text(label, x + 78, 194 - 160 * at, 25)).join('')
add('cup_quarters', 190, 200, () => cup(30, .75 * 1, [[.25, '¼'], [.5, '½'], [.75, '¾'], [1, '1']]))
add('cup_milliliters', 190, 200, () => cup(30, .5, [[.25, '250'], [.5, '500'], [.75, '750'], [1, '1000']]))
const scale = (x, value, angle) => rect(x + 20, 90, 130, 100, '#5b86c5', INK, 4, 16) + rect(x + 5, 72, 160, 16, '#cfd8dc', INK, 3, 8) + dot(x + 85, 140, 36, '#fff', INK, 3) +
  line(x + 85, 140, ...at(x + 85, 140, 28, angle), RED, 5) + text(value, x + 85, 220, 26)
add('scale_zero', 420, 230, async () => scale(10, '200', 60) + path('M35 40Q95 100 155 40Z', INK, 4, '#ffd9a8') + arrow(195, 130, 230, 130) + scale(240, '0', 0) + path('M265 40Q325 100 385 40Z', INK, 4, '#ffd9a8'))
const thermo = (x, level, label) => rect(x, 8, 34, 150, '#fff', INK, 4, 17) + rect(x + 11, 150 - level, 12, level + 10, RED, 'none', 0, 5) + dot(x + 17, 165, 26, RED, INK, 4) + text(label, x + 75, 158 - level, 27)
add('thermometer', 560, 200, () => [[40, '0°'], [65, '20°'], [85, '37°'], [130, '100°']].map(([l, t], i) => thermo(20 + i * 140, l, t)).join(''))
add('below_zero', 480, 165, () => hops(['−5', 0, 3], 80, 160, ''))

// Matter and electricity
const box = (x, points, fill) => rect(x, 8, 150, 130, '#fff', INK, 4, 12) + points.map(([a, b]) => dot(x + a, 8 + b, 11, fill, INK, 2)).join('')
const packed = Array.from({length: 20}, (_, i) => [30 + (i % 5) * 23, 45 + Math.floor(i / 5) * 23])
const loose = [[20, 112], [44, 116], [68, 110], [92, 117], [117, 111], [134, 92], [32, 90], [57, 86], [82, 90], [107, 85], [20, 68], [70, 64], [122, 66]]
add('particles_solid', 170, 146, () => box(10, packed, BLUE))
add('particles_liquid', 170, 146, () => box(10, loose, '#54b6e8'))
add('particles_gas', 170, 146, () => box(10, [[28, 28], [118, 40], [72, 68], [30, 104], [122, 106]], '#f5a742'))
add('melting_scale', 210, 170, () => rect(30, 10, 70, 50, '#ffe0b0', INK, 3, 0) + rect(30, 60, 70, 50, '#9fd8f5', INK, 3, 0) + rect(30, 110, 70, 50, '#4a86d8', INK, 3, 0) +
  text('100°', 145, 69, 26, RED) + text('0°', 138, 119, 26, RED) + text('גז', 65, 44, 26) + text('נוזל', 65, 94, 26) + text('מוצק', 65, 144, 24, '#fff'))
const horseshoe = (x, y) => path(`M${x} ${y}V${y + 50}A42 42 0 0 0 ${x + 84} ${y + 50}V${y}`, INK, 34) + path(`M${x} ${y + 2}V${y + 50}A42 42 0 0 0 ${x + 84} ${y + 50}V${y + 2}`, RED, 26) +
  line(x, y + 2, x, y + 14, '#dfe5e8', 26) + line(x + 84, y + 2, x + 84, y + 14, '#dfe5e8', 26)
const plate = (x, symbol, color) => rect(x, 5, 62, 50, color, INK, 3, 8) + text(symbol, x + 31, 41, 30, '#fff')
add('magnet_yes', 260, 210, () => horseshoe(88, 88) + plate(20, 'Fe', '#6d7a80') + plate(98, 'Co', '#5b6fa3') + plate(176, 'Ni', '#7f8c6d'))
add('magnet_no', 460, 70, () => [['Al', '#9fb1ba'], ['Cu', '#c56b34'], ['Au', '#d8a21c'], ['Ag', '#a9b4bb'], ['Pb', '#5e6670']].map(([s, c], i) => plate(20 + i * 88, s, c)).join(''))
const element = (n, s, x, y, fill = '#fff') => rect(x, y, 66, 66, fill, INK, 3, 8) + text(n, x + 17, y + 21, 17, RED) + text(s, x + 35, y + 53, 31)
add('elements_row', 450, 80, () => [[6, 'C'], [7, 'N'], [8, 'O'], [9, 'F'], [10, 'Ne']].map(([n, s], i) => element(n, s, 8 + i * 74, 6)).join('') + arrow(388, 40, 435, 40))
add('elements_column', 240, 230, () => [[3, 'Li'], [11, 'Na'], [19, 'K']].map(([n, s], i) => element(n, s, 25, 6 + i * 74, '#ffe0b0')).join('') + [[2, 'He'], [10, 'Ne'], [18, 'Ar']].map(([n, s], i) => element(n, s, 150, 6 + i * 74, '#d9e8ff')).join(''))
add('element_tile', 130, 130, () => rect(8, 8, 114, 114, '#fff', INK, 5, 14) + text('8', 32, 46, 32, RED) + text('O', 70, 100, 62))
const loop = (closed, lit) => async () => path('M170 45H60V165H190M290 165H420V45H310', INK, 7) + await image('circuit_cell', 180, 128, 120, 74) + await image(lit ? 'circuit_lit' : 'circuit_lamp', 30, 62, 76) +
  await image(closed ? 'circuit_closed' : 'circuit_open', 170, 2, 140, 76)
add('circuit_on', 480, 215, loop(true, true))
add('circuit_off', 480, 215, loop(false, false))
add('paint', 460, 110, () => [[RED, GOLD, '#f5872b'], [BLUE, GOLD, GREEN]].map(([a, b, c], i) => { const x = i * 235
  return dot(x + 32, 55, 27, a, INK, 3) + text('+', x + 74, 68, 34) + dot(x + 112, 55, 27, b, INK, 3) + text('=', x + 154, 68, 34) + dot(x + 194, 55, 30, c, INK, 3)}).join(''))
add('paint_brown', 460, 110, () => [[RED, GREEN, '#7b4a25'], [BLUE, GREEN, '#22aeb0']].map(([a, b, c], i) => { const x = i * 235
  return dot(x + 32, 55, 27, a, INK, 3) + text('+', x + 74, 68, 34) + dot(x + 112, 55, 27, b, INK, 3) + text('=', x + 154, 68, 34) + dot(x + 194, 55, 30, c, INK, 3)}).join(''))
add('paint_light', 460, 110, () => [[RED, '#fff', '#f4a6b4'], [RED, '#222', '#6d1526']].map(([a, b, c], i) => { const x = i * 235
  return dot(x + 32, 55, 27, a, INK, 3) + text('+', x + 74, 68, 34) + dot(x + 112, 55, 27, b, INK, 3) + text('=', x + 154, 68, 34) + dot(x + 194, 55, 30, c, INK, 3)}).join(''))

// Directions
const rose = (turn, names) => dot(125, 125, 118, '#fff', INK, 5) + `<g transform="rotate(${turn} 125 125)">` + path('M125 45L142 125H108Z', INK, 3, RED) + path('M125 205L142 125H108Z', INK, 3, '#dfe5e8') + '</g>' +
  names.map(([name, a, size = 21]) => { const [x, y] = at(125, 125, a % 180 ? 86 : 95, a + turn); return text(name, x, y + 7, size, a === 0 ? RED : INK) }).join('')
const winds = [['צפון', 0], ['מזרח', 90], ['דרום', 180], ['מערב', 270]]
add('compass_main', 250, 250, () => rose(0, winds))
add('compass_between', 250, 250, () => rose(0, winds) + [45, 135, 225, 315].map(a => arrow(...at(125, 125, 40, a), ...at(125, 125, 98, a), BLUE, 5)).join(''))
add('compass_turned', 250, 250, () => rose(120, winds) + bend(125, 125, 50, 130, 200, TEAL, 5))
add('heading', 560, 120, async () => {
  let all = ''
  for (let i = 0; i < 5; i++) all += await image('object_fish', 15 + i * 110, 15, 85, 85, 0, i === 3)
  return all
})
add('heading_turned', 560, 120, async () => {
  let all = ''
  for (let i = 0; i < 5; i++) all += await image('organism_bee', 15 + i * 110, 15, 85, 85, i === 1 ? 90 : 0)
  return all
})
add('spin', 420, 120, async () => await image('object_fish', 15, 15, 90, 90, -90) + bend(200, 60, 40, -120, 90, TEAL, 7) + await image('object_fish', 300, 15, 90))

// Feelings: brows, eyes and mouth say it all
const face = (x, brows, eye, mouth) => dot(x, 80, 62, '#f6cfa8', INK, 4) + path(`M${x - 60} 66Q${x - 50} 12 ${x} 14Q${x + 50} 12 ${x + 60} 66Q${x + 30} 40 ${x} 42Q${x - 30} 40 ${x - 60} 66Z`, INK, 3, '#6b4226') +
  [-1, 1].map(s => dot(x + s * 23, 80, eye + 4, '#fff', INK, 2) + dot(x + s * 23, 80, eye * .6, INK) +
    line(x + s * 34, 60 + brows[0], x + s * 12, 60 + brows[1], '#6b4226', 6)).join('') + mouth(x)
add('face_happy', 150, 150, () => face(75, [0, -3], 7, x => path(`M${x - 24} 106Q${x} 140 ${x + 24} 106Z`, INK, 4, '#fff')))
add('face_sad', 150, 150, () => face(75, [4, -6], 7, x => path(`M${x - 20} 122Q${x} 102 ${x + 20} 122`, INK, 5) + path(`M${x + 30} 94q-8 12 0 16q8 -4 0 -16Z`, BLUE, 2, '#8cc4f2')))
add('face_angry', 150, 150, () => face(75, [-6, 7], 6, x => path(`M${x - 20} 118Q${x} 106 ${x + 20} 118`, INK, 6)))
add('face_scared', 150, 150, () => face(75, [-4, -9], 11, x => `<ellipse cx="${x}" cy="118" rx="11" ry="13" fill="${INK}"/>`))

// קול השופר: the sounds of a set, from right to left, on one scale. A תקיעה is as long as all that is between
const ribbon = (right, y, long, color, edge) => `<rect x="${right - long + 2}" y="${y}" width="${long - 4}" height="34" rx="9" fill="${color}" stroke="${edge}" stroke-width="3"/>`
const tekiah = (right, y, long) => ribbon(right, y, long, '#d99319', '#a4670a')
const shevarim = (right, y, u) => [0, 1, 2].map(i => ribbon(right - i * 3 * u, y, 3 * u, '#2f93a5', '#18626f')).join('')
const teruah = (right, y, u) => [...Array(9).keys()].map(i => ribbon(right - i * u, y, u, '#d3603a', '#96391a')).join('')
add('shofar_tekiah', 400, 120, () => tekiah(390, 14, 380) + shevarim(390, 72, 380 / 9))
add('shofar_shevarim', 400, 64, () => shevarim(390, 14, 380 / 9))
add('shofar_teruah', 400, 64, () => teruah(390, 14, 380 / 9))
add('shofar_sets', 400, 220, () => [[18, (x, y) => shevarim(x, y, 6.6) + teruah(x - 59.4, y, 6.6)], [9, (x, y) => shevarim(x, y, 6.6)], [9, (x, y) => teruah(x, y, 6.6)]]
  .map(([units, middle], i) => {
    const y = 14 + i * 74, long = units * 6.6, right = 200 + long * 1.5 + 9
    return tekiah(right, y, long) + middle(right - long - 9, y) + tekiah(right - 2 * long - 18, y, long)
  }).join(''))

const wanted = process.argv.slice(2)
mkdirSync(OUT, {recursive: true})
for (const [name, {w, h, body}] of Object.entries(pictures)) {
  if (wanted.length && !wanted.includes(name)) continue
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" width="${w * 1.5}" height="${h * 1.5}">
    <g stroke-linecap="round" stroke-linejoin="round">${await body()}</g></svg>`
  await sharp(Buffer.from(svg), {unlimited: true}).webp({quality: 88, alphaQuality: 90, effort: 6}).toFile(OUT + `study_${name}.webp`)
}
