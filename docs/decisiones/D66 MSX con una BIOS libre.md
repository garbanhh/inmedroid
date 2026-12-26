---
tipo: decision
tags: [decision, emuladores]
resumen: "Los cartuchos de MSX arrancan con C-BIOS, que es libre; los discos y las cintas piden la del fabricante"
creada: 2026-12-26
actualizada: 2026-12-26
estado: vigente
---
# D66 · MSX con una BIOS libre

**Decisión:** Los juegos de cartucho de MSX se abren sin poner nada, con C-BIOS. Los de disco y los de cinta piden la BIOS de verdad, con el botón de siempre. Si está puesta, se usa también con los cartuchos.

## Por qué
C-BIOS es una BIOS escrita desde cero y libre (BSD). Sabe arrancar cartuchos, pero no lleva BASIC ni disquetera, y sin eso no hay discos ni cintas.

El `.zip` con los archivos de blueMSX que ofrece el servidor de Libretro lo trae todo mezclado: C-BIOS y las BIOS de Philips, Sony, Panasonic y más. Bajarlo sería repartir archivos con derechos de autor. → [[Qué es Inmedroid]]

## Cómo
- Con el emulador se bajan de su código oficial, uno a uno, sus listas de juegos y los archivos de C-BIOS, con su licencia (`Msx.FILES`).
- El ordenador se describe en un archivo que escribe la app antes de cada juego (`Msx.machine`): qué piezas lleva y de qué BIOS salen.
- **Un disco** se abre en el mejor modelo que se pueda montar, y **una cinta**, en el más sencillo: muchas no caben en la memoria que deja libre una disquetera.
- Si falta algo, el aviso dice qué archivos son y lleva el botón. → [[D36 Instalar la BIOS con un botón]]

## Qué se descartó
- **Bajar el `.zip` entero** y borrar lo que sobra. Ya se habría descargado.
- **Pedir la BIOS siempre.** Los cartuchos no la necesitan.

Relacionado: [[Emuladores]], [[Licencias]].
