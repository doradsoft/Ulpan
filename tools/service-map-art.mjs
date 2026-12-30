// Draws the home cards and the study pictures of the service maps from the same regions as the game.
// node tools/service-map-art.mjs
import { createRequire } from 'node:module'
import { existsSync, readFileSync } from 'node:fs'
const require = createRequire(import.meta.url)
const sharp = require(existsSync('ios/.build/node_modules/sharp') ? '../ios/.build/node_modules/sharp' : '../web/node_modules/sharp')
const ART = 'android/app/src/main/res/drawable-nodpi/'
const boards = JSON.parse(readFileSync('android/app/src/main/assets/service_regions.json', 'utf8'))
const cars = { POLICE: 'object_police_car', MDA: 'object_ambulance', FIRE_RESCUE: 'object_fire_engine', JUDEA_SAMARIA: 'object_house' }
const colors = { POLICE: ['#5b93dc', '#8fc0f5', '#3d6fb8', '#b7d6fa'], MDA: ['#ef7a74', '#ffb3a8', '#d9524f', '#ffd3c9'], FIRE_RESCUE: ['#f6a13a', '#ffd06b', '#e57a2c', '#ffe3a1'], JUDEA_SAMARIA: ['#8fc58a', '#c6e3a3', '#4f9a6b', '#e2d79a'] }
const find = name => ['android/app/src/main/assets/objects/', ART].map(dir => dir + name + '.webp').find(existsSync)

for (const [id, { country }] of Object.entries(boards)) {
  // The north and the center fill the card. One region is lifted out of its place, like a loose piece.
  const box = { x: 192, y: 10, w: 160, h: 250 }, lifted = country.pieces.find(p => p.name === { POLICE: 'צפון', MDA: 'ירדן', FIRE_RESCUE: 'צפון', JUDEA_SAMARIA: 'ערבות הירדן' }[id])
  const path = p => 'M' + p.outline.map((v, i) => i % 2 ? v + ' ' : v + ',').join('') + 'Z'
  const map = country.pieces.map((p, i) => p === lifted
    ? `<path d="${path(p)}" fill="#fff" fill-opacity=".75" stroke="#54483f" stroke-width="2" stroke-dasharray="5 4"/>`
    : `<path d="${path(p)}" fill="${colors[id][i % 4]}" stroke="#4a3b35" stroke-width="2.4" stroke-linejoin="round"/>`).join('')
  const loose = `<g transform="translate(-92 6) rotate(-9 ${lifted.label[0]} ${lifted.label[1]})"><path d="${path(lifted)}" transform="translate(3 5)" fill="#0003"/><path d="${path(lifted)}" fill="${colors[id][1]}" stroke="#4a3b35" stroke-width="2.6" stroke-linejoin="round"/></g>`
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="384" height="384" viewBox="0 0 384 384"><defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset=".8" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient><mask id="m"><rect x="${box.x - 200}" y="0" width="400" height="${box.y + box.h}" fill="url(#g)"/></mask></defs><g transform="${country.lens ? 'translate(-150 0) scale(1.45)' : 'translate(-60 0) scale(1.35)'}"><g mask="url(#m)">${map}</g>${loose}</g></svg>`
  const car = await sharp(find(cars[id])).resize(200, 150, { fit: 'inside' }).toBuffer()
  const { height } = await sharp(car).metadata()
  const file = `${ART}logo_${id.toLowerCase()}_map.webp`
  await sharp(Buffer.from(svg)).composite([{ input: car, left: 8, top: 372 - height }]).webp({ quality: 88, alphaQuality: 92, effort: 6 }).toFile(file)
  console.log(file)
  // The study page shows where each region is.
  for (const [i, piece] of country.pieces.entries()) {
    const shapes = country.pieces.map(p => `<path d="${path(p)}" fill="${p === piece ? colors[id][2] : '#f3ead6'}" stroke="#6b5c52" stroke-width="${p === piece ? 2.4 : 1.4}" stroke-linejoin="round"/>`)
    const [mark] = shapes.splice(i, 1)
    const study = `<svg xmlns="http://www.w3.org/2000/svg" width="260" height="700" viewBox="${country.lens ? '178 4 178 480' : '62 4 248 484'}">${shapes.join('')}${mark}</svg>`
    await sharp(Buffer.from(study)).webp({ quality: 85, alphaQuality: 90, effort: 6 }).toFile(`android/app/src/main/assets/study/study_map_${id.toLowerCase()}_${i + 1}.webp`)
  }
}
