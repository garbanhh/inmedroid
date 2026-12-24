---
tipo: decision
tags: [decision]
resumen: "La app no borra, mueve ni cambia nada que no haya creado ella"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D12 · La carpeta de juegos solo se lee

**Decisión:** la carpeta de juegos se lee. Solo se escribe para guardar lo que se descarga de la nube o crear la carpeta vacía de una consola y, si se pide, para dejar en ella una copia de seguridad ([[D49 La copia de seguridad en la tarjeta]]).

## Por qué
Una colección puede ser el trabajo de años, y perderla por un fallo de la app no tiene arreglo.

## Cómo se cumple
- Carátulas, partidas y listas van en la zona privada de la app.
- «Quitar de la consola» solo borra lo que la app apuntó que creó al descargarlo.
- Un archivo que ya estaba no se sobrescribe nunca.
- Las pruebas se hacen siempre con copias.
