// Original diagrams. Run at the repository root with the Sharp dependency from ios/setup.sh.
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const android = 'android/app/src/main/'
const output = android + 'res/drawable-nodpi/'
const source = readFileSync(android + 'java/com/doradsoft/ulpan/anatomy/AnatomyDiagram.kt', 'utf8')
const crops = new Map([...source.matchAll(/Organ\(R\.drawable\.anatomy_(\w+), (\d+), (\d+), (\d+), (\d+),/g)]
    .map(([, id, ...rect]) => [id, rect.map(Number)]))

const palette = {
    bone: ['#fffef1', '#fff0cb', '#edbc7f', '#895a39'],
    pearl: ['#fffefa', '#e9f4f3', '#adced2', '#41687c'],
    panel: ['#e3f7f0', '#def0ed', '#bddee2'],
    gold: ['#fff5bf', '#ffd576', '#f49834', '#a05520'],
    blue: ['#d9f9ff', '#82d3f5', '#2d91cc', '#216285'],
    teal: ['#c6f9d9', '#5bd4b3', '#168e81', '#106458'],
    violet: ['#f3e3ff', '#cbadf6', '#9168da', '#5b3d91'],
    coral: ['#ffdebb', '#ff9981', '#e86064', '#9e3846'],
}
const gradients = Object.entries(palette).map(([id, shades]) =>
    '<linearGradient id="' + id + '" x2="64%" y2="100%">' +
    shades.slice(0, 3).map((s, i) => '<stop offset="' + [0, 0.58, 1][i] + '" stop-color="' + s + '"/>').join('') +
    '</linearGradient>').join('')
const path = (d, fill, edge = palette[fill]?.[3] ?? 'none', weight = 3) =>
    `<path d="${d}" fill="${palette[fill] ? 'url(#' + fill + ')' : fill}" stroke="${edge}" stroke-width="${weight}"/>`
const line = (d, color, weight) => path(d, 'none', color, weight)
const shine = (d, weight = 4) => line(d, '#ffffef', weight)
const move = (pose, art) => '<g transform="' + pose + '">' + art + '</g>'
const flip = group => move('translate(480 0) scale(-1 1)', group)
const pair = group => group + flip(group)
const repeat = (n, fn) => Array.from({length: n}, (_, i) => fn(i)).join('')
const panel = '<rect x="2" y="2" width="476" height="616" rx="52" fill="url(#panel)" stroke="#acd4d5" stroke-width="3"/>' +
    '<g opacity=".35">' + repeat(10, i => line('M' + (60 + i * 40) + ' 22v576', 'white', 2)) +
    repeat(14, i => line('M21 ' + (50 + i * 40) + 'h438', 'white', 2)) + '</g>'
const contour = d => path(d, '#f8ffff', '#84b8be', 3)
const jewel = (cx, cy, rx, ry, color, angle = 0) =>
    move(`translate(${cx} ${cy}) rotate(${angle}) scale(${rx / 12} ${ry / 12})`,
        path('M-10 -7 Q-3 -14 8 -9 Q15 -5 8 7 Q1 14 -9 8 Q-12 4 -10 -7Z', color, palette[color][3], 2.5) +
        shine('M-6 -5 Q-3 -8 2 -7', 2.2))

// A short tubular bone between two joint centers. Give each phalanx its own contour.
function segment(x1, y1, x2, y2, radius, color) {
    const angle = Math.atan2(y2-y1, x2-x1) * 180 / Math.PI
    const span = Math.hypot(x2-x1, y2-y1)
    return move(`translate(${x1} ${y1}) rotate(${angle}) scale(${span / 60} ${radius / 10})`,
        path('M2 -7Q7 -11 14 -8Q30 -3 45 -8Q57 -12 59 -5L59 5Q57 12 45 8Q30 3 14 8Q5 11 1 7Z',
            color, palette[color][3], 2.5) + shine('M6 -4 Q23 -1 40 -2', 2.4))
}

// Palmar view of the person's right arm. The radius flares towards the thumb.
const upper = {
    humerus: path('M204 46 Q217 37 223 49 C250 18 300 53 266 85 Q246 92 248 116 L253 168 C256 190 287 187 285 206 Q283 217 269 211 C260 225 248 221 238 214 C228 223 208 226 201 213 Q180 210 192 197 Q217 182 218 162 L214 121 C211 84 183 78 204 46Z', 'gold') +
        line('M224 50 Q221 76 258 85 M210 207 Q217 186 244 205 M248 212 Q252 198 265 206', '#a86425', 3) +
        shine('M211 54 Q200 63 217 85 Q228 95 228 141 M238 49 Q250 44 260 55'),
    radius: path('M193 235 Q213 228 225 237 Q227 251 215 254 L217 265 Q225 278 214 283 C202 301 200 330 205 343 L224 367 L223 380 Q187 380 174 386 Q165 377 177 349 C192 305 188 287 202 254 Q188 252 193 235Z', 'blue') +
        line('M198 252 L215 252 M180 368 Q195 358 215 368', '#2878a1', 3) +
        shine('M194 329 Q198 286 206 270 M199 240 L213 239 M184 360 L187 350'),
    ulna: path('M239 234 Q253 240 262 232 Q283 224 289 251 Q277 277 272 299 L266 349 C265 361 279 372 270 383 Q263 391 260 380 Q237 382 240 367 C261 338 252 290 243 272 Q232 266 244 257 Q237 242 239 234Z', 'coral') +
        line('M244 258 Q262 257 271 243 M249 362 L263 359', '#b45053', 3) +
        shine('M248 245 Q258 250 265 240 M254 269 Q266 293 259 326'),
    carpals: jewel(197, 407, 18, 11, 'teal', -16) + jewel(231, 405, 16, 10, 'teal', 12) +
        jewel(264, 406, 16, 11, 'teal') + jewel(283, 408, 11, 11, 'teal', 20) +
        jewel(188, 428, 15, 10, 'teal') + jewel(215, 427, 13, 10, 'teal', -8) +
        jewel(245, 425, 17, 12, 'teal') + jewel(278, 427, 16, 10, 'teal'),
    metacarpals: segment(181, 452, 122, 481, 10, 'violet') +
        segment(213, 446, 185, 497, 12, 'violet') + segment(241, 445, 231, 505, 13, 'violet') +
        segment(267, 448, 274, 503, 11, 'violet') + segment(288, 449, 316, 492, 10, 'violet'),
}
const fingers = segment(115, 485, 86, 504, 10, 'pearl') + segment(82, 508, 63, 523, 9, 'pearl') +
    [[181,502,153,589], [231,509,223,605], [276,508,293,596], [318,497,347,568]].map(([x,y,u,v]) =>
        [0, .46, .77].map((t,i) => {
            const end = [.43, .74, 1][i]
            return segment(x+(u-x)*t, y+(v-y)*t, x+(u-x)*end, y+(v-y)*end, 11-i, 'pearl')
        }).join('')).join('')
const upperBase = contour('M186 32 Q205 7 278 17 L395 40 Q400 97 357 127 L303 121 Q286 171 308 204 C331 266 295 308 301 380 L310 422 L343 475 L366 571 Q354 591 339 579 L298 528 L312 590 Q302 614 279 605 L254 527 L243 604 Q225 622 207 607 L206 528 L168 598 Q146 608 135 585 L163 486 L72 543 Q36 541 46 515 L127 434 L150 394 L155 255 L170 199 Q185 148 165 87 Q159 55 186 32Z') +
    path('M279 49 Q288 71 266 87 L333 122 Q375 104 387 54 Q328 65 317 42Z', 'pearl') +
    segment(275, 36, 383, 48, 10, 'pearl') + fingers

// A right leg viewed anteriorly with the foot shown from above. The big toe is medial.
const lower = {
    patella: path('M218 230 Q242 217 267 229 C279 242 257 264 241 271 C227 266 207 244 218 230Z', 'gold') +
        shine('M224 235 Q238 226 254 233') + line('M234 255 L242 261 L259 246', '#c27b2c', 3),
    tibia: path('M222 282 Q241 287 251 281 Q270 286 296 281 Q309 299 286 314 C264 348 266 408 281 436 Q296 460 281 455 L269 446 L229 447 Q217 442 225 430 C243 387 240 330 221 311 Q213 299 222 282Z', 'blue') +
        line('M224 303 Q243 302 253 320 Q257 311 283 305 M252 323 L246 404 M234 433 L269 433', '#2c78a3', 3) +
        shine('M228 292 Q241 295 251 291 M233 314 Q253 348 238 410'),
    fibula: path('M180 295 L186 286 Q194 295 205 293 Q214 305 199 317 C185 358 189 420 202 440 L196 461 Q184 472 171 448 C185 403 175 351 183 321 Q160 309 180 295Z', 'coral') +
        shine('M190 315 Q182 350 188 409 M177 303 L189 298') +
        line('M179 441 Q187 433 197 439', '#b45053', 3),
    metatarsals: segment(196, 526, 169, 548, 10, 'teal') + segment(218, 526, 201, 553, 11, 'teal') +
        segment(243, 523, 237, 558, 11, 'teal') + segment(270, 523, 276, 557, 12, 'teal') +
        segment(298, 525, 317, 552, 15, 'teal'),
    toe_bones: [[165,568,-10], [200,567,-6], [236,567,-2], [277,567,3]].map(([x,y,dx],i) =>
        [0,1,2].map(j => jewel(x+dx*j/2, y+4+j*(9+i*1.5), 10-j, 5+i*.6, 'violet')).join('')).join('') +
        segment(319, 569, 324, 585, 15, 'violet') + jewel(326, 597, 16, 10, 'violet'),
}
const footRoot = jewel(213, 481, 34, 20, 'pearl', -19) + jewel(245, 463, 35, 15, 'pearl') +
    jewel(263, 486, 35, 11, 'pearl', 9) + jewel(205, 506, 26, 11, 'pearl') +
    jewel(239, 505, 13, 10, 'pearl') + jewel(266, 506, 15, 10, 'pearl') +
    jewel(294, 505, 15, 13, 'pearl', 15)
const thigh = path('M273 55 Q278 18 308 32 C337 54 298 91 280 70 L246 93 C233 117 244 175 257 200 L287 222 Q308 267 270 272 Q249 270 236 251 Q206 281 186 266 Q159 253 185 222 L209 198 C225 119 194 101 192 70 Q191 45 210 48 L226 76Z', 'pearl') +
    line('M274 57 L282 70 M229 94 L215 70 M202 229 Q231 204 264 226', '#7795a0', 4) +
    shine('M201 61 Q219 99 227 167 M284 47 Q295 32 306 51')
const lowerBase = contour('M170 45 Q203 24 279 16 L332 16 L364 88 Q317 131 289 128 L292 197 Q349 272 322 326 Q299 419 311 466 L353 573 Q370 615 314 613 L143 603 Q118 593 141 535 L161 461 C119 280 162 252 164 205 Q179 125 163 84Z') +
    path('M285 21 L329 21 L359 75 Q340 109 306 111 L308 79 Q342 42 285 21Z', 'pearl') + thigh + footRoot

// Twelve rib pairs. The lowest two end freely and ribs 8–10 turn into the costal margin.
const ribs = repeat(12, i => {
    const x = [204,194,187,182,179,177,176,178,181,185,190,197][i]
    const y = 120 + i * 7.4
    const end = i < 7 ? 234 : [225,217,210,196,200][i-7]
    const tip = i < 7 ? y + 6 : i < 10 ? y + 4 : y + 6
    const bow = `M235 ${y-4} Q${x+6} ${y-10} ${x} ${y+4} Q${x-3} ${y+13} ${end} ${tip}`
    return pair(line(bow, '#926437', 5.7) + line(bow, '#ffe8a6', 3.3))
})
const spine = (start, spacing, n, w, h, color) => repeat(n, i => {
    const y = start + i * spacing
    return line(`M${240-w} ${y} H${240+w}`, palette[color][3], h) +
        line(`M${240-w} ${y} H${240+w}`, palette[color][1], h*.6) +
        path(`M${240-w*.52} ${y-h*.53} h${w*1.04} v${h*1.06} h${-w*1.04}Z`, color, palette[color][3], 1.2)
})
const overview = {
    skull: path('M207 49 Q197 19 224 14 Q240 9 256 14 Q283 19 273 49 L271 58 L263 62 Q264 82 246 83 L235 83 Q216 82 217 62 L209 58Z', 'bone', '#765335', 2.4) +
        pair(path('M214 45 Q218 36 233 42 Q238 49 231 55 Q215 61 214 45Z', '#475765') +
            line('M215 57 L226 61 L228 67', '#a97343', 1.8)) +
        path('M236 61 L240 52 L244 61 Q241 64 240 62 Q237 64 236 61Z', '#485562') +
        path('M225 66 Q240 70 255 66 L254 73 Q240 78 226 73Z', '#fffef1', '#926944', 1.6) +
        repeat(5, i => line(`M${230+i*5} 68 V74`, '#986b42', 1)) + shine('M215 31 Q223 19 240 19', 3.4),
    rib_cage: ribs + pair(line('M236 173 L224 181 L215 189 L211 196', '#926437', 6) +
        line('M236 173 L224 181 L215 189 L211 196', '#fff2ca', 3.5)) +
        path('M230 118 L240 121 L250 118 L246 142 L246 173 L240 182 L234 173 L234 142Z', 'gold', '#976233', 2),
    lumbar: spine(224, 7.7, 5, 16, 5.7, 'blue'),
    pelvis: pair(path('M234 277 Q207 249 182 276 L187 297 Q202 301 206 315 Q224 327 239 311 L239 304 L224 296Z',
        'teal', '#175e62', 2.5) +
        path('M216 302 Q226 299 231 307 Q220 320 213 313 Q211 308 216 302Z','#f8ffff','#175e62',2) +
        shine('M191 277 Q203 266 220 277', 3)) +
        path('M226 265 Q240 260 254 265 L245 296 L240 302 L235 296Z','bone','#885933',2) +
        pair(line('M232 273 L235 285', '#ac7443', 2)),
    femur: path('M271 342 C257 349 251 329 263 328 Q273 325 276 336 L292 346 Q306 327 305 345 L296 362 L290 418 Q310 439 292 443 Q284 444 279 439 Q264 448 260 436 Q257 430 273 418 L283 362Z',
        'violet', '#623e7c', 2.5) + shine('M291 359 L282 415 M261 335 Q261 331 267 332', 3) +
        line('M269 431 Q280 426 292 432', '#8156a4', 2.5),
}
const arms = move('translate(146 111) rotate(8) scale(.30 .45) translate(-240 -40)',
    Object.values(upper).join('') + fingers)
const shin = move('translate(197 445) scale(.48 .60) translate(-245 -276)', lower.tibia + lower.fibula) +
    move('translate(201 449) scale(.43 .43) translate(-243 -248)', lower.patella) +
    move('translate(195 550) scale(.34 .34) translate(-245 -450)', footRoot + lower.metatarsals + lower.toe_bones)
const torsoBase = contour('M218 86 C173 61 198 5 240 5 C282 5 307 61 262 86 L265 97 Q355 85 353 147 L389 263 L424 309 Q429 328 411 325 L398 322 Q398 372 374 370 L343 369 Q325 368 328 346 L337 275 L318 209 L302 257 Q344 289 326 359 L312 453 L331 580 Q347 613 299 611 L248 608 L252 441 L240 371 L228 441 L232 608 L181 611 Q133 613 149 580 L168 453 L154 359 Q136 289 178 257 L162 209 L143 275 L152 346 Q155 368 137 369 L106 370 Q82 372 82 322 L69 325 Q51 328 56 309 L91 263 L127 147 Q125 85 215 97Z') +
    spine(89, 3.4, 7, 10, 3, 'pearl') + spine(115, 9, 12, 11, 6, 'pearl') +
    pair(path('M169 111 L200 116 L171 155 L158 122Z','pearl', '#517586', 2) +
        segment(238, 115, 151, 108, 6, 'bone') + arms +
        line('M206 311 L215 334', '#7a9da4', 16) + shin) + flip(overview.femur)

function svg(paths, rect, width, height) {
    return Buffer.from('<svg xmlns="http://www.w3.org/2000/svg" width="' + width + '" height="' + height +
        '" viewBox="' + rect.join(' ') + '" stroke-linecap="round" stroke-linejoin="round">' +
        '<defs>' + gradients + '</defs>' + paths + '</svg>')
}

async function render(name, paths, box, width, height, piece = false) {
    const image = sharp(svg(paths, box, width * 2, height * 2)).resize(width, height)
    if (piece) {
        const data = await image.clone().ensureAlpha().raw().toBuffer()
        for (let i=3; i<data.length; i+=4) {
            const pixel = Math.floor(i/4)
            const x = pixel % width
            if (data[i] > 16 && (x === 0 || x === width - 1 || pixel < width || pixel >= (height-1)*width))
                throw Error(name + ' touches its crop at ' + x + ',' + Math.floor(pixel/width))
        }
    }
    await image.webp({quality: 93, alphaQuality: 100}).toFile(output + name + '.webp')
}

async function system(id, background, parts) {
    if (Object.keys(parts).length !== 5) throw Error('Check skeleton cut list for ' + id)
    await render('anatomy_' + id, panel + background, [0, 0, 480, 620], 720, 930)
    for (const [name, paths] of Object.entries(parts)) {
        const box = crops.get(name)
        if (!box) throw Error('Missing entry in AnatomyDiagram.kt for ' + name)
        await render('anatomy_' + name, paths, box, box[2] * 3, box[3] * 3, true)
    }
}

await system('skeleton', torsoBase, overview)
await system('skeleton_upper', upperBase, upper)
await system('skeleton_lower', lowerBase, lower)
const cover = spine(89, 3.4, 7, 10, 3, 'blue') +
    pair(segment(238, 115, 151, 108, 6, 'bone')) + overview.skull + overview.rib_cage
await render('logo_skeleton', cover, [127, 2, 226, 226], 384, 384)
