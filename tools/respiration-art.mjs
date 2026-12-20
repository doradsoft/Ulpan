// Original schematic respiratory cutouts. See guides/respiration.md.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const android = 'android/app/src/main/'
const destination = android + 'res/drawable-nodpi/'
const table = readFileSync(android + 'java/com/doradsoft/ulpan/anatomy/AnatomyDiagram.kt', 'utf8')
const frames = new Map([...table.matchAll(/Organ\(R\.drawable\.anatomy_(\w+), (\d+), (\d+), (\d+), (\d+),/g)]
  .map(([, id, ...box]) => [id, box.map(Number)]))
const path = (d, fill, stroke, width) =>
  `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${width}"/>`
const line = (d, color, width) => path(d, 'none', color, width)
const ellipse = (x,y,w,h,color,edge = 'none',width = 0) =>
  `<ellipse cx="${x}" cy="${y}" rx="${w}" ry="${h}" fill="${color}" stroke="${edge}" stroke-width="${width}"/>`
const repeat = (n, fn) => Array.from({length: n}, (_,i) => fn(i)).join('')
const rotated = (art, x, y, angle) => `<g transform="rotate(${angle} ${x} ${y})">${art}</g>`
const defs = `<defs>
  <linearGradient id="panel" x2="45%" y2="100%">
    <stop stop-color="#e3f7f0"/><stop offset=".56" stop-color="#def0ed"/><stop offset="1" stop-color="#bddee2"/>
  </linearGradient>
  <linearGradient id="lung" x2="10%" y2="100%">
    <stop stop-color="#fff2e6"/><stop offset=".5" stop-color="#ffb8ab"/><stop offset="1" stop-color="#ed7e81"/>
  </linearGradient>
  <radialGradient id="sac" cx="35%" cy="26%" r="80%">
    <stop stop-color="#fff0c5"/><stop offset=".5" stop-color="#ffa997"/><stop offset="1" stop-color="#cf5263"/>
  </radialGradient>
  <linearGradient id="flow" gradientUnits="userSpaceOnUse" x1="90" x2="390" y1="0" y2="0">
    <stop stop-color="#2861ab"/><stop offset=".46" stop-color="#9565ae"/>
    <stop offset=".7" stop-color="#cb446e"/><stop offset="1" stop-color="#c52545"/>
  </linearGradient>
</defs>`
const panel = '<rect x="2" y="2" width="476" height="616" rx="52" fill="url(#panel)" stroke="#acd4d5" stroke-width="3"/>' +
  '<g opacity=".35">' + repeat(10, i => line(`M${60 + i*40} 22v576`, 'white', 2)) +
  repeat(14, i => line(`M21 ${50 + i*40}h438`, 'white', 2)) + '</g>'
const tube = (d, width, edge, fill, light) =>
  line(d, edge, width) + line(d, fill, width * .79) + line(d, light, width * .27)
const air = (d, width) => tube(d, width, '#305c77', '#75c4d9', '#c4f1f5')
const low = (d, width) => tube(d, width, '#274e8b', '#4c9ae5', '#9ae3ff')
const high = (d, width) => tube(d, width, '#962749', '#f05163', '#ffb291')

// Frontal view. The bronchus on the viewer's left is the person's right.
const lobes =
  path('M185 159C185 87 142 70 96 142C46 219 12 369 24 521Q24 572 99 544Q160 519 214 531C226 453 203 374 195 315Z',
    'url(#lung)', '#ab485c', 5) +
  path('M301 140C307 89 351 95 387 160C437 249 462 381 456 523Q455 570 391 548Q339 527 280 530C320 463 278 423 314 371Q277 261 301 140Z',
    'url(#lung)', '#ab485c', 5) +
  line('M44 320Q93 334 145 318Q161 381 214 425 M324 342 Q375 322 427 296','#b65561',5) +
  line('M62 252Q100 130 139 124 M322 134Q366 113 408 264','#fff1da',9)
// Fixed bifurcation, lobar branches and fine terminals bridge the five cut boundaries.
const trunk = air('M231 180V217Q221 234 211 251', 50) + air('M233 214Q258 235 276 246', 42)
const lowerRight =
  air('M176 292Q142 267 123 251 M176 293Q156 343 148 390', 26) +
  air('M154 346Q110 353 84 386 M149 383Q153 429 121 464 M141 435Q166 452 176 483', 19) +
  air('M122 358L80 346 M100 370L86 409 M131 396L102 436 M150 383L131 396 M123 461L114 500 M124 456L78 464 M158 451L193 446 M169 469L147 502', 12) +
  air('M80 346L58 367M80 346L65 338 M86 409L63 424M86 409L87 434 M78 464L60 444M78 464L54 492 M114 500L76 513M114 500L123 520 M176 483L194 501M176 483L180 508', 8)
const upperLeft =
  air('M328 288Q356 237 352 194 M327 286Q352 319 360 369', 23) +
  air('M349 211L323 175 M348 247L392 235 M353 192L370 162 M353 335Q386 339 406 370 M360 364L340 419', 15) +
  air('M323 175L320 151M323 175L314 201 M370 162L354 142 M370 162L381 191 M391 235L407 256M387 236L379 210 M362 337L390 313 M406 370L426 346 M406 370L421 399', 9)
const branches = {
  tree_trachea: air('M231 52V176', 64) +
    repeat(8, i => line(`M206 ${53 + 18*i}q25 10 50 0`, '#346784', 5)) +
    ellipse(231, 46, 30, 14, '#b6edf3', '#305c77', 4) + ellipse(231, 46, 22, 8, '#2a6984'),
  right_bronchus: air('M212 249Q196 274 181 301', 43) +
    line('M194 248l29 18 M185 263l29 18 M176 279l28 17', '#376a86', 5),
  left_bronchus: air('M265 239Q296 260 329 288', 35) +
    line('M268 254L283 234 M284 266L299 246 M300 278L315 259 M316 291L332 272', '#376a86', 4),
  lobar_branches: air('M127 254Q114 226 122 190 M112 222Q88 224 83 262', 20) +
    air('M122 192L100 174 M122 192L130 151 M84 255L59 280 M85 249L102 267', 13) +
    air('M100 174L107 154 M100 174L85 195 M69 270L64 244 M59 280L75 298 M102 267L97 297 M102 267L126 271', 8),
  bronchioles: air('M343 410Q325 442 353 473L348 510 M335 427L308 458L306 490 M352 471L385 442L408 459', 11) +
    air('M306 487L296 516 M306 487L327 510 M350 509L339 527 M350 509L375 517 M385 442L390 417 M382 446L392 485 M408 459L419 482 M408 459L421 436', 7) +
    air('M391 482L382 501 M391 482L410 506 M328 510L317 527 M374 517L391 527 M389 418L374 411', 5),
}

// Enlarged alveolar sacs. The capillary mesh on the near side transitions
// from blue at the pulmonary arteriole to red at the venule.
function sac(x,y,r) {
  return ellipse(x, y, r, .95*r, 'url(#sac)', '#a43c54', 3) +
    line(`M${x-.7*r} ${y-.15*r}q${.13*r} ${-.48*r} ${.58*r} ${-.5*r}`, '#fff1d6', r*.12)
}
const arrow = (x,y,angle) =>
  rotated(path(`M${x} ${y}l-16 -16h9v-31h14v31h9Z`, '#ffffff', '#283e69', 2.4), x,y,angle)
const parenchyma =
  air('M238 126V194Q238 221 197 233 M239 194Q239 221 283 234', 58) +
  sac(144,302,59) + sac(343,303,58) +
  sac(252,388,93) + sac(177,391,89) + sac(328,390,74) +
  sac(135,458,58) + sac(346,443,57) + sac(181,488,69) + sac(311,491,58) +
  sac(247,503,72) + sac(233,432,52) + sac(288,418,43) + sac(159,416,48) +
  sac(199,350,58) + sac(294,349,60) + sac(241,358,39) +
  low('M88 265Q57 337 97 427 M89 309Q126 337 114 378L125 405', 19) +
  low('M73 350Q50 386 81 464', 12) +
  high('M392 263Q434 336 375 456 M401 319Q367 358 377 415', 20) +
  high('M414 348Q443 408 398 479', 12)
const net = [
  'M97 427Q115 420 125 405Q179 396 203 421C225 459 268 440 288 419Q308 396 347 411L377 415',
  'M81 464Q114 443 128 470Q159 517 202 487C237 464 269 502 301 466Q327 434 375 456',
  'M97 427Q77 510 166 546C211 566 263 583 320 539Q394 515 398 479L375 456Q362 437 377 415',
  'M125 405Q160 452 130 471Q120 519 163 544 M202 420Q213 454 203 485Q217 516 193 556',
  'M247 443Q238 464 247 484C291 514 306 489 320 536 M294 416Q275 449 301 466 M348 411Q353 437 338 447Q320 496 353 521',
  'M89 461Q116 466 101 501 M140 442Q172 420 207 447 M151 493Q164 525 202 514Q247 487 256 548',
  'M205 532Q225 534 244 519 M247 485Q214 475 210 449 M287 454L245 458 M350 445Q373 463 356 498Q374 510 391 484',
  'M231 567Q250 540 285 543Q294 515 263 500 M282 431Q325 441 339 413 M326 484L306 493',
].join(' ')
const alveoli = {
  bronchiole: air('M236 64Q249 91 238 124', 63) +
    ellipse(236, 49, 32, 17, '#bdedf8', '#315a76', 4) +
    ellipse(236, 49, 23, 10, '#27658a') +
    line('M216 70Q212 94 217 112', '#bde5fa', 6),
  pulmonary_arteriole: low('M66 71C45 144 115 171 86 267', 41) + arrow(74, 152, -20),
  pulmonary_venule: high('M394 260C370 180 439 155 406 61', 36) + arrow(414, 115, 193),
  alveoli: sac(193,244,43) + sac(281,239,42) +
    sac(238,234,48) + sac(190,301,39) + sac(281,295,42) + sac(238,289,50),
  alveolar_capillaries: line(net, '#fff2e8', 11) + line(net, 'url(#flow)', 8),
}

const panelSize = [0,0,480,620]
function document(body, frame, scale) {
  const [, , w, h] = frame
  return Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="${frame.join(' ')}"
    width="${w*scale}" height="${h*scale}" stroke-linejoin="round" stroke-linecap="round">${defs}${body}</svg>`)
}
async function render(name, body, frame, scale) {
  const [, , w, h] = frame
  await sharp(document(body, frame, scale*2)).resize(w*scale,h*scale)
    .webp({quality: 93, alphaQuality: 100}).toFile(destination + 'anatomy_' + name + '.webp')
}
async function board(id, base, parts) {
  assert.equal(Object.keys(parts).length, 5)
  for (const [name, body] of Object.entries(parts)) {
    const frame = frames.get(name)
    assert(frame, `Missing coordinates for ${name}`)
    const [x,y,w,h] = frame
    const alpha = await sharp(document(body, panelSize, 1)).extractChannel('alpha').raw().toBuffer()
    const cropped = alpha.some((a,i) => a > 10 && (i % 480 < x || i % 480 >= x+w ||
      Math.floor(i/480) < y || Math.floor(i/480) >= y+h))
    assert(!cropped, 'Clipped artwork in ' + name)
    await render(name, body, frame, 3)
  }
  await render('respiration_' + id, panel + base, panelSize, 1.5)
}
await board('tree', lobes + trunk + lowerRight + upperLeft, branches)
await board('alveoli', parenchyma, alveoli)
