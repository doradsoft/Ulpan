// Library art and a shared, unlabelled world map. Run from the repo root with Sharp in ios/.build.
// Pass Natural Earth 1:110m Land (public domain) as the first argument.
// https://github.com/nvkelso/natural-earth-vector/blob/master/geojson/ne_110m_land.geojson
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const destination = 'android/app/src/main/res/drawable-nodpi/'
const land = JSON.parse(readFileSync(process.argv[2], 'utf8')).features
function outline (project) {
  return land.map(({ geometry }) => {
    if (geometry.type !== 'Polygon') throw Error('Expected Natural Earth 1:110m polygon')
    return geometry.coordinates.map(ring => 'M' + ring.map(([lon, lat]) =>
      project(lon, lat).map(x => x.toFixed(2)).join(' ')).join('L') + 'Z').join('')
  }).join('')
}

const colors = {
  sea: ['#8cf8e5', '#17b8a3', '#066060'],
  blue: ['#9aefff', '#279dda', '#17549a'],
  red: ['#ffbc9f', '#f34150', '#a51632'],
  sun: ['#fff9a7', '#ffbf37', '#c76b17'],
  grape: ['#f3d9ff', '#9265e9', '#532f96'],
  leaf: ['#e1fc9e', '#93d453', '#429454'],
  paper: ['#fff', '#fff8da', '#f9d68e'],
  ocean: ['#c5eae2', '#80d4da', '#81bdcc'],
  continent: ['#e6e9a7', '#b8df87', '#88ca88']
}
const gradients = Object.entries(colors).map(([key, [a, b, c]]) =>
  `<linearGradient id="${key}" x1="16%" y1="0%" x2="38%" y2="100%">
    <stop stop-color="${a}"/><stop offset="53%" stop-color="${b}"/><stop offset="100%" stop-color="${c}"/>
  </linearGradient>`).join('')
const shadow = '<ellipse cx="100" cy="178" rx="85" ry="12" fill="#734827" opacity=".18"/>'
async function logo (name, body) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="384" height="384" viewBox="0 0 200 200">
    <defs>${gradients}</defs>
    ${shadow}
    <g stroke-linecap="round" stroke-linejoin="round">${body}</g></svg>`
  await sharp(Buffer.from(svg)).webp({ lossless: true }).toFile(destination + 'logo_' + name + '.webp')
}

await logo('word_relations', `
  <g transform="rotate(8 127 110)">
    <path d="M86 87 V64 C86 5 169 5 169 64 V87" stroke="#224960" stroke-width="26" fill="none"/>
    <path d="M86 87 V64 C86 5 169 5 169 64 V87" stroke="url(#blue)" stroke-width="18" fill="none"/>
    <rect x="66" y="77" width="119" height="95" rx="22" fill="url(#sea)" stroke="#064d52" stroke-width="5"/>
    <path d="M76 100 Q78 87 89 87 H160" stroke="white" stroke-width="5" opacity=".66" fill="none"/>
    <path d="M119 128 A15 15 0 1 1 133 128 L138 150 H114Z" fill="#143958" stroke="#83eada" stroke-width="3"/>
  </g>
  <g transform="rotate(25 56 103)">
    <path d="M47 64 H67 V146 H94 V164 H82 V178 H47Z" fill="url(#sun)" stroke="#9e5012" stroke-width="5"/>
    <circle cx="57" cy="57" r="37" fill="url(#sun)" stroke="#9e5012" stroke-width="5"/>
    <circle cx="57" cy="57" r="15" fill="#fff7c2" stroke="#ac6218" stroke-width="5"/>
    <path d="M32 53 Q34 35 53 30 M55 103 V156" fill="none" stroke="#fff8cd" stroke-width="6"/>
  </g>`)
await logo('complete_sentence', `
  <g transform="rotate(-7 90 104)">
    <rect x="23" y="31" width="137" height="144" rx="15" fill="url(#blue)" stroke="#214a72" stroke-width="5"/>
    <rect x="32" y="23" width="122" height="139" rx="11" fill="url(#paper)" stroke="#a46326" stroke-width="4"/>
    <path d="M51 57 H88 M103 57 H130 M50 88 H74 M91 88 H129 M52 121 H77" stroke="#245969" stroke-width="10"/>
    <path d="M90 125 H136" stroke="#d74032" stroke-width="6" stroke-dasharray="5 8"/>
  </g>
  <g transform="translate(103 137) rotate(35)">
    <path d="M0 0 L-14 -30 V-136 H14 V-30 Z" fill="url(#sun)" stroke="#9a5318" stroke-width="4"/>
    <path d="M-14 -30 H14 L0 0Z" fill="#ffe5bb" stroke="#9a5318" stroke-width="4"/>
    <path d="M0 0 L-5 -11 H5Z" fill="#103f54" stroke="#103f54" stroke-width="3"/>
    <path d="M-14 -122 V-140 Q-14 -148 -6 -148 H6 Q14 -148 14 -140 V-122 Z" fill="url(#red)" stroke="#9b1a36" stroke-width="4"/>
    <rect x="-15" y="-126" width="30" height="14" rx="4" fill="url(#sea)" stroke="#0b6564" stroke-width="3"/>
    <path d="M-6 -103 V-40" stroke="#fff5a2" stroke-width="6"/>
  </g>`)
await logo('next_sentence', `
  <path d="M14 154 Q60 65 119 95 Q165 105 185 137 V163 Q116 201 14 165Z" fill="url(#leaf)" stroke="#32794b" stroke-width="4"/>
  <path d="M51 175 C72 135 177 155 122 116 Q107 108 127 99" fill="none" stroke="#fff3b5" stroke-width="14"/>
  <path d="M51 175 C72 135 177 155 122 116 Q107 108 127 99" fill="none" stroke="#b77122" stroke-width="4" stroke-dasharray="3 11"/>
  <path d="M48 142 V35" stroke="#824622" stroke-width="14"/>
  <path d="M46 142 V35" stroke="#f4b450" stroke-width="5"/>
  <path d="M12 42 H78 L101 63 L78 84 H12Z" fill="url(#blue)" stroke="#164379" stroke-width="5"/>
  <path d="M25 63 H79 M67 53 L80 63 L67 73" stroke="white" fill="none" stroke-width="7"/>
  <path d="M112 62 H173 V104 H112Z" fill="url(#paper)" stroke="#94521e" stroke-width="4"/>
  <path d="M100 62 L142 20 L185 62Z" fill="url(#red)" stroke="#9a1d35" stroke-width="5"/>
  <path d="M132 104 V85 C132 70 152 70 152 85 V104Z" fill="url(#sun)" stroke="#944d1c" stroke-width="4"/>`)
await logo('passages', `
  <g transform="rotate(-7 90 115)">
    <path d="M12 56 Q48 40 93 62 Q133 40 176 56 V171 Q138 154 93 176 Q50 154 12 171Z" fill="url(#blue)" stroke="#163e70" stroke-width="5"/>
    <path d="M18 42 Q54 25 93 49 Q136 25 170 42 V151 Q136 135 93 160 Q54 135 18 151Z" fill="url(#paper)" stroke="#a96930" stroke-width="4"/>
    <path d="M93 49 V159 M35 65 Q54 58 76 70 M35 86 Q54 79 76 91 M35 107 Q54 100 74 112 M35 127 Q54 120 67 129" fill="none" stroke="#987244" stroke-width="6"/>
  </g>
  <path d="M143 110 L181 158" stroke="#11566e" stroke-width="26"/>
  <path d="M143 110 L181 158" stroke="url(#sea)" stroke-width="18"/>
  <circle cx="122" cy="78" r="51" fill="#e6faff" stroke="#125072" stroke-width="15"/>
  <circle cx="122" cy="77" r="51" fill="none" stroke="url(#sun)" stroke-width="9"/>
  <path d="M98 64 L138 58 M96 83 L149 75 M104 101 L139 96" stroke="#24617c" stroke-width="9"/>
  <path d="M91 61 Q96 47 116 42" stroke="white" fill="none" stroke-width="7"/>`)
function tray (x, y, angle, n, color) {
  const holes = Array.from({ length: 6 }, (_, i) => {
    const at = `cx="${28 + i % 3 * 44}" cy="${26 + Math.floor(i / 3) * 40}"`
    return i >= n ? `<circle ${at} r="15" stroke="#917d64" stroke-width="3" stroke-dasharray="3 6" fill="#fffae4"/>` :
      `<circle ${at} r="16" fill="url(#${color})" stroke="${colors[color][2]}" stroke-width="3"/>
      <circle ${at} r="4" transform="translate(-5 -6)" fill="#fff" opacity=".8"/>`
  }).join('')
  return `<g transform="translate(${x} ${y}) rotate(${angle} 72 45)">
    <rect y="4" width="144" height="94" rx="18" fill="#bd7629"/>
    <rect width="144" height="92" rx="18" fill="url(#paper)" stroke="#a96019" stroke-width="4"/>
    ${holes}</g>`
}
await logo('dot_puzzles', tray(12, 12, -6, 3, 'grape') + tray(44, 84, 8, 5, 'sea'))
const sphere = outline((lon, lat) =>
  [98 + (lon - 22) * 1.03 * Math.cos(lat * Math.PI / 180), 112 - lat * 1.11])
await logo('continents', `
  <defs><clipPath id="earth"><circle cx="98" cy="90" r="73"/></clipPath></defs>
  <path d="M42 24 A88 88 0 0 0 163 151 M99 164 V176" stroke="#6a4624" stroke-width="11" fill="none"/>
  <path d="M42 24 A88 88 0 0 0 163 151" stroke="url(#sun)" stroke-width="6" fill="none"/>
  <rect x="49" y="173" width="102" height="15" rx="8" fill="url(#sun)" stroke="#884714" stroke-width="4"/>
  <circle cx="98" cy="90" r="74" fill="url(#blue)" stroke="#17486b" stroke-width="5"/>
  <g clip-path="url(#earth)">
    <path d="M98 12 V170 M24 82 Q98 115 173 82 M29 45 Q98 77 166 45 M28 122 Q98 157 165 122" fill="none" stroke="#e2fcff" stroke-width="2" opacity=".6"/>
    <ellipse cx="98" cy="90" rx="38" ry="74" stroke="#e2fcff" stroke-width="2" opacity=".6" fill="none"/>
    <path d="${sphere}" fill="url(#leaf)" fill-rule="evenodd" stroke="#2b824f" stroke-width=".75"/>
    <path d="M40 68 Q54 33 91 30" stroke="#fff" opacity=".48" stroke-width="8" fill="none"/>
  </g>`)
await logo('capitals', `
  <path d="M9 173 L29 125 L85 112 L150 129 L186 115 L192 166 L149 185 L79 170Z" fill="url(#leaf)" stroke="#29634b" stroke-width="4"/>
  <path d="M40 159 L49 137 L86 143 L155 160 L185 144" fill="none" stroke="white" stroke-width="8"/>
  <ellipse cx="120" cy="149" rx="29" ry="9" fill="#225b54" opacity=".34"/>
  <path d="M120 150 C107 127 57 88 65 55 C78 -5 163 -5 175 55 C182 92 136 126 120 150Z" fill="url(#red)" stroke="#9d1636" stroke-width="5"/>
  <circle cx="120" cy="65" r="35" fill="#fffaef" stroke="#981d37" stroke-width="4"/>
  <path d="M102 55 L120 43 L138 55Z M105 61 V80 M120 61 V80 M135 61 V80 M100 84 H140" fill="url(#sun)" stroke="#a35c15" stroke-width="6"/>
  <g stroke="#214a70" stroke-width="4">
    <path d="M13 136 V95 H38 V65 H61 V100 H81 V141Z" fill="url(#blue)"/>
    <path d="M50 65 V40"/>
  </g>
  <path d="M24 106 V116 M49 79 V91 M49 108 V118 M69 111 V121" stroke="#fff4c2" stroke-width="7"/>`)

// Align with both native pin layers. West and east edges are ±180°, north is 86° and south is −58°.
const coast = outline((lon, lat) => [(lon + 180) * 4, (86 - lat) * 4])
const grid = Array.from({ length: 11 }, (_, i) => `M${(i + 1) * 120} 0 V576`).join('') +
  [60, 30, 0, -30].map(lat => `M0 ${(86 - lat) * 4} H1440`).join('')
const map = `<svg xmlns="http://www.w3.org/2000/svg" width="1440" height="576" viewBox="0 0 1440 576">
  <defs>${gradients}</defs>
  <rect width="1440" height="576" fill="url(#ocean)"/>
  <path d="${coast}" stroke="#e5f9ee" stroke-opacity=".65" stroke-width="6" fill="none" stroke-linejoin="round"/>
  <path d="${coast}" fill="url(#continent)" fill-rule="evenodd" stroke="#fff4bf" stroke-width="3" stroke-linejoin="round"/>
  <path d="${coast}" stroke="#417e65" stroke-width="1.2" fill="none" stroke-linejoin="round"/>
  <path d="${grid}" stroke="#176476" stroke-opacity=".18" stroke-width="1.5" stroke-dasharray="4 6"/>
</svg>`
await sharp(Buffer.from(map)).webp({ quality: 91 }).toFile(destination + 'world_land.webp')
