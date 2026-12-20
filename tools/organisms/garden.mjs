// Original plant, mushroom and amphibian miniatures. Each fragment stands alone.
const leaf = '#155843', bark = '#684021', ink = '#163d3a'
const path = (d, fill, stroke = 'none', width = 2.5) =>
  `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${width}"/>`
const line = (d, color, width) => path(d, 'none', color, width)
const oval = (x, y, rx, ry, color, border = 'none', width = 2) =>
  `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${color}" stroke="${border}" stroke-width="${width}"/>`
const dots = (color, points) => points.map(([x, y, r, h = r]) => oval(x, y, r, h, color)).join('')
const repeat = (n, draw) => Array.from({ length: n }, (_, i) => draw(i)).join('')
const group = (transform, art) => `<g transform="${transform}">${art}</g>`
const mirror = art => art + group('translate(120 0) scale(-1 1)', art)
const tint = name => `url(#${name})`
const sprite = (colors, art) => {
  const gradients = Object.entries(colors).map(([id, stops]) =>
    `<linearGradient id="${id}" x1="25%" x2="65%" y2="100%">` +
      stops.map((c, i) => `<stop offset="${i / (stops.length - 1)}" stop-color="#${c}"/>`).join('') +
    '</linearGradient>').join('')
  return `<defs>${gradients}</defs><g stroke-linejoin="round" stroke-linecap="round">${art}</g>`
}

const greens = ['bfeb4c', '60b83d', '24824c']
const stem = line('M60 36V92', leaf, 9) + line('M59 36V92', '#84ca3c', 4)
const trunk = ['f8c771', 'c37939', '884523']
const cone = path('M0 1C-18 8-5 21 0 23C5 21 18 8 0 1Z', tint('wood'), bark, 2) +
  line('M-7 8L-3 10L0 7L3 10L7 8M-5 14L0 17L5 14', bark, 1.8)
const pine = sprite({ wood: trunk, needles: ['84d369', '33975c', '11624e'] },
  path('M55 42H65L68 94H52Z', tint('wood'), bark) +
  line('M58 83L57 91', '#814420', 2) +
  repeat(3, i => group(`translate(60 ${38 - i * 17}) scale(${1 - i * .19} 1)`,
    path('M0 1Q-14 24-44 34L-34 36L-39 40Q-17 44 0 39Q17 44 39 40L34 36L44 34Q14 24 0 1Z', tint('needles'), leaf) +
    line('M-20 32L-12 26M-8 33L-3 27M15 34L9 28', '#8ad87e', 3))) +
  line('M59 15L52 27', '#d4f489', 3) +
  group('translate(85 60) rotate(-35) scale(.86)', cone) +
  group('translate(84 60) rotate(12)', cone))

const sunflower = sprite({ tip: ['fffb77', 'ffbe16', 'ee7716'], seeds: ['a45122', '512116'], green: greens },
  stem +
  path('M58 87Q27 87 14 65Q44 59 58 87ZM63 79Q69 56 106 58Q97 82 63 79Z', tint('green'), leaf) +
  line('M34 72L58 87M63 79L89 65', '#347d39', 2) +
  repeat(14, i => group(`rotate(${i * 360 / 14} 60 38)`,
    path('M60 24Q45 14 60 4Q75 14 60 24Z', tint('tip'), '#b76412', 2))) +
  oval(60,38,19,19,tint('seeds'),'#77381b',3) +
  repeat(10, i => group(`rotate(${i * 36} 60 38)`, oval(60,25,1.7,2,'#ecaa42'))) +
  dots('#d68532', [[55,34,2],[64,33,2],[60,39,2],[54,42,2],[65,43,2]]))

const ear = line('M60 95V12', '#945119', 6) + line('M60 95V12', '#ffd45a', 2.5) +
  mirror(
    line('M48 38L44 14M48 48L43 26M49 58L43 39M48 29L47 7', '#ab621d', 2.2) +
    repeat(4, i => group(`translate(0 ${i * 11})`,
      path('M60 34Q43 32 47 17Q61 18 60 34Z', tint('grain'), '#975419', 2.2) +
      line('M50 22L53 25', '#fff3a1', 2.2)))) +
  path('M60 25Q49 15 60 5Q71 15 60 25Z', tint('grain'), '#945119', 2.2)
const wheat = sprite({ grain: ['fff596', 'ffcf3d', 'e78312'] },
  mirror(group('rotate(-31 60 94) translate(10 22) scale(.83 .76)', ear)) + ear)

const tulip = sprite({ green: greens, petal: ['ff9882', 'ff405c', 'c60e48'] },
  stem +
  path('M59 94Q23 92 18 46Q48 53 59 94ZM61 93Q62 54 103 38Q101 89 61 93Z', tint('green'), leaf) +
  line('M31 63L53 88M91 56L69 86', '#c8e654', 2.5) +
  path('M38 42Q37 15 60 4Q84 14 83 44Z', '#cf1044', '#901838') +
  path('M60 53Q28 51 31 9Q50 12 69 37L75 45Z', tint('petal'), '#901838') +
  path('M48 52Q60 22 90 8Q92 65 48 52Z', tint('petal'), '#901838') +
  line('M37 18Q37 36 44 40M81 20L73 27', '#ffb4ab', 3))

const frond = path('M59 33Q20 11 6 50L19 42L17 48L31 40L28 46L43 38L40 43Z', tint('leaf'), leaf, 2.3)
const palm = sprite({ wood: trunk, leaf: greens },
  path('M55 33Q60 64 48 94H67Q74 62 64 32Z', tint('wood'), bark) +
  line('M55 76L61 81L68 77M57 62L62 67L68 63M58 50L63 54L66 50', bark, 2.2) +
  mirror(group('rotate(33 60 33) translate(7 4) scale(.88)', frond) + frond +
    group('rotate(-32 60 33) translate(12 7) scale(.8)', frond)) +
  mirror(repeat(5, i => oval(49 + i % 2 * 6,39 + i * 3,3.5,4.2,i % 2 ? '#ca541b' : '#ef9b28',bark,1.5))))

const pad = path('M0 23C-22 22-27-23-2-23C24-23 20 20 0 23Z', tint('cactus'), leaf) +
  line('M-12 -6Q-12 -13-6 -15', '#bce77f', 3) +
  repeat(5, i => group('translate(' + [[0,-12],[-8,0],[7,-2],[0,8],[2,16]][i].join(' ') + ')',
    line('M-2-1L0 1L2-2', '#fff0a1', 2)))
const fruit = path('M0 0Q-11-3-6-15L-2-13L2-17L5-13Q10-2 0 0Z', '#f45353', '#98342d', 2.2)
const pricklyPear = sprite({ cactus: ['94dc6d','469c56','187058'] },
  group('translate(59 65) scale(1.33)', pad) +
  group('translate(58 32) scale(.9)', pad) +
  group('translate(29 50) rotate(-30)', pad + group('translate(0 -21)', fruit)) +
  group('translate(89 49) rotate(26)', pad + group('translate(-7 -21) rotate(-11)',fruit) +
    group('translate(6 -21) rotate(12)',fruit)))

const cream = ['fff7dc','f4ddae','d59758']
const button = sprite({ white: ['fffefa','fff4df','d5ae8e'], stalk: cream },
  path('M44 49L76 49Q75 67 81 84Q60 98 39 84Q45 64 44 49Z', tint('stalk'), bark) +
  line('M49 65L47 81M68 67L71 80','#d0a483',2) +
  path('M18 49C18-3 102-3 102 48Q102 72 60 62Q19 72 18 49Z', tint('white'), bark, 3) +
  line('M30 42Q33 26 52 21','#fff',5) +
  dots('#ceaa88', [[77,47,2],[84,43,1.7],[80,53,1.5],[41,51,1.7]]))

// The lower surface of a Suillus cap has tubes ending in pores.
const bolete = sprite({ ochre: ['ffca67','d57325','8c421b'], stalk: cream, sponge: ['ffea68','dda330'] },
  path('M10 45C22 0 98-8 110 45Z', tint('ochre'), bark) +
  line('M27 30Q37 19 51 18','#ffe4a0',4) +
  oval(60,47,50,13,tint('sponge'),bark,2.5) +
  mirror(repeat(4, i => oval(21+i*7,46 - i,1.6,1.4,'#a75f19')) +
    repeat(3, i => oval(29+i*7,51 + i,1.5,1.4,'#a75f19'))) +
  path('M48 50Q60 44 72 49L77 88Q59 99 43 88Z',tint('stalk'),bark) +
  dots('#aa6325', [[53,53,1.5],[66,56,1.6],[62,62,1.5],[54,60,1.6],[70,68,1.4],[57,69,1.4]]))

const shiitake = sprite({ brown: ['bd7441','7f4226','522919'], gill: cream, stalk: ['ffe2ac','c9955f'] },
  group('rotate(-11 60 46)',
    path('M9 43C11 5 98-6 111 43Z',tint('brown'),'#47271b') +
    path('M26 36L45 23L38 15L51 21L61 15L57 23L72 32L53 26Z M73 17L78 25L94 32L83 23L87 19L80 21Z','#ffe8c4') +
    oval(60,44,51,15,tint('gill'),bark,2.7) +
    mirror(repeat(6, i => line(`M57 45L${15 + 6*i} ${44 + i*2.4}M57 44L${20 + 6*i} ${37 - i}`, '#bc874d', 1.8))) +
    path('M50 45Q59 40 69 45Q62 65 74 88Q65 97 52 92Q47 73 50 45Z',tint('stalk'),bark) +
    line('M56 58Q54 76 58 84','#fbeac8',2.6)))

const eye = (x, y, size = 1) => group(`translate(${x} ${y}) scale(${size})`,
  oval(0,0,10,10,'#ffc23d',ink,2.5) + oval(0,0,8,5,'#132a32') + oval(-3,-3,2.6,2.6,'white'))
const belly = ['ffffde','fde3a2']
const frog = sprite({ skin: ['bfde4c','72ba3d','32864b'], belly },
  mirror(path('M47 59C19 21-5 59 18 82L8 89L20 88L25 91L31 87L43 88Z', tint('skin'), ink) +
    line('M18 82Q29 65 22 58', '#316b42', 3) +
    dots('#367746', [[15,59,2],[22,51,3.5],[29,57,2.5]])) +
  oval(60,62,32,24,tint('belly'),ink,2.5) +
  mirror(path('M40 53Q23 61 37 81L28 87L37 86L37 93L42 87L47 93L47 86L54 88L45 79Q40 71 48 58Z',tint('skin'),ink)) +
  path('M26 36C24 8 45 3 54 19Q60 17 66 19C78 1 96 12 94 36C111 71 9 71 26 36Z',tint('skin'),ink) +
  mirror(eye(41,26) + oval(54,39,1.7,2,ink)) +
  line('M34 44Q61 58 86 44',ink,2.5) +
  line('M57 25L62 25','#e7fa88',3))

const toad = sprite({ skin: ['f6d99f','c6a071','987557'], belly },
  mirror(path('M38 59C22 39 2 46 9 75L6 84L17 80L28 84L35 79Z',tint('skin'),bark) +
    dots('#64713f', [[18,59,6,8],[13,70,2],[23,72,4]])) +
  path('M21 70Q12 52 24 41C23 19 40 13 49 28L71 28C84 11 100 24 96 41Q108 52 99 70Q80 94 60 90Q40 94 21 70Z',
    tint('skin'),bark) +
  oval(60,69,26,19,tint('belly'),bark) +
  mirror(path('M30 59Q16 63 27 80L21 88L30 85L30 92L35 86L40 92L40 85L48 88L41 78L45 66Z',tint('skin'),bark) +
    path('M27 40Q21 59 33 56L40 47L36 41Z M28 66Q36 59 38 70L33 76L30 71Z','#576c39') +
    dots('#f0d4a8', [[26,48,2],[30,44,1.7],[32,52,1.8],[33,68,2]])) +
  path('M33 50Q60 32 87 50Q88 67 60 68Q32 67 33 50Z', tint('skin')) +
  mirror(eye(39,34,.92) + oval(52,49,1.8,1.6,bark)) +
  line('M35 58Q60 56 85 58',bark,2.5) +
  path('M51 34Q52 28 59 31Q70 27 69 36L61 43Z','#64713f'))

const treeFrog = sprite({ skin: ['ddec52','70cc3f','27954e'], belly, wood: trunk },
  path('M7 85Q53 82 110 64L114 72Q58 93 10 95Z',tint('wood'),bark) +
  path('M84 37C75 12 39 9 31 32C-4 40 10 57 43 61Q64 86 99 68Z',tint('skin'),ink) +
  path('M12 49Q45 55 67 52L93 64Q77 83 44 61Q21 60 12 49Z',tint('belly'),ink,2.1) +
  path('M16 40Q39 25 66 41L83 51L89 64L67 48Q45 37 16 40Z','#3e3024') +
  eye(43,32,1.21) + oval(20,40,1.6,1.6,ink) +
  path('M92 71Q111 63 102 45C95 31 62 46 67 57Q68 66 88 58L71 70L76 76Z',tint('skin'),ink) +
  line('M76 73L69 80M81 73L81 80M86 71L91 76',ink,5) +
  path('M54 53Q46 63 54 70L36 77L39 83L63 76Q69 68 62 56Z',tint('skin'),ink) +
  line('M39 80L24 77M39 80L29 87M39 80L40 90M39 80L51 87',ink,5) +
  [[24,77],[29,87],[40,90],[51,87],[69,80],[81,80],[91,76]].map(([x,y]) =>
    oval(x,y,4,3.7,'#aeeb54',ink,2)).join('') +
  line('M73 53Q81 47 89 48M55 23L65 27','#cefa7d',3))

// Overhead view of a fire salamander, with four fingers and five hind toes.
const salamander = sprite({ skin: ['425860','1d3038','0d181e'] },
  group('rotate(-18 57 50)',
    line('M50 44L33 32L19 36M52 54L38 69L23 67M76 48L86 34L77 22M72 61L80 74L71 83',ink,10) +
    line('M20 36L12 31M20 36L10 36M20 36L13 42M20 36L18 45 M24 67L17 60M24 67L14 65M24 67L16 72M24 67L23 76 M77 22L69 24M77 22L69 19M77 22L74 14M77 22L79 13M77 22L84 16 M71 83L63 80M71 83L62 85M71 83L65 90M71 83L72 92M71 83L78 89',ink,3.5) +
    path('M46 37C18 15 6 57 40 57C63 63 70 79 93 65C113 55 110 32 104 28Q108 61 81 50Q62 33 46 37Z',tint('skin'),'#101c27') +
    path('M25 43L35 36L41 40L36 44Z M47 42Q58 37 64 49L55 47L49 50Z M62 56L71 50L81 57Q79 64 72 62Z M91 55L100 51L98 58L91 60Z','#ffb626') +
    dots('#ffd340', [[39,51,3.3],[59,52,2],[33,32,3],[38,68,3],[84,36,3],[79,73,3],[85,63,2],[103,47,2]]) +
    oval(26,36,3.2,3.2,'#07151a','#8aa5a3',1.4) + oval(24,48,3.2,3.2,'#07151a','#8aa5a3',1.4) +
    dots('#fff', [[25,35,1.3],[23,47,1.3]])))

// The saw-toothed crest and striped flank show a male banded newt.
const newt = sprite({ skin: ['dfc889','a98650','885733'], fin: ['a7c597','64887a'] },
  path('M28 46L36 31L41 34L47 22L52 28L59 16L64 25L72 17L75 27L84 22L83 33L93 31L90 42L94 47Q108 34 108 12C128 65 95 83 68 65Z',
    tint('fin'),ink) +
  path('M9 55Q14 35 35 44C58 36 64 40 82 49Q99 57 110 35Q108 65 79 65Q69 65 54 61Q21 69 9 55Z',tint('skin'),ink) +
  path('M16 58Q37 60 54 56Q75 63 91 62L79 66L54 62Q28 68 16 58Z','#fc8d25') +
  line('M12 53C47 54 49 45 78 56Q91 61 99 53','#43291f',7) +
  line('M12 53C47 54 49 45 78 56Q91 61 99 53','#fff0c5',3.1) +
  eye(24,48,.62) +
  line('M41 57L48 68L30 76M71 59L77 69L62 79',ink,7.5) +
  line('M41 57L48 68L30 76M71 59L77 69L62 79','#d29b57',3.7) +
  line('M31 75L20 74M31 75L22 79M31 75L26 84M31 75L33 84M62 79L53 76M62 79L51 82M62 79L56 87M62 79L62 89M62 79L68 85',ink,2.9) +
  dots('#4f412b', [[47,43,1.9],[57,44,2.2],[67,45,2],[76,49,1.7],[41,37,2],[51,32,2.7],[61,29,3],[70,32,2.8],[80,37,2.4],[86,44,2.2]]))

export const garden = {
  pine, sunflower, wheat, tulip, palm, prickly_pear: pricklyPear,
  button_mushroom: button, bolete, shiitake, frog, toad, salamander, tree_frog: treeFrog, newt,
}
