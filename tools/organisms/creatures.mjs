// Original 120 × 100 miniatures. Mirror each limb pair so that the counts stay
// readable even in the smallest card. All fills are local to one illustration.
const ink = '#153a45', brown = '#582c24', navy = '#1c2647'
const palette = {
  honey: ['fff5a2','ffbf18','db690c'], wing: ['ecffff','aae8f0','72b0db'],
  ebony: ['605069','352b45','1c1929'], violet: ['b895dc','695499','352c61'],
  copper: ['ffbe62','d85720','992626'], rust: ['dd873b','ab3933','5b202a'],
  orange: ['ffd84d','ff8c1b','e13718'], red: ['ffb671','ff6046','c51f37'],
  caramel: ['ffe09a','ed9c38','bd4a11'], olive: ['effc9f','91ca47','3e892b'],
  shell: ['fff8bf','ffbe80','d26357'], coral: ['ffc5bc','fb6b6c','ce3060'],
  plum: ['ebbeff','b66ce3','803bb2'], sea: ['7ddde6','348dbf','245483'],
  ocean: ['74b7df','325e94','23385c'], slate: ['9ab7ca','577b9b','294361'],
  foam: ['ffffff','e1f8f8','a2cbdc'], leaf: ['c6ee50','64ab36','126647'],
}

function sprite(id, drawing) {
  const fills = Object.entries(palette).filter(([key]) => drawing.includes('@'+key+'!'))
    .map(([key,[a,b,c]]) => '<linearGradient id="'+id+key+'" x2="25%" y2="100%">' +
      '<stop stop-color="#'+a+'"/><stop offset=".55" stop-color="#'+b+'"/>' +
      '<stop offset="1" stop-color="#'+c+'"/></linearGradient>').join('')
  return '<defs>'+fills+'</defs><g stroke-linecap="round" stroke-linejoin="round">' +
    drawing.replace(/@(\w+)!/g, 'url(#'+id+'$1)')+'</g>'
}

const fill = c => palette[c] ? '@'+c+'!' : c
const style = (c, s, w) => ' fill="'+fill(c)+'" stroke="'+s+'" stroke-width="'+w+'"/>'
const path = (d,c,s=ink,w=2.5) => '<path d="'+d+'"'+style(c,s,w)
const line = (d,s=ink,w=2.5) => path(d,'none',s,w)
const mark = (d,c) => path(d,c,'none')
const oval = (x,y,a,b,c,s='none',w=2.5) =>
  '<ellipse cx="'+x+'" cy="'+y+'" rx="'+a+'" ry="'+b+'"'+style(c,s,w)
const dot = (x,y,r,c) => oval(x,y,r,r,c)
const eye = (x,y,r=4) => dot(x,y,r,'#112032') + dot(x-r*.29,y-r*.35,r*.32,'white')
const group = (t,body) => '<g transform="'+t+'">'+body+'</g>'
const pair = body => body + group('translate(120 0) scale(-1 1)',body)
const limb = (d,c,s,w) => line(d,s,w+3.4)+line(d,c,w)
const map = (items,fn) => items.map(fn).join('')

const bee = sprite('bee',
  // Two wings per side. Short hindwings and a narrow connection to the abdomen.
  path('M54 46C50 21 58 0 72 5C88 12 69 38 54 46Z','wing','#287786') +
  path('M58 46Q88 9 98 26C106 44 75 47 58 46Z','wing','#287786') +
  line('M42 60L35 69L22 73M52 63L54 78L50 88M58 62L70 76L76 80',navy,3.7) +
  mark('M101 66L116 76L99 76Z',navy) +
  path('M58 44C76 36 107 44 109 73C82 88 63 74 55 61Z','honey',brown) +
  mark('M66 43Q61 55 60 67L69 74Q68 55 78 42ZM88 44Q77 58 79 78L89 78Q87 62 98 51Z','ebony') +
  oval(50,53,17,18,'ebony',brown) +
  path('M52 44C51 23 31 1 20 15S31 39 52 44Z','wing','#287786') +
  path('M53 45C62 25 81 8 91 18C104 33 76 41 53 45Z','wing','#287786') +
  line('M29 18L45 37M64 39L86 22','#fff',2.7) +
  line('M43 61L36 78L23 83M49 65L44 82L36 90M56 62L62 83L72 91',navy,4) +
  line('M21 42Q18 28 8 30M27 41Q26 27 18 24',brown,3) +
  dot(8,30,3,navy)+dot(18,24,3,navy) +
  oval(27,52,19,18,'honey',brown)+oval(21,51,7,9,'white')+eye(20,51,6) +
  line('M14 62Q21 66 25 61',brown,2)+oval(33,58,4,2.5,'#ee7822'))

const spider = sprite('spider',
  pair(limb('M42 52L28 27L12 15M42 55L20 42L6 50M42 60L20 63L7 78M45 66L32 77L28 92',
    '#5b4278',navy,5)) +
  oval(60,34,25,29,'violet',navy)+pair(line('M44 25L60 32M47 15L60 20','#ffb945',5)) +
  oval(60,58,27,23,'ebony',navy)+pair(
    oval(50,57,9,10,'#fff4cb')+eye(51,57,7)+eye(39,52,3.6)+eye(44,44,3)+eye(54,41,2.5) +
    oval(54,76,5,7,'violet',navy,2)))

const crab = sprite('crab',
  pair(
    limb('M32 53L20 48L6 56M34 58L15 61L6 71M37 63L22 70L15 83M42 68L34 78L31 91',
      '#fb6742',brown,4.4) +
    limb('M34 52Q19 54 21 31','#e94b38',brown,6) +
    path('M20 38C5 37 0 18 12 7L18 22L28 8C43 18 36 39 20 38Z','red',brown) +
    line('M10 20Q10 28 16 30','#ffdb9d',3) +
    limb('M47 38L44 25','#e75737',brown,5)+oval(44,23,8,9,'#fff',brown)+eye(43,23,5.5)) +
  path('M24 48C30 25 90 25 96 48L92 51L95 56C86 81 34 81 25 56L28 51Z','red',brown) +
  mark('M31 57Q60 68 89 57C80 77 40 77 31 57Z','#ffaf79') +
  line('M38 43Q46 37 60 38','#ffe2ad',3.5)+line('M51 54Q60 61 69 54',brown))

const ant = sprite('ant',
  line('M52 52L34 66L17 75M57 52L53 73L45 82M60 54L79 72L95 74',brown,3.6) +
  line('M25 42L16 20L5 17M33 38L37 16L26 9',brown,3.3) +
  dot(5,17,2.8,brown)+dot(26,9,2.8,brown) +
  oval(94,45,21,18,'rust',brown)+oval(74,51,6,6,'rust',brown) +
  line('M85 39Q92 30 103 36','#ffa85c',3) +
  oval(55,51,15,12,'copper',brown) +
  line('M50 54L38 77L23 89M56 54L62 77L56 92M63 54L84 81L102 86',brown,4.5) +
  line('M15 54Q3 56 6 66M19 59Q10 62 13 67',brown,3) +
  oval(27,47,18,17,'copper',brown)+eye(23,44,6)+oval(34,54,4,2.5,'#ff9c54'))

const butterfly = sprite('butterfly',
  pair(
    path('M58 53C38 40 6 53 16 76Q16 86 26 84C42 103 57 75 58 53Z','orange',navy,5) +
    line('M54 56L32 86M53 56L16 76M55 56L18 62',navy,2.3) +
    path('M56 57C28 61 6 42 6 14C24 5 52 31 56 57Z','orange',navy,6.5) +
    line('M52 53L12 19M20 26L15 40M29 33L27 52M53 53L34 46M45 48L39 29',navy,2) +
    dot(11,30,2.5,'#fff')+dot(18,41,2.6,'#fff')+dot(28,50,2.5,'#fff')+dot(36,84,3,'#fff') +
    line('M60 36Q55 14 46 9',navy)+dot(46,9,3,navy)) +
  oval(60,60,6,24,'ebony',navy)+oval(60,36,7,8,'ebony',navy))

const scorpion = sprite('scorpion',
  // Five sections of the curved tail are followed by the stinger.
  line('M60 40C44 22 47 5 70 11Q84 13 83 24',brown,7) +
  map([[57,33],[53,22],[57,12],[69,10],[80,15]], ([x,y]) => oval(x,y,7,6,'caramel',brown,2)) +
  path('M81 19C93 19 93 31 77 32Q85 26 80 28Q74 24 81 19Z','rust',brown,2) +
  pair(limb('M48 49L29 35L16 32M48 54L25 44L9 46M48 59L28 55L6 61M48 65L31 65L12 76',
    '#b35c2a',brown,3.5)) +
  path('M48 71C35 55 46 35 60 35S85 55 72 71Z','caramel',brown) +
  line('M46 48Q60 43 74 48M45 56Q60 51 75 56',brown,2) +
  oval(60,67,17,13,'rust',brown) +
  pair(eye(55,69,3.6) +
    limb('M48 70L40 80L31 79','#c66127',brown,5) +
    path('M33 74C38 86 26 99 12 94L23 85L9 87C7 76 23 67 33 74Z','caramel',brown)))

const snail = sprite('snail',
  limb('M88 48L80 24M95 48L104 19','#a0c958',ink,5) +
  oval(80,24,7,7,'#fff',ink)+oval(104,19,7,7,'#fff',ink)+eye(81,24,5)+eye(105,19,5) +
  path('M5 80Q25 73 32 59H70C83 58 70 35 94 37C105 38 112 57 102 66L101 78Q112 89 79 89H30Q3 87 5 80Z',
    'olive') +
  mark('M12 80Q56 85 99 80Q98 86 78 86H31Z','#ffe398') +
  line('M99 52L114 48M98 57L111 64',ink,2.8)+dot(88,51,3,'#6aaa3b') +
  oval(45,44,33,34,'caramel',brown) +
  path('M45 77C6 70 19 15 53 27C79 35 65 71 43 61C26 53 39 35 49 42Q57 47 49 51',
    'orange',brown,3.4) +
  line('M23 30Q33 15 47 17','#ffefb3',4))

const shellfish = sprite('scallop',
  path('M19 80L25 62H95L101 80Q81 77 66 91H54Q39 77 19 80Z','coral',brown) +
  path('M50 87C29 61 0 53 11 34Q10 25 22 21Q25 11 38 13Q45 4 53 9Q60 2 67 9Q75 4 82 13Q95 11 98 21Q110 25 109 34C120 53 91 61 70 87Q60 93 50 87Z',
    'shell',brown) +
  pair(
    line('M51 83Q39 59 11 34M54 83Q42 51 22 21M57 84Q47 43 38 13M59 84L53 9','#ad4e39',2.7) +
    line('M38 54L20 34M45 48L32 24M54 44L46 17','#fff6d6',3.6)) +
  mark('M52 84L60 60L68 84Q60 92 52 84Z','#ffe8ba'))

const octopus = sprite('octopus',
  // Four pairs, with a row of suckers on the turned-up arms.
  pair(
    path('M41 48C7 67 20 30 9 38C-2 51 15 80 44 63Z','coral',brown) +
    dot(11,50,2.8,'#ffeba8')+dot(15,58,2.8,'#ffeba8')+dot(22,62,2.8,'#ffeba8') +
    path('M42 53C27 60 31 76 14 72C2 69 7 82 20 83C37 84 40 65 51 64Z','coral',brown) +
    path('M46 59C31 70 43 87 29 87C21 87 27 97 40 94C54 90 43 75 55 68Z','coral',brown) +
    path('M51 58C43 72 61 77 49 89C43 96 62 98 60 77V60Z','coral',brown)) +
  path('M36 53C23 29 34 7 60 7S97 29 84 53Q78 69 60 69Q42 69 36 53Z','coral',brown) +
  mark('M39 53Q60 46 81 53Q77 72 60 71Q43 72 39 53Z','#fb7174') +
  pair(oval(45,45,10,9,'white',brown,1.8)+oval(45,45,8,4,navy)+dot(42,44,1.8,'white') +
    dot(44,29,3,'#ffe1a7')+dot(51,22,2.4,'#ffe1a7')+dot(54,32,1.6,'#ffe1a7')) +
  line('M48 15Q54 12 63 13','#fff4d9',3.5))

const squid = sprite('squid',
  pair(
    // The long swimming tentacles terminate in broader clubs.
    path('M44 55C14 59 28 85 14 79C4 76 1 88 7 92C28 106 25 66 45 65Z','plum',navy,2) +
    path('M45 59Q39 76 28 70Q26 85 46 72Z','plum',navy,2) +
    path('M47 61Q42 84 31 81Q28 94 50 78Z','plum',navy,2) +
    path('M51 62Q50 82 42 89Q42 99 55 86L56 65Z','plum',navy,2) +
    path('M54 62Q51 79 53 94Q59 97 60 75V63Z','plum',navy,2) +
    path('M60 5Q44 10 23 38Q35 42 43 40L60 29Z','plum',navy)) +
  oval(60,57,20,14,'plum',navy) +
  path('M40 51C42 26 53 5 60 5S78 26 80 51Q60 42 40 51Z','plum',navy) +
  line('M49 38Q52 25 58 16','#ffe5ff',3.4) +
  pair(oval(43,57,9,10,'#fff',navy,2)+eye(42,57,6)) +
  dot(64,34,3,'#f0cbfb')+dot(66,25,2,'#f0cbfb'))

const shark = sprite('shark',
  path('M26 54Q30 68 43 85Q45 73 42 59Z','slate') +
  path('M5 51Q17 37 42 32Q46 20 60 11L58 32Q74 34 82 43L89 39L88 46L96 47Q104 28 116 23Q108 45 109 53Q112 67 115 74Q104 72 96 58Q68 72 47 71Q20 70 15 57L5 55Z',
    'slate') +
  mark('M7 52Q30 44 54 54Q67 59 92 58C65 71 28 77 16 56L7 54Z','foam') +
  line('M13 55Q18 64 30 56',navy,3) +
  map([33,37,41,45,49],x=>line('M'+x+' 44q-3 5 0 11',ink,1.9)) +
  path('M48 59Q62 63 73 86Q56 81 43 68','slate') +
  eye(22,46,3.6)+line('M31 38L45 35','#c4e7f5',2.2))

const whale = sprite('whale',
  path('M6 57C9 25 37 20 60 33Q66 35 72 41L80 40L79 48Q91 59 94 37Q77 30 75 13Q89 11 100 25Q105 17 116 18Q112 34 102 37C103 63 88 86 52 86Q12 84 6 57Z',
    'ocean') +
  mark('M8 58Q21 64 38 58Q60 72 81 73Q69 87 44 84Q16 81 8 58Z','foam') +
  line('M15 62Q29 78 43 80M23 62Q35 74 51 81M31 61Q42 72 53 75','#7597ba',1.8) +
  line('M7 57Q24 62 37 56',navy,2.8)+eye(38,50,4.1) +
  path('M51 61Q70 66 81 91C65 90 49 80 45 70','ocean') +
  mark('M48 70Q63 83 75 88Q60 86 48 70','#d2f6ff') +
  line('M21 37Q31 30 44 32','#a3d5ef',3.6)+dot(17,45,2,'#c8e5ef')+dot(12,51,1.7,'#c8e5ef'))

const turtle = sprite('turtle',
  path('M39 57L43 79L38 83H26L24 61M72 55Q86 72 83 81H67L69 63','leaf') +
  path('M26 54Q18 57 6 55Q9 66 25 65Z','olive') +
  path('M69 55Q85 59 84 39C86 17 117 23 116 43Q115 56 102 56Q95 74 77 73Z','olive') +
  oval(101,39,7,8,'white')+eye(103,39,5)+dot(113,43,1.5,ink)+line('M114 49Q106 52 102 48',ink,2) +
  path('M26 62Q11 75 15 88H32Q26 84 35 66M62 64Q62 80 72 88H88L80 81L80 65','olive') +
  dot(22,78,3,'#509445')+dot(72,77,3,'#509445') +
  path('M13 61C17 26 32 12 49 12C70 12 83 35 86 62Q50 83 13 61Z','leaf') +
  line('M31 41L43 27L61 30L68 48L50 57L33 54ZM18 38L31 41M32 18L43 27M69 22L61 30M83 46L68 48M50 57V69M33 54L24 65',
    '#184934',2.7) +
  line('M28 30Q35 19 46 18','#f0f5a6',3.5) +
  path('M11 59Q42 67 85 58Q92 57 88 65Q55 82 12 65Z','honey',ink,2))

const dolphin = sprite('dolphin',
  path('M28 43Q39 66 23 76Q24 63 20 53Z','sea') +
  path('M6 56L16 48Q18 29 43 26Q56 11 76 14Q66 19 65 29C89 35 100 57 103 70Q113 73 116 86Q105 84 99 80Q91 88 79 86Q87 73 95 71Q77 54 55 57Q31 62 21 57L9 63Q2 65 6 56Z',
    'sea') +
  mark('M7 59Q20 57 27 49Q60 35 88 62Q74 53 53 56Q30 61 21 55L9 61Z','foam') +
  line('M6 59Q16 56 24 51',ink,2)+eye(28,42,3.8) +
  path('M46 47Q51 56 69 65Q52 68 37 55','sea') +
  line('M32 33Q46 27 59 31','#afeafa',3))

export const creatures = {
  bee, spider, crab, ant, butterfly, scorpion, snail, octopus, shellfish, squid,
  shark, whale, turtle, dolphin,
}
