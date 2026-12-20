// Small native game cards. Facial markings and silhouettes stay legible without the name.
const gradient = (id, a, b) => '<linearGradient id="'+id+'" x2="0.22" y2="1"><stop stop-color="'+a+'"/><stop offset="1" stop-color="'+b+'"/></linearGradient>'
const curve = (d, fill = 'none', w = 2.6) => '<path d="'+d+'" fill="'+fill+'" stroke-width="'+w+'"/>'
const circle = (cx, cy, r, fill, w = 2.6) => '<circle cx="'+cx+'" cy="'+cy+'" r="'+r+'" fill="'+fill+'" stroke-width="'+w+'"/>'
const pair = body => body + '<g transform="translate(120 0) scale(-1 1)">'+body+'</g>'
const eye = (x,y) => circle(x,y,5.7,'#201e30',0) + circle(x-1.7,y-2,1.9,'white',0)
const group = (ink, body) => '<g stroke="'+ink+'" stroke-linecap="round" stroke-linejoin="round">'+body+'</g>'
const dark = '#482532'
const cream = '#ffe3b6'
const fur = 'url(#fur)'
const face = 'url(#face)'

export const mammals = {
  lion: group('#63282a',
    gradient('fur','#ff9931','#b42717') + gradient('face','#ffeb75','#f29125') +
    curve('M60 8Q79 -3 86 16Q107 16 103 38Q122 49 104 65Q106 86 84 84Q75 101 60 92Q41 102 35 84Q12 86 16 65Q-2 49 17 38Q13 15 35 16Q41 -2 60 8Z',fur) +
    pair(circle(31,33,12,face)+circle(31,33,6.3,'#bb501a',0)) +
    curve('M29 49C29 9 91 9 91 49C98 82 22 82 29 49Z',face) +
    pair(curve('M40 36Q44 32 49 35')+eye(44,46)) +
    curve('M54 65H66C76 84 44 84 54 65Z',cream) +
    curve('M60 56C36 45 37 76 56 70L60 67L64 70C83 76 84 45 60 56Z',cream) +
    curve('M53 56Q52 52 60 52Q68 52 67 56L60 62Z',dark) + curve('M60 62V67') +
    pair(circle(49,59,1.15,'#965635',0)+circle(52,63,1.15,'#965635',0)) +
    curve('M48 21L55 31L60 25L65 31L72 20Q62 14 48 21','#e46615',0)),
  monkey: group('#532a27',
    gradient('fur','#c27744','#71351c') + gradient('face','#ffebbf','#ffba7a') +
    pair(circle(23,53,18,fur) + circle(23,53,10,'#fcac79',2)) +
    curve('M22 48Q22 19 49 15L43 10L57 11L54 4Q68 4 75 16C99 20 102 46 96 60Q94 89 60 91Q19 90 22 48Z',fur) +
    curve('M60 37Q78 18 87 39Q90 47 85 58C101 86 19 86 35 58Q28 40 41 33Q49 28 60 37Z',face) +
    pair(eye(46,48)+circle(57,58,1.7,dark,0)) +
    curve('M45 63Q60 70 75 63Q60 82 45 63Z',dark) +
    curve('M52 68Q60 65 68 68Q60 74 52 68Z','#f77978',0)),
  bat: group('#282036',
    gradient('fur','#797498','#343355')+gradient('face','#cf94db','#86599d')+
    pair(curve('M49 42Q29 15 3 28Q15 36 8 65Q24 51 33 71Q43 63 51 79L60 74Z',face)+
         curve('M8 65Q14 40 25 32Q23 46 33 71M47 51L24 32', 'none',2)) +
    curve('M60 78L52 87L52 78L44 67L46 43L74 43L76 67L68 78L68 87Z',fur) +
    pair(curve('M45 42Q32 34 38 12Q52 17 54 35Z',fur) +curve('M46 34Q40 30 41 20Q48 25 49 32Z','#efa9bd',0))+
    curve('M60 28C85 28 89 62 60 62C31 62 35 28 60 28Z',fur)+
    pair(circle(50,43,6.4,'#fff',0)+eye(51,43))+
    curve('M56 48H64L60 52Z','#faad9c',1.4)+curve('M54 53L60 56L66 53')),
  horse: group('#502728',
    gradient('fur','#635057','#2b1e2e')+gradient('face','#efaa5d','#a84529')+
    curve('M54 28Q85 7 96 48L110 63L96 62L111 84L85 77L67 42Z',fur)+
    curve('M32 27Q29 11 34 6L50 22L64 4Q69 14 64 26Q85 30 88 59Q88 77 101 91H48L47 61L31 81Q16 89 10 74Q7 69 15 57L28 39Z',face)+
    curve('M60 26Q51 27 42 40Q44 22 32 27Q41 10 61 21Z',fur)+
    curve('M15 57Q35 56 34 77Q20 93 10 74Q6 66 15 57Z','#ffcb93')+
    eye(40,45)+curve('M49 62Q58 62 64 49')+
    circle(17,67,2.8,dark,0)+curve('M16 78Q22 79 26 74')+
    curve('M35 34Q30 44 17 56L25 58Q34 50 35 34','#ffedcb',0)+
    curve('M77 34Q87 40 90 53L81 45L87 62Q84 54 78 51Z','#ab6a48',0)),
}
