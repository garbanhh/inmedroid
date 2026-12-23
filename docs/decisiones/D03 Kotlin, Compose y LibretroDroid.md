---
tipo: decision
tags: [decision, emuladores]
resumen: "Con qué está hecha la app y qué licencia obliga a llevar"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D03 · Kotlin, Compose y LibretroDroid

**Decisión:** Kotlin con Jetpack Compose para las pantallas y LibretroDroid para ejecutar los núcleos.

## Por qué
- Compose permite probar diseños deprisa, y estos cambian mucho.
- LibretroDroid ya resuelve lo más difícil: hacer funcionar un núcleo dentro de una app. Es lo que usa Lemuroid.

## Qué se descartó
- **Escribir un emulador:** no tiene sentido habiendo tan buenos.
- **Hablar con los núcleos directamente en C:** mucho trabajo para llegar al mismo sitio.
- **Escribirla en Rust**, por eficiencia. Se volvió a mirar el 23-12-2026. Lo que más trabaja, los emuladores y la pieza de Telegram, ya es C y C++, igual de rápido. En los ordenadores se nota el cambio porque muchas apps llevan un navegador dentro, y esta no. Sería empezar casi de cero para ganar muy poco: los problemas de memoria venían de cómo se usaba TDLib, no del lenguaje. Si una parte concreta se queda corta, se puede pasar solo esa.

## Consecuencias
LibretroDroid es GPL 3.0, así que la app también, y su código tiene que ser público: [[Licencias]]. Lo que le falta se añade desde fuera: [[D08 Un puente propio]].
