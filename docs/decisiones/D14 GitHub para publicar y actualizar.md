---
tipo: decision
tags: [decision]
resumen: "Las versiones se publican en un repositorio público y la app se actualiza desde ahí"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D14 · GitHub para publicar y actualizar

**Decisión:** repositorio público en GitHub. Cada versión lleva el APK y `version.txt`.

## Por qué
Se quería actualizar sin desinstalar. Es gratis, no hay que mantener un servidor, y la licencia GPL obliga igualmente a publicar el código.

## Qué se descartó
- **Google Play:** ver [[D01 Una app para Android]].
- **Un servidor propio:** cuesta dinero y mantenimiento.
- **La lista de versiones de GitHub (su API):** limita las consultas. Un archivo de texto fijo no.

## Consecuencias
- Todo lo que se sube lo ve cualquiera: nada personal. Ver [[Privacidad y seguridad]].
- La firma vale oro: [[Publicar una versión]].
