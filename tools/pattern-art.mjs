// Original offline visual reasoning cards. Run from the repository root.
import assert from 'node:assert/strict'
import { createRequire } from 'node:module'
import { writeFile } from 'node:fs/promises'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const main = 'android/app/src/main/'
const drawable = main + 'res/drawable-nodpi/'
const ink = '#173958', teal = '#087769', red = '#c64246', gold = '#ffb428', blue = '#3981db'
const palette = [ink, gold, '#37bea0']
const range = n => Array.from({length: n}, (_, i) => i)
const turn = (content, degrees, x = 50, y = 50) =>
  `<g transform="rotate(${degrees} ${x} ${y})">${content}</g>`
const path = (d, fill = 'none', stroke = ink, width = 4) =>
  `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${width}"/>`
const dot = (x, y, r, color = ink) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${color}"/>`
const box = (x, y, side, color, radius = 0) =>
  `<rect x="${x}" y="${y}" width="${side}" height="${side}" fill="${color}" rx="${radius}"/>`
const radial = (n, r, x = 50, y = 50, phase = 0, inner = r) =>
  range(n).map(i => {
    const a = 2 * Math.PI * (i / n + phase / 360)
    const radius = i % 2 ? inner : r
    return [x + radius * Math.sin(a), y - radius * Math.cos(a)]
  })
const polygon = points => 'M' + points.join(' L') + ' Z'
const svg = (content, width = 160) => Buffer.from(
  `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${width}" viewBox="0 0 100 100">
     <g stroke-linejoin="round" stroke-linecap="round">${content}</g></svg>`)

// Reproducible sample bank. The apps draw fresh rows, choices and order on each replay.
let seed = 7021
function pick(items) {
  seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0
  return items[Math.floor(seed / 2 ** 32 * items.length)]
}
function sample(pool, n) {
  const choices = [...pool]
  assert(choices.length >= n)
  return range(n).map(() => choices.splice(pick(range(choices.length)), 1)[0])
}

let cards = [], indices = new Map(), rows = new Set(), header
function tile(content) {
  if (!indices.has(content)) {
    indices.set(content, cards.length)
    cards.push(content)
  }
  return indices.get(content)
}
function family(name, levels, columns, source, hint) {
  header = ['@' + name, levels, columns, source, hint].join('|')
  rows.add(header)
}
// Example cells are listed in reading order. A continuous picture uses physical order.
function problem(cells, hole, pool) {
  const ids = cells.map(tile)
  const answer = ids[hole]
  const wrong = [...new Set(pool.map(tile))].filter(id => id !== answer)
  assert(Number.isInteger(answer) && wrong.length >= 3, `Bad choices in ${header}`)
  ids[hole] = '?' + answer
  rows.add(ids.join(' ') + '/' + wrong.join(' '))
}
const odd = (answer, others) => problem([answer], 0, others)
async function save(id) {
  const stem = main + 'assets/pattern_' + id
  const page = 64, side = 160
  for (let offset = 0; offset < cards.length; offset += page) {
    const sprites = cards.slice(offset, offset + page)
    const layers = await Promise.all(sprites.map(async (image, i) => ({
      input: image.startsWith('<') ? svg(image, side) :
        await sharp(drawable + image + '.webp').resize(side, side, {fit: 'contain', background: '#0000'}).png().toBuffer(),
      top: Math.floor(i / 8) * side, left: i % 8 * side,
    })))
    const create = {width: 8 * side, height: Math.ceil(sprites.length / 8) * side, channels: 4, background: '#fff'}
    const options = id === 'odd_one' ? {quality: 93} : {lossless: true, quality: 100, effort: 6}
    const file = `${stem}_${offset / page}.webp`
    await sharp({create}).composite(layers).webp(options).toFile(file)
    // Compare decoded tiles at a small phone size. Different SVG paths can
    // depict the same alternative after a complete turn or a reflection.
    const pixels = await sharp(file).resize(create.width / 4, create.height / 4).removeAlpha().raw().toBuffer()
    const rowSize = 3 * 40
    sprites.forEach((_, i) => {
      const start = (Math.floor(i / 8) * 40 * 8 + i % 8) * rowSize
      const bytes = range(40).map(y => {
        const j = start + y * 8 * rowSize
        return pixels.subarray(j, j + rowSize)
      })
      cards[offset + i] = Buffer.concat(bytes).toString('base64')
    })
  }
  for (const record of rows) {
    if (record.startsWith('@')) continue
    const [given, pool] = record.split('/')
    const choices = [given.match(/\?(\d+)/)[1], ...pool.split(' ')]
    assert.equal(new Set(choices.map(i => cards[i])).size, choices.length, 'Equivalent choices ' + record)
  }
  await writeFile(stem + '.txt', [...rows].join('\n') + '\n')
  console.log(id, rows.size, 'records,', cards.length, 'tiles')
  cards = []
  indices = new Map()
  rows = new Set()
}

// Odd one out. State the dimension being compared to disambiguate real-world objects.
// Rich family set (7-10 families per level) ensures 5-round sessions never repeat a family or sub-type.
const animals = ['camel', 'cow', 'elephant', 'lion', 'deer', 'donkey', 'goat', 'rabbit', 'zebra'].map(a => 'animal_' + a)
const fruits = ['apricot', 'banana', 'pear', 'plum', 'strawberry'].map(f => 'fruit_' + f)
const foods = ['bread', 'noodles', 'milk', 'egg', 'juice'].map(f => 'food_' + f)
const veggies = ['cucumber', 'tomato', 'pepper', 'watermelon'].map(f => 'food_' + f)
family('pictures_af', '12', 0, 'השוו בין בעלי חיים לפירות', 'שלושה שייכים לאותה קבוצה')
for (const [group, exception] of [[animals, fruits], [fruits, animals]]) {
  for (const item of exception) for (let i = 0; i < 4; i++) odd(item, sample(group, 3))
}
family('pictures_food', '12', 0, 'השוו בין בעלי חיים למאכלים', 'שלושה שייכים לאותה קבוצה')
for (const [group, exception] of [[animals, foods], [foods, animals], [animals, veggies]]) {
  for (const item of exception) for (let i = 0; i < 3; i++) odd(item, sample(group, 3))
}
family('crossings', '123', 0, 'השוו בין זוגות הקווים', 'בדקו אם שני הקווים נחתכים')
const linePalettes = [[teal, ink], [blue, red], [gold, ink], ['#2c7d4b', '#8d4382']]
const lines = (cross, i, c) => turn(
  path('M20 55H80', 'none', linePalettes[c][0], 6) +
  path(cross ? 'M39 20L60 80' : 'M39 20L74 34', 'none', linePalettes[c][1], 6), i * 22.5)
for (let i = 0; i < 32; i++) {
  const cross = Boolean(i % 2)
  const c = i % linePalettes.length
  odd(lines(cross, i % 16, c), sample(range(16), 3).map(d => lines(!cross, d, c)))
}
family('edges', '123', 0, 'השוו בין המצולעים', 'ספרו צלעות גם כאשר הצורה מוטה')
const edgeFills = ['#d9f5ee', '#ffe8c2', '#dfe9ff', '#fce1e8']
const figure = (n, i, c) => turn(path(polygon(radial(n, 40, 50, 50, 0, 34)), edgeFills[c]), 15 * i)
for (const [n, m] of [[3, 4], [4, 3], [4, 5], [5, 4], [5, 6], [6, 5]]) {
  for (let j = 0; j < 6; j++) {
    const c = (n + m + j) % edgeFills.length
    odd(figure(n, j, c), sample(range(8), 3).map(i => figure(m, i, c)))
  }
}
family('fill_style', '123', 0, 'השוו בין מילוי הצורות', 'שלוש צורות מלאות ואחת ריקה, או להפך')
const fillColors = [teal, blue, red, gold]
const fillShape = (n, filled, c, deg) => {
  const d = n === 0 ? 'M50 14A36 36 0 1 0 50.01 14Z' : polygon(radial(n, 38, 50, 50, 0, n === 10 ? 19 : 38))
  return turn(path(d, filled ? fillColors[c] : 'none', ink, 4.5), deg)
}
for (let i = 0; i < 24; i++) {
  const filled = Boolean(i % 2), c = i % fillColors.length
  const shapes = sample([0, 3, 4, 5, 6, 10], 4)
  odd(fillShape(shapes[0], filled, c, pick([0, 20, 45])),
    shapes.slice(1).map(s => fillShape(s, !filled, c, pick([0, 20, 45]))))
}
family('dot_count', '123', 0, 'ספרו את הנקודות בכל כרטיס', 'בשלושה כרטיסים יש אותה כמות נקודות')
const dotPos = {
  2: [[34, 50], [66, 50]],
  3: [[50, 28], [30, 66], [70, 66]],
  4: [[30, 32], [68, 30], [34, 68], [70, 66]],
  5: [[30, 30], [70, 30], [50, 50], [30, 70], [70, 70]],
}
const dotFrames = [
  path('M14 14H86V86H14Z', '#faf8f2', ink, 3),
  `<circle cx="50" cy="50" r="40" fill="#faf8f2" stroke="${ink}" stroke-width="3"/>`,
  path(polygon(radial(6, 42)), '#faf8f2', ink, 3),
  path('M50 10L90 50L50 90L10 50Z', '#faf8f2', ink, 3),
]
const dotTile = (n, frame, deg, c) =>
  dotFrames[frame] + turn(dotPos[n].map(([x, y]) => dot(x, y, 7.5, fillColors[c])).join(''), deg)
for (const [a, b] of [[2, 3], [3, 2], [3, 4], [4, 3], [4, 5], [5, 4]]) {
  for (let j = 0; j < 4; j++) {
    const c = (a + b + j) % fillColors.length
    const frames = sample([0, 1, 2, 3], 4)
    odd(dotTile(a, frames[0], j * 20, c), frames.slice(1).map((f, idx) => dotTile(b, f, idx * 25, c)))
  }
}
family('closure', '123', 0, 'בדקו אם הצורה סגורה או פתוחה', 'בשלוש צורות המסגרת סגורה ובאחת יש פתח, או להפך')
const closedOpen = (open, kind, deg, c) => {
  const col = fillColors[c]
  const closed = [
    path('M50 15A35 35 0 1 0 50.01 15Z', 'none', col, 6),
    path('M20 20H80V80H20Z', 'none', col, 6),
    path('M50 16L84 78H16Z', 'none', col, 6),
    path(polygon(radial(6, 36)), 'none', col, 6),
  ][kind]
  const broken = [
    path('M76 26A35 35 0 1 0 84 58', 'none', col, 6),
    path('M20 42V20H80V80H20V64', 'none', col, 6),
    path('M32 48L50 16L84 78H16', 'none', col, 6),
    path('M50 14L81 32V68L50 86L19 68', 'none', col, 6),
  ][kind]
  return turn(open ? broken : closed, deg)
}
for (let i = 0; i < 24; i++) {
  const open = Boolean(i % 2), c = i % fillColors.length
  const kinds = sample([0, 1, 2, 3], 4)
  odd(closedOpen(open, kinds[0], pick([0, 45, 90, 135]), c),
    kinds.slice(1).map((k, idx) => closedOpen(!open, k, idx * 45, c)))
}
family('stroke_style', '123', 0, 'השוו בין סוג הקו של הצורות', 'שלוש צורות בקו רציף ואחת בקו מקווקו, או להפך')
const strokeTile = (dashed, kind, deg, c) => {
  const d = [
    'M50 16A34 34 0 1 0 50.01 16Z',
    'M20 20H80V80H20Z',
    'M50 16L84 78H16Z',
    polygon(radial(5, 36)),
  ][kind]
  const body = path(d, 'none', fillColors[c], 5.5)
  return turn(dashed ? `<g stroke-dasharray="9 9">${body}</g>` : body, deg)
}
for (let i = 0; i < 24; i++) {
  const dashed = Boolean(i % 2), c = i % fillColors.length
  const kinds = sample([0, 1, 2, 3], 4)
  odd(strokeTile(dashed, kinds[0], pick([0, 30, 60]), c),
    kinds.slice(1).map((k, idx) => strokeTile(!dashed, k, idx * 30, c)))
}
family('rosette', '23', 0, 'השוו את הקישוטים סביב הפרחים', 'בדקו אם ארבע הזוויות פונות לאותו כיוון ביחס למרכז')
const petalFills = ['#b9deff', '#ffd1dc', '#c9f2e1', '#ffe8a8']
function rosette(phase, winding, flaw, c = 0) {
  return turn(range(4).map(i => turn(
    path('M50 50 Q28 8 50 8 Q72 8 50 50', petalFills[c], ink, 3) +
    turn(path('M13 35V15H33', 'none', teal), i === flaw ? 180 : winding, 23, 25), i * 90)).join('')
    + dot(50, 50, 6, gold), phase)
}
for (const i of range(36)) {
  const c = i % petalFills.length
  odd(rosette(pick([0, 15, 30, 45]), 0, i % 4, c),
    sample([0, 15, 30, 45], 3).map(angle => rosette(angle, pick([0, 180]), undefined, c)))
}
family('chirality', '23', 0, 'סובבו את הצורה בראש ובדקו מי הפוכה', 'שלוש צורות זהות בסיבוב ואחת משתקפת כמראה')
const flagGlyph = (flip, deg, c) => {
  const base = path('M32 78V22H68V42H48V78Z', fillColors[c], ink, 3.5) + dot(58, 32, 4.5, '#fff')
  return turn(flip ? `<g transform="translate(100 0) scale(-1 1)">${base}</g>` : base, deg)
}
for (let i = 0; i < 24; i++) {
  const flip = Boolean(i % 2), c = i % fillColors.length
  const degs = sample([0, 45, 90, 135, 180, 225, 270, 315], 4)
  odd(flagGlyph(flip, degs[0], c), degs.slice(1).map(d => flagGlyph(!flip, d, c)))
}
family('nested_match', '23', 0, 'השוו בין הצורה החיצונית לפנימית', 'בשלושה כרטיסים הצורה הפנימית תואמת לחיצונית')
const nestedPair = (outer, inner, c) => {
  const make = (n, r, fill) => n === 0
    ? `<circle cx="50" cy="50" r="${r}" fill="${fill}" stroke="${ink}" stroke-width="3.5"/>`
    : path(polygon(radial(n, r, 50, 50, n === 4 ? 45 : 0)), fill, ink, 3.5)
  return make(outer, 40, petalFills[c]) + make(inner, 18, fillColors[c])
}
for (let i = 0; i < 24; i++) {
  const c = i % fillColors.length
  const kinds = sample([0, 3, 4, 6], 4)
  odd(nestedPair(kinds[0], kinds[1], c), kinds.slice(1).map(k => nestedPair(k, k, c)))
}
await save('odd_one')

// Motion. The last term is the missing one. Every path shows at least one turn.
function sequence(order, render, pool) {
  problem(order.map(render), order.length - 1, pool.map(render))
}
const arrow = path('M50 75V23M31 43L50 23L69 43', 'none', ink, 7)
for (const [kind, drawing] of [
  ['pointer', dot(50, 50, 44, '#caf0ed') + arrow],
  ['frame', path('M20 20V80H80V20', 'none', ink, 8) + dot(50, 20, 6, red)],
]) {
  for (const [levels, steps] of [['12', [2,-2]], ['23', [1,-1]], ['3', [3,-3]]]) {
    family(kind, levels, 4, 'המשיכו את הסיבוב מימין לשמאל', 'בדקו את גודל הסיבוב ואת כיוונו בכל צעד')
    for (const start of range(8)) for (const step of steps) {
      const angles = range(4).map(i => (start + step * i + 16) % 8)
      sequence(angles, a => turn(drawing, 45 * a), range(4).map(i => (angles[3] + i * 2) % 8))
    }
  }
}
family('dots', '23', 5, 'הנקודה עוברת בכל המשבצות בלי לחזור', 'בקצה השורה הנקודה עוברת לשורה הבאה ומחליפה כיוון')
const fieldV = path('M50 5V95 M14 35H86 M14 65H86', 'none', ink, 3)
const fieldH = path('M5 50H95 M35 14V86 M65 14V86', 'none', ink, 3)
for (let i = 0; i < 4; i++) {
  const dotsV = id => fieldV + dot(32 + (id % 2) * 36, 20 + Math.floor(id / 2) * 30, 10, red)
  const dotsH = id => fieldH + dot(20 + Math.floor(id / 2) * 30, 32 + (id % 2) * 36, 10, blue)
  const move = n => i & 1 ? n ^ 1 : n
  const route = [0, 1, 3, 2, 4, 5].map(move)
  if (i & 2) route.reverse()
  for (const start of [0, 1]) {
    sequence(route.slice(start, start + 5), dotsV, range(6))
    sequence(route.slice(start, start + 5), dotsH, range(6))
  }
}
family('orbit', '123', 4, 'עקבו אחרי הנקודה סביב הצורה', 'הנקודה מתקדמת פינה אחת בכל צעד')
for (const [n, col] of [[4, red], [6, teal], [5, blue]]) {
  const verts = radial(n, 34, 50, 50, n === 4 ? 45 : 0)
  const base = path(polygon(verts), '#f5f9fa', ink, 3.5)
  const orb = k => base + dot(verts[k % n][0], verts[k % n][1], 9, col)
  for (const start of range(n)) for (const dir of [1, -1]) {
    const seq = range(4).map(i => (start + dir * i + n * 4) % n)
    sequence(seq, orb, range(n))
  }
}
family('petals', '123', 4, 'המשיכו את שינוי הפרח מימין לשמאל', 'ספרו את עלי הכותרת והשוו בין שני פרחים סמוכים')
for (const [phase, pFill, pStroke] of [[0, '#ffb5bc', red], [90, '#b9deff', blue], [180, '#c6f2e2', teal], [270, '#ffe39b', '#c67c10']]) {
  const flower = n => range(n).map(i => turn(
    path('M50 53 Q30 8 50 7 Q70 8 50 53', pFill, pStroke, 3), phase + i * 45)).join('') + dot(50, 50, 10, gold)
  for (const count of [1, 2, 3, 4, 5]) for (const direction of [1, -1]) {
    const terms = range(4).map(i => i + count)
    sequence(direction === 1 ? terms : terms.reverse(), flower, range(8).map(n => n + 1))
  }
}
family('size', '123', 4, 'המשיכו את הסדרה מימין לשמאל', 'שימו לב בכמה גדלה או קטנה הצורה בכל צעד')
for (const piece of [
  path('M50 89C-36 30 19 -8 50 25C81 -8 136 30 50 89Z', '#fa6f7c', red),
  path(polygon(radial(10, 44, 50, 50, 0, 22)), gold),
  path(polygon(radial(6, 42)), '#7bd7bf'),
  path(polygon(radial(4, 44, 50, 50, 0)), '#8fc4ff', blue),
  path(polygon(radial(5, 43)), '#d9b5ff', '#6a3fa0'),
]) {
  const scale = n => `<g transform="translate(50 50) scale(${.32 + .13 * n}) translate(-50 -50)">${piece}</g>`
  for (const start of [0, 1, 2]) {
    const order = range(4).map(i => start + i)
    sequence(order, scale, range(6))
    sequence(order.reverse(), scale, range(6))
  }
}
await save('motion_patterns')

// Matrices: the final column is the row result. Two full rows demonstrate each rule.
function table(rows, render, pool, hole = 8) {
  problem(rows.flat().map(render), hole, pool)
}
const stand = path('M9 90H91 M17 87V49H83V87', 'none', ink, 4)
const signed = (n, sides) => {
  const y = n < 0 ? 69 : 27
  const k = Math.abs(n)
  if (!k) return stand
  if (!sides) return stand + range(k).map(i => dot(50 + (2 * i - k + 1) * 7.5, y, 6, teal)).join('')
  const mark = k === 1 ? 'M34 ' + y + 'h32' : polygon(radial(k, 15, 50, y, k === 4 ? 45 : 0))
  return stand + path(mark, 'none', teal)
}
for (const sides of [false, true]) {
  const numbers = (sides ? [-5,-4,-3,-1,0,1,3,4,5] : [-4,-3,-2,-1,0,1,2,3,4])
  const render = n => signed(n, sides)
  family(sides ? 'sides' : 'counts', sides ? '3' : '23', 3,
    'בכל שורה השלישי מתקבל משני הראשונים',
    sides ? 'חברו צלעות מלמעלה וחסרו מבפנים. קו יחיד שווה אחת' : 'חברו נקודות מעל המסגרת וחסרו נקודות בתוכה')
  const pairs = numbers.filter(Boolean).flatMap(a => numbers.filter(b => b && numbers.includes(a + b))
    .map(b => [a, b, a + b]))
  for (const i of range(64)) {
    // Demonstrate positive and negative values before asking for the sum.
    const rows = [pick(pairs.filter(([a,b]) => a > 0 && b > 0)),
      pick(pairs.filter(([a,b]) => a > 0 && b < 0)), pick(pairs)]
    table(rows, render, numbers.map(render))
  }
}
function grid(mask) {
  return range(9).map(i => box(8 + (i % 3) * 28, 8 + Math.floor(i / 3) * 28,
    28, mask & 1 << i ? teal : '#f4f9fa')).join('') +
    path('M8 8H92V92H8Z M36 8V92 M64 8V92 M8 36H92 M8 64H92', 'none', ink, 2.5)
}
function strokes(mask) {
  return path('M8 8H92V92H8Z', 'none', ink, 3) +
    ['M8 8L92 92', 'M8 92L92 8', 'M50 8V92', 'M8 50H92'].map((d,i) =>
      mask & 1 << i ? path(d) : '').join('') + (mask & 16 ? dot(50, 50, 9, teal) : '')
}
for (const [kind, levels, render, bits, combine, hint] of [
  ['overlay', '23', grid, 9, (a,b) => a | b, 'אחדו את כל המשבצות הצבועות בשני הלוחות הראשונים'],
  ['cancel', '3', strokes, 5, (a,b) => a ^ b, 'מחקו קווים ונקודות המופיעים בשני הריבועים הראשונים'],
]) {
  family(kind, levels, 3, 'חברו את שני הציורים הראשונים בכל שורה', hint)
  // Include shared and non-shared marks in every example to distinguish union from XOR.
  const samples = range(kind === 'overlay' ? 20 : 60).map(() => {
    const [a,b,c,d] = sample(range(bits), 4).map(i => 1 << i)
    const x = a | b, y = b | c | d
    return [x, y, combine(x, y)]
  })
  for (let i = 0; i < 60; i++) {
    const rows = sample(samples, 3)
    const [a,b,c] = rows[2]
    table(rows, render, [a,b,c,a ^ b,a | b,a & b].map(render))
  }
}
function nested(code) {
  const n = [3, 4, 10][Math.floor(code / 3)]
  const shape = (r, shift) => path(polygon(radial(n, r, 50, 52, n === 4 ? 45 : 0, n === 10 ? r * .50 : r)),
    palette[(code + shift) % 3], 'none')
  return box(3, 3, 94, palette[code % 3], 10) + shape(42, 1) + shape(20, 2)
}
family('colours', '23', 3, 'חפשו חוקיות בשורות ובטורים', 'בכל שורה ובכל טור כל צורה וכל צבע רקע מופיעים פעם אחת')
for (const i of range(66)) {
  const shapes = sample(range(3), 3), colors = sample(range(3), 3)
  const rows = range(3).map(r => range(3).map(c => shapes[(r + c) % 3] * 3 + colors[(r * 2 + c) % 3]))
  table(rows, nested, range(9).map(nested), i % 9)
}
function stars(n) {
  const vertices = range(n + 1).map(i => [50 + 7.7 * (2 * i - n), i % 2 ? 67 : 33])
  return path('M' + vertices.map(([x,y]) => [x,y]).join(' L'), 'none', ink, 3) +
    vertices.slice(1).map(([x,y]) =>
      path(polygon(radial(10, 10, x, y === 67 ? 83 : 17, 0, 5)), gold, ink, 1.6)).join('')
}
family('stars', '23', 3, 'עקבו אחרי הכוכבים ואחרי הקו', 'מספר הכוכבים משתנה באחד בכל צעד לאורך השורה והטור')
for (const start of range(4)) for (const [dx, dy] of [[1,1], [-1,1], [1,-1], [-1,-1]]) {
  const starTile = n => turn(stars(n), start * 90)
  const rows = range(3).map(r => range(3).map(c => 3 + (r-1)*dy + (c-1)*dx))
  for (const hole of [2, 5, 8]) table(rows, starTile, [1,2,3,4,5].map(starTile), hole)
}
await save('visual_matrix')

// Analogies. A complete example row precedes a new starting figure.
const bent = path('M38 71V54Q38 40 51 40H67 M54 27L67 40L54 53', 'none', ink, 5)
const elbow = i => path('M50 4L96 50L50 96L4 50Z', '#e9f4ff', blue, 3) + turn(bent, 45 * i)
for (const [levels, steps] of [['2', [2,6]], ['3', [1,3,5,7]]]) {
  family('turn', levels, 2, 'מצאו את הקשר בין החצים בכל שורה', 'סובבו את החץ התחתון כמו את העליון, באותו כיוון ובאותה זווית')
  for (const a of range(8)) for (const step of steps) {
    const b = (a + pick([1,3,5,7])) % 8
    const answer = (b + step) % 8
    problem([a, (a + step) % 8, b, answer].map(elbow), 3,
      [(b + 8 - step) % 8, (answer + 4) % 8, b, (answer + 1) % 8].map(elbow))
  }
}
const symbols = [
  dot(50, 50, 32, teal),
  path(polygon(radial(3, 38, 50, 55)), gold, 'none'),
  path('M17 40H40V17H60V40H83V60H60V83H40V60H17Z', blue, 'none'),
  path('M50 13L87 50L50 87L13 50Z', red, 'none'),
]
function chain(parts, joined) {
  const step = joined ? 14 : 24
  return parts.map((k,i) => `<g transform="translate(${50 + (i - 1.5) * step} 50) scale(.3) translate(-50 -50)">${symbols[k]}</g>`).join('')
}
family('overlap', '23', 2, 'השוו בין המרווחים ובין סדר הצורות', 'קרבו את הצורות ושמרו על הסדר שלהן')
for (const i of range(48)) {
  const example = sample(range(4), 2)
  const start = sample(range(4), 4)
  const [a,b,c,d] = start
  const strip = example.concat(example)
  problem([chain(strip, false), chain(strip, true), chain(start, false), chain(start, true)], 3,
    [[a,c,b,d], [d,c,b,a], [a,b,d,c], [b,a,c,d]].map(order => chain(order, true)))
}
function corners(n, phase, style) {
  const vertices = radial(n, 32, 50, 50, phase)
  const outline = path(polygon(vertices))
  if (style === 0) return outline
  if (style === 1) return `<g stroke-dasharray="6 7">${outline}</g>`
  const arc = 90 - 180 / n
  const x = 13 * Math.sin(arc * Math.PI / 180), y = 13 * Math.cos(arc * Math.PI / 180)
  return range(n).map(i => turn(turn(
    path(`M50 18l-${x} ${y}a13 13 0 1 1 ${2*x} 0Z`, teal, 'none'), 90 * (style - 2), 50, 18),
    i * 360 / n + phase)).join('')
}
family('corners', '23', 3, 'עקבו אחר קודקודי הצורה בכל שורה', 'דמיינו את הצורה בין העיגולים. הפתחים פונים כלפי פנים')
for (const a of [3,4,5,6]) for (const b of [3,4,5,6]) if (a !== b) {
  for (const phase of [0, 45]) {
    const series = n => [0,1,2].map(s => corners(n, phase, s))
    problem(series(a).concat(series(b)), 5, [3,4,5].map(s => corners(b, phase, s)))
  }
}
// Additional analogy families: fill/outline toggle, mirror reflection, and inner-dot scale.
const analogyShapes = [
  (fill, col) => `<circle cx="50" cy="50" r="34" fill="${fill ? col : 'none'}" stroke="${ink}" stroke-width="4.5"/>`,
  (fill, col) => path(polygon(radial(3, 38, 50, 56)), fill ? col : 'none', ink, 4.5),
  (fill, col) => path('M18 18H82V82H18Z', fill ? col : 'none', ink, 4.5),
  (fill, col) => path(polygon(radial(5, 38)), fill ? col : 'none', ink, 4.5),
  (fill, col) => path(polygon(radial(6, 38)), fill ? col : 'none', ink, 4.5),
]
family('invert_fill', '23', 2, 'בדקו איך השתנה מילוי הצורה', 'החליפו בין צורה מלאה לריקה ושמרו על הצורה')
for (let i = 0; i < 24; i++) {
  const [s1, s2, d1, d2] = sample(range(analogyShapes.length), 4)
  const col = fillColors[i % fillColors.length]
  const col2 = fillColors[(i + 1) % fillColors.length]
  const startFilled = Boolean(i % 2)
  problem(
    [analogyShapes[s1](startFilled, col), analogyShapes[s1](!startFilled, col),
     analogyShapes[s2](startFilled, col), analogyShapes[s2](!startFilled, col)],
    3,
    [analogyShapes[s2](startFilled, col), analogyShapes[d1](!startFilled, col),
     analogyShapes[s2](!startFilled, col2), analogyShapes[d2](!startFilled, col)]
  )
}
family('mirror_analogy', '23', 2, 'בדקו איזה שיקוף בוצע בשורה הראשונה', 'הפכו את הצורה התחתונה באותו כיוון כמו את העליונה')
const asym = [
  path('M28 78V22H68V42H46V78Z', teal, ink, 3.5),
  path('M24 22H74V40L48 56V78H24Z', gold, ink, 3.5),
  path('M26 76V26L74 44L46 58V76Z', blue, ink, 3.5),
  path('M28 24H60L76 46L52 76H28V52H48Z', red, ink, 3.5),
]
const xform = (g, mode) => mode === 0 ? g
  : mode === 1 ? `<g transform="translate(100 0) scale(-1 1)">${g}</g>`
  : mode === 2 ? `<g transform="translate(0 100) scale(1 -1)">${g}</g>`
  : `<g transform="translate(100 100) scale(-1 -1)">${g}</g>`
for (const a of range(4)) for (const b of range(4)) if (a !== b) {
  for (const mode of [1, 2]) {
    problem([xform(asym[a], 0), xform(asym[a], mode), xform(asym[b], 0), xform(asym[b], mode)], 3,
      [0, 3 - mode, 3].map(m => xform(asym[b], m)))
  }
}
family('inner_mark', '23', 2, 'בדקו מה נוסף או הוסר בתוך הצורה', 'בצעו את אותו שינוי בצורה התחתונה')
const ringed = (s, hasDot, col) => analogyShapes[s](false, col) + (hasDot ? dot(50, 50, 12, col) : '')
for (let i = 0; i < 24; i++) {
  const [s1, s2, d1, d2] = sample(range(analogyShapes.length), 4)
  const col = fillColors[i % fillColors.length], alt = fillColors[(i + 2) % fillColors.length]
  const addDot = Boolean(i % 2)
  problem([ringed(s1, !addDot, col), ringed(s1, addDot, col), ringed(s2, !addDot, col), ringed(s2, addDot, col)], 3,
    [ringed(s2, !addDot, col), ringed(s2, addDot, alt), ringed(d1, addDot, col), ringed(d2, addDot, col)])
}
await save('shape_analogy')

// Continuous artwork. Every alternative is cut at the same coordinates.
// Shifting the palette changes every boundary stripe without changing geometry.
const stripes = [
  ['#123958', '#76bdde', '#265c7e', '#c9eff5'],
  ['#205344', '#ffcb57', '#168e85', '#fcf8df'],
  ['#652c53', '#ffaaa0', '#9b4969', '#fff1ca'],
  ['#2d4a22', '#a8df8e', '#4d8b31', '#f3fde8'],
]
function patch(kind, colors, gap, i, shift) {
  const x = (i % 3) * 100, y = Math.floor(i / 3) * 100
  const stripe = n => {
    const start = gap * n
    const curve = [
      'l82 77-84 64 89 75-88 110',
      'l203 330',
      'c129 86-129 172 0 320',
      'l-96 90 68 63-100 105 69 71',
      'l65 65-65 65 65 65-65 65 65 65',
      'c-105 90 105 180 0 320',
    ][kind]
    return path(`M${start} -5 ${curve}`, 'none', colors[(n + shift + 40) % 4], gap * 1.04)
  }
  return `<g transform="translate(${-x} ${-y})" stroke-linecap="butt">${range(44).map(d => stripe(d - 18)).join('')}</g>`
}
for (const [kind, name] of ['chevron', 'slant', 'waves', 'elbows', 'zigzag', 'ribbons'].entries()) {
  for (const [levels, gap] of [['12', 43], ['23', 24]]) {
    family(name, levels, 3, 'בחרו את החלק שמשלים את התמונה', 'עקבו אחרי הצבעים בשוליים של הפתח מכל הצדדים')
    for (const colors of stripes) {
      const cells = range(9).map(i => patch(kind, colors, gap, i, 0))
      for (const hole of gap > 30 ? [1, 4, 7] : [1, 3, 4, 5, 7]) {
        problem(cells, hole, [1,2,3].map(shift => patch(kind, colors, gap, hole, shift)))
      }
    }
  }
}
await save('pattern_patch')

// Each fold halves the active rectangle. Reflect an index, not an image, so
// no hole can accidentally land directly on a crease or disappear under another.
const paper = box(5, 5, 90, '#e6eef2', 2)
function folded(rect, axis, direction) {
  const next = [...rect]
  next[axis + 2] /= 2
  if (direction > 0) next[axis] += next[axis + 2]
  return next
}
function sheet([x,y,w,h], unit) {
  return paper + path(`M${6+x*unit} ${6+y*unit} h${w*unit} v${h*unit} h-${w*unit}Z`, '#ffe5a3', ink, 2.5)
}
function foldStep(rect, axis, direction, unit) {
  const [x,y,w,h] = rect
  const cx = 6 + (x + w / 2) * unit, cy = 6 + (y + h / 2) * unit
  const length = rect[axis + 2] * unit
  const crease = axis ? `M${6+x*unit} ${cy} h${w*unit}` : `M${cx} ${6+y*unit} v${h*unit}`
  const half = .32 * length
  const line = path(`M-${half} 0H${half} l-9 -8 M${half} 0l-9 8`, 'none', red, 5)
  return sheet(rect, unit) + `<g stroke-dasharray="4 5">${path(crease, 'none', ink, 3)}</g>`
    + `<g transform="translate(${cx} ${cy}) rotate(${axis*90 + (direction > 0 ? 0 : 180)})">${line}</g>`
}
for (const depth of [1,2,3]) {
  const n = depth === 3 ? 8 : 4
  const unit = 88 / n
  family('fold' + depth, String(depth), depth + 2,
    'קפלו לפי החצים מימין לשמאל. הנקודה היא חור בנייר',
    'פתחו את הקיפולים מהסוף להתחלה. בכל פתיחה החורים משתקפים מעבר לקפל')
  for (const start of [0,1]) for (const signs of range(1 << depth)) {
    const whole = [0, 0, n, n]
    let rect = whole
    const steps = [], creases = []
    for (const i of range(depth)) {
      const axis = (i + start) % 2, direction = signs & (1 << i) ? 1 : -1
      steps.push(foldStep(rect, axis, direction, unit))
      creases.unshift([axis, 2 * rect[axis] + rect[axis + 2] - 1])
      rect = folded(rect, axis, direction)
    }
    const mark = ([x,y]) => dot(6 + (x + .5) * unit, 6 + (y + .5) * unit, unit * .38)
    const slots = range(rect[2]).flatMap(x => range(rect[3]).map(y => [rect[0]+x, rect[1]+y]))
    const opened = slots.map(slot => {
      let holes = [slot]
      for (const [axis, twiceCenter] of creases) {
        holes = holes.concat(holes.map(([x,y]) => axis ? [x, twiceCenter-y] : [twiceCenter-x, y]))
      }
      assert.equal(new Set(holes.map(String)).size, 2 ** depth)
      assert(holes.flat().every(v => v >= 0 && v < n))
      return sheet(whole, unit) + holes.sort().map(mark).join('')
    })
    assert.equal(new Set(opened).size, slots.length)
    slots.forEach((slot,i) => problem([...steps, sheet(rect, unit) + mark(slot), opened[i]], depth + 1, opened))
  }
}
await save('paper_folding')

// Illustrated library badges. Palette, bevel and gloss echo Ulpan's series pieces.
const jewel = {
  cherry: ['#ffac8f', '#ff575e', '#c9223d', '#871433'],
  jade: ['#acffeb', '#12c1a7', '#007476', '#074d50'],
  sun: ['#fff691', '#ffca35', '#f68918', '#9d4618'],
  ocean: ['#8af0ff', '#39a6f4', '#2755bb', '#163373'],
  iris: ['#edc6ff', '#ae83fb', '#6c4bc3', '#452688'],
}
const defs = Object.entries(jewel).map(([name, [gloss, face, shadow]]) =>
  `<linearGradient id="${name}" x1="0%" x2="20%" y1="0%" y2="100%">
    <stop stop-color="${gloss}"/><stop offset="50%" stop-color="${face}"/>
    <stop offset="100%" stop-color="${shadow}"/></linearGradient>`).join('')
function enamel(d, color) {
  const [gloss, , shadow, outline] = jewel[color]
  return `<g transform="translate(0 2.5)">${path(d, shadow, outline, 2)}</g>`
    + path(d, `url(#${color})`, outline, 1.5)
    + path(d, 'none', gloss, .6)
}
function at(content, x, y, scale = 1) {
  return `<g transform="translate(${x} ${y}) scale(${scale}) translate(-50 -50)">${content}</g>`
}
const sparkle = (x,y,r) => path(polygon(radial(8, r, x, y, 0, .31*r)), '#ffda4b', '#c97022', .6)
const star = enamel(polygon(radial(10, 37, 50, 50, 0, 19)), 'sun')
async function logo(name, content) {
  const shadow = '<ellipse cx="50" cy="91" rx="38" ry="4" fill="#694a1e" opacity=".19"/>'
  await sharp(svg(`<defs>${defs}</defs>` + shadow + content, 384)).webp({quality: 95}).toFile(drawable + 'logo_' + name + '.webp')
}
const round = 'M50 10A40 40 0 1 0 50.01 10Z'
const marble = enamel(round, 'ocean') + dot(35, 27, 6, '#e0ffff')
const glass = path(round, '#ddffff', '#0c4741', 6) + at(star, 50, 48, .7) +
  path('M25 44Q29 25 48 22', 'none', '#fff', 4)
await logo('odd_one', at(marble,21,31,.39) + at(marble,19,69,.36) + at(marble,80,27,.41) +
  enamel('M63 61L91 79Q98 84 91 92Q87 96 82 92L58 70Z', 'jade') +
  at(glass,49,46,.65) + sparkle(32,10,7) + sparkle(74,53,5))
const swoop = 'M13 48 A37 37 0 0 1 82 30 L92 26 L87 51 L62 40 L71 35 A25 25 0 0 0 25 48 Z'
await logo('motion_patterns', enamel(swoop, 'jade') + turn(enamel(swoop, 'ocean'), 180)
  + at(star,50,49,.51) + sparkle(14,13,7) + sparkle(87,80,6))
const square = 'M24 9H76Q91 9 91 24V76Q91 91 76 91H24Q9 91 9 76V24Q9 9 24 9Z'
await logo('visual_matrix', turn(range(9).map(i => {
  const r = Math.floor(i / 3), c = i % 3
  return at(enamel(square, ['iris','jade','sun'][(r+c)%3]) +
    path([round,polygon(radial(3,36,50,57)),polygon(radial(10,34,50,50,0,18))][(2*r+c)%3],
      '#fffee6', 'none'), 22+c*28, 22+r*28, .32)
}).join(''), -8) + sparkle(88,12,7))
const twin = enamel(square, 'ocean') + path('M31 76V44Q31 29 45 29H51V17L77 35L51 54V42H45V76Z', '#fff6c9', ink, 2)
await logo('shape_analogy', turn(at(twin,30,33,.52),-8,30,33) +
  turn(at(twin,70,67,.52),98,70,67) + at(enamel(swoop,'sun'),72,30,.48)
  + sparkle(28,76,9) + sparkle(12,61,4))
const fabric = enamel(square, 'jade') + path('M10 24L29 41L55 17L79 39L90 30V46L79 56L55 34L29 58L10 42Z',gold,ink,1.8)
  + path('M10 49L29 65L55 43L79 65L90 55V71L79 82L55 61L29 83L10 67Z','#ff715c',ink,1.8)
await logo('pattern_patch', turn(at(fabric,42,43,.88) + box(41,48,29,ink,2), -10) +
  turn(at(fabric,75,74,.43), 12, 75, 74) + sparkle(89,29,7))
await logo('paper_folding', turn(enamel('M13 10H87V86H13Z','sun')
  + path('M13 48H87M50 10V86', 'none','#ba6020',1.5)
  + dot(32,29,6,ink) + dot(32,67,6,ink) + dot(68,67,6,ink)
  + enamel('M50 10L50 48L87 48Z','cherry') + at(enamel(swoop,'ocean'),70,27,.59),-10))
