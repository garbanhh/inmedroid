// Revisa la documentación: enlaces rotos, notas sueltas y cabeceras incompletas. Uso, desde la carpeta del repositorio: node herramientas/notas.js
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..', 'docs'), notes = new Map(), bad = [];
(function walk(d) { for (const e of fs.readdirSync(d, { withFileTypes: true })) {
  const f = path.join(d, e.name);
  if (e.isDirectory()) { if (!e.name.startsWith('.')) walk(f); continue; }
  if (!e.name.endsWith('.md')) continue;
  const n = e.name.slice(0, -3).normalize('NFC');
  if (notes.has(n)) bad.push(`Hay dos notas llamadas «${n}»`);
  notes.set(n, fs.readFileSync(f, 'utf8'));
} })(root);
const linked = new Set(['Inicio']); let links = 0;
for (const [n, text] of notes) {
  const head = /^---\n([\s\S]*?)\n---\n/.exec(text)?.[1] ?? '';
  for (const k of ['tipo', 'tags', 'resumen', 'creada', 'actualizada', ...(/^tipo: decision$/m.test(head) ? ['estado'] : [])]) if (!new RegExp(`^${k}: .`, 'm').test(head)) bad.push(`«${n}»: falta «${k}» en la cabecera`);
  // Los ejemplos de código no cuentan.
  for (const m of text.replace(/^(```[\s\S]*?^```| {4}.*)$/gm, '').matchAll(/\[\[([^\]|#]+)[^\]]*\]\]/g)) {
    const to = m[1].replace(/\\$/, '').normalize('NFC').trim(); links++;
    if (!notes.has(to)) bad.push(`«${n}» enlaza a «${to}», que no existe`); else if (to !== n) linked.add(to);
  }
}
for (const n of notes.keys()) if (!linked.has(n)) bad.push(`Nadie enlaza a «${n}»`);
console.log(bad.length ? bad.join('\n') : `${notes.size} notas y ${links} enlaces, todo en orden`);
process.exitCode = bad.length ? 1 : 0;
