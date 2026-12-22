// Crea juegos de prueba mínimos y propios: pantalla de un color que cambia al pulsar A.
// Uso: node crear.js <carpeta de salida>
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const out = process.argv[2];
const save = (f, b) => { const p = path.join(out, f); fs.mkdirSync(path.dirname(p), { recursive: true }); fs.writeFileSync(p, b); };

/** Ensamblador de juguete: números = bytes; ':x' = etiqueta; '<x' salto corto; '=x' dirección de 16 bits; '^x' desplazamiento de 16 bits (68000). */
function asm(base, src) {
  const items = src.flat(Infinity); const size = i => typeof i === 'number' ? 1 : i[0] === ':' ? 0 : i[0] === '<' ? 1 : 2;
  const at = {}; let pc = base; for (const i of items) { if (typeof i === 'string' && i[0] === ':') at[i.slice(1)] = pc; pc += size(i); }
  const b = []; pc = base;
  for (const i of items) {
    if (typeof i === 'number') b.push(i & 255);
    else { const a = at[i.slice(1)]; if (a === undefined) throw Error('etiqueta ' + i);
      if (i[0] === '<') { const d = a - (pc + 1); if (d < -128 || d > 127) throw Error('lejos ' + i); b.push(d & 255); }
      if (i[0] === '=') b.push(a & 255, a >> 8 & 255);
      if (i[0] === '^') { const d = a - pc; b.push(d >> 8 & 255, d & 255); } }
    pc += size(i);
  }
  return Buffer.from(b);
}
const h = s => s.replace(/\s/g, '').match(/../g).map(x => parseInt(x, 16));

// ---- NES (6502) ----
{
  const code = asm(0xC000, [h('78 D8 A2 FF 9A A9 00 8D 00 20 8D 01 20 85 00 85 01'), ':v1', h('2C 02 20 10'), '<v1', ':v2', h('2C 02 20 10'), '<v2',
    ':main', h('2C 02 20 10'), '<main', h('A9 3F 8D 06 20 A9 00 8D 06 20 A6 00 BD'), '=tab', h('8D 07 20 A9 3F 8D 06 20 A9 00 8D 06 20'),
    h('A9 01 8D 16 40 A9 00 8D 16 40 AD 16 40 29 01 C5 01 F0'), '<main', h('85 01 C9 00 F0'), '<main', h('E6 00 A5 00 29 03 85 00 4C'), '=main', ':tab', h('02 16 1A 28')]);
  const prg = Buffer.alloc(0x4000); code.copy(prg); prg.writeUInt16LE(0xC000, 0x3FFA); prg.writeUInt16LE(0xC000, 0x3FFC); prg.writeUInt16LE(0xC000, 0x3FFE);
  save('NES/Prueba NES.nes', Buffer.concat([Buffer.from(h('4E 45 53 1A 01 01 00 00 00 00 00 00 00 00 00 00')), prg, Buffer.alloc(0x2000)]));
}
// ---- Game Boy y Game Boy Color (SM83) ----
for (const color of [false, true]) {
  const code = asm(0x150, [h('F3 31 F0 DF'), ':w', h('F0 44 FE 90 20'), '<w', h('AF E0 40 EA 00 C0 EA 01 C0 21 00 80'), ':z', h('AF 22 7C FE A0 20'), '<z', h('3E 91 E0 40'),
    ':main', h('F0 44 FE 90 20'), '<main', h('FA 00 C0'),
    color ? [h('87 21'), '=tab', h('85 6F 3E 80 E0 68 2A E0 69 7E E0 69')] : [h('21'), '=tab', h('85 6F 7E E0 47')],
    h('3E 10 E0 00 F0 00 F0 00 F0 00 2F E6 01 47 FA 01 C0 B8 28'), '<main', h('78 EA 01 C0 B7 28'), '<main', h('FA 00 C0 3C E6 03 EA 00 C0 18'), '<main',
    ':tab', color ? h('00 7C 1F 00 E0 03 FF 03') : h('01 02 03 00')]);
  const rom = Buffer.alloc(0x8000); rom.set(h('00 C3 50 01'), 0x100); rom.write('PRUEBA', 0x134); if (color) rom[0x143] = 0x80; code.copy(rom, 0x150);
  let x = 0; for (let i = 0x134; i <= 0x14C; i++) x = x - rom[i] - 1 & 255; rom[0x14D] = x;
  save(color ? 'GBC/Prueba GBC.gbc' : 'GB/Prueba GB.gb', rom);
}
// ---- Super Nintendo (65816) ----
{
  const code = asm(0x8000, [h('78 18 FB E2 30 A9 8F 8D 00 21 9C 2C 21 9C 0C 42 9C 0B 42 A9 01 8D 00 42 64 00 64 01'),
    ':main', h('AD 12 42 10'), '<main', ':j', h('AD 12 42 29 01 D0'), '<j', h('9C 21 21 A5 00 0A AA BD'), '=tab', h('8D 22 21 E8 BD'), '=tab', h('8D 22 21 A9 0F 8D 00 21'),
    h('AD 18 42 29 80 C5 01 F0'), '<e', h('85 01 C9 00 F0'), '<e', h('E6 00 A5 00 29 03 85 00'), ':e', h('AD 12 42 30'), '<e', h('80'), '<main', ':tab', h('00 7C 1F 00 E0 03 FF 03')]);
  const rom = Buffer.alloc(0x8000); code.copy(rom); rom.write('PRUEBA SNES          ', 0x7FC0); rom.set(h('20 00 05 00 01 00 00'), 0x7FD5);
  for (let i = 0x7FE4; i < 0x8000; i += 2) rom.writeUInt16LE(0x8000, i);
  rom.writeUInt16LE(0xFFFF, 0x7FDC); let s = 0; for (const b of rom) s += b; rom.writeUInt16LE(s & 0xFFFF, 0x7FDE); rom.writeUInt16LE(~s & 0xFFFF, 0x7FDC);
  save('SNES/Prueba SNES.sfc', rom);
}
// ---- Mega Drive (68000) ----
{
  const code = asm(0x200, [h('46FC 2700 41F9 00C00004 43F9 00C00000 30BC 8004 30BC 8144 30BC 8700 30BC 8F02 7A00 7C00 13FC 0040 00A10009'),
    ':loop', h('20BC C0000000 3005 D040 45FA'), '^tab', h('32B2 0000 13FC 0040 00A10003 4E71 4E71 1239 00A10003 4601 0201 0020 B206 67'), '<loop', h('1C01 4A01 67'), '<loop', h('5245 0245 0003 60'), '<loop', ':tab', h('0E00 000E 00E0 00EE')]);
  const rom = Buffer.alloc(0x20000); for (let i = 0; i < 0x100; i += 4) rom.writeUInt32BE(0x200, i); rom.writeUInt32BE(0xFF8000, 0);
  rom.fill(0x20, 0x100, 0x200); rom.write('SEGA MEGA DRIVE (C)PRUEBA 2026  PRUEBA MD', 0x100); rom.writeUInt32BE(0, 0x1A0); rom.writeUInt32BE(rom.length - 1, 0x1A4); rom.writeUInt32BE(0xFF0000, 0x1A8); rom.writeUInt32BE(0xFFFFFF, 0x1AC); rom.write('JUE', 0x1F0);
  code.copy(rom, 0x200); save('Mega Drive/Prueba MD.md', rom);
}
// ---- Master System y Game Gear (Z80) ----
for (const gg of [false, true]) {
  const code = asm(0, [h('F3 ED 56 31 F0 DF C3'), '=ini', Array(0x38 - 9).fill(0), h('ED 4D'), Array(0x66 - 0x3A).fill(0), h('ED 45'), ':ini',
    [[4, 0x80], [0xC0, 0x81], [0xFF, 0x82], [0xFF, 0x85], [0xFF, 0x86], [0, 0x87], [0, 0x88], [0, 0x89], [0, 0], [0, 0x40]].map(([a, b]) => [0x3E, a, 0xD3, 0xBF, 0x3E, b, 0xD3, 0xBF]),
    h('21 00 40 AF'), ':z', h('AF D3 BE 2B 7C B5 20'), '<z', h('3E 00 D3 BF 3E 7F D3 BF 3E D0 D3 BE AF 32 00 C0 32 01 C0'),
    ':main', [0, gg ? 32 : 16].map(c => [h('3A 00 C0'), gg ? 0x87 : [], h('21'), '=tab', h('85 6F 3E'), c, h('D3 BF 3E C0 D3 BF 7E D3 BE'), gg ? h('23 7E D3 BE') : []]),
    h('06 00'), ':d', h('10'), '<d', h('DB DC 2F E6 20 47 3A 01 C0 B8 28'), '<m2', h('78 32 01 C0 B7 28'), '<m2', h('3A 00 C0 3C E6 03 32 00 C0'), ':m2', h('C3'), '=main',
    ':tab', gg ? h('00 0F 0F 00 F0 00 FF 00') : h('30 03 0C 0F')]);
  const rom = Buffer.alloc(0x8000); code.copy(rom); save(gg ? 'Game Gear/Prueba GG.gg' : 'Master System/Prueba SMS.sms', rom);
}
// ---- Game Boy Advance (ARM) ----
const words = l => { const b = Buffer.alloc(l.length * 4); l.forEach((w, i) => b.writeUInt32LE(w >>> 0, i * 4)); return b; };
{
  const rom = Buffer.alloc(0x4000);
  words([0xE3A00301, 0xE3A01405, 0xE3A05000, 0xE3A06000, 0xE1C050B0,
    /*loop*/ 0xE28F2038, 0xE1A07085, 0xE19230B7, 0xE1C130B0, 0xE2804E13, 0xE1D430B0, 0xE1E03003, 0xE2033001, 0xE1530006, 0x0AFFFFF5, 0xE1A06003, 0xE3530000, 0x12855001, 0xE2055003, 0xEAFFFFF0,
    0, 0x001F7C00, 0x03FF03E0]).copy(rom, 0xC0);
  rom.writeUInt32LE(0xEA00002E, 0); rom.write('PRUEBA GBA', 0xA0); rom[0xB2] = 0x96; let x = 0; for (let i = 0xA0; i < 0xBD; i++) x -= rom[i]; rom[0xBD] = x - 0x19 & 255;
  save('GBA/Prueba GBA.gba', rom);
}
// ---- Nintendo DS (ARM9 + ARM7) ----
{
  const rom = Buffer.alloc(0x8000); const nine = words([0xE3A00301, 0xE3A01405, 0xE3A05000, 0xE3A06000,
    0xE59F2064, 0xE59F3064, 0xE5823000, /* POWCNT1 */ 0xE3A03801, 0xE5803000, 0xE2804A01, 0xE5843000, /* DISPCNT x2 */
    /*loop*/ 0xE28F2054, 0xE1A07085, 0xE19230B7, 0xE1C130B0, 0xE2814B01, 0xE1C430B0, 0xE2804E13, 0xE1D430B0, 0xE1E03003, 0xE2033001, 0xE1530006, 0x0AFFFFF3, 0xE1A06003, 0xE3530000, 0x12855001, 0xE2055003, 0xEAFFFFEE,
    0, 0, 0x04000304, 0x0000820F, 0, 0, 0x001F7C00, 0x03FF03E0]);
  nine.writeUInt32LE((0xE59F2000 | (30 - 4 - 2) * 4) >>> 0, 16); nine.writeUInt32LE((0xE59F3000 | (31 - 5 - 2) * 4) >>> 0, 20); nine.writeUInt32LE((0xE28F2000 | (34 - 11 - 2) * 4) >>> 0, 44);
  nine.copy(rom, 0x4000); words([0xEAFFFFFE]).copy(rom, 0x6000);
  rom.write('PRUEBA DS', 0); rom.write('####', 0xC); rom[0x14] = 0;
  [[0x20, 0x4000], [0x24, 0x02000000], [0x28, 0x02000000], [0x2C, nine.length], [0x30, 0x6000], [0x34, 0x037F8000], [0x38, 0x037F8000], [0x3C, 4], [0x80, 0x8000], [0x84, 0x4000]].forEach(([o, v]) => rom.writeUInt32LE(v, o));
  const crc16 = b => { let c = 0xFFFF; for (const x of b) { c ^= x; for (let i = 0; i < 8; i++) c = c & 1 ? c >> 1 ^ 0xA001 : c >> 1; } return c; };
  rom.writeUInt16LE(crc16(rom.subarray(0xC0, 0x15C)), 0x15C); rom.writeUInt16LE(crc16(rom.subarray(0, 0x15E)), 0x15E); save('Nintendo DS/Prueba DS.nds', rom);
}
// ---- Virtual Boy (V810) ----
{
  const I = []; const at = {}; const fix = [];
  const r5 = (op, r1, r2, imm) => I.push(op << 10 | r2 << 5 | r1, imm & 0xFFFF);
  const s5 = (op, imm, r2) => I.push(op << 10 | r2 << 5 | imm & 31); const br = (c, l) => { fix.push([I.length, l]); I.push(4 << 13 | c << 9); };
  r5(47, 0, 10, 6); r5(47, 0, 11, 0x200); // r10 = 0x60000 (pantalla), r11 = 0x02000000 (mandos)
  const reg = (a, v) => { r5(40, 0, 1, v); r5(53, 10, 1, a - 0x60000); };
  reg(0x5F842, 1); reg(0x5F824, 32); reg(0x5F826, 64); reg(0x5F828, 32); reg(0x5F82A, 0); reg(0x5F82E, 0); reg(0x5F822, 0x302); reg(0x5F842, 2);
  s5(16, 3, 5); s5(16, 0, 6); at.loop = I.length;
  r5(53, 10, 5, 0x5F870 - 0x60000); r5(40, 0, 1, 0x84); r5(52, 11, 1, 0x28); at.wait = I.length; r5(48, 11, 2, 0x28); r5(45, 2, 2, 2); br(10, 'wait');
  r5(48, 11, 2, 0x10); r5(45, 2, 2, 4); I.push(3 << 10 | 6 << 5 | 2); br(2, 'loop'); I.push(6 << 5 | 2); s5(19, 0, 2); br(2, 'loop'); s5(17, 1, 5); r5(45, 5, 5, 3); br(5, 'loop');
  for (const [i, l] of fix) I[i] |= (at[l] - i) * 2 & 0x1FE;
  const rom = Buffer.alloc(0x10000); I.forEach((v, i) => rom.writeUInt16LE(v & 0xFFFF, i * 2)); rom.write('PRUEBA VB', 0xFDE0);
  [47 << 10 | 1 << 5, 0x700, 6 << 10 | 1].forEach((v, i) => rom.writeUInt16LE(v, 0xFFF0 + i * 2)); save('Virtual Boy/Prueba VB.vb', rom);
}
// ---- MIPS: Nintendo 64, PlayStation y PSP ----
function mips() {
  const c = [], at = {}, fix = []; const imm = (op, s, t, i) => c.push((op << 26 | s << 21 | t << 16 | i & 0xFFFF) >>> 0);
  const m = { c, at, label: n => { at[n] = c.length; }, imm, li: (r, v) => { imm(15, 0, r, v >>> 16); imm(13, r, r, v); }, sw: (t, o, b) => imm(43, b, t, o), sh: (t, o, b) => imm(41, b, t, o), sb: (t, o, b) => imm(40, b, t, o),
    lw: (t, o, b) => { imm(35, b, t, o); c.push(0); }, lhu: (t, o, b) => { imm(37, b, t, o); c.push(0); }, lbu: (t, o, b) => { imm(36, b, t, o); c.push(0); },
    addiu: (t, s, i) => imm(9, s, t, i), andi: (t, s, i) => imm(12, s, t, i), slti: (t, s, i) => imm(10, s, t, i), sll: (d, t, n) => c.push((t << 16 | d << 11 | n << 6) >>> 0), addu: (d, s, t) => c.push((s << 21 | t << 16 | d << 11 | 33) >>> 0), or: (d, s, t) => c.push((s << 21 | t << 16 | d << 11 | 37) >>> 0),
    beq: (s, t, l) => { fix.push([c.length, l]); imm(4, s, t, 0); c.push(0); }, bne: (s, t, l) => { fix.push([c.length, l]); imm(5, s, t, 0); c.push(0); }, jal: a => { c.push((3 << 26 | a >>> 2 & 0x3FFFFFF) >>> 0, 0); },
    end: be => { for (const [i, l] of fix) c[i] = (c[i] | at[l] - i - 1 & 0xFFFF) >>> 0; const b = Buffer.alloc(c.length * 4); c.forEach((w, i) => be ? b.writeUInt32BE(w, i * 4) : b.writeUInt32LE(w, i * 4)); return b; } };
  /** Elige en r el color número c (r16) entre cuatro. */
  m.pick = (r, l) => { m.li(r, l[0]); [1, 2, 3].forEach(i => { m.addiu(1, 0, i); m.bne(16, 1, 'p' + i + '_' + c.length); const n = 'p' + i + '_' + (c.length - 2); m.li(r, l[i]); m.label(n); }); };
  /** r2 = botón pulsado (0 o no); cambia de color al apretar. */
  m.edge = () => { m.beq(2, 17, 'loop'); m.addu(17, 2, 0); m.beq(2, 0, 'loop'); m.addiu(16, 16, 1); m.andi(16, 16, 3); m.beq(0, 0, 'loop'); };
  return m;
}
{
  const m = mips(); const put = (a, v) => { m.li(8, a); m.li(9, v); m.sw(9, 0, 8); };
  [[0, 0x320E], [4, 0x100000], [8, 320], [12, 2], [0x14, 0x03E52239], [0x18, 0x20D], [0x1C, 0xC15], [0x20, 0x0C150C15], [0x24, 0x006C02EC], [0x28, 0x002501FF], [0x2C, 0x000E0204], [0x30, 0x200], [0x34, 0x400]].forEach(([o, v]) => put(0xA4400000 + o, v));
  m.addu(16, 0, 0); m.addu(17, 0, 0); m.label('loop');
  m.li(8, 0xA4400000); m.label('a'); m.lw(9, 0x10, 8); m.slti(9, 9, 0x1E0); m.bne(9, 0, 'a'); m.label('b'); m.lw(9, 0x10, 8); m.slti(9, 9, 0x10); m.beq(9, 0, 'b');
  m.pick(10, [0x003F003F, 0xF801F801, 0x07C107C1, 0xFFC1FFC1]);
  const L = [0xE7000000, 0, 0xEF300000, 0, 0xFF10013F, 0x00100000, 0xED000000, 0x005003C0, 0xF7000000, 0, 0xF64FC3BC, 0, 0xE7000000, 0, 0xE9000000, 0];
  m.li(8, 0xA0200000); L.forEach((w, i) => { if (i === 9) m.sw(10, i * 4, 8); else { m.li(9, w); m.sw(9, i * 4, 8); } });
  put(0xA410000C, 0x15); put(0xA4100000, 0x200000); put(0xA4100004, 0x200000 + L.length * 4);
  m.li(8, 0xA0201000); [0xFF010401, 0xFFFFFFFF, 0xFE000000, ...Array(12).fill(0), 1].forEach((w, i) => { m.li(9, w); m.sw(9, i * 4, 8); });
  const si = r => { put(0xA4800000, 0x201000); m.li(8, 0xA4800000 + r); m.li(9, 0x1FC007C0); m.sw(9, 0, 8); m.li(8, 0xA4800000); const n = 's' + r; m.label(n); m.lw(9, 0x18, 8); m.andi(9, 9, 3); m.bne(9, 0, n); };
  si(0x10); si(4); m.li(8, 0xA0201000); m.lhu(2, 4, 8); m.andi(2, 2, 0x8000); m.edge();
  const rom = Buffer.alloc(0x101000); [0x80371240, 0xF, 0x80000400, 0x1444].forEach((v, i) => rom.writeUInt32BE(v, i * 4)); rom.write('PRUEBA N64          ', 0x20); rom.write('NPRE', 0x3B); m.end(true).copy(rom, 0x40);
  if (m.c.length * 4 > 0xFC0) throw Error('N64 grande'); save('N64/Prueba N64.z64', rom);
}
{
  const m = mips(); m.li(20, 0x1F800000); const gp1 = v => { m.li(9, v); m.sw(9, 0x1814, 20); };
  [0, 0x08000001, 0x06C60260, 0x07042018, 0x05000000, 0x03000000].forEach(gp1);
  m.addu(16, 0, 0); m.addu(17, 0, 0); m.label('loop');
  m.sw(0, 0x1070, 20); m.label('v'); m.lw(9, 0x1070, 20); m.andi(9, 9, 1); m.beq(9, 0, 'v');
  m.pick(10, [0x02FF0000, 0x020000FF, 0x0200FF00, 0x0200FFFF]); m.sw(10, 0x1810, 20); m.sw(0, 0x1810, 20); m.li(9, 0x00F00140); m.sw(9, 0x1810, 20);
  // Mando: 01 42 00 00 00
  m.sh(0, 0x104A, 20); m.addiu(9, 0, 0xD); m.sh(9, 0x1048, 20); m.addiu(9, 0, 0x88); m.sh(9, 0x104E, 20); m.li(9, 0x1003); m.sh(9, 0x104A, 20);
  const wait = (n, k) => { m.addiu(11, 0, n); m.label('w' + k); m.addiu(11, 11, -1); m.bne(11, 0, 'w' + k); }; wait(200, 'i');
  [1, 0x42, 0, 0, 0].forEach((b, i) => { m.addiu(9, 0, b); m.sb(9, 0x1040, 20); wait(600, i); m.lbu(2, 0x1040, 20); }); m.sh(0, 0x104A, 20);
  m.imm(14, 2, 2, 0xFF); m.andi(2, 2, 0x20); m.edge();
  const code = m.end(false); const exe = Buffer.alloc(0x800 + Math.ceil(code.length / 0x800) * 0x800); exe.write('PS-X EXE', 0); [[0x10, 0x80010000], [0x18, 0x80010000], [0x1C, exe.length - 0x800], [0x30, 0x801FFF00]].forEach(([o, v]) => exe.writeUInt32LE(v, o)); code.copy(exe, 0x800);
  const iso = isoOf([['SYSTEM.CNF', Buffer.from('BOOT = cdrom:\\MAIN.EXE;1\r\nTCB = 4\r\nEVENT = 10\r\nSTACK = 801FFF00\r\n')], ['MAIN.EXE', exe]], 'PLAYSTATION', 0);
  save('PS1/Prueba PS1.bin', raw(iso, 0, 2)); save('PS1/Prueba PS1.cue', 'FILE "Prueba PS1.bin" BINARY\r\n  TRACK 01 MODE2/2352\r\n    INDEX 01 00:00:00\r\n');
}
/** Imagen ISO 9660 mínima. [first] es el sector del disco en el que empieza; [head] ocupa los 16 primeros. */
function isoOf(files, sys, first, head) {
  const S = 2048; let lba = 20; const f = files.map(([n, d]) => { const e = { n: n + ';1', d, lba: first + lba, rel: lba }; lba += Math.ceil(d.length / S); return e; });
  const total = Math.max(lba, 300); const b = Buffer.alloc(total * S); if (head) head.copy(b);
  const both32 = (o, v) => { b.writeUInt32LE(v, o); b.writeUInt32BE(v, o + 4); }; const both16 = (o, v) => { b.writeUInt16LE(v, o); b.writeUInt16BE(v, o + 2); };
  const rec = (o, name, at, len, dir) => { const n = name.length; const l = 33 + n + (n % 2 ? 0 : 1); b[o] = l; both32(o + 2, at); both32(o + 10, len); b.set([126, 1, 1, 0, 0, 0, 0], o + 18); b[o + 25] = dir ? 2 : 0; both16(o + 28, 1); b[o + 32] = n; b.write(name, o + 33, 'latin1'); return o + l; };
  const p = 16 * S; b.fill(0x20, p + 8, p + 72); b[p] = 1; b.write('CD001\x01', p + 1, 'latin1'); b.write(sys, p + 8); b.write('PRUEBA', p + 40); both32(p + 80, total); both16(p + 120, 1); both16(p + 124, 1); both16(p + 128, S); both32(p + 132, 10); b.writeUInt32LE(first + 18, p + 140); b.writeUInt32BE(first + 18, p + 148);
  rec(p + 156, '\0', first + 19, S, true); b.fill(0x20, p + 190, p + 813); b[p + 881] = 1; b[17 * S] = 255; b.write('CD001\x01', 17 * S + 1, 'latin1');
  b.set([1, 0], 18 * S); b.writeUInt32LE(first + 19, 18 * S + 2); b.writeUInt16LE(1, 18 * S + 6);
  let o = rec(19 * S, '\0', first + 19, S, true); o = rec(o, '\x01', first + 19, S, true); for (const e of f) { o = rec(o, e.n, e.lba, e.d.length, false); e.d.copy(b, e.rel * S); }
  return b;
}
/** Sectores completos de 2352 bytes. */
function raw(iso, first, mode) {
  const n = iso.length / 2048, b = Buffer.alloc(n * 2352); const bcd = v => (v / 10 | 0) * 16 + v % 10;
  for (let i = 0; i < n; i++) { const o = i * 2352, t = i + first + 150; b.fill(255, o + 1, o + 11); b[o + 12] = bcd(t / 4500 | 0); b[o + 13] = bcd((t / 75 | 0) % 60); b[o + 14] = bcd(t % 75); b[o + 15] = mode; if (mode === 2) { b[o + 18] = 8; b[o + 22] = 8; } iso.copy(b, o + (mode === 2 ? 24 : 16), i * 2048, i * 2048 + 2048); }
  return b;
}
// ---- PSP ----
{
  const base = 0x08804000, m = mips(), jr = 0x03E00008; const names = [['sceDisplay', [0x0E20F177, 0x289D82FE, 0x984C27E7]], ['sceCtrl', [0x1F803938]]];
  const T = 0x1000, D0 = base + T; // zona de datos a 4 KB del código
  const stub = i => D0 + 0x100 + i * 8; const call = i => m.jal(stub(i));
  m.addiu(29, 29, -64); m.addiu(4, 0, 0); m.addiu(5, 0, 480); m.addiu(6, 0, 272); call(0); m.li(4, 0x44000000); m.addiu(5, 0, 512); m.addiu(6, 0, 3); m.addiu(7, 0, 1); call(1);
  m.addu(16, 0, 0); m.addu(17, 0, 0); m.label('loop'); call(2);
  m.pick(10, [0xFFFF0000, 0xFF0000FF, 0xFF00FF00, 0xFF00FFFF]); m.li(8, 0x44000000); m.li(9, 0x44000000 + 512 * 272 * 4); m.label('f'); m.sw(10, 0, 8); m.sw(10, 4, 8); m.sw(10, 8, 8); m.sw(10, 12, 8); m.addiu(8, 8, 16); m.bne(8, 9, 'f');
  m.addu(4, 29, 0); m.addiu(4, 4, 16); m.addiu(5, 0, 1); call(3); m.lw(2, 20, 29); m.andi(2, 2, 0x2000); m.edge();
  const seg = Buffer.alloc(T + 0x400); m.end(false).copy(seg); const w = (o, v) => seg.writeUInt32LE(v >>> 0, T + o);
  seg.writeUInt16LE(0, T); seg.write('PRUEBA', T + 4); const libs = 0x40, nid = 0xC0, str = 0x200; w(32, 0); w(36, D0 + 0x80); w(40, D0 + 0x80); w(44, D0 + libs); w(48, D0 + libs + 40);
  let k = 0; names.forEach(([n, l], i) => { seg.write(n, T + str + i * 16); const o = libs + i * 20; w(o, D0 + str + i * 16); w(o + 4, 0x40010011 & ~0x10000 | 0); seg.set([5, 0], T + o + 8); seg.writeUInt16LE(l.length, T + o + 10); w(o + 12, D0 + nid + k * 4); w(o + 16, stub(k)); for (const x of l) { w(nid + k * 4, x); w(0x100 + k * 8, jr); k++; } });
  const elf = Buffer.alloc(0x100 + seg.length); elf.set(h('7F 45 4C 46 01 01 01'), 0); elf.writeUInt16LE(2, 16); elf.writeUInt16LE(8, 18);
  [[20, 1], [24, base], [28, 52], [36, 0x10A23001]].forEach(([o, v]) => elf.writeUInt32LE(v, o)); elf.writeUInt16LE(52, 40); elf.writeUInt16LE(32, 42); elf.writeUInt16LE(1, 44); elf.writeUInt16LE(40, 46);
  [1, 0x100, base, 0x100 + T, seg.length, seg.length, 7, 16].forEach((v, i) => elf.writeUInt32LE(v, 52 + i * 4)); seg.copy(elf, 0x100);
  const pbp = Buffer.alloc(40); pbp.set([0, 0x50, 0x42, 0x50, 0, 0, 1, 0]); for (let i = 0; i < 8; i++) pbp.writeUInt32LE(i < 7 ? 40 : 40 + elf.length, 8 + i * 4); save('PSP/Prueba PSP.pbp', Buffer.concat([pbp, elf]));
}
// ---- Arcade: placa tipo Pac-Man, con programa y gráficos propios ----
{
  const code = asm(0, [h('F3 31 F0 4F AF 32 00 4C 32 01 4C 32 00 50 3C 32 03 50'), ':main', h('32 C0 50 21 00 40 01 00 04'), ':a', h('36 00 23 0B 78 B1 20'), '<a', h('01 00 04'), ':b', h('3A 00 4C 77 23 0B 78 B1 20'), '<b', h('32 C0 50'),
    h('3A 40 50 2F E6 20 47 3A 01 4C B8 28'), '<main', h('78 32 01 4C B7 28'), '<main', h('3A 00 4C 3C E6 03 32 00 4C 18'), '<main']);
  const z = n => Buffer.alloc(n); const prg = z(0x1000); code.copy(prg); const pal = z(32); pal.set([0, 0xC0, 0x07, 0x38, 0x3F]); const look = z(256); for (let i = 0; i < 4; i++) look.fill(i + 1, i * 4, i * 4 + 4);
  save('Arcade/pacman.zip', zip([['pacman.6e', prg], ['pacman.6f', z(0x1000)], ['pacman.6h', z(0x1000)], ['pacman.6j', z(0x1000)], ['pacman.5e', z(0x1000)], ['pacman.5f', z(0x1000)], ['82s123.7f', pal], ['82s126.4a', look], ['82s126.1m', z(256)], ['82s126.3m', z(256)]]));
}
function zip(l) {
  const a = [], c = []; let o = 0; for (const [n, d] of l) { const x = zlib.deflateRawSync(d), q = Buffer.alloc(30 + n.length); q.writeUInt32LE(0x04034B50); q.writeUInt16LE(20, 4); q.writeUInt16LE(8, 8); q.writeUInt32LE(zlib.crc32(d), 14); q.writeUInt32LE(x.length, 18); q.writeUInt32LE(d.length, 22); q.writeUInt16LE(n.length, 26); q.write(n, 30);
    const e = Buffer.alloc(46 + n.length); e.writeUInt32LE(0x02014B50); e.writeUInt16LE(20, 4); q.copy(e, 6, 4, 30); e.writeUInt32LE(o, 42); e.write(n, 46); a.push(q, x); c.push(e); o += q.length + x.length; }
  const cd = Buffer.concat(c), e = Buffer.alloc(22); e.writeUInt32LE(0x06054B50); e.writeUInt16LE(l.length, 8); e.writeUInt16LE(l.length, 10); e.writeUInt32LE(cd.length, 12); e.writeUInt32LE(o, 16); return Buffer.concat([...a, cd, e]);
}
save('GBA/Comprimido.zip', zip([['leeme.txt', Buffer.from('hola')], ['Prueba en zip.gba', fs.readFileSync(path.join(out, 'GBA/Prueba GBA.gba'))]]));
module.exports = { asm, h, save, isoOf, raw };
