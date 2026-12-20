// Original static portrait miniatures. See guides/portraits.md for visual references.
// Run from the repository root after installing the Sharp used by ios/tools/resources.py.
import { createRequire } from 'node:module'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
const sharp = createRequire(import.meta.url)('../ios/.build/node_modules/sharp')
const assets = 'android/app/src/main/assets/'
const logos = 'android/app/src/main/res/drawable-nodpi/'
mkdirSync(assets + 'portraits', {recursive:true})

// Silhouette, facial proportions, dress and trims follow the indicated portraits.
// A separate entry is required for each identifiable person, independent of year.
const portraits = {
  panigel: { name:'רפאל מאיר פאניז׳ל', hat:'wrap', robe:'stripe', beard:'wave', hair:'white',
    eyes:'deep', turn:-12, tilt:2, width:.92, chin:180, brow:'#675146', smile:1, skin:'olive', nose:1.1 },
  elyashar: { name:'יעקב שאול אלישר', hat:'whiteCap', robe:'sash', beard:'split', hair:'white',
    eyes:'deep', turn:-9, tilt:5, width:.91, chin:190, brow:'#856c57', smile:0, skin:'brown', nose:1.15 },
  em_panigel: { name:'אליהו משה פאניז׳ל', hat:'fold', robe:'silver', beard:'fork', hair:'pearl',
    eyes:'open', turn:-1, tilt:-3, width:.94, chin:179, brow:'#403332', smile:2, skin:'warm', stache:'#6e6156' },
  hm_elyashar: { name:'חיים משה אלישר', hat:'fez', robe:'plain', beard:'square', hair:'smoke',
    eyes:'deep', turn:-5, tilt:-2, width:1.03, chin:153, brow:'#3c3230', smile:0, skin:'brown' },
  meir: { name:'יעקב מאיר', hat:'cream', robe:'medals', beard:'wave', hair:'white',
    eyes:'soft', turn:-6, tilt:-2, width:1, chin:172, brow:'#4a3731', smile:5, skin:'warm', stache:'#958b7d' },
  kook: { name:'אברהם יצחק הכהן קוק', hat:'fur', robe:'plain', beard:'flow', hair:'smoke',
    eyes:'deep', turn:-9, tilt:-3, width:.94, chin:172, brow:'#302521', smile:1, skin:'warm', stache:'#362d2c', nose:1.1 },
  herzog: { name:'יצחק אייזיק הלוי הרצוג', hat:'kippah', robe:'plain', beard:'full', hair:'white',
    eyes:'open', turn:2, tilt:1, width:1.06, chin:181, brow:'#705749', smile:2, skin:'fair', glasses:'round' },
  uziel: { name:'בן ציון מאיר חי עוזיאל', hat:'wine', robe:'plain', beard:'fork', hair:'grey',
    eyes:'open', turn:10, tilt:2, width:.96, chin:177, brow:'#453530', smile:1, skin:'olive', glasses:'round', nose:1.12 },
  nissim: { name:'יצחק נסים', hat:'broad', robe:'plain', beard:'square', hair:'pearl',
    eyes:'deep', turn:7, tilt:3, width:1, chin:151, brow:'#554035', smile:0, skin:'olive', glasses:'brow' },
  unterman: { name:'איסר יהודה אונטרמן', hat:'top', robe:'plain', beard:'flow', hair:'pearl',
    eyes:'deep', turn:-10, tilt:1, width:.92, chin:176, brow:'#4c3933', smile:1, skin:'fair', glasses:'brow', nose:1.18 },
  ovadia: { name:'עובדיה יוסף', hat:'arc', robe:'gold', beard:'split', hair:'pearl',
    eyes:'deep', turn:4, tilt:2, width:.94, chin:156, brow:'#6a524c', smile:4, skin:'warm', glasses:'wine', nose:1.08 },
  goren: { name:'שלמה גורן', hat:'flat', robe:'plain', beard:'flow', hair:'white',
    eyes:'open', turn:12, tilt:-4, width:.97, chin:181, brow:'#7f6753', smile:1, skin:'fair', glasses:'aviator' },
  eliyahu: { name:'מרדכי אליהו', hat:'blue', robe:'silver', beard:'square', hair:'white',
    eyes:'soft', turn:9, tilt:-3, width:.99, chin:166, brow:'#896346', smile:7, skin:'olive', glasses:'half', nose:1.1 },
  shapira: { name:'אברהם שפירא', hat:'round', robe:'plain', beard:'full', hair:'cream',
    eyes:'deep', turn:-11, tilt:2, width:1, chin:153, brow:'#94765c', smile:5, skin:'fair', glasses:'thin' },
  bakshi: { name:'אליהו בקשי דורון', hat:'band', robe:'silver', beard:'flow', hair:'grey',
    eyes:'deep', turn:-3, tilt:-2, width:1.08, chin:171, brow:'#60473a', smile:2, skin:'brown', glasses:'metal', nose:1.13 },
  lau: { name:'ישראל מאיר לאו', hat:'high', robe:'tie', beard:'full', hair:'white',
    eyes:'soft', turn:0, tilt:1, width:1.03, chin:150, brow:'#755342', smile:11, skin:'fair', glasses:'half' },
  amar: { name:'שלמה משה עמאר', hat:'double', robe:'silver', beard:'wave', hair:'white',
    eyes:'open', turn:8, tilt:-4, width:.94, chin:176, brow:'#594039', smile:5, skin:'warm', glasses:'thin' },
  metzger: { name:'יונה מצגר', hat:'fedora', robe:'cream', beard:'flow', hair:'white',
    eyes:'soft', turn:10, tilt:-4, width:.95, chin:167, brow:'#342729', smile:7, skin:'fair', stache:'#56403d' },
  y_yosef: { name:'יצחק יוסף', hat:'band', robe:'silver', beard:'full', hair:'pearl',
    eyes:'deep', turn:-6, tilt:4, width:1.07, chin:156, brow:'#594b47', smile:1, skin:'warm', glasses:'metal',
    stache:'#8a827d', nose:1.09 },
  d_lau: { name:'דוד לאו', hat:'slim', robe:'brown', beard:'trim', hair:'smoke',
    eyes:'soft', turn:5, tilt:-3, width:.98, chin:140, brow:'#4a3027', smile:10, skin:'warm', glasses:'thin' },
  d_yosef: { name:'דוד יוסף', hat:'tall', robe:'gold', beard:'wave', hair:'white',
    eyes:'open', turn:1, tilt:0, width:1.01, chin:174, brow:'#78564a', smile:3, skin:'warm', glasses:'thin' },
  ber: { name:'קלמן מאיר בר', hat:'wide', robe:'tie', beard:'trim', hair:'white',
    eyes:'soft', turn:4, tilt:0, width:1.04, chin:145, brow:'#937b68', smile:1, skin:'fair', glasses:'metal' }
}

const paints = {
  fair:['#ffe4bc','#f4bb95','#c8846d'], warm:['#ffdeb2','#efac79','#b56747'],
  olive:['#ffd498','#db9569','#a55a3b'], brown:['#f8c491','#ce8057','#8c4733'],
  white:['#fffef8','#fff9ec','#bcc5ca'], cream:['#fffcd9','#fff3cf','#c1ab88'],
  pearl:['#fff9ec','#ece8de','#9ba2aa'], grey:['#e3ded0','#b0b2b1','#747782'],
  smoke:['#9a8b7f','#63524e','#342d30'], fur:['#59473d','#362d2a','#1c1b21'],
  black:['#474959','#222330','#0e101c'], velvet:['#294775','#15294f','#090f2b'],
  royal:['#4c83bb','#275490','#092448'], burgundy:['#8e443a','#622531','#381824'],
  gold:['#fff5ac','#ffd269','#ce7924'], silver:['#fffdf3','#d4d9db','#94acbf'],
  lens:['#bc5a55','#783034','#341d29'],
  goldLeaf:['#fffcca','#ffc148','#be6516'], aqua:['#78edcf','#15af9a','#0c756e']
}
const defs = Object.entries(paints).map(([key,[a,b,c]]) =>
  `<linearGradient id="${key}" x2="33%" y2="100%"><stop stop-color="${a}"/><stop offset=".54" stop-color="${b}"/><stop offset="1" stop-color="${c}"/></linearGradient>`).join('')
const paint = c => paints[c] ? 'url(#' + c + ')' : c
const ink = '#181829'
const path = (d, fill='none', stroke='none', w=1) =>
  `<path d="${d}" fill="${paint(fill)}" stroke="${paint(stroke)}" stroke-width="${w}"/>`
const line = (d, color, w) => path(d,'none',color,w)
const oval = (x,y,a,b,c,s='none',w=1) =>
  `<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${paint(c)}" stroke="${paint(s)}" stroke-width="${w}"/>`
const group = (x,s) => '<g transform="' + x + '">' + s + '</g>'
const both = s => s + group('translate(200 0) scale(-1 1)',s)
const many = (n,make) => Array.from({length:n},(_,i)=>make(i)).join('')

function coat(style) {
  const embroidery = style === 'silver' || style === 'gold'
  const seam = 'M61 117 Q87 149 99 194 L48 160 L62 150 L40 134'
  const dress = path('M4 189 Q6 151 25 140 L73 115 H127 L175 140 Q194 151 196 189 Q96 204 4 189Z',
    embroidery ? 'velvet' : 'black',ink,3)
  if (embroidery) {
    const fern = line('M42 137 Q80 145 92 191',style,3) +
      many(7,i=>group(`translate(${47+i*7} ${138+i*4+i*i*.8}) rotate(${-29+i*7})`,
        path('M0 2 Q-4 -6 -19 -4 Q-16 2 0 2 M0 2 Q-6 -8 0 -15 Q7 -5 0 2',style)))
    return dress + both(fern + group('translate(-9 46) scale(.84 .74)',fern) + line('M59 127 Q91 144 98 195',style,3))
  }
  if (style === 'medals') {
    const star = path('M0 -16 L4 -9 L12 -12 L9 -4 L16 0 L9 4 L12 12 L4 9 L0 16 L-4 9 L-12 12 L-9 4 L-16 0 L-9 -4 L-12 -12 L-4 -9Z','silver',ink,.7) + oval(0,0,6,6,'burgundy','goldLeaf',3)
    return dress + path('M34 136 L62 122 L145 194 L96 196Z','cream','#ac8861',2) +
      group('translate(145 159)',star) + group('translate(166 169) scale(.8)',star)
  }
  if (style === 'sash') return dress + path('M131 121 L166 135 L113 195 L69 195Z','silver') +
    many(4,i=>group(`translate(${148-i*13} ${139+i*15}) rotate(46)`,
      path('M0 -3 Q5 -8 11 -3 Q4 1 0 -3 Q-5 4 -11 -3 Q-6 -8 0 -3Z','black')))
  if (style === 'stripe') return dress + path('M63 128 L136 128 L144 195 H60Z','cream') +
    many(6,i=>line(`M${65+i*14} 140 L${64+i*14} 193`,'#6c5c50',3))
  if (style === 'plain') return dress + both(line(seam,'#14121c',3))
  const tie = ({cream:'cream',brown:'fur',tie:'black'})[style]
  return dress + path('M66 121 H134 L100 195Z','white') +
    path('M88 145 H112 L105 157 L113 181 L100 195 L87 181 L95 157Z',tie) +
    line('M94 169 L105 162 M93 182 L109 172 M99 188 L109 182',style === 'cream'?'#be9e7e':'#aeadae',2) +
    both(line(seam,ink,3))
}

// Straight, rolled and oblique brims have separate crowns and ribbons.
function hat(style) {
  const brims = {
    high:[78,38,53,7], wide:[88,41,54,8], slim:[72,35,53,12],
    flat:[80,44,52,18], round:[79,43,54,10], fedora:[80,43,53,11], top:[66,38,57,4]
  }
  if (brims[style]) {
    const [half,r,y,t] = brims[style]
    const crown = style === 'top'
      ? 'M54 59 L50 14 Q56 3 100 3 Q144 3 150 14 L146 59Z'
      : `M${100-r} ${y} Q${97-r} ${t} 100 ${t} Q${103+r} ${t} ${100+r} ${y}Z`
    const ribbon = `M${100-r} ${y-13} Q100 ${y-8} ${100+r} ${y-13} v13 h${-r*2}Z`
    const swept = style === 'round' || style === 'fedora'
    const brim = `M${100-half} ${y+2} C${87-half} ${swept?y-22:y-13} ${113+half} ${y-14} ${100+half} ${y+2}
      Q${99+half} ${y+12} 145 77 Q136 56 100 58 Q64 56 55 77 Q${101-half} ${y+12} ${100-half} ${y+2}Z`
    return path(crown,'black',ink,3) + path(ribbon,'#12131c') +
      path(brim,'black',ink,2) + line(`M${104-half} ${y+2} Q100 ${y-8} ${96+half} ${y+1}`,'#50505f',2)
  }
  if (style === 'kippah') return path('M62 36 Q68 6 100 6 Q132 6 138 36 Q100 15 62 36Z','black',ink,3)
  if (style === 'fez') return path('M55 68 L54 31 C54 3 146 3 146 31 L145 68 Q100 39 55 68Z','fur',ink,3) +
    line('M62 27 Q98 11 134 24','#70605b',3)
  if (style === 'fur') return path('M49 79 Q39 66 43 51 Q35 36 44 22 Q51 9 77 9 Q105 0 130 9 Q152 8 158 24 Q165 30 160 41 Q166 63 149 73 Q105 33 49 79Z','fur',ink,3) +
    many(34,i=>line(`M${44+3.2*i} ${26-i%5*2} q${4+i%3} 6 ${i%4} 13 t-1 ${8+i%4*2}`,i%2?'#57483e':'#251d1f',1.8))
  if (style === 'whiteCap') return path('M44 73 Q41 11 61 11 Q108 2 150 21 L155 72 Q95 36 44 73Z','white',ink,3) +
    path('M44 56 Q86 18 155 60 L153 76 Q95 36 44 75Z','black')
  if (['wrap','cream','fold'].includes(style)) {
    const wrap = path('M47 72 C17 45 47 7 92 8 C130 0 188 36 153 73 Q115 45 47 72Z','cream','#736056',2.5)
    const lining = path('M47 62 Q86 30 153 65 L150 72 Q101 44 51 74Z','black')
    const fold = path('M42 61 Q67 11 140 21 Q99 13 84 30 Q112 23 156 62 Q104 31 42 61Z','white','#af9169',2)
    if (style === 'fold') return wrap + fold + line('M49 66 Q67 9 115 20 Q142 31 147 62','#967d64',3) + lining
    if (style === 'cream') return wrap + line('M47 59 Q73 15 132 32 M83 33 Q113 26 129 49 M46 46 Q71 7 127 15','#c2a77a',3) + lining
    return wrap + fold + lining + many(11,i=>oval(53+i*9.5,53+((i-5)**2)*.52,2.8,2.8,'gold'))
  }
  const color = ({blue:'royal', wine:'burgundy', broad:'black'})[style] ?? 'velvet'
  const bowl = {
    tall:'M47 75 Q21 40 48 18 C81 -4 156 3 159 39 Q161 63 149 76 Q100 41 47 75Z',
    arc:'M44 64 Q25 41 42 21 C77 19 130 18 149 22 Q173 34 154 65 Q101 59 44 64Z',
    broad:'M47 74 Q26 41 39 25 Q49 9 99 11 C142 9 191 29 148 73 Q103 41 47 74Z',
    band:'M45 74 C-8 1 198 -19 151 75 Q98 38 45 74Z',
    wine:'M47 72 Q12 14 90 9 Q174 2 150 71 Q105 39 47 72Z',
    double:'M46 73 Q30 22 83 12 Q152 -8 157 44 L151 81 Q109 40 46 73Z',
    blue:'M47 74 C22 5 152 -24 157 42 L151 71 Q109 42 47 74Z'
  }[style]
  const edge = {
    tall:'M42 63 Q54 27 79 10', arc:'M39 26 Q56 83 106 22', broad:'M41 57 Q32 34 48 20',
    band:'M44 68 Q40 35 70 14', wine:'M40 48 Q70 41 113 10',
    double:'M47 63 L79 16 M53 69 L85 14', blue:'M45 67 Q44 51 60 21'
  }[style]
  const lower = style==='arc' ? 'M44 64 Q101 59 154 65' : 'M48 72 Q98 41 150 72'
  return path(bowl,color,ink,3) + line(edge,'#fff8e6',style === 'arc'?5:3.5) +
    line(lower,style === 'wine'?'#431927':'#080f20',6)
}

function beard({beard:cut, hair, chin, turn, hat}) {
  // Each contour continues from the sideburns, so the whole beard shades as one.
  const tails = {
    wave:'C47 142 62 146 58 151 Q72 156 76 162 L88 159 Q97 169 110 166 Q127 164 128 158 Q148 155 141 149 Q151 140 145 119',
    flow:'Q61 146 79 154 Q89 157 96 166 L99 162 Q107 170 119 169 L113 164 Q138 162 139 150 Q149 149 145 119',
    fork:'Q55 155 83 167 Q98 158 100 143 Q105 157 117 167 Q144 159 145 119',
    split:'C51 147 67 160 83 167 L100 156 Q107 164 116 167 Q148 158 145 119',
    full:'Q45 144 66 147 Q64 161 83 160 Q103 174 120 162 Q139 163 137 152 Q155 148 145 119',
    square:'L59 150 Q61 161 79 162 L118 163 Q138 161 141 154 L145 119',
    trim:'Q66 166 100 166 Q134 166 145 119'
  }
  // Stretch just the lower contour to preserve the position of the smile.
  const stretch = d => d.replace(/(\d+) (\d+)/g, (_,x,y) => x+' '+(119+(y-119)*(chin-119)/47))
  const dark = hair === 'smoke'
  const stroke = dark ? '#281e20' : '#786b62'
  const tone = dark?'#a59b92':'#fffefa'
  const outline = path('M55 119 '+stretch(tails[cut])+' Q149 98 144 87 Q142 106 120 111 Q100 109 80 111 Q58 106 56 87 Q51 98 55 119Z',hair,stroke,1.6)
  const strand = both(
    path(stretch('M57 119 Q62 145 79 151 Q70 142 74 139 Q62 132 57 119Z'),paints[hair][2]) +
    path(stretch('M67 119 Q76 128 74 134 Q83 139 84 146 Q78 136 77 130 Q74 120 67 119Z'),paints[hair][0]) +
    line(stretch('M82 123 Q78 132 86 137 M62 130 Q73 135 73 142 M89 143 Q89 148 85 152'),tone,2))
  const whiteCenter = hat === 'fur'
    ? path('M79 119 Q98 124 117 122 Q124 125 127 150 L115 140 Q123 149 119 158 L107 145 L104 160 Q95 153 95 143 L85 156 L89 138 L76 146Z','grey') +
      line('M95 126 Q87 133 90 144 M106 122 Q98 131 109 142 M100 127 Q97 139 102 148','#e0dad2',2)
    : ''
  const sideLocks = hat === 'whiteCap'
    ? both(path('M52 81 C47 86 29 112 45 137 Q49 147 46 152 Q66 138 56 113 Q52 98 52 81Z',hair,stroke,1.8))
    : ''
  return group(`translate(${turn*.34} 0)`, sideLocks + outline + strand + whiteCenter)
}

function spectacles(style) {
  if (!style) return ''
  const [color,w,depth,r,off] = {
    round:['#402e2a',2.7,25,13,0], thin:['#846137',2,21,10,1],
    half:['#826139',2.1,18,5,1], metal:['#78685b',2.3,19,6,1],
    brow:['#261f20',3.3,21,4,0], aviator:['#91612b',2,23,8,1],
    wine:['#532326',2.5,22,5,2]
  }[style]
  const shade = style === 'wine'
  const width = style === 'round' ? 25 : style === 'wine' ? 30 : 33
  const x = 96-width
  const y = 83-depth/2+off
  const lens = `<rect x="${x}" y="${y}" width="${width}" height="${depth}" rx="${r}" stroke="${color}" stroke-width="${w}" fill="${shade?'url(#lens)':'#d7f8ff'}" fill-opacity="${shade?1:.14}"/>`
  const thick = (style === 'brow' || shade) ? line('M61 74 Q77 70 96 74',color,4) : ''
  return line('M96 83 Q100 80 104 83',color,w) + both(
    line(`M50 76 L${x} 81`,color,w) + lens + thick +
    line(`M${x+4} ${y+7} L${x+11} ${y+3}`,shade?'#e49b87':'white',2))
}

function face(p) {
  const {skin, hair, turn, smile, nose=1, brow} = p
  const outline = '#753f30'
  const ear = oval(52,90,9,15,skin,outline,2) + line('M49 88 Q54 80 57 92',outline,1.8)
  const dome = path('M52 74 Q53 19 100 19 Q147 19 148 74 L145 103 Q139 134 100 140 Q56 128 52 92Z',skin,outline,2)
  const locks = both(path('M54 61 Q61 62 59 72 L61 97 L53 91 Q49 80 54 61Z',hair,'#776860',1.7))
  const wrinkles = line('M83 57 Q100 54 117 57 M85 63 Q98 61 114 63',paints[skin][2],1.5)
  const arch = p.hat==='fur' || p.hat==='fedora' ? 73 : smile > 5 ? 67 : 70
  const [height,weight,curve] = ({
    deep:[.83,5.4,68], open:[1.15,3.9,62], soft:[.84,3.4,64]
  })[p.eyes]
  const socket = group(`translate(0 82) scale(1 ${height}) translate(0 -82)`,
    path('M68 83 Q77 73 89 82 Q82 90 68 83Z','#fff5e6') +
    oval(79,82,4.7,4.8,'#352427') + oval(78,81,1.65,1.65,'#fff8ec') +
    line('M68 83 Q77 75 89 82','#5c392c',2.1))
  const eye = socket + line(`M65 73 Q75 ${curve} 91 ${arch}`,brow,weight) +
    line('M68 88 Q80 94 87 89',paints[skin][2],1.8) +
    (p.eyes==='deep'?line('M93 72 L92 81 M67 95 Q73 93 83 96',paints[skin][2],1.7):'')
  const bridge = group(`translate(100 84) scale(${nose}) rotate(${turn*.8})`,
    path('M2 0 Q3 7 8 13 Q11 17 7 18 Q3 21 -6 17',skin,'#a25a3d',2) +
    path('M0 2 L-6 12 Q-5 16 -1 15Z','#ffe9c3') +
    line('M-9 13 Q-12 17 -8 18',paints[skin][2],1.6))
  const face = group(`translate(${turn*.80} 0)`,wrinkles + both(eye) + bridge + spectacles(p.glasses))
  const mouth = smile >= 6
    ? path(`M80 110 Q100 114 120 110 Q100 ${126+smile} 80 110Z`,'#79352f') +
      path('M85 112 Q100 114 115 112 Q100 124 85 112Z','#fffef2')
    : path(`M81 ${114-smile*.35} Q100 120 119 ${114-smile*.35} Q100 ${124+smile*.8} 81 ${114-smile*.35}Z`,'#773837')
  const stache = group(`translate(0 ${smile>=6?-2:0})`,both(path('M101 104 Q84 100 77 111 Q74 114 69 113 Q73 120 84 114 Q90 110 101 111Z',
      p.stache ?? hair,paints[hair][2],1.2)))
  return both(ear) + dome + locks + face + beard(p) + group(`translate(${turn*.70} 0)`,mouth + stache)
}

function portrait(key) {
  const p = portraits[key]
  const angle = ({round:9, flat:-7, fedora:-3, top:2})[p.hat] ?? 0
  return coat(p.robe) + group(`rotate(${p.tilt} 100 105) translate(100 0) scale(${p.width} 1) translate(-100 0)`,
    face(p) + group(`rotate(${angle} 100 55)`,hat(p.hat)))
}

async function write(file, body, size) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="800" height="800" viewBox="0 0 200 200">
    <defs>${defs}</defs><g stroke-linejoin="round" stroke-linecap="round">${body}</g></svg>`
  await sharp(Buffer.from(svg)).resize(size).webp({quality:94, alphaQuality:100}).toFile(file + '.webp')
}

const roster = new Set(['first_zion','chief_rabbis'].flatMap(file =>
  readFileSync(assets + file + '.tsv','utf8').trim().split(/\r?\n/).flatMap(row=>
    row.replaceAll('|','').split('\t').filter((_,i)=>i===2 || i===4))))
const index = new Map()
for (const [key,{name}] of Object.entries(portraits)) {
  const title = 'הרב ' + name
  if (!roster.has(title) || index.has(title)) throw Error('Check the name ' + title)
  const stem = 'rabbi_' + key
  index.set(title,stem)
  await write(assets + 'portraits/' + stem, portrait(key), 192)
}
writeFileSync(assets + 'rabbi_portraits.tsv', [...index].map(row=>row.join('\t')).join('\n')+'\n')

const star = path('M0 -14 Q2 -2 12 0 Q2 2 0 14 Q-2 2 -12 0 Q-2 -2 0 -14Z','goldLeaf','#db8e23',.9)
const medallion = oval(100,94,90,89,'goldLeaf','#ba6325',2) +
  oval(100,94,83,82,'aqua','#fff1a9',2) +
  line('M23 84 Q34 19 98 19','#c2ffed',3)
const base = oval(100,184,88,11,'#e3c99e')
const first = base + medallion +
  group('translate(7 8) scale(.93)',portrait('em_panigel')) +
  group('translate(31 46)',star) + group('translate(166 28) scale(1.3)',star) +
  group('translate(181 53) scale(.64)',star)
await write(logos + 'logo_first_zion',first,384)

const volume = both(path('M100 190 Q57 176 12 181 L6 138 Q55 131 100 154Z','aqua','#16444d',3) +
  path('M100 184 Q51 166 19 175 L13 125 Q52 114 100 144Z','cream','#ae652a',2) +
  path('M100 177 Q58 158 22 166 L15 118 Q56 112 100 140Z','white','#cd8830',2) +
  line('M30 134 Q52 130 85 143 M33 148 Q52 145 74 152','#cf995d',3))
const pair = base + group('translate(7 6) scale(.92)',medallion) +
  group('translate(-8 26) scale(.63)',portrait('kook')) +
  group('translate(81 19) scale(.63)',portrait('meir')) + volume +
  path('M95 141 L106 141 L106 196 L100 191 L94 196Z','burgundy') + group('translate(98 21)',star)
await write(logos + 'logo_chief_rabbis',pair,384)
