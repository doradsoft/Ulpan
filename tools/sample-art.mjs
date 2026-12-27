// Original, schematic specimens. See spec.md, Matter, for conditions and sources.
// Run with node tools/sample-art.mjs after installing Sharp in ios/.build or web.
import { createRequire } from "node:module"
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs"
import { join } from "node:path"

const require = createRequire(import.meta.url)
const sharp = require(existsSync("web/node_modules/sharp")
  ? "../web/node_modules/sharp" : "../ios/.build/node_modules/sharp")
const assets = "android/app/src/main/assets"
const samples = join(assets, "samples")
mkdirSync(samples, { recursive: true })

// One possible form or finish. Colours describe the specimen, not the vessel.
// Keep exact Unicode formula aliases shared with the classification and temperature lessons.
const bank = [
  ["H₂", "gas", "גז חסר צבע", "clear"],
  ["He", "gas", "גז חסר צבע", "clear"],
  ["Li", "cut", "מתכת כסופה בחתך טרי", "silver"],
  ["Be", "rod", "מתכת לבנה כסופה", "bright"],
  ["B", "powder", "אבקה כהה", "umber"],
  ["C", "layers", "גרפיט אפור כהה בשכבות", "graphite"],
  ["N N₂", "gas", "גז חסר צבע", "clear"],
  ["O O₂", "gas", "גז חסר צבע", "clear"],
  ["F", "gas", "גז צהבהב בהיר מאוד", "pale"],
  ["Ne", "gas", "גז חסר צבע", "clear"],
  ["Na", "cut", "מתכת כסופה בחתך טרי", "bright"],
  ["Mg", "ribbon", "סרט מתכת לבן כסוף", "bright"],
  ["Al", "layers", "לוחות מתכת לבנים כסופים", "bright"],
  ["Si", "cluster", "שברים אפורים כחלחלים בעלי ברק מתכתי", "silicon"],
  ["P", "powder", "זרחן אדום בצורת אבקה", "red"],
  ["S", "cluster", "גבישים צהובים", "yellow"],
  ["Cl", "gas", "גז ירוק צהבהב", "green"],
  ["Ar", "gas", "גז חסר צבע", "clear"],
  ["K", "cut", "מתכת כסופה בחתך טרי", "silver"],
  ["Ca", "cut", "מתכת לבנה כסופה בחתך טרי", "bright"],
  ["Fe", "rod", "מוטות מתכת אפורים", "steel"],
  ["Co", "cut", "מתכת כסופה עם גוון כחלחל", "blue"],
  ["Ni", "disc", "דיסקיות מתכת כסופות", "silver"],
  ["Cu", "ribbon", "סרט מתכת בגוון אדמדם", "copper"],
  ["Zn", "bar", "מתכת כסופה עם גוון כחלחל", "blue"],
  ["Ga", "cut", "מתכת לבנה כסופה ומוצקה בטמפרטורה זו", "bright"],
  ["Ge", "cluster", "שברים כסופים מבריקים", "silver"],
  ["As", "cluster", "ארסן אפור בעל ברק כסוף", "steel"],
  ["Se", "powder", "סלניום אדום בצורת אבקה", "scarlet"],
  ["Br Br₂", "liquid", "נוזל אדום כהה", "bromine"],
  ["Kr", "gas", "גז חסר צבע", "clear"],
  ["Rb", "cut", "מתכת כסופה בחתך טרי", "silver"],
  ["Sr", "cut", "מתכת כסופה בחתך טרי", "bright"],
  ["Ru", "disc", "מתכת כסופה מבריקה", "steel"],
  ["Rh", "rod", "מתכת כסופה מבריקה", "silver"],
  ["Pd", "disc", "מתכת לבנה כסופה", "bright"],
  ["Ag", "bar", "מטיל כסף מבריק", "bright"],
  ["Cd", "rod", "מתכת כסופה עם גוון כחלחל", "blue"],
  ["Sn", "ribbon", "סרט מתכת כסוף", "silver"],
  ["I", "cluster", "גבישים שחורים מבריקים", "iodine"],
  ["Xe", "gas", "גז חסר צבע", "clear"],
  ["Cs", "cut", "מתכת מוצקה בגוון זהוב בהיר", "champagne"],
  ["Ba", "cut", "מתכת כסופה בחתך טרי", "silver"],
  ["Pt", "bar", "מטיל מתכת לבן כסוף", "silver"],
  ["Au", "bar", "מטיל מתכת זהוב", "gold"],
  ["Hg", "liquid", "מתכת נוזלית כסופה ומבריקה", "mercury"],
  ["Pb", "layers", "לוחות מתכת אפורים עמומים", "lead"],
  ["NaCl", "salt", "גבישי מלח לבנים", "salt"],
  ["H₂O", "liquid", "נוזל חסר צבע", "clear"],
  ["C₂H₅OH", "liquid", "נוזל חסר צבע", "clear"],
  ["C₃H₆O", "liquid", "נוזל חסר צבע", "clear"],
  ["CO₂", "gas", "גז חסר צבע", "clear"],
]

const catalog = {}
for (const [symbols, , description] of bank) {
  const image = "samples/" + symbols.split(" ")[0].toLowerCase().replace(/[₂₃₅₆]/g,
    n => String(n.codePointAt(0) - 0x2080)) + ".png"
  for (const key of symbols.split(" ")) catalog[key] = { image, description }
}
const read = name => JSON.parse(readFileSync(join(assets, name + ".json"), "utf8"))
const { materials, blocks } = read("matter")
const items = Object.values(read("materials")).flatMap(game => game.groups.flatMap(g => g.items))
const symbols = new Set([...items, ...materials, ...blocks.flatMap(b => b.elements)].map(s => s.symbol))
if (symbols.size !== Object.keys(catalog).length || [...symbols].some(s => !catalog[s])) {
  throw Error("Update specimens for the current matter curriculum")
}
writeFileSync(join(assets, "samples.json"), JSON.stringify(catalog, null, 2) + "\n")

// Each material palette runs from its deepest shadow to the brightest reflection.
const palettes = {
  bright: "425369 8496ab b8c7d3 e4edf3 ffffff",
  silver: "334659 73859a a4b3c1 d2dce2 fcfefe",
  steel: "233446 45566a 798699 b1bec9 eaf3ff",
  lead: "364252 586474 7c8994 9da9b6 bdc7cf",
  blue: "2d415b 557493 8aa6c0 caddec f7ffff",
  graphite: "18202d 313948 444f60 627183 a7b9c6",
  silicon: "151f38 293959 536b8c 879dc6 d6e3ff",
  iodine: "130f20 211d30 343043 56526a afa9c2",
  copper: "702817 a54020 d8733a ffad6b ffe6bf",
  gold: "8d4405 c87603 f6b314 ffda55 fff7be",
  champagne: "71593a 988057 c6ae76 edd99f fffbe0",
  red: "611c15 8e271c b33320 ce4a30 f4875a",
  scarlet: "821d18 b5221b e53720 ff6740 ff9676",
  umber: "251f21 35272b 52403c 70554b 977259",
  yellow: "96600b d19108 f2c706 ffe739 fff89b",
  salt: "7093a2 b6cdda d9e9f2 f4fbff ffffff",
  clear: "2e6375 83b3c3 d1edf2 f9ffff ffffff",
  pale: "506467 b4bf84 e5eeac fbfdda fffff1",
  green: "456251 9cae26 cadd49 eff990 fbffd3",
  bromine: "450d0a 740e09 941908 c53714 f88737",
  mercury: "182034 404b66 8794aa e2ecf7 ffffff",
}
const path = (d, fill, stroke = "none", w = 1.4) =>
  `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${w}" stroke-linejoin="round" stroke-linecap="round"/>`
const ellipse = (x,y,rx,ry,fill,stroke = "none",sw = 1.6) =>
  `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${fill}" stroke="${stroke}" stroke-width="${sw}"/>`
const at = (x,y,s,body,angle = 0) =>
  `<g transform="translate(${x},${y}) rotate(${angle}) scale(${s})">${body}</g>`
const gradient = (name, colors, x = 1, y = 0) =>
  `<linearGradient id="${name}" x2="${x}" y2="${y}">${colors.map((c,i) =>
    `<stop offset="${i/(colors.length-1)}" stop-color="${c}"/>`).join("")}</linearGradient>`

function specimen(kind, palette, formula) {
  const [dark,shade,mid,light,shine] = palettes[palette].split(" ").map(c => "#" + c)
  const metal = "url(#metal)", top = "url(#top)", edge = "url(#edge)"
  const defs = gradient("metal",[shade,mid,light,shine,light,mid,shade,dark,shade],.9,.25)
    + gradient("top",[mid,shine,light,mid,light,shine],1,.35)
    + gradient("edge",[shade,mid,light,mid,shade],.85,.15)
    + gradient("glass",["#6095ab","#bfe3ee","#faffff","#edfbff","#bbd8e6","#83aebd"])
    + gradient("fluid",palette === "mercury"
      ? [mid,shine,light,dark,shade,mid,shine,shade,dark]
      : [shade,mid,light,mid,mid,shade],1,.08)
  const bar = (height, inset) =>
    path(`M-45 0L9 17L46 -4v${height}L10 ${height+18}L-45 ${height}Z`,edge,dark,2)
    + path(`M9 17L46 -4v${height}L10 ${height+18}Z`,shade,dark)
    + path(`M-45 0L${-45+inset} ${-inset}L-10 ${-18-inset}L${46-inset} ${-4-inset}L46 -4L9 17Z`,top,dark,2)
    + path("M-43 0L9 16L43 -3","none",shine,2)
    + path(`M10 18v${height-2}`,"none",light,2.5)
  const disc = path("M-22 0v11a22 9 0 0 0 44 0V0Z",metal,dark,2)
    + ellipse(0,0,22,9,top,dark,2) + ellipse(0,0,18,6,"none",shine,1)
  const rod = path("M-12 -29L-12 28A12 7 0 0 0 12 28V-29Z",metal,dark,2)
    + ellipse(0,-29,12,7,top,dark,2) + path("M-6 -19v40","none",shine,2)
  const shard = path("M-13 1L-16 -28L-5 -48L11 -41L17 -17L9 2Z",edge,dark,2)
    + path("M-16 -28L-5 -48L11 -41L1 -24Z",top,dark,1)
    + path("M1 -24L11 -41L17 -17L9 2L5 -7Z",shade)
    + path("M-13 1L-16 -28L1 -24Z",light)
    + path("M-14 -28L1 -24L9 -38M1 -24L5 -7","none",shine,2)
  const result = () => {
    switch (kind) {
      case "bar": return at(51,44,.96,bar(26,6))
      case "layers": return [68,55,42,29].map((y,i) => at(50,y,.87,bar(9,0),i%2 ? -4 : 3)).join("")
      case "disc": return at(68,55,1.15,disc) + at(68,42,1.15,disc) + at(68,29,1.15,disc)
        + at(32,70,1.2,disc) + at(32,55,1.2,disc)
      case "rod": return at(47,43,1,rod,44) + at(64,55,1,rod,44) + at(33,60,.83,rod,44)
      case "ribbon": return path("M8 36V65C8 91 90 93 90 64V36Z",metal,dark,2.2)
        + ellipse(49,36,41,20,top,dark,2) + ellipse(49,36,30,14,"none",shade)
        + ellipse(49,36,21,10,shade,dark,2)
        + path("M15 50Q32 61 57 58L92 49V76L53 86Q23 85 15 77Z",metal,dark,2)
        + path("M17 52Q32 62 57 59L90 51","none",shine,2.5)
      case "cut": return at(65,27,.64,bar(36,2),15) + at(32,43,.62,bar(45,2),-12)
        + at(66,58,.62,bar(27,2),-6)
      case "cluster": return at(45,74,1.34,shard,5) + at(33,75,1.07,shard,-24)
        + at(63,76,1.04,shard,22) + at(47,86,.86,shard,-5) + at(68,85,.67,shard,40)
      case "salt": return [[45,23],[70,33],[32,48],[56,56],[80,67],[31,73]].map(
        ([x,y],i) => at(x,y,.35,bar(31,0),i%2 ? -14 : 10)).join("")
      case "powder": {
        let mound = path("M7 72Q23 60 33 42Q46 15 63 34L92 69Q68 90 7 72Z",edge,dark,2)
        for (let i=0;i<320;i++) {
          const y = 29 + i*.152, x = 49 + Math.sin(385*i)*(y-18)*.7
          mound += ellipse(x,y,1 + i%3,.8+i%2, [shade,mid,light,shade,mid,mid,shine][i%7])
        }
        return at(0,5,1,mound) + ellipse(14,81,4,2,mid) + ellipse(84,82,5,2,shade)
      }
      case "liquid":
      case "gas": {
        const gas = kind === "gas", glass = "#34677b"
        const bottle = "M33 19V29Q33 31 25 35Q17 38 17 46V80Q17 93 50 93T83 80V46Q83 38 75 35Q67 31 67 29V19Z"
        const body = gas && palette !== "clear" ? "url(#fluid)" : "url(#glass)"
        const liquid = path("M19 56V80Q19 91 50 91T81 80V56Z","url(#fluid)")
          + ellipse(50,56,31,6,top,dark,1.4)
          + path("M24 56Q47 64 76 57","none",shine,2)
        return path(bottle,body,glass,2.6) + (gas ? "" : liquid)
          + path("M32 8Q50 2 68 8V21Q50 27 32 21Z","#135d63","#174555",2)
          + ellipse(50,9,18,4,"#51aca4","#194e57",1.7)
          + path("M37 14V20M42 15V21M47 15V21","none","#6dcac2",2)
          + path("M34 37Q24 40 24 47V72M26 79L29 82M76 44V69","none","#ffffff",3.5)
          + (gas ? `<rect x="25" y="45" width="50" height="28" rx="6" fill="#fffdf4" stroke="#427783" stroke-width="1.4"/>
              <text x="50" y="66" text-anchor="middle" font-size="22" font-weight="bold" font-family="Arial, sans-serif" fill="#154454">${formula}</text>` : "")
      }
      default: throw Error(kind)
    }
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="384" height="384" viewBox="0 0 100 100">
    <defs>${defs}</defs>${ellipse(50,85,42,8,"#213f4926")}${result()}</svg>`
}
for (const [symbols, kind, , palette] of bank) {
  const key = symbols.split(" ")[0]
  const formula = ({N:"N₂",O:"O₂",F:"F₂",Cl:"Cl₂"})[key] ?? key
  await sharp(Buffer.from(specimen(kind, palette, formula))).resize(192)
    .png({ palette: true, quality: 92, colours: 128 }).toFile(join(assets, catalog[key].image))
}
