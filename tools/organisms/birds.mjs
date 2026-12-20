// Original bird miniatures. Each SVG fragment fits the shared 120 × 100 board.
const ink = '#153b4a', brown = '#582e22', night = '#122337'
const tones = {
  white: ['ffffff','f9ffff','b9dbec'], silver: ['f7f1d9','bfcecf','758cad'],
  ember: ['ffb860','f84833','aa1227'], gold: ['fff691','ffbd1e','ed6e10'],
  chestnut: ['f4bb67','a54a28','682427'], cream: ['fffdeb','ffe8a5','e69f54'],
  bark: ['ffcf78','b86830','6e301e'], sea: ['55d6b6','12866f','0f4857'],
  blue: ['7edfff','1d96da','244490'], black: ['46647e','263959','111f34'],
}
function sprite(id, drawing) {
  const colors = Object.entries(tones).filter(([name]) => drawing.includes('@'+name+'!'))
    .map(([name,[a,b,c]]) => '<linearGradient id="'+id+name+'" x2="28%" y2="100%">' +
      '<stop stop-color="#'+a+'"/><stop offset=".56" stop-color="#'+b+'"/>' +
      '<stop offset="1" stop-color="#'+c+'"/></linearGradient>').join('')
  return '<defs>'+colors+'</defs><g stroke-linecap="round" stroke-linejoin="round">' +
    drawing.replace(/@(\w+)!/g, 'url(#'+id+'$1)')+'</g>'
}
const style = (c,s,w) => ' fill="'+(tones[c] ? '@'+c+'!' : c)+'" stroke="'+s+'" stroke-width="'+w+'"/>'
const path = (d,c,s=ink,w=2.5) => '<path d="'+d+'"'+style(c,s,w)
const mark = (d,c) => path(d,c,'none')
const line = (d,s=ink,w=2.5) => path(d,'none',s,w)
const oval = (x,y,a,b,c,s='none',w=2.5) => '<ellipse cx="'+x+'" cy="'+y+'" rx="'+a+'" ry="'+b+'"'+style(c,s,w)
const dot = (x,y,r,c) => oval(x,y,r,r,c)
const eye = (x,y,r=5) => dot(x,y,r,night)+dot(x-.27*r,y-.32*r,.33*r,'#fff')
const both = art => art+'<g transform="translate(120 0) scale(-1 1)">'+art+'</g>'

// Mallard drake with a white neck ring, chestnut breast and blue wing patch.
const duck = sprite('mallard',
  path('M49 67L48 84Q31 84 32 91H55L56 68ZM68 68L70 85Q60 84 57 93H78L74 67Z','gold',brown) +
  path('M33 39Q43 33 54 39Q72 42 84 48Q99 49 113 38Q113 51 102 58Q91 78 59 78Q12 79 33 39Z','silver') +
  path('M32 39L53 38C73 57 56 74 46 76C30 74 17 65 32 39Z','chestnut',brown) +
  path('M28 37C18 17 29 6 42 6C59 6 60 22 56 29L54 43Q43 47 31 43Z','sea') +
  path('M28 25Q20 29 5 29Q4 40 30 37L35 32Z','gold',brown) +
  line('M9 34L25 33',brown,1.6)+dot(24,30,1.4,brown) +
  dot(39,21,6.5,'#ffc15a')+eye(39,21,5.2)+line('M31 14Q35 10 44 10','#b6fddf',2.8) +
  line('M32 43Q42 47 54 43','#fff',5) +
  path('M52 53C53 37 79 44 88 49Q96 54 105 52Q78 76 57 62Z','silver') +
  path('M65 56L92 54Q78 68 65 62Z','blue','#fff',2))

const dove = sprite('dove',
  path('M37 39Q25 30 22 8Q39 12 51 26L59 47Z','silver') +
  path('M68 58Q85 54 112 42L115 54L110 57L114 66L109 69L110 79Q91 77 66 69Z','white') +
  line('M80 61L109 57M80 65L108 69','#6e96ae',2) +
  line('M64 72L78 85L87 83M78 85L82 91M57 73L64 87L75 91','#ad4b4a',3) +
  path('M14 31C18 17 39 19 43 36Q62 40 84 61Q69 88 36 73Q23 67 22 49L14 39Z','white') +
  path('M19 32L4 40L20 42Z','gold',brown,2)+eye(28,34,4.3) +
  path('M39 56C49 27 73 12 99 5Q100 12 87 22Q101 15 109 16Q109 23 91 33Q104 29 110 32Q109 41 83 49Q97 50 97 55Q64 75 39 56Z','white') +
  line('M61 41L87 22M66 46L91 33M70 51L83 49M48 50Q54 42 56 50Q64 46 64 55Q71 53 72 58','#729aae',2))

const owl = sprite('owl',
  oval(60,63,32,29,'cream',brown) +
  both(path('M37 37C24 40 14 57 17 83Q42 81 42 48Z','bark',brown) +
    line('M22 68L28 64M28 72L34 67M45 67L49 70L53 67M51 76L55 79L59 76','#7b391b',2.5) +
    oval(46,89,10,5.5,'gold',brown,2)+line('M43 89V94M49 89V94',brown,1.7)) +
  path('M60 10Q77 8 83 15L100 5L95 25C108 50 87 67 60 61C33 67 12 50 25 25L20 5L37 15Q43 8 60 10Z','bark',brown) +
  both(oval(43,39,18,19,'cream',brown,2.2)+oval(44,38,13,13,'gold',brown,2) +
    eye(45,38,9)+line('M48 15L53 19','#ffefbc',3)) +
  path('M53 48Q60 42 67 48L60 60Z','gold',brown,2))

const penguin = sprite('penguin',
  both(path('M57 83Q36 78 24 91Q41 98 56 92Z','gold',brown) +
    path('M40 34C19 39 17 59 13 76Q29 73 39 55Z','black',night)) +
  path('M60 5C85 5 85 27 88 42C106 88 83 91 60 91C37 91 14 88 32 42C35 27 35 5 60 5Z','black',night) +
  path('M60 28C52 6 32 24 40 40C32 60 29 87 60 87C91 87 88 60 80 40C88 24 68 6 60 28Z','white','none') +
  both(eye(49,32,5)) + path('M50 41Q60 32 70 41L60 48Z','gold',brown,2.1))

const parrot = sprite('parrot',
  path('M64 50Q87 65 105 95Q78 93 59 71Z','blue') +
  path('M65 56Q83 67 90 96Q68 85 59 68Z','ember',brown,2) +
  path('M32 28C32 1 70 -5 73 28Q99 73 54 76Q23 73 32 28Z','ember',brown) +
  path('M31 23C35 11 53 10 57 21Q58 32 39 37Z','cream',brown,1.8) +
  path('M32 21Q16 19 13 32Q12 43 22 48Q21 38 37 36Z','cream',brown) +
  path('M22 44Q23 36 37 36Q32 44 22 44Z','black',night,1.7) +
  eye(44,23,4.5)+line('M39 30L44 30M52 24L55 24','#c86f4e',1.6) +
  path('M57 35C82 26 89 63 95 76Q63 70 56 54Z','blue') +
  path('M54 40Q72 20 86 62Q64 62 54 50Z','gold',brown,2) +
  path('M53 41Q65 22 80 48Q66 50 55 46Z','ember',brown,2) +
  line('M16 83L78 80',brown,9)+line('M16 82L78 79','#c88c43',4.5) +
  line('M38 80Q38 74 43 74L42 81M52 80Q52 74 57 74L56 81',night,3.4))

const rooster = sprite('rooster',
  line('M46 71L43 91L29 93M43 91L48 94M64 73L66 91L55 94M66 91L74 93',brown,4.5) +
  line('M46 72L43 91M64 73L66 91','#f99d19',2.2) +
  path('M57 55C63 15 104 14 113 46Q103 36 91 41Q111 43 112 66Q98 50 85 56Q97 62 98 75Q86 64 74 65Z','sea') +
  line('M71 52Q75 35 92 34M78 55Q88 47 99 51','#62e1bc',2.5) +
  path('M29 35Q25 29 31 23C13 19 23 0 33 11Q43 -2 46 12C58 6 63 25 46 26L45 38Z','ember',brown) +
  path('M31 31Q36 14 48 25Q56 31 56 42Q75 43 82 54C81 93 22 87 24 58Z','chestnut',brown) +
  path('M29 37C21 25 35 13 47 22Q54 26 57 41L64 50L51 47L49 55L41 49L37 55L33 47L25 50Z','gold',brown) +
  path('M26 33Q14 40 21 48Q32 53 32 35Z','ember',brown,2) +
  path('M27 26L7 34L28 36Z','gold',brown,2)+eye(37,29,4.6) +
  path('M48 57Q60 41 85 56Q71 76 52 66Z','sea') +
  line('M56 57Q62 53 71 55M60 62L66 61','#a5ebcb',2))

export const birds = { duck, dove, owl, penguin, parrot, rooster }
