// Original logic symbols and lamp artwork. Run with node after ios/setup.sh installs sharp.
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const output = 'android/app/src/main/res/drawable-nodpi/'
const palette = {
    chip: ['#bbfff4', '#54dacf', '#109b9d'],
    lit: ['#fffdd5', '#ffe14c', '#ff9222'],
    dim: ['#fbfdff', '#dbe7f3', '#a7b3cd'],
    metal: ['#dbf4ff', '#7aaac5', '#4e6189'],
    pcb: ['#896ecd', '#463f9f', '#292c65'],
}
const gradients = Object.entries(palette).map(([name, colors]) =>
    '<linearGradient id="' + name + '" x1="0" x2=".2" y2="1">' +
    colors.map((color, i) => '<stop offset="' + i * 0.5 + '" stop-color="' + color + '"/>').join('') +
    '</linearGradient>').join('')
const dark = '#173950'
const paint = c => c in palette ? 'url(#' + c + ')' : c
const path = (d, fill = 'none', edge = dark, width = 5) =>
    '<path d="' + d + '" fill="' + paint(fill) + '" stroke="' + edge + '" stroke-width="' + width + '"/>'
const circle = (x, y, r, fill, edge = dark, width = 4) =>
    '<circle cx="' + x + '" cy="' + y + '" r="' + r + '" fill="' + paint(fill) + '" stroke="' + edge + '" stroke-width="' + width + '"/>'
const move = (art, dx, dy, scale = 1) => '<g transform="translate(' + dx + ' ' + dy + ') scale(' + scale + ')">' + art + '</g>'
async function render(name, art, pixels = 288, unit = 120) {
    const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="' + pixels * 2 + '" height="' + pixels * 2 +
        '" viewBox="0 0 ' + unit + ' ' + unit + '" stroke-linecap="round" stroke-linejoin="round"><defs>' +
        gradients + '</defs>' + art + '</svg>'
    await sharp(Buffer.from(svg)).resize(pixels).webp({quality: 96, alphaQuality: 100}).toFile(output + name + '.webp')
}

function gate(name) {
    const flipped = ['not', 'nand', 'nor'].includes(name)
    const end = flipped ? 92 : 111
    const body = name === 'not' ? 'M10 14L92 60L10 106Z' :
        name.endsWith('and') ? 'M9 18H' + (end - 42) + 'a42 42 0 0 1 0 84H9Z' :
            'M17 18Q' + (end - 28) + ' 13 ' + end + ' 60Q' + (end - 28) + ' 107 17 102Q50 60 17 18Z'
    const shine = name === 'not' ? 'M19 34V81' : name.endsWith('and') ?
        'M18 52V28H45' : 'M36 27Q58 27 71 38'
    return (name === 'xor' ? path('M5 18Q38 60 5 102') : '') +
        path(body, 'chip') + path(shine, 'none', '#e1fffa', 5) +
        (flipped ? circle(103, 60, 10, '#fffdf9', dark, 5) : '')
}
function lamp(on) {
    const edge = on ? '#9a5115' : '#4e6484'
    const rays = 'M60 4V10M23 13L29 20M97 13L91 20M6 45L13 47M114 45L107 47M13 83L20 79M107 83L100 79'
    return (on ? path(rays, 'none', '#f29500', 6) : '') +
        path('M43 92C43 78 23 78 23 52a37 36 0 1 1 74 0C97 78 77 78 77 92Z', on ? 'lit' : 'dim', edge, 4) +
        path('M34 43Q37 34 48 29', 'none', '#ffffff', 6) +
        path('M44 91H76V105Q62 126 44 105Z', 'metal', dark, 4) +
        path('M43 100H77', 'none', dark, 4)
}
for (const name of ['not', 'and', 'or', 'xor', 'nand', 'nor']) await render('logic_' + name, gate(name))
await render('logic_on', lamp(true))
await render('logic_off', lamp(false))

const traces = 'M20 118H81V149H131M20 253H81V211H131M145 84V34M188 86V35M219 97V40M168 268V326M122 265V330M226 265V310H289M240 180H314'
const chip = path('M73 27H278Q323 27 323 72V275Q323 330 280 330H73Q30 330 30 280V76Q30 27 73 27Z', 'pcb', '#2b2057', 8) +
    path('M49 69Q49 45 83 45H237', 'none', '#ad96f3', 6) +
    path(traces, 'none', '#191c5a', 21) + path(traces, 'none', '#ffcb60', 11) +
    [[29, 118], [29, 253], [145, 34], [188, 34], [219, 34], [168, 326], [122, 330], [289, 310]].map(
        ([x, y]) => circle(x, y, 15, 'lit', '#633d32', 5) + circle(x, y, 6, '#5b5277', 'none')).join('') +
    move(gate('and'), 85, 89, 1.52) + move(lamp(true), 242, 99, 1.25)
await render('logo_logic_gates', chip, 384, 400)
