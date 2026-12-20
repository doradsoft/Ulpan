// Original circuit components and card art, shared by both native clients.
// Run node tools/circuit-art.mjs once sharp is installed by ios/setup.sh.
import { createRequire } from 'node:module'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const directory = 'android/app/src/main/res/drawable-nodpi/'
const palette = {
    brass: ['#fffbd2', '#ffc15a', '#b3540d'],
    aqua: ['#6ffaf3', '#00b4b4', '#07546b'],
    steel: ['#f9ffff', '#bad8e9', '#5a7c94'],
    glass: ['#ffffff', '#caf4ff', '#80c3d7'],
    glow: ['#fffde1', '#fff378', '#ffa41c'],
    wood: ['#e89a5b', '#aa5235', '#71302f'],
    amber: ['#ffe06e', '#fa8c16', '#d8450a'],
}
const defs = Object.entries(palette).map(([id, colors]) =>
    `<linearGradient id="${id}" x2="0%" y2="100%">${colors.map((tone, i) =>
      `<stop offset="${i * 50}%" stop-color="${tone}"/>`).join('')}</linearGradient>`
).join('')
const outline = '#153853'
const disk = (x, y, r, fill) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}"/>`
const pin = x => disk(x, 88, 12, outline) + disk(x, 88, 9, 'url(#brass)') +
    `<path d="M${x-4} 92l8 -8" stroke="#874816" stroke-width="3"/>`
const battery = `<rect x="0" y="49" width="180" height="36" rx="6" fill="url(#steel)" stroke="${outline}" stroke-width="5"/>
    <rect x="15" y="28" width="155" height="78" rx="12" fill="url(#aqua)" stroke="${outline}" stroke-width="5"/>
    <path d="M27 28H79V106H27Q15 106 15 94V40Q15 28 27 28Z" fill="url(#amber)" stroke="${outline}" stroke-width="5"/>
    <path d="M31 67H61M46 52V82M119 67H147" stroke="${outline}" stroke-width="9"/>
    <path d="M31 38H65M92 38H154" stroke="#fff" stroke-width="6" opacity=".7"/>`
const lamp = lit => `${lit ? Array.from({length: 7}, (_, i) =>
    `<path d="M90 8V-2" transform="rotate(${i*30-90} 90 56)" stroke="#ffb52d" stroke-width="6"/>`).join('') : ''}
    <path d="M60 82Q13 14 90 13Q167 14 120 82L113 99H67Z"
       fill="url(#${lit ? 'glow' : 'glass'})" stroke="${lit ? '#db7209' : outline}" stroke-width="5"/>
    <path d="M78 97L70 52L80 63L90 52L100 63L110 52L102 97" fill="none" stroke="${lit ? '#f58412' : '#446880'}" stroke-width="5"/>
    <path d="M66 41Q71 30 83 27" stroke="white" stroke-width="8" fill="none"/>
    <rect x="63" y="91" width="54" height="31" rx="10" fill="url(#steel)" stroke="${outline}" stroke-width="5"/>
    <path d="M65 102H115M65 112H115" stroke="${outline}" stroke-width="3"/>
    <rect x="42" y="119" width="96" height="14" rx="7" fill="url(#brass)" stroke="${outline}" stroke-width="4"/>`
const lever = closed => `<rect x="8" y="76" width="164" height="36" rx="13" fill="url(#wood)" stroke="${outline}" stroke-width="5"/>
    <rect x="8" y="69" width="164" height="30" rx="12" fill="url(#amber)" stroke="${outline}" stroke-width="4"/>
    <path d="M36 83V62M139 83V62" stroke="${outline}" stroke-width="18"/>
    <path d="M36 83V62M139 83V62" stroke="url(#steel)" stroke-width="10"/>
    <g transform="rotate(${closed ? 0 : -23} 36 62)">
        <rect x="27" y="54" width="128" height="16" rx="8" fill="url(#brass)" stroke="${outline}" stroke-width="5"/>
        <rect x="130" y="47" width="40" height="28" rx="10" fill="${closed ? '#27e7a4' : '#fa6049'}" stroke="${outline}" stroke-width="5"/>
        <path d="M140 54H158" stroke="#ffedd3" stroke-width="4"/>
    </g><g transform="translate(0 -26)">${pin(36)}</g>`
const logo = `${disk(90, 86, 75, '#bbedee')}
    <path d="M33 131H18Q7 131 7 118V102Q7 91 18 91H68M148 131H164Q176 131 176 116V102Q176 91 160 91H114"
         stroke="${outline}" stroke-width="12" fill="none"/>
    <path d="M33 131H18Q7 131 7 118V102Q7 91 18 91H68" stroke="#fc524b" stroke-width="6" fill="none"/>
    <path d="M148 131H164Q176 131 176 116V102Q176 91 160 91H114" stroke="#3284f1" stroke-width="6" fill="none"/>
    <g transform="translate(21 -3) scale(.77)">${lamp(true)}</g>
    <g transform="translate(24 82) scale(.74)">${battery}</g>
    <path fill="#ffae1f" d="M22 13L26 24L37 27L26 30L22 41L18 30L7 27L18 24ZM153 38L157 51L169 54L157 58L153 69L149 58L137 54L149 51Z"/>`
for (const [name, art] of Object.entries({
    circuit_cell: battery, circuit_lamp: lamp(false), circuit_lit: lamp(true),
    circuit_open: lever(false), circuit_closed: lever(true), logo_circuit: logo,
})) {
    const icon = name === 'logo_circuit'
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="${icon ? '-6 -8 192 192' : '-6 -8 192 150'}"
        width="384" height="${icon ? 384 : 300}" stroke-linecap="round" stroke-linejoin="round"><defs>${defs}</defs>${art}</svg>`
    await sharp(Buffer.from(svg)).webp({ lossless: true }).toFile(directory + name + '.webp')
}
