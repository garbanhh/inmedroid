---
tipo: decision
tags: [decision, nube]
resumen: "Los comprimidos se abren al llegar y solo se queda el juego"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D18 · Descomprimir al descargar

**Decisión:** al bajar un `.zip`, `.7z` o `.rar` que el emulador no abre así, se saca lo de dentro y se borra el comprimido.

## Por qué
Se pidió: ocupa el doble tener los dos, y muchos emuladores no abren comprimidos.

## Qué se descartó
- **Abrirlos cada vez que se juega:** con un disco de varios gigas se tardaría minutos.
- **Otra biblioteca para los `.rar`:** la licencia de la oficial prohíbe usarla para crear compresores, y no encaja con la GPL. libarchive es libre y entiende los dos formatos.

## Consecuencias
La app pasó de 8 a 15 MB. Los `.rar` antiguos están sin probar.
