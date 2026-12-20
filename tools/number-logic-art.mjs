// Original library art for both apps. Run from the repo root with Sharp installed in ios/.build.
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const colors = {
  sea: ['#a9fcdf', '#0cb396', '#096365'],
  blue: ['#8ae7ff', '#188ed8', '#17529a'],
  red: ['#ffaf91', '#fb445d', '#9d1636'],
  sun: ['#fffbad', '#ffbd30', '#bf610c'],
  grape: ['#f1d5ff', '#9362e9', '#572e9a'],
  leaf: ['#daff9e', '#8bd044', '#2e833e']
}
const gradients = Object.entries(colors).map(([key, [a, b, c]]) =>
  `<linearGradient id="${key}" x1="15%" y1="0%" x2="47%" y2="100%">
    <stop stop-color="${a}"/><stop offset="55%" stop-color="${b}"/><stop offset="100%" stop-color="${c}"/>
  </linearGradient>`).join('')
const glyphs = {
  2: 'M-11 -10 C-10 -24 13 -21 11 -8 Q12 -3 -12 17 H12',
  3: 'M-10 -14 C6 -27 23 -3 -1 0 C22 1 10 28 -11 14',
  5: 'M10 -18 H-9 L-10 -1 C13 -14 20 21 0 18 Q-6 18 -11 14',
  8: 'M0 0 C-16 0 -14 -19 0 -19 C14 -19 16 0 0 0 C-18 0 -15 20 0 20 C15 20 18 0 0 0Z',
  6: 'M9 -18 Q-12 -22 -12 6 C-12 25 13 22 12 7 C11 -7 -8 -5 -12 6',
  '?': 'M-11 -10 C-10 -25 13 -22 11 -8 C10 1 0 -1 0 7 M0 18 V19',
  '+': 'M0 -11 V11 M-11 0 H11',
  '=': 'M-11 -6 H11 M-11 6 H11'
}
function symbol (glyph, x, y, scale = 1, ink = '#fffef5') {
  return `<g transform="translate(${x} ${y}) scale(${scale})" fill="none" stroke-width="8" stroke-linecap="round" stroke-linejoin="round">
    <path d="${glyphs[glyph]}" transform="translate(0 3)" stroke="#192e49" opacity=".4"/>
    <path d="${glyphs[glyph]}" stroke="${ink}"/></g>`
}
function block (x, y, color, glyph, angle = 0) {
  return `<g transform="translate(${x} ${y}) rotate(${angle})">
    <rect x="-30" y="-29" width="60" height="65" rx="13" fill="${colors[color][2]}"/>
    <rect x="-30" y="-30" width="60" height="60" rx="13" fill="url(#${color})" stroke="${colors[color][2]}" stroke-width="3"/>
    <path d="M-22 -12 Q-22 -23 -14 -23 H11" stroke="white" stroke-width="4" opacity=".68" fill="none" stroke-linecap="round"/>
    ${symbol(glyph, 0, 1, .9)}</g>`
}
function apple (x, y, angle) {
  return `<g transform="translate(${x} ${y}) rotate(${angle})">
    <path d="M0 -11 L-8 -35" stroke="#824018" stroke-width="6" stroke-linecap="round"/>
    <path d="M-3 -17 Q0 -41 25 -36 Q22 -15 -3 -17Z" stroke="#267138" fill="url(#leaf)" stroke-width="3"/>
    <path d="M0 -14 C-46 -32 -37 19 -18 29 Q-12 32 0 29 Q12 32 18 29 C37 19 46 -32 0 -14Z" fill="url(#red)" stroke="#951c34" stroke-width="3"/>
    <path d="M-22 3 Q-22 -11 -11 -8" stroke="white" opacity=".72" stroke-width="6" stroke-linecap="round" fill="none"/>
  </g>`
}
async function write (name, body) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="384" height="384" viewBox="0 0 200 200">
    <defs>${gradients}</defs>
    <ellipse cx="100" cy="178" rx="86" ry="12" fill="#734827" opacity=".18"/>
    ${body}</svg>`
  await sharp(Buffer.from(svg)).webp({ lossless: true }).toFile(destination + 'logo_' + name + '.webp')
}
await write('number_figures',
  `<rect x="29" y="78" width="142" height="99" rx="9" fill="#ffe1a0" stroke="#a36331" stroke-width="5"/>
   <rect x="131" y="27" width="25" height="47" rx="5" fill="url(#sun)" stroke="#a36331" stroke-width="4"/>
   <path d="M9 85 L94 14 Q100 9 106 14 L191 85 Q196 93 187 93 H13 Q3 93 9 85Z" fill="url(#red)" stroke="#a02d36" stroke-width="5"/>
   <path d="M26 79 L97 20" stroke="#fff" opacity=".5" stroke-width="5" stroke-linecap="round"/>` +
  symbol(5, 100, 57, 1.17) + block(66, 132, 'blue', 2) + block(134, 132, 'sea', 3))
await write('picture_equations',
  `<g transform="rotate(-7 100 100)">
   <rect x="9" y="24" width="182" height="152" rx="20" fill="url(#sun)" stroke="#924718" stroke-width="4"/>
   <rect x="16" y="30" width="168" height="136" rx="16" fill="#1b5b58" stroke="#fff2bc" stroke-width="3"/>` +
  apple(53, 72, -8) + apple(147, 72, 8) + symbol('+', 100, 73) +
  symbol('=', 73, 130, 1.12) + symbol('?', 123, 129, 1.14, '#ffd958') + '</g>')
await write('hidden_digit',
  block(40, 109, 'blue', 6, -9) + block(136, 55, 'grape', '?', 11) +
  `<path d="M132 127 L176 171" stroke="#0d405a" stroke-width="30" stroke-linecap="round"/>
   <path d="M132 127 L176 171" stroke="url(#sea)" stroke-width="21" stroke-linecap="round"/>
   <circle cx="104" cy="97" r="61" fill="#d7faff" stroke="#125072" stroke-width="15"/>
   <circle cx="104" cy="96" r="61" fill="none" stroke="url(#sun)" stroke-width="9"/>
   <path d="M104 76 C59 39 35 100 104 140 C173 100 149 39 104 76Z" stroke="#992345" stroke-width="3" fill="url(#red)"/>
   <path d="M73 88 Q74 73 86 76" stroke="#fff" stroke-width="6" stroke-linecap="round" opacity=".7" fill="none"/>`)
await write('inequalities',
  block(39, 115, 'grape', 3, -8) + block(160, 79, 'blue', 8, 7) +
  `<path d="M116 55 L72 97 L116 139" stroke="#9c520c" stroke-width="24" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
   <path d="M116 53 L72 95 L116 137" stroke="url(#sun)" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
   <path d="M111 52 L70 91" stroke="white" stroke-width="4" opacity=".7" stroke-linecap="round"/>`)
