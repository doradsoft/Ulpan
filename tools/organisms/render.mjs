// Render the same transparent, offline sprites for both native clients.
import { createRequire } from 'node:module'
import { mkdirSync, readFileSync } from 'node:fs'
import { microbes } from './microbes.mjs'
import { creatures } from './creatures.mjs'
import { garden } from './garden.mjs'
import { birds } from './birds.mjs'
import { mammals } from './mammals.mjs'

const sharp = createRequire(import.meta.url)('../../ios/.build/node_modules/sharp')
const assets = 'android/app/src/main/assets/'
const drawings = { ...microbes, ...creatures, ...garden, ...birds, ...mammals }
const book = JSON.parse(readFileSync(assets + 'life.json', 'utf8'))
const names = new Set(Object.entries(book)
  .filter(([id]) => id !== 'HORMONES')
  .flatMap(([, lesson]) => lesson.groups.flatMap(g => g.items.map(item => item.image))))
if (names.size !== Object.keys(drawings).length) throw Error('Unexpected number of organism sprites')

mkdirSync(assets + 'organisms', { recursive: true })
for (const name of names) {
  const body = drawings[name.replace(/^organism_/, '')]
  if (!body) throw Error('Missing drawing for ' + name)
  const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="240" height="200" viewBox="0 0 120 100">' + body + '</svg>'
  await sharp(Buffer.from(svg)).webp({ quality: 92 }).toFile(assets + 'organisms/' + name + '.webp')
}
