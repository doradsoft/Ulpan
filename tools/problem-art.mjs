// Run at the repo root with the same Sharp install as ios/tools/resources.py.
import { createRequire } from 'node:module'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const colors = {
  blue: ['#9bedff', '#40bcf6', '#1b72c9'],
  teal: ['#90fde2', '#18af96', '#11776c'],
  gold: ['#fff398', '#ffbc27', '#df7e13'],
  red: ['#ffb587', '#ff6052', '#c72943'],
  ink: ['#7092aa', '#30576b', '#112c42'],
  page: ['#fffef6', '#fff5d6', '#eac889']
}
const defs = Object.entries(colors).map(([name, [top, middle, bottom]]) =>
  `<linearGradient id="${name}" x2="20%" y2="100%">
     <stop stop-color="${top}"/><stop offset=".55" stop-color="${middle}"/><stop offset="1" stop-color="${bottom}"/>
   </linearGradient>`).join('')
const ground = '<ellipse cx="100" cy="176" rx="87" ry="12" fill="#5b422e" opacity=".17"/>'
async function write(name, body) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="768" height="768">
    <defs>${defs}</defs>${ground}<g stroke-linecap="round" stroke-linejoin="round">${body}</g></svg>`
  await sharp(Buffer.from(svg)).resize(384).webp({quality: 94}).toFile(destination + 'logo_' + name + '.webp')
}

const page = `<path fill="#e9bd73" stroke="#905e32" stroke-width="2" d="M100 166 Q71 145 16 158 L14 53 Q67 34 100 57Z"/>
  <path fill="url(#page)" stroke="#985e2e" stroke-width="2" d="M100 157 Q71 132 20 147 V40 Q72 23 100 51Z"/>
  <path fill="none" stroke="#cd9c62" stroke-width="5" d="M34 61 Q58 55 83 63 M34 78 Q54 73 72 77"/>`
await write('word_problems', `
  <path fill="url(#blue)" stroke="#114774" stroke-width="5" d="M100 59 Q65 40 8 58 V162 Q8 174 20 169 Q60 157 88 173 Q99 182 112 173 Q145 157 181 169 Q192 173 192 162 V58 Q135 40 100 59Z"/>
  ${page}<g transform="translate(200 0) scale(-1 1)">${page}</g>
  <path fill="none" stroke="#129487" stroke-width="11" d="M38 112 H74 M56 94 V130"/>
  <path fill="none" stroke="#e15343" stroke-width="11" d="M126 112 H162"/>
  <g transform="translate(81 99) rotate(36)">
    <path d="M0 32 L-13 0 V-105 Q-13 -114 -5 -114 H5 Q13 -114 13 -105 V0Z" fill="url(#red)" stroke="#83451f" stroke-width="3"/>
    <path d="M-13 -88 H13 V0 L0 30 L-13 0Z" fill="url(#gold)" stroke="#93551c" stroke-width="3"/>
    <path d="M0 -83 V-6" stroke="#fff097" stroke-width="7"/>
    <rect x="-14" y="-93" width="28" height="12" rx="3" fill="url(#ink)"/>
    <path d="M-12 0 H12 L0 30Z" fill="url(#page)"/><path d="M-6 16 H6 L0 32Z" fill="#163843"/>
  </g>`)

const ticks = Array.from({length: 12}, (_, i) =>
  `<path transform="rotate(${i * 30} 125 78)" d="M125 36 V42"/>`).join('')
await write('travel', `
  <path fill="url(#ink)" stroke="#112e4a" stroke-width="3" d="M114 30 V17 H108 V6 H142 V17 H136 V30 M155 36 L166 23 L181 37 L169 50Z"/>
  <circle cx="125" cy="78" r="58" fill="url(#blue)" stroke="#153c66" stroke-width="4"/>
  <circle cx="125" cy="78" r="48" fill="url(#page)" stroke="#1a6293" stroke-width="3"/>
  <g fill="none" stroke="#275467" stroke-width="3">${ticks}</g>
  <path d="M125 54 V78 L151 64" stroke="#15415d" stroke-width="7" fill="none"/>
  <path d="M125 78 L108 48" stroke="#dd4339" stroke-width="4"/>
  <circle cx="125" cy="78" r="7" fill="url(#red)"/>
  <path d="M27 111 C7 137 49 146 119 146 S185 166 164 176" fill="none" stroke="#082e43" stroke-width="31"/>
  <path d="M27 109 C7 135 49 144 119 144 S185 164 164 174" fill="none" stroke="url(#ink)" stroke-width="26"/>
  <path d="M27 109 C7 135 49 144 119 144 S185 164 164 174" fill="none" stroke="#fff9c8" stroke-width="4" stroke-dasharray="10 10"/>
  <path fill="url(#red)" stroke="#992331" stroke-width="3" d="M45 122 C23 93 6 81 6 59 A39 39 0 0 1 84 59 C84 81 67 93 45 122Z"/>
  <circle cx="45" cy="58" r="19" fill="#fff8de" stroke="#a32f32" stroke-width="3"/>
  <path d="M18 54 Q22 34 42 32" stroke="#ffd9ba" stroke-width="5" fill="none"/>`)

const scale = Array.from({length: 9}, (_, i) =>
  `<path transform="rotate(${-60 + i * 15} 100 94)" d="M100 35 V${i % 2 ? 41 : 46}" stroke="${i > 5 ? '#d33e36' : '#16374d'}"/>`).join('')
await write('electric_power', `
  <path fill="none" stroke="#813923" stroke-width="10" d="M67 151 Q29 199 18 133 V94"/>
  <path fill="none" stroke="#e24638" stroke-width="6" d="M67 151 Q29 199 18 133 V94"/>
  <path fill="none" stroke="#153847" stroke-width="10" d="M133 151 Q171 199 182 133 V94"/>
  <path fill="none" stroke="#738b9f" stroke-width="5" d="M18 98 V52 M182 98 V52"/>
  <rect x="8" y="79" width="20" height="50" rx="7" fill="url(#red)" stroke="#92312d" stroke-width="3"/>
  <rect x="172" y="79" width="20" height="50" rx="7" fill="url(#ink)" stroke="#133049" stroke-width="3"/>
  <rect x="34" y="17" width="132" height="157" rx="22" fill="url(#teal)" stroke="#0d4e55" stroke-width="4"/>
  <rect x="44" y="27" width="112" height="72" rx="14" fill="url(#page)" stroke="#103e45" stroke-width="3"/>
  <g stroke-width="4">${scale}</g>
  <path d="M100 89 L135 55" stroke="#ce3033" stroke-width="6"/>
  <circle cx="100" cy="89" r="9" fill="url(#ink)"/>
  <circle cx="64" cy="148" r="12" fill="url(#red)" stroke="#fff5c2" stroke-width="3"/>
  <circle cx="136" cy="148" r="12" fill="url(#ink)" stroke="#fff5c2" stroke-width="3"/>
  <path d="M98 102 H125 L106 130 H124 L83 177 L93 139 H75Z" fill="url(#gold)" stroke="#874421" stroke-width="3"/>
  <path d="M86 132 L102 109 H115" stroke="#fff799" fill="none" stroke-width="4"/>`)
