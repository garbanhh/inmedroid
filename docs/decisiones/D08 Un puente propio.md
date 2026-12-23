---
tipo: decision
tags: [decision, emuladores]
resumen: "Los arreglos a LibretroDroid se hacen en marcha, sin mantener una copia propia"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D08 · Un puente propio

**Decisión:** una biblioteca pequeña en C que sustituye unas pocas funciones mientras la app funciona.

## Por qué
LibretroDroid no estaba pensada para emuladores tan grandes: pantallas negras, juegos de varios gigas, mandos y sonido.

## Qué se descartó
- **Modificar y compilar LibretroDroid:** habría que repetirlo con cada versión nueva.
- **Copiar los juegos de disco a la app** antes de abrirlos: ocupan más de 1 GB y se tardaría minutos.

## Consecuencias
Es código delicado: depende de los nombres de las funciones de LibretroDroid. Al cambiar su versión, hay que repasar [[Puente]].
