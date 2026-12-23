---
tipo: proceso
tags: [proceso]
resumen: "Los pasos exactos para sacar una versión y las cosas que no pueden fallar"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Publicar una versión

> [!warning] Lo publicado llega a todo el que tenga la app
> Se prueba antes en la consola virtual, siempre con la versión final y no con la de pruebas.

## Pasos
1. Subir `versionCode` (el número que manda) y `versionName` en `app/build.gradle.kts`.
2. `gradle testDebugUnitTest` y `gradle assembleRelease`.
3. Probarla en 640×480: arrancar, moverse, abrir un juego.
4. Escribir `novedades.txt`: **cuatro frases cortas**, cada una con un guion delante. De unas 50 letras como mucho: a 640×480 tiene que caber cada una en una línea, y si no, se pierde el principio.
5. `sh herramientas/publicar.sh <apk> novedades.txt salida`, que deja el `.apk` y el `.dm` con su nombre, y `version.txt`. El `.apk` se coge de la carpeta donde lo deja la compilación, porque el `.dm` está a su lado.
6. Buscar datos personales en el código nuevo y dentro de la app.
7. Apuntarlo aquí: una nota en `versiones`, su línea en [[Historia]] y lo que haya cambiado en las demás. `node herramientas/notas.js`.
8. Guardar el código y subirlo.
9. `gh release create vX.Y salida/Inmedroid-X.Y.apk salida/Inmedroid-X.Y.dm salida/version.txt`.
10. Desde la versión anterior, pulsar «Actualizar» y ver que conserva todo.

## Lo que no puede cambiar nunca
- El identificador `app.cartucho`.
- **La firma.** Sin ella, quien ya tenga la app no puede actualizar. No está en el repositorio, no se publica, y hay que tener una copia guardada.
- `versionCode` siempre sube.
- La versión previa `tdlib-1.8.71` no se borra: la app descarga de ahí la pieza de Telegram.

## Si algo sale mal
- Las novedades se pueden corregir volviendo a subir `version.txt` con `--clobber`. GitHub tarda unos minutos en servir la nueva.
- Si la app dice que ya tiene la última justo después de publicar, hay que esperar unos minutos: GitHub tarda en dar la nueva.
- Si la versión tiene un fallo, se publica otra con un número mayor. Volver atrás no se puede: Android no instala un número menor.

Relacionado: [[Actualizaciones]], [[D13 Nombre nuevo, identificador de siempre]].
