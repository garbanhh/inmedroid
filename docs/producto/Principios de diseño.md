---
tipo: producto
tags: [producto]
resumen: "Las reglas que ha ido fijando el uso real y que cualquier cambio tiene que respetar"
creada: 2026-12-23
actualizada: 2026-12-25
---
# Principios de diseño

Salen de probar la app en una consola de verdad. Antes de cambiar una pantalla, se repasan.

1. **Todo cabe en la pantalla.** Nada obliga a desplazarse. Si hay más contenido, se reparte en columnas, secciones o páginas. Solo las listas de juegos y de apps avanzan, siguiendo a lo marcado. → [[D05 Sin desplazar la pantalla]]
2. **Todo va con botones.** La pantalla táctil funciona, pero nunca hace falta.
3. **Nada tapa las pestañas.** Los avisos salen abajo, junto a la hora.
4. **Inicio es para jugar.** Últimos juegos, un juego al azar (solo en el tema Clásico) y el espacio. Nunca accesos a otras apps: para eso está su pestaña.
5. **Los emuladores van dentro.** No aparecen en el menú de Android ni se mezclan con los que se instalen aparte. → [[D07 Emuladores dentro de la app]]
6. **Un solo menú de juego**, igual para todas las consolas. Lo que cambia de una a otra son los ajustes de sus pestañas. → [[D28 Ajustes por pestañas]]
   - Un ajuste que no hace nada no se enseña, y ninguno puede dejar un juego sin abrir. → [[D29 Un ajuste nunca deja un juego sin abrir]]
7. **La carpeta de juegos es sagrada.** No se borra, mueve ni cambia nada que no haya creado la propia app. → [[D12 La carpeta de juegos solo se lee]]
8. **Frases que entiende cualquiera.** Nada de «núcleo», «error 404» o «permiso denegado»: qué pasa y qué hacer.
9. **Carátulas antes que listas.** Se reconoce antes una portada que un nombre.
10. **Lo que ya se puede hacer no se pierde al actualizar**: juegos, partidas, favoritos y carátulas se conservan siempre.

## Tamaños en los que hay que mirar cada cambio
| Pantalla | Por qué |
|---|---|
| 640×480 | La [[Consola de referencia]], una Anbernic RG 405M (4:3). La más difícil |
| 720×720 | Consolas cuadradas |
| 1920×1080 | Retroid Pocket y parecidas |

Y en los dos temas, Clásico y Con detalle: [[D33 Un tema con más detalle]]. En el segundo, nada salta ni desaparece de golpe: [[D61 Nada salta ni desaparece de golpe]].

Cómo se cambian en la consola virtual: [[Pruebas]].
