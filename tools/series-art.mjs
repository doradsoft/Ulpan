// Draw the same beveled playing pieces and two library illustrations for both apps.
// Run from the repo root after installing Sharp in ios/.build.
import { createRequire } from 'node:module'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const shapes = {
  circle:   ['#8cecff', '#38a6eb', '#1765ac', '#103f78', 'M50 9 A41 41 0 1 1 49.99 9Z'],
  triangle: ['#a6f3bb', '#40cc96', '#138c79', '#075348', 'M43 9 Q50 -3 57 9 L96 78 Q102 89 89 89 H11 Q-2 89 4 78Z'],
  star:     ['#fff9a8', '#ffcf2e', '#ff9120', '#ae4810', 'M46 6 Q50 -3 54 6 L66 31 93 35 Q101 36 95 43 L75 63 80 88 Q82 97 74 93 L50 80 26 93 Q18 97 20 88 L25 63 5 43 Q-1 36 7 35 L34 31Z'],
  square:   ['#d6b6ff', '#a077ec', '#7042c2', '#43208e', 'M23 9 H77 Q91 9 91 23 V77 Q91 91 77 91 H23 Q9 91 9 77 V23 Q9 9 23 9Z'],
  heart:    ['#ffb3a3', '#ff5d72', '#de294d', '#9b1941', 'M50 24 C14 -21 -30 36 50 93 C130 36 86 -21 50 24Z'],
  diamond:  ['#ffe0a1', '#ff9c39', '#ea5919', '#963117', 'M45 4 Q50 -2 55 4 L94 44 Q100 50 94 56 L55 96 Q50 102 45 96 L6 56 Q0 50 6 44Z'],
}
const gradients = Object.entries(shapes).map(([id, [light, face, low]]) =>
  `<linearGradient id="${id}" x2="30%" y2="100%">
     <stop stop-color="${light}"/><stop offset=".48" stop-color="${face}"/><stop offset="1" stop-color="${low}"/>
   </linearGradient>`).join('')
function piece(id, cx, cy, scale) {
  const [light, , low, edge, d] = shapes[id]
  return `<g transform="translate(${cx} ${cy}) scale(${scale}) translate(-50 -50)" stroke-linejoin="round">
    <path d="${d}" transform="translate(0 3)" stroke="${edge}" stroke-width="5" fill="${low}"/>
    <path d="${d}" stroke="${edge}" stroke-width="3" fill="url(#${id})"/>
    <path d="${d}" transform="translate(4 4) scale(.92)" fill="none" stroke="${light}" stroke-width="1.8" opacity=".72"/>
   </g>`
}
async function write(id, art, size) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 200 200">
    <defs>${gradients}</defs>${art}</svg>`
  await sharp(Buffer.from(svg)).webp({lossless: true}).toFile(destination + id + '.webp')
}
for (const id of Object.keys(shapes)) {
  await write('series_' + id, piece(id, 100, 96, 1.78), 216)
}
const ground = '<ellipse cx="100" cy="172" rx="89" ry="12" fill="#734827" opacity=".18"/>'
const mystery = '<path d="M-11 -8 C-11 -24 14 -24 12 -8 Q11 -2 4 1 Q0 3 0 7 M0 18 V19" stroke-width="8" stroke-linecap="round" stroke="#12465c" fill="none"/>'
const track = '<path d="M25 146 Q5 94 47 94 H155 Q205 94 167 42" fill="none" stroke="#184e6c" stroke-width="9"/>'
await write('logo_symbol_series', ground + track +
  piece('star', 156, 51, .74) + piece('circle', 84, 53, .77) +
  piece('star', 50, 137, .74) + piece('circle', 120, 137, .77) +
  `<g transform="translate(171 143) rotate(12)">
    <circle r="28" fill="#fff9df" stroke="#184e6c" stroke-width="3" stroke-dasharray="5 3"/>
    ${mystery}</g>`, 384)

const numerals = [
  '<path d="M-11 -11 C-9 -26 14 -23 12 -8 Q10 -1 -12 18 H13"/>',
  '<path d="M7 18 V-20 L-15 8 H15"/>',
  '<path d="M10 -18 C-5 -27 -17 -7 -12 11 C-7 25 14 20 12 5 C10 -6 -4 -10 -12 3"/>',
]
let stairs = ground
for (const [i, id] of ['triangle', 'circle', 'square', 'star'].entries()) {
  const x = 6 + i * 47
  const y = 119 - i * 28
  const edge = shapes[id][3]
  stairs += `<g transform="translate(${x} ${y})">
     <rect y="5" width="45" height="${168 - y}" rx="9" fill="${edge}"/>
     <rect width="45" height="${166 - y}" rx="9" fill="url(#${id})" stroke="${edge}" stroke-width="3"/>
     <path d="M7 10 Q8 6 12 6 H35" fill="none" stroke="white" opacity=".65" stroke-width="3" stroke-linecap="round"/>
     <g transform="translate(22.5 29) scale(.83)" stroke="#fffdf6" stroke-width="8" fill="none" stroke-linecap="round" stroke-linejoin="round">
      ${i < 3 ? numerals[i] : mystery}</g>
   </g>`
}
stairs += '<path d="M15 97 Q35 47 88 29 L79 16 L133 20 L101 61 L97 47 Q48 60 15 97Z" fill="url(#star)" stroke="#ae4810" stroke-width="3" stroke-linejoin="round"/>'
await write('logo_arithmetic_series', stairs, 384)
