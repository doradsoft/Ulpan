// Shoulder, sleeve and collar ranks of the public services, listed in guides/services.md.
// Run `node tools/rank-art.mjs` from the repo root with Sharp in ios/.build.
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const [WIDTH, HEIGHT, MIDDLE, FLOOR] = [230, 384, 115, 360]

const lines = (points, close = true) => 'M' + points.map(p => p.map(x => +x.toFixed(2)).join(' ')).join('L') + (close ? 'Z' : '')
const star = (count, outer, inner) => lines(Array.from({ length: count * 2 }, (_, i) => {
  const angle = Math.PI * i / count - Math.PI / 2
  const r = i % 2 ? inner : outer
  return [r * Math.cos(angle), r * Math.sin(angle)]
}))

// Every mark is drawn around its own center. `tall` is the room that it takes in the stack.
const at = (y, body, x = MIDDLE, turn = 0, size = 1) => `<g transform="translate(${x} ${y}) rotate(${turn}) scale(${size})">${body}</g>`
// A vine leaf with five round lobes. The left side mirrors the right one.
const half = side => [[15, -40, 19, -26, 12, -17], [23, -35, 38, -34, 47, -22], [46, -7, 37, 1, 24, 3], [35, 5, 43, 14, 38, 28], [25, 33, 12, 30, 4, 23], [4, 32, 4, 40, 4, 47]]
  .map(c => 'C' + c.map((x, i) => i % 2 ? x : side * x).join(' ')).join('')
const veins = 'M0 40V-30M0 14L31 -10M0 14L-31 -10M0 24L18 20M0 24L-18 20'
const leaf = ({ fill, edge, vein }) => ({
  tall: 98,
  body: `${[1, -1].map(side => `<path d="M0 -47${half(side)}H0" fill="${fill}" stroke="${edge}" stroke-width="3"/>`).join('')}
    <path d="${veins}" stroke="${vein}" stroke-width="3.5" fill="none"/>`
})
const chevron = (y, ink, band = 17, wide = 84, drop = 43) =>
  `<path d="${lines([[-wide, y - drop], [0, y], [wide, y - drop], [wide, y - drop + band], [0, y + band], [-wide, y - drop + band]])}" ${ink}/>`
// Stacks chevrons with the lowest point at the bottom of the mark.
const chevrons = (count, ink, { step = 27, band = 17, wide = 84, drop = 43, mark = '', lift = 0 } = {}) => {
  const tall = drop + band + step * (count - 1)
  return {
    tall,
    body: Array.from({ length: count }, (_, i) => chevron(tall / 2 - band - i * step, ink, band, wide, drop)).join('') + (mark && at(tall / 2 - band / 2 - lift, mark, 0))
  }
}
const sprig = (ink, pairs = 6, length = 116) => `<path d="M0 ${length / 2}V${-length / 2 + 12}" stroke="${ink}" stroke-width="3.5" fill="none"/>` +
  Array.from({ length: pairs }, (_, i) => {
    const y = length / 2 - 14 - i * (length - 28) / pairs
    return [-1, 1].map(side => `<path d="M0 ${y}C${side * 4} ${y - 14} ${side * 15} ${y - 20} ${side * 18} ${y - 25}C${side * 20} ${y - 10} ${side * 12} ${y - 1} 0 ${y}Z" fill="${ink}"/>`).join('')
  }).join('') + `<path d="M0 ${-length / 2 + 18}Q-9 ${-length / 2 + 5} 0 ${-length / 2 - 8}Q9 ${-length / 2 + 5} 0 ${-length / 2 + 18}Z" fill="${ink}"/>`
const sword = ink => `<path d="M-6 28V-46L0 -64L6 -46V28ZM-17 28H17V36H-17ZM-5 36H5V56H-5ZM-8 56H8V64H-8Z" fill="${ink}"/>`

const page = body => `<svg xmlns="http://www.w3.org/2000/svg" width="${WIDTH}" height="${HEIGHT}"><defs>
  <linearGradient id="shade" x1="0" x2="1" y2=".1"><stop stop-color="#000" stop-opacity=".1"/><stop offset=".3" stop-color="#fff" stop-opacity=".13"/><stop offset="1" stop-color="#000" stop-opacity=".25"/></linearGradient>
  <linearGradient id="silver" x1=".1" x2=".7" y2="1"><stop stop-color="#fff"/><stop offset=".55" stop-color="#dbe6f0"/><stop offset="1" stop-color="#a9bccd"/></linearGradient>
  <radialGradient id="gold" cy=".35"><stop stop-color="#fffef5"/><stop offset=".6" stop-color="#ffefc4"/><stop offset="1" stop-color="#f0a92b"/></radialGradient>
  <pattern id="weave" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(18)"><path d="M0 0H6V6H0Z" fill="#fff"/><path d="M0 0H2.6V6H0Z" fill="#6277d8"/></pattern>
  </defs><g stroke-linejoin="round" stroke-linecap="round">${body}</g></svg>`
const cloth = (shape, stitch, color, edge) => `<path d="${shape}" fill="${color}"/><path d="${shape}" fill="url(#shade)" stroke="${edge}" stroke-width="5"/>
  <path d="${stitch}" fill="none" stroke="#fff" stroke-opacity=".4" stroke-width="1.7" stroke-dasharray="7 5"/>`
const slide = (color, edge) => cloth('M20 8H210Q215 8 215 14L226 370Q226 376 220 376H10Q4 376 4 370L15 14Q15 8 20 8Z',
  'M26 20H204L214 364H16Z', color, edge)
const strap = cloth('M50 6H180Q212 8 214 44L225 376H5L16 44Q18 8 50 6Z', 'M52 18H178Q200 20 203 46L213 364H17L27 46Q30 20 52 18Z', '#2b3b70', '#17223f') +
  '<circle cx="115" cy="51" r="22" fill="url(#gold)" stroke="#17223f" stroke-width="5"/>'
// The marks climb from the outer end of the shoulder toward the neck.
const stack = (cloth, marks, gap = 10, floor = FLOOR) => {
  let y = floor
  return page(cloth + marks.map(({ tall, body }) => {
    const mark = at(y - tall / 2, body)
    y -= tall + gap
    return mark
  }).join(''))
}
const times = (count, mark) => Array(count).fill(mark)

const art = {}
const track = (name, ...ranks) => ranks.forEach((svg, i) => { art[`rank_${name}_${i + 1}`] = svg })

// IDF: the general field uniform. Enlisted ranks are sewn on the sleeve.
{
  // Order 33.0602, §16: dark green on khaki, white on dark blue in the air force and yellow on dark blue in the navy.
  const officers = (name, field, mark, edge, vein) => {
    const bar = { tall: 42, body: `<rect x="-82" y="-21" width="164" height="42" rx="3" fill="${mark}" stroke="${edge}" stroke-width="2"/>${at(0, sprig(vein, 5, 120), 0, 90, 1.02)}` }
    const vine = leaf({ fill: mark, edge, vein })
    const crossed = { tall: 100, body: at(0, sprig(mark), 0, -52, 1.12) + at(0, `<g stroke="${field.color}" stroke-width="5">${sword(mark)}</g>` + sword(mark), 0, 52, 1.12) }
    track(name, ...[1, 2, 3].map(n => stack(field.cloth, times(n, bar), 20)), ...[1, 2, 3].map(n => stack(field.cloth, times(n, vine))),
      ...[0, 1, 2].map(n => stack(field.cloth, [crossed, ...times(n, vine)], 4)))
  }
  const green = '#1d4a32'
  const field = slide('#b3b873', '#38472b')
  const blue = { cloth: slide('#1f2b4d', '#0d1530'), color: '#1f2b4d' }
  const ink = `fill="${green}" stroke="#143524" stroke-width="2"`
  const sleeve = cloth('M22 8H208Q216 8 216 18L222 376H8L14 18Q14 8 22 8Z', 'M8 338H222M8 350H222', '#8b8f57', '#38472b')
  const stripe = i => `<path d="M-83 ${-i * 46 - 18}L55 ${-i * 46 - 18}L83 ${-i * 46 + 18}L-55 ${-i * 46 + 18}Z" fill="url(#weave)" stroke="#38472b" stroke-width="5"/>`
  const stripes = (count, top = '') => page(sleeve + at(180 + (count - 1) * 23, Array.from({ length: count }, (_, i) => stripe(i)).join('')) + (top && at(180, top)))
  const david = { tall: 44, body: `<path d="${star(6, 24, 13.8)}" ${ink}/>` }
  const v = count => chevrons(count, ink, { step: 30, band: 20 })
  track('idf_enlisted', stripes(2), stripes(3), stripes(3, leaf({ fill: '#4d5a30', edge: '#dfe3b6', vein: '#dfe3b6' }).body))
  track('idf_nco', stack(field, [v(1)]), stack(field, [v(2)]), stack(field, [v(1), david], -14), stack(field, [v(2), david], -14), stack(field, [v(3)]), stack(field, [v(3), david], -14))
  officers('idf_officers', { cloth: field, color: '#b3b873' }, green, '#143524', '#c3ca8e')
  officers('idf_air', blue, '#f4f6fa', '#0d1530', '#1f2b4d')
  officers('idf_navy', blue, '#f2c230', '#0d1530', '#1f2b4d')
}

const silver = { fill: 'url(#silver)', edge: '#101d4d', vein: '#26366e' }
const laurels = { tall: 104, body: [-1, 1].map(side => at(-2, sprig('url(#silver)', 6, 128), side * 36, side * 38, 0.98)).join('') }

// Police: silver marks. Constables wear theirs on the collar of the light blue shirt.
{
  const blue = slide('#1c3795', '#0d1c44')
  const collar = cloth('M18 14L212 14L212 300L115 372L18 300Z', 'M30 26H200V294L115 357L30 294Z', '#a9cfe9', '#4c7fa6')
  const ink = 'fill="url(#silver)" stroke="#101d4d" stroke-width="3"'
  const sun = { tall: 98, body: `<path d="${star(24, 48, 36)}" fill="url(#silver)" stroke="#101d4d" stroke-width="3"/><circle r="25" fill="url(#silver)" stroke="#8398b5" stroke-width="3"/><path d="${star(6, 17, 9.8)}" fill="#26366e"/>` }
  const vine = leaf(silver)
  const pin = count => chevrons(count, ink, { wide: 62, drop: 34, band: 16, step: 25 })
  const spark = { tall: 44, body: `<path d="${star(6, 24, 9)}" ${ink}/>` }
  const v = count => chevrons(count, ink)
  track('police_constables', ...[1, 2, 3].map(n => stack(collar, [pin(n)], 10, 300)), stack(collar, [pin(3), { tall: 80, body: at(0, vine.body, 0, 0, 0.82) }], 0, 300))
  track('police_nco', ...[1, 2, 3].map(n => stack(blue, [v(n)])), stack(blue, [v(3), spark], -14))
  track('police_officers', ...[1, 2, 3].map(n => stack(blue, times(n, sun))), ...[0, 1, 2].map(n => stack(blue, [vine, ...times(n, sun)])),
    stack(blue, [laurels]), stack(blue, [laurels, vine], -4), stack(blue, [laurels, vine, sun], -1))
}

// MDA: three separate tracks, each with a red Star of David.
{
  const david = (r, color = '#e02f35') => [0, 180].map(turn => `<path d="${star(3, r, r / 2)}" transform="rotate(${turn})" fill="none" stroke="${color}" stroke-width="${r / 5}"/>`).join('')
  const seal = `<path d="${star(6, 21, 14)}" fill="#fff"/>${david(14)}`
  const v = (count, tight) => chevrons(count, 'fill="#24305c" stroke="#fff" stroke-width="4"', { step: 20, band: 14, wide: 82, drop: tight ? 34 : 40, mark: seal, lift: count > 1 ? 14 : 0 })
  const plate = color => ({ tall: 42, body: `<rect x="-86" y="-21" width="172" height="42" rx="3" fill="url(#silver)" stroke="#17223f" stroke-width="2"/>${david(14, color)}` })
  const link = { tall: 8, body: '<path d="M-66 -6V6M66 -6V6" stroke="#dbe6f0" stroke-width="11" stroke-linecap="butt"/>' }
  const plates = (count, color) => Array.from({ length: count * 2 - 1 }, (_, i) => i % 2 ? link : plate(color))
  const petals = [0, 60, 120].map(turn => `<rect x="-11" y="-36" width="22" height="72" rx="2" transform="rotate(${turn})" fill="#f4f8fb"/>`).join('')
  const flower = (size = 1) => ({ tall: 74 * size, body: at(0, petals + david(17), 0, 0, size) })
  const crossed = { tall: 112, body: at(-6, sprig('#f4f8fb', 6), 28, 32) + at(-6, sword('#f4f8fb'), -28, -32) + at(38, seal, 0) }
  const grey = '#8794a3'
  const gap = { tall: 8, body: '' }
  track('mda_matan', ...[1, 2, 3].map(n => stack(strap, [v(n)], 10, 352)),
    ...[[1, 3], [2, 3], [3, 1], [3, 3]].map(([bars, n]) => stack(strap, [...plates(bars, grey), gap, v(n, true)], 0)))
  track('mda_mazor', ...[1, 2, 3].map(n => stack(strap, plates(n), 0)), ...[1, 2, 3].map(n => stack(strap, [...plates(n), gap, flower()], 0)))
  track('mda_magen', ...[1, 2, 3].map(n => stack(strap, times(n, flower()))), stack(strap, [crossed]), stack(strap, [crossed, flower()]), stack(strap, [crossed, flower(), flower(0.72)]))
}

// Fire and rescue: a red helmet for firefighters, helmets inside stars for officers.
{
  const black = slide('#1a2538', '#0a1220')
  const collar = cloth('M18 14L212 14L212 300L115 372L18 300Z', 'M30 26H200V294L115 357L30 294Z', '#a3cde4', '#4c7fa6')
  const helmet = '<path d="M-24 13C-29 -14 -13 -28 3 -27C22 -26 31 -10 29 9L36 21L20 19C8 11 -5 9 -14 15L-31 22Z"/>'
  const axes = [-1, 1].map(side => `<g transform="scale(${side} 1) rotate(45)"><path d="M-3 -45H3V45H-3Z"/><path d="M3 -44Q18 -48 23 -34L22 -20Q14 -28 3 -26Z"/></g>`).join('')
  const badge = { tall: 74, body: `<g fill="#e2262d">${axes}</g><g fill="#e2262d" stroke="#1a2538" stroke-width="3">${helmet}</g>` }
  const rays = Array.from({ length: 6 }, (_, i) => `<path d="M0 0V-45M0 0L0 39" transform="rotate(${i * 60})"/>`).join('')
  const gem = { tall: 98, body: `<path d="${star(6, 47, 36)}" fill="#1a2538" stroke="#f4f8fb" stroke-width="4"/><g stroke="#f4f8fb" stroke-width="2.5">${rays}</g><g fill="#1a2538" stroke="#f4f8fb" stroke-width="4" transform="scale(.8)">${helmet}<path d="M-17 1Q-6 -14 14 -9M-20 8Q-4 -5 22 3" fill="none"/></g>` }
  const branch = side => Array.from({ length: 8 }, (_, i) => {
    const angle = side * (160 - i * 15)
    return `<g transform="rotate(${angle}) translate(0 -61)"><path d="M0 -9Q${side * -10} -11 ${side * -15} -2Q${side * -7} 3 0 -1ZM0 9Q${side * -10} 8 ${side * -15} 15Q${side * -7} 18 0 14Z" transform="rotate(${side * 14})"/></g>`
  }).join('')
  const wreathed = { tall: 118, body: at(-8, gem.body + `<g fill="#f4f8fb">${branch(1)}${branch(-1)}<circle cy="61" r="6"/><circle cx="-13" cy="60" r="5"/><circle cx="13" cy="60" r="5"/></g>`, 0) }
  const pin = count => page(collar + at(190 + (count - 1) * 22, Array.from({ length: count }, (_, i) => `<path d="M-68 ${-i * 44 - 15}L46 ${-i * 44 - 15}L68 ${-i * 44 + 15}L-46 ${-i * 44 + 15}Z" fill="url(#silver)" stroke="#5c6b79" stroke-width="4"/>`).join('')))
  const v = count => chevrons(count, 'fill="#f4f8fb"', { step: 26, band: 17 })
  track('fire_rescue_fighters', pin(1), pin(2), pin(3))
  track('fire_rescue_nco', ...[1, 2, 3].map(n => stack(black, [v(n), badge], 0)))
  track('fire_rescue_officers', ...[1, 2, 3].map(n => stack(black, times(n, gem))), ...[0, 1, 2].map(n => stack(black, [wreathed, ...times(n, gem)], 4)),
    ...[0, 1, 2].map(n => stack(black, [laurels, ...times(n, gem)], 4)))
}

for (const [name, svg] of Object.entries(art)) {
  await sharp(Buffer.from(svg)).webp({ quality: 88, alphaQuality: 95, effort: 6 }).toFile(destination + name + '.webp')
}
