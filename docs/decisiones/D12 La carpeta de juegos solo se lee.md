---
tipo: decision
tags: [decision]
resumen: "La app no borra, mueve ni cambia nada que no haya creado ella"
creada: 2026-12-22
actualizada: 2026-12-24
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
- **El nombre no dice de quién es un archivo.** Lo que la app empieza a escribir se apunta (`Drafts`, en `a-medias.txt`) y se tacha al acabar. Al limpiar solo se borra lo apuntado. Hasta la 0.24 bastaba con que acabara en `.descargando` o `.a-medias`.
- Las pruebas se hacen siempre con copias.
