// Draws the scenes, the faces and the gragger of רעשן במגילה and ים יבשה. Run at the repo root with the
// Sharp install of ios/.build (see ios/setup.sh). Pass names to draw only these.
import { createRequire } from 'node:module'

const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const OUT = 'android/app/src/main/assets/objects/object_'
const INK = '#25414c', SKIN = '#f3c48d', GOLD = '#ffc53a', DEEP = '#c98a14'
const p = (d, fill, more = '') => `<path d="${d}" fill="${fill}" ${more}/>`
const s = (d, color, width, more = '') => `<path d="${d}" fill="none" stroke="${color}" stroke-width="${width}" stroke-linecap="round" stroke-linejoin="round" ${more}/>`
const c = (x, y, r, fill, more = '') => `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}" ${more}/>`
const e = (x, y, rx, ry, fill, more = '') => `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${fill}" ${more}/>`

const eyes = (y = 112) => [96, 144].map(x => c(x, y, 7, '#2b2018') + c(x + 2.4, y - 2.6, 2.4, '#fff')).join('') +
  [80, 160].map(x => c(x, y + 21, 10, '#ee8f72', 'opacity=".45"')).join('')
const robe = (main, trim) => p('M28 240Q30 184 86 176H154Q210 184 212 240Z', main) + p('M96 174L120 214L144 174L152 180L128 240H112L88 180Z', trim)
const head = c(74, 120, 11, SKIN) + c(166, 120, 11, SKIN) + e(120, 116, 47, 52, SKIN)
const crown = (y, w = 46) => p(`M${120 - w} ${y}L${120 - w - 6} ${y - 40}L${120 - w / 2} ${y - 18}L120 ${y - 50}L${120 + w / 2} ${y - 18}L${120 + w + 6} ${y - 40}L${120 + w} ${y}Z`, GOLD) +
  p(`M${120 - w} ${y - 12}H${120 + w}V${y + 3}H${120 - w}Z`, DEEP) + [[-w - 6, -42], [0, -52], [w + 6, -42]].map(([x, dy]) => c(120 + x, y + dy, 6, '#e2483d')).join('') +
  c(120, y - 5, 5, '#3c9fe0') + c(120 - w / 1.7, y - 5, 4, '#45b06a') + c(120 + w / 1.7, y - 5, 4, '#45b06a')
const smile = (y = 138) => s(`M106 ${y}Q120 ${y + 11} 134 ${y}`, '#8c3b2c', 4)

const plank = (x, y, w, h, fill, edge) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="7" fill="${fill}" stroke="${edge}" stroke-width="4"/>`
const wave = (x, w, y, h, n, side) => {
  let d = `M${x} ${y}`
  for (let i = 0; i < n; i++) d += `Q${x + side * w} ${y + (i + .25) * h / n} ${x} ${y + (i + .5) * h / n}T${x} ${y + (i + 1) * h / n}`
  return d
}

const art = {
  // A blessing of the king's robe: Mordechai in blue and white, Esther 8:15.
  purim_mordechai: [240, 240, robe('#3f79c9', '#ffffff') + head +
    p('M72 118Q70 190 120 200Q170 190 168 118Q160 142 142 140Q120 128 98 140Q80 142 72 118Z', '#8b8f96') +
    p('M100 143Q120 130 140 143Q120 152 100 143Z', '#777b83') + s('M110 150Q120 156 130 150', '#a4483a', 4) + eyes() +
    p('M66 92Q64 44 120 42Q176 44 174 92Q120 74 66 92Z', '#f7f3e6') + p('M64 96Q62 78 78 74Q120 60 162 74Q178 78 176 96Q120 78 64 96Z', '#3f79c9') + c(120, 74, 7, GOLD)],
  purim_esther: [240, 240, p('M58 126Q50 44 120 42Q190 44 182 126Q184 176 200 214H40Q56 176 58 126Z', '#7a4fb8') + robe('#9b6ad2', '#f4dcf7') +
    e(120, 118, 45, 50, SKIN) + p('M74 116Q72 66 120 64Q168 66 166 116Q158 84 120 82Q82 84 74 116Z', '#8d5fc8') + eyes(116) + smile(140) + crown(74, 40)],
  purim_ahasuerus: [240, 240, robe('#b93a3a', '#ffd76b') + head +
    p('M73 122Q72 176 120 186Q168 176 167 122Q158 140 142 138Q120 126 98 138Q82 140 73 122Z', '#5a3823') + s('M108 146Q120 154 132 146', '#f0a08c', 4) + eyes() +
    p('M72 98Q74 66 120 66Q166 66 168 98Q120 80 72 98Z', '#5a3823') + crown(78)],
  purim_haman: [240, 240, robe('#55606b', '#2e3740') + head + eyes(114) +
    s('M82 98L106 106', '#2b2018', 7) + s('M158 98L134 106', '#2b2018', 7) + p('M120 130Q96 124 78 142Q100 148 120 138Q140 148 162 142Q144 124 120 130Z', '#2b2018') +
    s('M106 156Q120 146 134 156', '#8c3b2c', 4) + p('M110 164H130L120 188Z', '#2b2018') +
    p('M44 92Q60 34 120 28Q180 34 196 92Q160 70 120 74Q80 70 44 92Z', '#2f2b45') + s('M50 88Q84 66 120 70Q156 66 190 88', '#e0a92e', 5) + c(120, 52, 9, '#e2483d')],
  // The handle ends at the bottom centre, where the hand holds it and the head turns.
  gragger: [300, 360, plank(137, 132, 26, 222, '#c5814a', '#7d4a23') + c(150, 330, 22, '#d99a5f', 'stroke="#7d4a23" stroke-width="4"') +
    plank(36, 58, 228, 78, '#e8a855', '#8a5426') + plank(52, 74, 150, 14, '#ffd58a', '#b9782f') + plank(52, 106, 150, 14, '#ffd58a', '#b9782f') +
    p('M222 58h42v78h-42Z', '#e2483d', 'stroke="#8f2a22" stroke-width="4"') +
    [0, 45, 90, 135].map(a => `<rect x="142" y="60" width="16" height="74" rx="5" fill="#8a5426" transform="rotate(${a} 150 97)"/>`).join('') + c(150, 97, 23, '#c5814a', 'stroke="#7d4a23" stroke-width="4"') + c(150, 97, 8, '#5f3617')],
  splash: [300, 200, p('M20 170Q50 60 66 128Q84 14 112 116Q150 -34 186 116Q216 14 236 128Q252 60 282 170Q150 214 20 170Z', '#bfe8fb') +
    p('M52 172Q72 108 92 150Q112 72 134 144Q150 46 170 144Q192 72 210 150Q230 108 250 172Q150 200 52 172Z', '#fff', 'opacity=".85"') +
    [[36, 64, 8], [88, 26, 7], [214, 30, 8], [262, 68, 7], [150, 12, 6]].map(([x, y, r]) => c(x, y, r, '#8fd3f4')).join('')],
  // Seen from above, with the sea in the west.
  shore: [1200, 800, '<rect width="1200" height="800" fill="#f8dfa4"/>' +
    [[720, 120], [860, 300], [980, 90], [1100, 240], [760, 520], [930, 620], [1120, 540], [1040, 720], [700, 720], [830, 760], [1010, 420]].map(([x, y], i) => e(x, y, 34, 7, '#eccb85', `transform="rotate(${i * 23 % 40 - 20} ${x} ${y})"`)).join('') +
    p(wave(652, 34, 0, 800, 3, 1) + 'H0V0Z', '#eac981') + p(wave(632, 34, 0, 800, 3, 1) + 'H0V0Z', '#ffffff') + p(wave(604, 34, 0, 800, 3, 1) + 'H0V0Z', '#7fd3ee') +
    p(wave(500, 40, 0, 800, 3, 1) + 'H0V0Z', '#4fb5e2') + p(wave(300, 46, 0, 800, 3, 1) + 'H0V0Z', '#2f97d0') +
    [[90, 110], [220, 260], [110, 430], [260, 590], [90, 710], [400, 150], [420, 420], [380, 690], [530, 280], [540, 600]].map(([x, y]) => s(`M${x - 34} ${y}q17 -15 34 0t34 0`, '#ffffff', 7, 'opacity=".6"')).join('') +
    [[1130, 90, '#ff8f6b'], [760, 640, '#fff4e0'], [1080, 640, '#ff8f6b'], [900, 180, '#fff4e0']].map(([x, y, f]) => p(`M${x} ${y - 20}L${x + 6} ${y - 6}L${x + 20} ${y - 5}L${x + 9} ${y + 4}L${x + 13} ${y + 18}L${x} ${y + 10}L${x - 13} ${y + 18}L${x - 9} ${y + 4}L${x - 20} ${y - 5}L${x - 6} ${y - 6}Z`, f, 'stroke="#d98a5c" stroke-width="3" stroke-linejoin="round"')).join('')],
  shul: [1200, 800, '<rect width="1200" height="800" fill="#fbeccb"/><rect y="620" width="1200" height="180" fill="#c98d58"/><rect y="612" width="1200" height="14" fill="#8a5426"/>' +
    [640, 690, 750].map(y => `<rect y="${y}" width="1200" height="4" fill="#b1763f"/>`).join('') +
    [40, 960].map(x => `<rect x="${x}" y="90" width="200" height="330" rx="100" fill="#8a5426"/><rect x="${x + 14}" y="104" width="172" height="302" rx="86" fill="#2c3f78"/>` +
      [[50, 90], [120, 140], [70, 220], [140, 60], [110, 280]].map(([a, b]) => c(x + a, 90 + b, 5, '#ffe9a3')).join('') + s(`M${x + 100} 104V406M${x + 14} 250H${x + 186}`, '#8a5426', 8)).join('') +
    c(118, 176, 30, '#fff1b8') + c(130, 168, 26, '#2c3f78') +
    [40, 960].map(x => `<rect x="${x - 10}" y="450" width="220" height="162" fill="#8a5426"/>` + [0, 1].map(r => Array.from({length: 9}, (_, i) =>
      `<rect x="${x + 2 + i * 22}" y="${460 + r * 76 + (i * 7) % 12}" width="19" height="${64 - (i * 7) % 12}" rx="2" fill="${['#b93a3a', '#2f6d62', '#3f5fa8', '#c98a14', '#6b4a9c'][(i + r * 2) % 5]}"/>`).join('')).join('')).join('') +
    [360, 840].map(x => s(`M${x} 0V120`, '#c98a14', 6) + c(x, 142, 30, '#fff3c4') + c(x, 142, 54, '#fff3c4', 'opacity=".4"')).join('')],
}

const only = process.argv.slice(2)
for (const [name, [w, h, body]] of Object.entries(art)) {
  if (only.length && !only.includes(name)) continue
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${w * 2}" height="${h * 2}" viewBox="0 0 ${w} ${h}">${body}</svg>`
  await sharp(Buffer.from(svg)).resize(w).webp({quality: 88, alphaQuality: 95}).toFile(`${OUT}${name}.webp`)
}
