// Renueva los nombres de los juegos de NAOMI y Atomiswave («crzytaxi» es Crazy Taxi) con la lista del propio emulador, Flycast.
// Cada línea: archivo, original del que deriva, nombre y, si iba en disco, cómo se llama ese disco.
// Antes, bajar core/hw/naomi/naomi_roms.cpp de github.com/flyinghead/flycast. Uso, desde la carpeta cartucho: node herramientas/naomi.js naomi_roms.cpp
const fs = require('fs'), src = fs.readFileSync(process.argv[2], 'utf8').replace(/\/\/[^\n"]*$/gm, ''), all = src.slice(src.indexOf('const Game Games[]'))
const heads = [...all.matchAll(/\{\s*"([a-z0-9_]+)",\s*(nullptr|NULL|"[^"]*"),\s*"((?:[^"\\]|\\.)*)",\s*(?:0x)?[0-9a-f]+,\s*(?:0x)?[0-9a-f]+,\s*(?:nullptr|NULL|"[^"]*"),\s*(\w+),/gi)]
const out = heads.map((m, i) => {
  const body = all.slice(m.index, heads[i + 1]?.index), text = s => s.replace(/^"|"$|^(nullptr|NULL)$/g, '').replace(/\\(.)/g, '$1')
  // De los que iban en disco, el archivo solo lleva la llave.
  const disc = m[4] === 'GD' ? (/"(gd[a-z]+-[^"]+)"/i.exec(body) || ['', '?'])[1] : ''
  return [m[1], text(m[2]), text(m[3]), ...(disc ? [disc] : [])].join('\t')
}).filter(l => !l.startsWith('hopper\t')).sort()
fs.writeFileSync('app/src/main/assets/naomi.tsv', out.join('\n') + '\n'); console.log(out.length, 'nombres,', out.filter(l => l.split('\t').length > 3).length, 'de disco')
