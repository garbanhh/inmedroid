// Saca de los emuladores oficiales la lista de sus ajustes, con sus valores exactos, sin ejecutarlos.
// La usa la prueba OptionsTest: si un emulador cambia un ajuste, avisa antes de publicar.
//
//   node herramientas/opciones.js <carpeta con los .so.zip para arm64> app/src/test/resources/opciones.txt
//
// Los .zip salen de https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/
const fs = require('fs'), path = require('path'), zlib = require('zlib')

// Cómo empiezan los ajustes de cada emulador: así no se cuela nada que se les parezca.
const PREFIX = {
  nestopia: 'nestopia_', gambatte: 'gambatte_', mgba: 'mgba_', snes9x: 'snes9x_', genesis_plus_gx: 'genesis_plus_gx_', fbneo: 'fbneo-',
  mame2003_plus: 'mame2003-plus_', mednafen_vb: 'vb_', mupen64plus_next_gles3: 'mupen64plus-', pcsx_rearmed: 'pcsx_rearmed_', ppsspp: 'ppsspp_',
  flycast: 'reicast_', dolphin: 'dolphin_', armsx2: 'armsx2_', azahar: 'citra_', melondsds: 'melonds_', picodrive: 'picodrive_',
  mednafen_pce: 'pce_', mednafen_ngp: 'ngp_', mednafen_wswan: 'wswan_', stella: 'stella_', a5200: 'a5200_', prosystem: 'prosystem_', handy: 'handy_',
  virtualjaguar: 'virtualjaguar_', gearcoleco: 'gearcoleco_', freechaf: 'freechaf_', o2em: 'o2em_', freeintv: '', vecx: 'vecx_', potator: 'potator_', pokemini: 'pokemini_', gw: 'gw_', uzem: 'uzem_',
  yabasanshiro: 'yabasanshiro_', opera: 'opera_', fuse: 'fuse_', 81: '81_', cap32: 'cap32_', vice_x64: 'vice_', bluemsx: 'bluemsx_', puae: 'puae_', px68k: 'px68k_',
}

// El de Neo Geo CD hace su lista al arrancar, y en el archivo no está. Copiada de lo que dice él mismo con el juego abierto.
const NEOCD = `neocd_aspect_ratio	1:1 PAR	1:1 PAR|45:44 PAR|4:3 DAR
neocd_cdspeedhack	On	On|Off
neocd_cpu_overclock	100%	100%|110%|125%|150%|200%
neocd_loadskip	On	On|Off
neocd_overscan_h	8	8|4|0|12|16
neocd_per_content_saves	Off	Off|On
neocd_region	Japan	Japan|USA|Europe`

/** El primer .so de un .zip. */
function unzip(b) {
  let e = b.length - 22; while (b.readUInt32LE(e) !== 0x06054b50) e--
  let p = b.readUInt32LE(e + 16); const n = b.readUInt16LE(e + 10)
  for (let i = 0; i < n; i++) {
    const method = b.readUInt16LE(p + 10), size = b.readUInt32LE(p + 20), name = b.readUInt16LE(p + 28), extra = b.readUInt16LE(p + 30), note = b.readUInt16LE(p + 32), at = b.readUInt32LE(p + 42)
    if (b.toString('utf8', p + 46, p + 46 + name).endsWith('.so')) {
      const d = at + 30 + b.readUInt16LE(at + 26) + b.readUInt16LE(at + 28), raw = b.subarray(d, d + size)
      return method === 8 ? zlib.inflateRawSync(raw) : raw
    }
    p += 46 + name + extra + note
  }
  throw new Error('sin .so')
}

/** Dirección -> dirección a la que apunta, según las tablas con las que Android coloca el programa en memoria. */
function pointers(b, N, off, dyn) {
  const D = {}, ptr = new Map(), RELATIVE = 1027n
  for (let p = dyn.o; p < dyn.o + dyn.f; p += 16) { const t = N(p); if (!t) break; D[t] = N(p + 8) }
  if (D[7]) for (let p = off(D[7]), e = p + D[8]; p < e; p += 24) if ((b.readBigUInt64LE(p + 8) & 0xffffffffn) === RELATIVE) ptr.set(N(p), N(p + 16))
  const packed = 0x60000011
  if (D[packed]) {
    let p = off(D[packed]) + 4
    const next = () => { let r = 0n, s = 0n, c; do { c = b[p++]; r |= BigInt(c & 127) << s; s += 7n } while (c & 128); return c & 64 ? r - (1n << s) : r }
    let left = Number(next()), at = next(), add = 0n
    while (left > 0) {
      const size = Number(next()), f = Number(next()), delta = f & 2 ? next() : 0n, info = f & 1 ? next() : 0n
      if (f & 8 && f & 4) add += next(); else if (!(f & 8)) add = 0n
      for (let i = 0; i < size; i++) { at += f & 2 ? delta : next(); const k = f & 1 ? info : next(); if (f & 8 && !(f & 4)) add += next(); if ((k & 0xffffffffn) === RELATIVE) ptr.set(Number(at), Number(add)) }
      left -= size
    }
  }
  for (const [table, size] of [[36, 35], [0x6fffe000, 0x6fffe001]]) if (D[table]) {
    let base = 0; const one = v => { const x = off(v); if (x >= 0) ptr.set(v, N(x)) }
    for (let p = off(D[table]), e = p + D[size]; p < e; p += 8) {
      const w = b.readBigUInt64LE(p)
      if (!(w & 1n)) { base = Number(w); one(base); base += 8 } else { for (let i = 0; i < 63; i++) if (w >> BigInt(i + 1) & 1n) one(base + i * 8); base += 63 * 8 }
    }
  }
  return ptr
}

function options(file, prefix) {
  const b = file.endsWith('.zip') ? unzip(fs.readFileSync(file)) : fs.readFileSync(file), N = x => Number(b.readBigUInt64LE(x)), load = []; let dyn
  for (let i = 0; i < b.readUInt16LE(56); i++) { const p = N(32) + i * 56, t = b.readUInt32LE(p), s = { o: N(p + 8), v: N(p + 16), f: N(p + 32) }; if (t === 1) load.push(s); if (t === 2) dyn = s }
  const off = v => { for (const s of load) if (v >= s.v && v < s.v + s.f) return v - s.v + s.o; return -1 }
  const ptr = pointers(b, N, off, dyn)
  const text = v => { if (!ptr.has(v)) return null; const o = off(ptr.get(v)); if (o <= 0) return null; const s = b.toString('utf8', o, b.indexOf(0, o)); return s.length > 3000 || /[\x00-\x08\x0e-\x1f\ufffd]/.test(s) ? null : s }
  const out = new Map(), odd = new Map()
  for (const v of ptr.keys()) {
    const key = text(v); if (!key || !key.startsWith(prefix)) continue
    // Las dos formas que tiene Libretro de escribir un ajuste: con apartados (6 textos delante de los valores) y sin ellos (3).
    for (const head of [6, 3]) {
      const first = text(v + (head + 256) * 8), values = []; if (!first || !text(v + 8)) continue
      for (let i = 0; i < 127; i++) { const x = text(v + (head + 2 * i) * 8); if (x === null) break; values.push(x) }
      const def = values.find(x => x.toLowerCase() === first.toLowerCase()) // Alguno lo escribe con otras mayúsculas.
      if (!def) { if (values.length > 1) odd.set(key, { def: values[0], values }); continue } // Y alguno dice uno que no existe: entonces vale el primero.
      // Cada idioma repite la tabla; vale cualquiera, porque los valores son los mismos. Se queda la más completa.
      if (!out.has(key) || out.get(key).values.length < values.length) out.set(key, { def, values }); break
    }
    const old = text(v + 8) // La forma antigua: «Nombre; valor|valor».
    if (!out.has(key) && old && /^[^;]+; ?[^|]+(\|[^|]+)+$/.test(old)) { const l = old.split(/; ?/)[1].split('|'); out.set(key, { def: l[0], values: l }) }
  }
  for (const [k, o] of odd) if (!out.has(k)) out.set(k, o)
  return out
}

// Los de Commodore 64 y Amiga rellenan al arrancar la lista de lo que puede hacer cada botón. Aquí solo están los que cambia la app, con lo que traen y con «nada».
const VICE = `vice_mapper_joyport_switch	RETROK_RCTRL	RETROK_RCTRL|---
vice_mapper_select	TOGGLE_VKBD	TOGGLE_VKBD|---
vice_mapper_statusbar	RETROK_F12	RETROK_F12|---`
const PUAE = `puae_mapper_mouse_toggle	RETROK_RCTRL	RETROK_RCTRL|---
puae_mapper_select	TOGGLE_VKBD	TOGGLE_VKBD|---
puae_mapper_statusbar	RETROK_F12	RETROK_F12|---`

const [dir, to] = process.argv.slice(2), lines = []
for (const f of fs.readdirSync(dir).filter(f => /\.so(\.zip)?$/.test(f)).sort()) {
  const core = f.split('_libretro')[0]; if (core === 'neocd') lines.push(...NEOCD.split('\n').map(l => 'neocd\t' + l));
  if (core === 'vice_x64') lines.push(...VICE.split('\n').map(l => 'vice_x64\t' + l))
  if (core === 'puae') lines.push(...PUAE.split('\n').map(l => 'puae\t' + l))
  if (PREFIX[core] === undefined) continue
  const l = options(path.join(dir, f), PREFIX[core]); console.log(core, l.size)
  for (const [k, o] of [...l].sort((a, b) => a[0] < b[0] ? -1 : 1)) lines.push([core, k, o.def, o.values.join('|')].join('\t'))
}
fs.mkdirSync(path.dirname(to), { recursive: true }); fs.writeFileSync(to, lines.join('\n') + '\n')
