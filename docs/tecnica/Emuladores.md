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
| Beetle PCE (PC Engine) | El mando se le enchufa al empezar (`plug`) | Abre el juego y no hace caso a ningún botón |
| Genesis Plus GX (SG-1000) | El juego se le da como `.sg` | Lo toma por uno de Mega Drive |
| Beetle PCE (SuperGrafx) | El juego se le da como `.sgx` si lleva «(SGX)» | Solo reconoce los cinco oficiales |
| Beetle Cygne (WonderSwan) | `wswan_rotate_display` de pie, según el juego | La imagen sale tumbada |
| Azahar y Citra | Mismos ajustes, valores con distinto nombre | Se cierra al abrir |

## El de respaldo
- Arcade: si FinalBurn Neo no abre un juego, se prueba solo con MAME 2003-Plus. FinalBurn no falla: dibuja un aviso, y la app lo reconoce mirando la imagen.
- 3DS: en procesadores que no son ARM se usa Citra, porque Azahar no existe para ellos.

## La BIOS de NAOMI y Atomiswave
Flycast la busca **por el nombre del archivo**: primero en su carpeta (`dc`) y después junto al juego. Casi todos los juegos la llevan dentro de su `.zip`, pero ahí no la mira, y se queda en «cannot load BIOS».

Por eso `Loader` le enseña, al lado del juego, un archivo con cada nombre posible (`naomi.zip`, `awbios.zip`…, en `SEGA_BOARDS`). Si en la carpeta hay uno de verdad, es ese; si no, es el propio juego. No ocupa nada: son enlaces, no copias.

Se descartó sacar la BIOS del juego y guardarla aparte: había que saber de qué placa es cada uno, y enlazar el propio juego hace lo mismo.

Las partidas guardadas de un núcleo no valen en otro, así que cada uno tiene las suyas.

Relacionado: [[Ajustes de los emuladores]], [[Puente]], [[Partida]], [[Mandos]].
