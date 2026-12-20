// Original diagram sprites for the taxonomy cards. See guides/microbe-art.md.
// The viewBox is shared with the other organisms, not a biological size scale.
const line = (d, color, width = 2.5, opacity = 1) =>
  `<path d="${d}" stroke="${color}" stroke-width="${width}" opacity="${opacity}" fill="none" stroke-linecap="round"/>`
const oval = (x, y, rx, ry, color, edge = 'none', width = 2) =>
  `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${color}" stroke="${edge}" stroke-width="${width}"/>`
const dots = (color, ...points) => points.map(([x, y, r]) => oval(x, y, r, r, color)).join('')
const glow = (name, light, mid, deep) =>
  `<defs><radialGradient id="${name}" cx="36%" cy="26%" r="77%">
    <stop stop-color="${light}"/><stop offset="65%" stop-color="${mid}"/><stop offset="100%" stop-color="${deep}"/>
  </radialGradient></defs>`
const highlight = (d, width = 3) => line(d, '#fff', width, .75)

function rod(x, y, angle, length, height, paint, edge, interior = '') {
  const left = -length / 2
  const top = -height / 2
  return `<g transform="translate(${x} ${y}) rotate(${angle})">
    <rect x="${left}" y="${top}" width="${length}" height="${height}" rx="${height * .46}"
        fill="url(#${paint})" stroke="${edge}" stroke-width="2.5"/>
    ${highlight(`M${left + 4} 0 q1 ${top + 4} ${-top - 3} ${top + 4} h${(length - height) * .58}`, 2.6)}
    ${interior}
  </g>`
}

const ecoli = glow('ec', '#addf66', '#68c963', '#09916e') +
  line('M43 48C45 28 18 37 20 15M54 40C43 25 61 20 49 6M68 32C61 19 85 20 84 6M84 39C101 23 110 38 114 18' +
       'M84 52C87 73 110 50 113 73M66 65C67 80 90 73 91 93M47 64C36 85 21 63 7 80M39 55C22 60 18 44 5 48M53 64Q66 79 48 93', '#107661') +
  line('M27 56l-6 2M33 46l-7-4M42 39l-4-6M50 35l-3-7M58 30l-2-7M76 25l2-7M91 35l7-2M90 45l7 3M72 61l4 7M63 65l2 6M41 72l-3 6M30 67l-6 3', '#145655', 2) +
  rod(59, 49, -29, 74, 37, 'ec', '#125853',
      dots('#278c55', [-21, 4, 4], [-10, 8, 2], [0, -6, 3], [6, 5, 4], [23, -5, 2.5], [19, 7, 3]) +
      dots('#d7ff88', [-10, -2, 2.8], [15, -4, 2.7]))

const lactobacillus = glow('lb', '#ffc4d8', '#dd6aa0', '#a33578') +
  [[29, 30, -28], [67, 19, -4], [30, 69, -38], [63, 45, -31], [98, 28, -19], [84, 76, -34]]
    .map(([x, y, turn]) => rod(x, y, turn, 40, 16, 'lb', '#773361',
        dots('#c3427d', [-8, 2, 2], [2, 1, 2.4], [11, -1, 2]))).join('')

const salmonella = glow('sa', '#ffe777', '#ffab35', '#ea5041') +
  line('M42 35C29 40 17 29 21 18S43 17 37 6M52 37C71 23 41 18 56 5M72 40C89 22 69 7 92 8' +
       'M88 53C93 36 117 54 111 30M85 61C100 71 110 55 115 65M74 65C89 68 77 97 109 89' +
       'M62 59C42 83 79 73 69 95M44 49C25 54 57 75 26 90M28 37C-1 37 28 66 6 71', '#c15230') +
  rod(59, 49, 31, 83, 29, 'sa', '#944125',
      dots('#df5a32', [-27, 3, 3], [-14, 1, 2.5], [-5, 6, 2], [4, -3, 3], [12, 6, 2.6], [22, -5, 2.5], [29, 3, 3]))

const bacillus = glow('ba', '#bab7ff', '#8882ee', '#5144ac') +
  [[38, 26, -18], [36, 66, 38], [89, 53, -59]]
    .map(([x, y, turn]) => rod(x, y, turn, 63, 25, 'ba', '#3a3777',
      oval(11, 0, 9, 5.5, '#fff5bb', '#5f4375', 1.8) +
      dots('#5848b6', [-12, 3, 2.5], [-4, -1, 1.8]))).join('')

const sulfolobus = glow('su', '#fff096', '#ffb336', '#d56a19') +
  `<path d="M24 30 C19 12 44 1 57 12 C68 21 74 8 88 17 C102 27 91 35 104 45
     C120 59 103 81 90 78 C74 74 71 99 52 92 C40 87 42 80 27 80 C11 80 3 60 14 49 Q27 39 24 30Z"
     fill="url(#su)" stroke="#985123" stroke-width="3"/>` +
  highlight('M31 29C29 18 42 12 51 17M22 52Q14 60 21 68M76 21Q85 20 88 28', 4) +
  dots('#ce711c', [36, 45, 4], [58, 27, 3], [75, 41, 6], [92, 58, 4], [60, 69, 5], [42, 64, 3]) +
  dots('#fff1a4', [46, 33, 3], [57, 53, 5], [33, 58, 3], [74, 60, 3])

const halobacterium = glow('ha', '#ffb583', '#ff5966', '#c42a5b') +
  [[32, 39, -57], [60, 47, -56], [87, 63, -63]]
    .map(([x, y, turn]) => rod(x, y, turn, 68, 19, 'ha', '#882849',
      dots('#be2144', [-18, 3, 2.5], [-7, 1, 2], [7, 1, 2.6], [20, -3, 2], [25, 3, 1.8]))).join('')

const methanococcus = glow('mc', '#b1f5e7', '#30cbb2', '#0a8187') +
  line('M65 49C91 42 84 9 110 14M66 49C89 53 95 29 114 38M69 52C87 44 93 74 112 59M63 56C89 57 86 96 110 87', '#05717d', 3) +
  `<path d="M11 33C14 21 31 12 44 15C60 15 76 26 76 43C81 55 71 73 60 78C44 90 21 86 14 73Q1 55 11 33Z"
    fill="url(#mc)" stroke="#12515e" stroke-width="3"/>` +
  highlight('M16 44C17 26 36 19 46 22', 4) +
  dots('#098c87', [27, 51, 3], [43, 38, 4], [60, 49, 5], [39, 63, 6], [57, 67, 2.5]) +
  dots('#bdf8dc', [30, 35, 3.5], [48, 53, 3], [25, 65, 2.6])

function vacuole(x, y) {
  return `<g transform="translate(${x} ${y})">` +
    line('M-8 0H8M0 -8V8M-6 -6L6 6M6 -6L-6 6', '#276e9c', 2) +
    oval(0, 0, 5, 5, '#edfcff', '#276e9c', 1.7) + '</g>'
}

const paramecium = glow('pm', '#c1f8ff', '#60d4eb', '#298ab1') +
  `<g transform="translate(60 50) rotate(-34)">` +
  Array.from({ length: 38 }, (_, i) => {
    const t = i * (Math.PI * 2 / 38)
    const x = Math.cos(t), y = Math.sin(t)
    return line(`M${45 * x} ${22 * y}Q${54 * x} ${31 * y} ${56 * x - 4} ${34 * y}`, '#28698b', 2)
  }).join('') +
  `<path d="M-48 0C-49 -20 -22 -29 2 -28C23 -27 48 -11 50 -1C53 12 24 26 3 26C-24 29 -47 21 -48 0Z"
    fill="url(#pm)" stroke="#19597a" stroke-width="2.8"/>` +
  highlight('M-40 -6 Q-31 -21 -7 -21', 3) +
  line('M-10 24Q16 0 34 8', '#21829f', 4) +
  line('M-9 20Q13 2 30 6', '#95f0ff', 2) +
  oval(-4, -6, 13, 8, '#8b6ddf', '#3f438e') + oval(6, 4, 3, 3, '#5f4db1') +
  vacuole(-32, 5) + vacuole(28, -4) +
  dots('#227fa4', [-18, 11, 3], [0, -20, 2.5], [14, -14, 2.5], [10, 17, 2.5]) + '</g>'

const amoeba = glow('am', '#c2e8ff', '#80aeed', '#5965ce') +
  `<path d="M41 18 C37 2 58 0 64 20 S89 -1 101 15 C111 31 79 33 94 44
     C101 49 117 44 114 57 C110 73 87 52 82 68 C79 78 96 90 80 94 C65 98 63 74 53 76
     C41 77 33 98 22 88 C11 77 39 64 24 58 C14 54 -1 56 6 43 C14 29 38 57 35 40
     C33 30 9 25 18 16 C30 5 46 37 41 18Z" fill="url(#am)" stroke="#344e9d" stroke-width="2.8"/>` +
  highlight('M49 14Q51 27 60 30 M79 28L93 18 M40 66L28 80', 3.5) +
  oval(57, 51, 13, 12, '#ffaf41', '#9e512f') + oval(60, 52, 5, 5, '#e36736') +
  oval(78, 43, 7, 7, '#e3ffff', '#3674bd') + oval(69, 66, 5, 5, '#c4f5f8', '#3674bd') +
  dots('#3d61af', [38, 54, 3], [53, 68, 2], [68, 34, 3], [86, 54, 2.5], [45, 36, 2.5], [55, 23, 2])

function buddingCell(x, y, angle, scale) {
  return `<g transform="translate(${x} ${y}) rotate(${angle}) scale(${scale})">` +
    oval(0, -34, 13, 15, 'url(#ye)', '#905127', 2.8) +
    oval(0, 0, 22, 26, 'url(#ye)', '#905127', 2.8) +
    highlight('M-15 0Q-15 -12 -6 -17M-7 -35Q-7 -41 -2 -42') +
    oval(5, 2, 10, 12, '#ffecae', '#de8131') +
    dots('#b66525', [-9, 11, 3], [-3, -8, 2.5], [4, -35, 3]) + '</g>'
}
const yeast = glow('ye', '#fff9c7', '#ffca6a', '#d58b31') +
  buddingCell(35, 59, 24, 1.15) + buddingCell(83, 41, 22, .76) + buddingCell(77, 77, 76, .73)

function sporangium(x, y, r) {
  return oval(x, y, r, r, 'url(#rh)', '#19293d', 2.4) +
    highlight(`M${x - r * .62} ${y - 1} q1 ${-r * .56} ${r * .6} ${-r * .58}`, 2.2)
}
const mold = glow('rh', '#978cba', '#4d4962', '#172e3b') +
  line('M7 78C25 74 31 70 47 75S87 68 112 77M32 74L17 89M32 74L32 93M32 74L45 89M84 74L68 91M84 74L84 94M84 74L99 90', '#4c7167', 3) +
  line('M19 83L14 83M32 83L26 91M41 85L41 93M76 83L66 84M85 86L90 92M96 87L106 88', '#4c7167', 2) +
  line('M31 74Q32 46 18 35M33 74Q35 42 50 18M83 74Q81 62 69 50M85 74Q85 31 98 26', '#285849', 5) +
  line('M30 69Q30 46 18 35M34 72Q34 41 49 19M82 72Q80 59 69 50M84 73Q84 31 97 26', '#a6d586', 2) +
  sporangium(18, 33, 12) + sporangium(50, 18, 14) + sporangium(69, 47, 9) + sporangium(98, 24, 13)

export const microbes = {
  ecoli, lactobacillus, salmonella, bacillus, sulfolobus, halobacterium, methanococcus, paramecium, amoeba, yeast, mold
}
