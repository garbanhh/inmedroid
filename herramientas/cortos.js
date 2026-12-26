// Renueva los nombres de los archivos cortos de NES, Game Gear, SG-1000, SuperGrafx, ColecoVision, Channel F y MSX («aliensynj.zip») con las listas de FinalBurn Neo.
// Antes, bajar gg.dat, nes.dat, fds.dat, sg1000.dat, sgx.dat, cv.dat, chf.dat y msx.dat de la carpeta «dats» de libretro/FBNeo. Están con el nombre
// «FinalBurn Neo (ClrMame Pro XML, … only).dat». Uso, desde la carpeta cartucho: node herramientas/cortos.js carpeta_con_los_dat
const fs = require('fs'), path = require('path'), from = process.argv[2]
const plain = s => s.replace(/&apos;/g, "'").replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&')
const out = []
for (const [console_, files] of [['gg', ['gg']], ['nes', ['nes', 'fds']], ['sg', ['sg1000']], ['pce', ['sgx']], ['cv', ['cv']], ['chf', ['chf']], ['msx', ['msx']]]) {
  const seen = new Set()
  for (const f of files) for (const x of fs.readFileSync(path.join(from, f + '.dat'), 'utf8').matchAll(/<game ([^>]*)>\s*(?:<comment>[^<]*<\/comment>\s*)?<description>([^<]*)<\/description>/g)) {
    const at = k => (new RegExp(k + '="([^"]*)"').exec(x[1]) || ['', ''])[1].replace(/^fds_/, ''), name = at('name'), parent = at('cloneof')
    if (seen.has(name)) continue
    seen.add(name); out.push(`${console_}/${name}\t${parent && console_ + '/' + parent}\t${plain(x[2])}`)
  }
}
fs.writeFileSync('app/src/main/assets/cortos.tsv', out.join('\n') + '\n'); console.log(out.length, 'nombres')
