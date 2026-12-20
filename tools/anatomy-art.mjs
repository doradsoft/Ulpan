// Original vector artwork. Run node tools/anatomy-art.mjs from the root after ios/setup.sh
// has installed sharp. Each WebP is drawn once at build-authoring time for both platforms.
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')

const android = 'android/app/src/main/'
const output = android + 'res/drawable-nodpi/'
const source = readFileSync(android + 'java/com/doradsoft/ulpan/anatomy/AnatomyDiagram.kt', 'utf8')
const crops = new Map([...source.matchAll(/Organ\(R\.drawable\.anatomy_(\w+), (\d+), (\d+), (\d+), (\d+),/g)]
    .map(([, id, ...rect]) => [id, rect.map(Number)]))
if (crops.size !== 20) throw Error('Check the anatomy cut list in AnatomyDiagram.kt')

const palette = {
    tissue: ['#ffecde', '#ffcfa9', '#db997c'],
    heart: ['#ffafa3', '#ed6d6a', '#b9314e'],
    blue: ['#88eaff', '#439ed6', '#3262a0'],
    red: ['#ffa186', '#f25352', '#bd2446'],
    organ: ['#ffcdbe', '#ff9389', '#d95860'],
    liver: ['#e48772', '#b24e4b', '#7d3444'],
    gold: ['#fff9b5', '#ffcc62', '#f09836'],
    brain: ['#ffd8d7', '#fbaaaa', '#d57084'],
    cord: ['#fff583', '#ffbb41', '#c46b23'],
    air: ['#beedff', '#74c9d8', '#508eac'],
    lung: ['#ffe0d3', '#fe938f', '#e05770'],
    panel: ['#e3f7f0', '#def0ed', '#bddee2'],
    violet: ['#dbc7ff', '#a47ad7', '#6e4b9e'],
    teal: ['#b1f6d6', '#56c9b3', '#198287'],
    moss: ['#d4ed75', '#7cc449', '#459545'],
    navy: ['#597599', '#284365', '#132a40'],
    snow: ['#fffefa', '#f4fbff', '#bde0ed'],
    cream: ['#fff7ce', '#ffe3a9', '#eda75c'],
    amber: ['#ffec82', '#ffb943', '#e67225'],
    shell: ['#ffbb65', '#e56b38', '#ac3924'],
}
const gradients = Object.entries(palette).map(([id, shades]) =>
    '<linearGradient id="' + id + '" x2="45%" y2="100%">' +
    shades.map((s, i) => '<stop offset="' + [0, 0.56, 1][i] + '" stop-color="' + s + '"/>').join('') +
    '</linearGradient>').join('')

function path(d, fill, outline = 'none', width = 0) {
    return '<path d="' + d + '" fill="' + (palette[fill] ? 'url(#' + fill + ')' : fill) +
        '" stroke="' + outline + '" stroke-width="' + width + '"/>'
}
const line = (d, color, width) => path(d, 'none', color, width)
const ellipse = (cx, cy, rx, ry, fill) => '<ellipse cx="' + cx + '" cy="' + cy + '" rx="' + rx + '" ry="' + ry +
    '" fill="' + (palette[fill] ? 'url(#' + fill + ')' : fill) + '"/>'
const flip = group => '<g transform="translate(480 0) scale(-1 1)">' + group + '</g>'
const mirror = group => group + flip(group)
const repeat = (n, fn) => Array.from({ length: n }, (_, i) => fn(i)).join('')
const tube = (d, size, edge, body, shine) =>
    line(d, edge, size) + line(d, body, size - 6) + line(d, shine, size * 0.29)
const coral = (d, size) => tube(d, size, '#923448', '#fa7373', '#ffa390')
const artery = (d, size) => tube(d, size, '#ab2d4d', '#ed4756', '#ff9787')
const vein = (d, size) => tube(d, size, '#2d5589', '#558fce', '#74d3ec')
const bronchus = (d, size) => tube(d, size, '#366884', '#79c3d7', '#baecf2')
const nerve = (d, size) => line(d, '#965634', size) + line(d, '#ffcf55', size * 0.62)

// A light grid and a neutral silhouette keep the anatomy in context without revealing the answer.
const panel = '<rect x="2" y="2" width="476" height="616" rx="52" fill="url(#panel)" stroke="#acd4d5" stroke-width="3"/>' +
    '<g opacity=".35">' +
    repeat(10, i => line('M' + (60 + i * 40) + ' 22v576', 'white', 2)) +
    repeat(14, i => line('M21 ' + (50 + i * 40) + 'h438', 'white', 2)) + '</g>'
const silhouette = d => path(d, '#f9ffff', '#84b8be', 4)
const face = silhouette('M197 174C190 160 164 169 164 146L164 119Q150 115 159 101L172 81Q166 63 184 43C237 -17 351 32 311 120Q296 144 288 156L288 179C344 213 410 198 427 260L445 533Q445 602 411 601L68 601Q36 598 38 544L53 260C71 197 152 212 197 174Z') +
    path('M240 82Q262 63 264 85Q262 108 245 106', '#edf7f6', '#b0d0d2', 3) +
    line('M184 68q8 -7 16 -3M187 76q7 5 13 -1M244 167l-27 27M261 171l19 28', '#6e9aa6', 3) +
    mirror(line('M238 223C186 225 159 195 94 236', '#c1e1e3', 8)) +
    mirror(line('M73 319Q55 336 59 405M73 500Q59 510 61 566', '#dbedef', 6))

// Frontal cutaway of the heart. Right chambers are on the viewer's left.
// The wall and vessels remain in place while the five colored pieces move.
const heartWall = vein('M97 78V255', 51) +
    artery('M336 147Q375 210 347 469', 38) +
    artery('M390 253L451 240M395 291L456 289', 26) +
    path('M58 247C89 205 185 231 232 222C384 178 423 252 423 363C458 475 392 587 363 586C288 592 88 511 70 368Q26 307 58 247Z',
        'heart', '#992d46', 6) +
    line('M406 357Q425 463 385 523M124 454Q178 510 276 540', '#ffb1a1', 7) +
    artery('M216 155C191 241 268 234 264 389', 37) +
    vein('M102 307Q61 343 69 515', 43) +
    vein('M195 405C231 363 194 239 251 203', 50) +
    vein('M31 187Q126 156 248 205Q363 170 445 187', 31) +
    line('M221 375C243 413 225 477 264 521', '#ae2940', 9) +
    line('M76 312Q120 375 185 351M276 341L371 362', '#8e3549', 8) +
    path('M110 344L136 370L143 345L158 363L176 344M279 341L294 363L315 348L335 370L356 354', '#ffffdd', '#ad825f', 3)

const heart = {
    aortic_arch: artery('M235 90L219 48M269 81L272 38M298 86L317 43', 25) +
        path('M197 164C201 140 184 85 227 63C278 31 346 55 356 112L359 174Q337 181 316 174C317 146 320 106 289 99C253 89 234 115 237 164Q216 172 197 164Z',
            'red', '#a6304c', 4) +
        line('M208 127C207 42 308 47 333 86', '#ffc6ac', 7),
    right_atrium: path('M83 232Q100 227 117 231L118 243C136 231 183 240 187 268L180 321Q137 353 91 334C71 320 52 274 82 256Z',
            'blue', '#344d83', 5) +
        line('M77 291Q75 248 123 253M148 254L168 264', '#c0eafa', 6),
    right_ventricle: path('M100 362C147 384 170 365 198 360C245 382 213 460 235 505Q140 481 105 420C93 401 88 376 100 362Z',
            'blue', '#344d83', 5) +
        line('M107 382Q117 433 160 453', '#beeafa', 7) +
        line('M182 401Q168 446 207 469M193 416L199 430', '#346da4', 6),
    left_atrium: path('M278 294C278 250 298 225 331 227Q373 225 398 268L399 316Q362 349 289 331Z',
            'red', '#932d45', 5) +
        line('M290 280Q300 228 349 241', '#ffccad', 7),
    left_ventricle: path('M254 359C323 359 344 394 387 367C410 448 386 517 357 548C289 530 234 467 254 359Z',
            'red', '#962d42', 5) +
        line('M270 380Q261 455 313 501', '#ffb999', 7) +
        line('M364 402Q376 468 342 514M350 432L356 420', '#ba3244', 8),
}

// Digestive pathway, with colon and duodenum supplied as landmarks.
const colonRoute = 'M140 562L140 476Q140 436 174 442Q223 460 309 442Q355 432 350 475L350 541Q351 574 325 575L298 577L297 584'
const digestiveBase = line('M168 93L186 93', '#77bcc4', 6) +
    line('M239 128L239 176M255 291L278 343M270 407Q192 408 203 428Q211 466 179 481M140 551L184 559', '#d27268', 19) +
    tube(colonRoute, 36, '#8c4860', '#d77f82', '#f7beb0') +
    repeat(6, i => line('M124 ' + (479 + i * 15) + 'l16 4M365 ' + (479 + i * 13) + 'l-14 4', '#a75560', 4)) +
    repeat(8, i => line('M' + (183 + i * 18) + ' 444l5 19', '#af555c', 3.5)) +
    line('M132 576Q118 589 107 580', '#a75560', 10)
const gut = {
    mouth: path('M170 118Q205 101 239 108Q257 121 251 140L222 140L210 134Q189 136 170 123Z',
        '#8d3c51', '#7f2e45', 4) +
        path('M176 121Q191 109 225 119L238 137Q198 130 176 121Z', 'organ', '#b64057', 3) +
        line('M172 110L192 109M170 126L180 130', '#df796e', 6),
    esophagus: path('M225 147L251 147L254 230Q245 272 274 313L248 317Q220 296 225 223Z', 'organ', '#9e3e4e', 4) +
        line('M234 161C237 211 224 276 251 307', '#ffd3bc', 6),
    liver: path('M87 419C82 374 94 339 137 331C180 320 212 332 254 336C262 380 205 368 181 385Q157 400 87 419Z',
        'liver', '#732d3f', 5) +
        line('M104 376Q117 331 174 342', '#efac91', 7) +
        line('M197 336L205 365', '#934348', 4),
    stomach: path('M265 324C283 319 294 344 308 340C342 308 405 338 385 386C365 436 316 435 294 412L264 421L265 397C304 400 323 381 297 367C282 359 270 349 265 324Z',
        'organ', '#a63a4e', 5) +
        line('M323 345Q351 329 371 354', '#ffe7ce', 7) +
        line('M302 400C329 409 344 387 335 363M344 406Q363 396 363 371', '#d86255', 5),
    intestine: coral('M184 479C208 461 219 518 238 493C274 445 308 481 311 505Q316 529 291 531Q275 532 267 555C263 578 235 576 219 556Q208 543 190 556', 26) +
        coral('M176 543C207 531 168 511 192 503S217 532 242 519S264 478 292 501', 24) +
        coral('M179 563Q204 585 217 556Q229 528 258 546M285 510Q274 529 301 544', 22),
}

// Posterior view. Cords and branches run from the brain towards the shoulders.
const nerveBase = silhouette('M170 184C122 159 86 106 130 50C174 -6 294 -10 347 45C398 105 347 164 310 184L299 242C349 261 403 248 415 348Q420 409 465 526Q478 579 427 593Q394 590 362 455L361 578Q360 602 333 602L145 602Q122 602 119 578L118 455Q86 590 53 593Q2 579 15 526Q60 409 65 348C77 248 131 261 181 242Z') +
    mirror(line('M210 218L213 270C145 264 132 328 113 400L113 454', '#c6e8e8', 6)) +
    mirror(repeat(10, i => line('M235 ' + (310 + i * 22) + 'q-63 -14 -102 9', '#d4edeb', 11))) +
    mirror(nerve('M236 181Q232 210 237 284M237 267L187 283M238 255L196 264M238 282L195 294M236 512L182 567L168 591M236 515L199 593', 11)) +
    mirror(repeat(7, i => nerve('M231 ' + (314 + i * 25) + 'q-27 -12 -72 6l-14 -7', 5)))
const hemi = path('M235 36C223 12 198 30 187 28C155 25 159 47 146 51Q119 58 129 85Q114 101 130 118Q129 137 167 143Q179 149 196 136Q234 157 236 119Z',
        'brain', '#994864', 4) +
    line('M216 41Q211 67 184 54Q163 49 162 69Q160 88 181 93C212 104 192 65 226 72M184 31Q176 35 180 51M140 73Q126 92 145 98Q160 102 162 124M178 119Q172 101 193 101C219 100 196 126 222 125M218 100Q209 92 222 86M132 112Q139 119 140 124',
        '#ad5368', 5) +
    line('M193 42Q196 36 204 38M145 69Q149 62 151 62M168 115L173 126M209 110L212 115', '#ffe8ce', 4)
const cerebellar = path('M238 161C203 130 146 164 167 184Q179 205 234 186L244 186Q302 205 313 184C337 164 276 130 238 161Z',
        'heart', '#99375a', 4) +
    mirror(repeat(3, i => line('M181 ' + (170 + i * 8) + 'q20 -10 43 -5', '#ae4556', 3))) +
    path('M231 161Q240 157 249 161L250 189L230 189Z', '#ff9266', '#a65150', 3)
const armBranch = nerve('M201 279C127 284 100 317 102 357Q93 422 54 493L33 570', 15) +
    nerve('M200 262Q126 285 82 323C58 381 75 407 54 444Q20 507 18 546M201 294C135 298 112 351 110 422Q98 477 80 504L61 572', 9) +
    nerve('M142 298Q95 330 86 402M88 373L93 424M68 438L60 473M80 470L76 511M47 514L59 542L52 576M39 536L29 560M89 329Q62 346 69 364M127 327Q104 357 107 390',
        6)
const nerves = {
    cerebrum: mirror(hemi),
    cerebellum: cerebellar,
    spinal_cord: path('M223 203Q239 200 257 203C244 234 268 255 254 293L250 408Q264 463 241 528Q218 463 230 408L227 293C211 255 235 234 223 203Z',
        'gold', '#964837', 4) +
        line('M236 210L235 282L241 490', '#fff4ab', 6) +
        mirror(repeat(12, i => nerve('M234 ' + (268 + i * 19) + 'q-10 -2 -20 4', 6))),
    left_arm: armBranch,
    right_arm: flip(armBranch),
}

// A pair of chest cutouts, each carrying its own bronchial tree and lobe boundaries.
const airway = 'M225 98Q242 98 242 123L240 184'
const chest = bronchus(airway, 26) + line('M171 121L227 124', '#ecaf99', 7) +
    mirror(repeat(8, i => line('M240 ' + (299 + i * 29) + 'q-154 -58 -180 9', '#d5edec', 8))) +
    mirror(bronchus('M240 340L240 358L185 403', 25)) +
    path('M242 415C177 350 115 457 258 505C370 452 298 391 242 415Z', '#e8a9aa', '#bf757e', 3)
const branch = bronchus('M202 394Q143 400 140 457M160 411L137 371L145 324', 14) +
    line('M167 409L185 443M157 404Q130 371 99 385M146 426L115 422L99 397M138 374L111 346M135 444L105 461M142 434L158 458',
        '#4e7e9a', 6) +
    line('M122 424L91 440M126 365L112 330M137 349L163 337M177 420L189 426M122 451L100 447M155 449L151 469', '#4e7e9a', 4)
const lungs = {
    nasal_cavity: path('M165 98Q191 74 217 73C245 68 259 80 251 110L219 102L175 103Z', 'air', '#42728a', 4) +
        line('M190 93Q216 80 228 84M206 94Q220 89 242 95', '#3d8495', 4),
    trachea: path('M219 174Q240 164 261 174L254 213L253 348L227 348L226 213Z', 'air', '#325e83', 4) +
        repeat(14, i => line('M225 ' + (188 + i * 11.8) + 'q15 5 30 0', '#417492', 3.2)) +
        line('M234 183L234 337', '#c7f8ff', 5),
    right_lung: path('M199 294C190 235 100 300 79 385C51 492 69 523 114 500Q142 482 189 480C216 479 195 437 196 411Z',
        'lung', '#a14558', 5) +
        line('M84 384Q143 414 196 405M145 399Q114 455 72 474', '#a14558', 4) +
        line('M99 366Q132 293 167 290', '#ffd9ba', 8) + branch,
    left_lung: path('M281 294C290 235 380 300 401 385C426 478 413 520 368 500C345 481 333 479 303 479Q313 427 282 416Z',
        'lung', '#a14558', 5) +
        line('M285 389Q350 398 408 460', '#a14558', 4) +
        line('M292 317Q284 253 343 304', '#ffd9ba', 8) + flip(branch),
    diaphragm: path('M60 574Q105 483 239 529Q364 487 420 574C344 531 276 554 241 559C186 552 113 533 60 574Z',
        'heart', '#932f4b', 5) +
        mirror(repeat(4, i => line('M' + (126 + i * 24) + ' 526l-9 12', '#f68b7b', 4))),
}

function svg(paths, rect, width, height) {
    return Buffer.from('<svg xmlns="http://www.w3.org/2000/svg" width="' + width + '" height="' + height +
        '" viewBox="' + rect.join(' ') + '" stroke-linecap="round" stroke-linejoin="round">' +
        '<defs>' + gradients + '</defs>' + paths + '</svg>')
}

async function render(file, paths, rect, width, height) {
    const buffer = svg(paths, rect, width * 2, height * 2)
    await sharp(buffer).resize(width, height).webp({quality: 93, alphaQuality: 100}).toFile(output + file + '.webp')
}

async function system(id, background, parts, coverArt, coverRect) {
    await render('anatomy_' + id, panel + background, [0, 0, 480, 620], 720, 930)
    for (const [name, paths] of Object.entries(parts)) {
        const box = crops.get(name)
        await render('anatomy_' + name, paths, box, box[2] * 3, box[3] * 3)
    }
    await render('logo_' + id, coverArt, coverRect, 384, 384)
}

await system('circulation', heartWall, heart, heartWall + Object.values(heart).join(''), [-65, 0, 610, 610])
await system('digestion', face + digestiveBase, gut,
    coral('M273 305L285 345M271 407L194 418L193 472M140 551L184 559', 24) +
    tube(colonRoute, 36, '#8c4860', '#d77f82', '#f7beb0') + gut.liver + gut.stomach + gut.intestine,
    [60, 273, 355, 355])
await system('nerves', nerveBase, nerves, nerve('M240 156Q236 229 252 236', 26) +
    mirror(nerve('M231 207L189 223', 9)) + nerves.cerebrum + nerves.cerebellum, [104, -2, 272, 272])
await system('respiration', face + chest, lungs,
    mirror(bronchus('M240 340L240 358L185 403', 25)) + lungs.trachea + lungs.right_lung +
    lungs.left_lung + lungs.diaphragm, [24, 151, 432, 432])

// Related biology cards use independent illustrations, each with a recognizable central subject.
function cover(id, image) {
    return render('logo_' + id, image, [0, 0, 480, 480], 384, 384)
}
const ground = '<g opacity=".18">' + ellipse(243, 427, 180, 21, '#405c61') + '</g>'
const eye = (x, y) => ellipse(x, y, 13, 18, '#182039') + ellipse(x - 4, y - 6, 4, 6, 'white')
const leaf = path('M52 309Q175 309 176 415Q65 420 52 309Z', 'moss', '#377438', 9) +
    line('M91 345Q141 372 157 410', '#55852c', 8)
const mushroom = path('M202 200Q206 287 164 362C140 454 357 461 317 362Q278 275 281 200Z',
        'cream', '#894f3e', 10) +
    line('M209 317Q174 374 201 388', '#fffce9', 13) +
    path('M38 218C42 123 123 44 224 40C335 33 437 128 442 229Q422 290 238 285C134 288 33 271 38 218Z',
        'red', '#922f35', 10) +
    line('M95 153Q113 106 166 91', '#ffc3a0', 12) +
    path('M43 231Q224 160 436 239C417 313 82 303 43 231Z', 'tissue', '#963929', 9) +
    repeat(7, i => line('M' + (98 + 46*i) + ' 241l' + (59-19*i) + ' -16', '#ce8252', 8)) +
    ellipse(138, 164, 32, 20, '#fffce9') + ellipse(238, 90, 33, 17, '#fffce9') +
    ellipse(336, 153, 27, 25, '#fffce9') + ellipse(235, 151, 17, 17, '#fffce9') +
    ellipse(387, 202, 18, 11, '#fffce9')
await cover('kingdoms', ground + mirror(leaf) + mushroom)

const penguin = mirror(path('M136 198Q25 244 45 344C60 385 153 292 157 283Z',
        'navy', '#132a40', 9)) +
    mirror(path('M218 397C218 359 114 344 90 411Q80 448 209 429Z', 'amber', '#b25d1a', 8)) +
    path('M247 413C153 413 75 369 103 266L108 156C103 64 177 32 239 33C338 32 379 87 372 173L378 276Q391 416 247 413Z',
        'navy', '#132a40', 10) +
    path('M241 147C209 75 122 109 142 212Q158 258 141 297C98 430 375 430 339 298Q322 251 338 208C364 118 276 68 241 147Z',
        'snow') +
    line('M138 112Q165 58 222 58', '#829abc', 12) +
    mirror(eye(187, 179) + ellipse(168, 217, 18, 11, '#ffb2a1')) +
    path('M206 209Q238 175 274 209Q247 254 206 209Z', 'amber', '#bf6723', 7)
await cover('classes', ground + penguin)

const snail = path('M178 324Q248 378 307 333Q330 299 304 240C279 158 442 133 443 247C449 304 402 321 392 361C434 398 393 437 301 420L115 420Q42 414 29 381L88 362Z',
        'moss', '#37672e', 9) +
    line('M335 203Q327 122 307 99M393 194L428 117', '#3d6738', 13) +
    ellipse(302, 91, 20, 20, '#3d6738') + ellipse(429, 115, 20, 20, '#3d6738') +
    eye(347, 233) + eye(403, 226) + ellipse(328, 267, 14, 9, '#ffa480') +
    line('M357 267Q375 286 394 262', '#314c38', 8) +
    path('M187 341C38 385 1 135 136 92C275 42 355 202 288 297Q265 336 187 341Z',
        'shell', '#963c27', 10) +
    line('M118 333C55 265 117 148 194 174C265 197 240 295 180 274Q149 258 169 228',
        '#a83d2b', 29) +
    line('M122 337C58 260 118 147 194 174C265 197 240 295 180 274Q149 258 169 228',
        '#ffe689', 15) +
    line('M88 163Q122 109 177 110', '#ffe3ae', 12) +
    line('M127 388Q200 402 270 389', '#cbeb7c', 12)
await cover('phyla', ground + snail)

const germ = repeat(7, i => line('M' + (140+i*32) + ' 160l-9 -30M' + (140+i*32) + ' 325l7 30',
        '#1b706b', 9)) +
    line('M111 218L49 191M111 272L58 290M364 224Q426 232 428 185T464 147', '#24827c', 9) +
    path('M166 148H323C447 148 447 330 317 330H164C44 330 39 148 166 148Z', 'teal', '#176364', 12) +
    line('M117 196Q132 169 191 172H298', '#dbfff5', 12) +
    line('M156 273C192 178 234 288 256 241S329 189 319 235C303 310 266 198 219 255S177 287 167 240', '#206d81', 11) +
    repeat(5, i => ellipse(150+i*44, i%2===0 ? 207 : 296, 9, 8, '#fff293')) +
    ellipse(362,245,13,13,'#a8f2a9') + ellipse(108,244,11,11,'#efffa8')
await cover('domains', '<g transform="rotate(-40 240 240)">' + germ + '</g>' +
    ellipse(88, 113, 24, 24, 'teal') + ellipse(59, 158, 12, 12, '#68b999') +
    ellipse(393, 341, 32, 32, 'teal') + ellipse(347, 394, 13, 13, '#259188'))

const hormone = path('M185 75Q240 39 295 75L285 330Q240 350 195 330Z', 'air', '#496982', 9) +
    repeat(8, i => line('M201 ' + (102+i*28) + 'q39 16 78 0', '#38708c', 8)) +
    path('M169 291C81 290 65 75 121 60C184 23 191 182 242 183C286 183 299 18 361 61C423 101 379 290 308 290Q276 290 262 246Q241 212 216 244Q192 291 169 291Z',
        'heart', '#863340', 9) +
    mirror(line('M120 113Q120 60 145 81', '#ffceaf', 10)) +
    path('M24 360Q131 302 265 355Q381 400 445 339L456 403Q386 466 240 419Q125 372 32 418Z',
        'violet', '#613d86', 9) +
    repeat(6, i => {
        const [x, y, r] = [[135,262,20],[116,314,17],[101,364,25],[188,365,15],[302,391,20],[357,400,14]][i]
        return ellipse(x,y,r+4,r+4,'#934e1c') + ellipse(x,y,r,r,'amber') + ellipse(x-5,y-6,6,5,'white')
    })
await cover('hormones', hormone)
