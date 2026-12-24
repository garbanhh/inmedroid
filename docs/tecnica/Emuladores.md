---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Cómo se descargan, dónde quedan y qué ajustes se les pone"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Emuladores

Son núcleos de Libretro que se ejecutan dentro de la app. Qué usa cada consola y por qué: [[Consolas y marcas]]. Por qué van dentro: [[D07 Emuladores dentro de la app]].

## Descarga
- Salen del [servidor oficial de Libretro](https://buildbot.libretro.com/), en la versión del procesador de la consola.
- Se descargan la primera vez que hacen falta, o todos juntos desde Ajustes.
- La versión instalada se apunta con su fecha y código; con eso se sabe si hay una más nueva.
- El código manda más que la fecha: Libretro publica cada día el mismo emulador con fecha nueva, y eso no es una actualización.
- **Al actualizar se guarda el que había,** en `<nombre>.so.antes`, para poder volver a él. → [[D44 Volver al emulador anterior]]
- Que han llegado bien lo comprueba el propio `.zip` al leerlo entero. El código de la lista del servidor no sirve: cuando publican dos versiones el mismo día, la lista y el archivo no coinciden durante horas.

Algunos necesitan archivos propios (`Extra`): PPSSPP y Dolphin, un `.zip` del mismo servidor; ARMSX2, unos archivos sueltos de su código oficial.

Los que se pueden elegir desde el menú están en [[Ajustes de los emuladores]].

## Ajustes que importan
Estos los pone la app siempre, y no salen en el menú. Cada uno costó encontrarlo. No tocar sin probar:

| Emulador | Ajuste | Sin él |
|---|---|---|
| Flycast | `reicast_vblank_pacing` | Los juegos de 30 imágenes van al doble y el sonido llega a golpes |
| Flycast | `reicast_per_content_vmus` | El juego dice que no hay tarjeta de memoria |
| melonDS DS | `melonds_jit_fast_memory` apagado | Pantalla negra en Android |
| ARMSX2 y Azahar | OpenGL en vez de Vulkan | LibretroDroid solo pinta con OpenGL |
| Virtual Boy | `vb_right_analog_to_digital` | El joystick derecho no hace de segunda cruceta |
| Azahar y Citra | Mismos ajustes, valores con distinto nombre | Se cierra al abrir |

## El de respaldo
- Arcade: si FinalBurn Neo no abre un juego, se prueba solo con MAME 2003-Plus. FinalBurn no falla: dibuja un aviso, y la app lo reconoce mirando la imagen.
- 3DS: en procesadores que no son ARM se usa Citra, porque Azahar no existe para ellos.

Las partidas guardadas de un núcleo no valen en otro, así que cada uno tiene las suyas.

Relacionado: [[Ajustes de los emuladores]], [[Puente]], [[Partida]], [[Mandos]].
