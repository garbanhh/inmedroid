---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Cómo se sabe que dos archivos son el mismo juego y qué idioma lleva cada uno"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Versiones de un juego

El porqué está en [[D34 Un juego, todas sus versiones]]. Aquí, cómo funciona.

## Del nombre a la versión
1. `tidy` limpia el nombre y deja las señas entre paréntesis: [[Nombres de los juegos]].
2. `bondOf` (en `Editions.kt`) reduce el título a letras y números, y `bond` lo convierte en un número junto con su consola. Mismo número, mismo juego.
3. `Edition.of` lee las señas: países, idiomas, traducción, revisión, disco y estado de la copia.
4. `versionsOf` junta los discos de una misma edición y ordena.

## Las maneras de escribirlo que entiende
| En el nombre | Qué es |
|---|---|
| `(Spain)`, `(S)`, `(ES)`, `(SPA)`, `(Spanish)` | De España, en español |
| `(Europe) (En,Fr,Es)`, `(EN - ES)`, `En,Fr,De,Es` | Los idiomas, uno a uno |
| `(E)`, `(EU)`, `(Europe)` | Europa, sin decir idiomas |
| `(U)`, `(J)`, `(UE)`, `(JUE)`, `(W)` | Países por su letra, solos o juntos |
| `(M5)` | Cinco idiomas, sin decir cuáles |
| `[T+Spa100%_Autor]`, `T_Eng_98_Autor` | Traducción de aficionados, y cuánto lleva traducido |
| `[T+Spa101_Autor]`, `[T+Spa050_Autor]` | Su versión, sin el punto: 1.01 y 0.50. Por debajo de 1 está sin terminar |
| `[T-Spa…]` | Una traducción de la que hay otra más nueva |
| `[!]` | Copia comprobada |
| `[b1]`, `[h1]`, `[o1]`, `[f1]`, `[t1]` | Copia con fallos, retocada o con trucos |
| `(Beta)`, `(Proto)`, `(Demo)`, `(Hack)`, `(Unl)` | Pruebas, modificados y sin licencia |

Las mismas señas sin paréntesis y con guiones bajos («`Juego_USA_Rev_1`») se entienden igual.

Lo que no se entiende no se pierde: queda en `odd`, y solo se enseña si hace falta para distinguir dos versiones que se leerían igual.

## Las partes de un juego de ordenador
En los ordenadores (`PIECED`), estas señas dicen qué trozo es, y no otra versión. Por qué: [[D65 Las partes de un juego, juntas]].

| En el nombre | Cómo sale |
|---|---|
| `(Disk 2)`, `(Disk 2 of 3)` | Disco 2 |
| `(Side A)`, `(Side 1)` | Cara A |
| `(Disk 2 Side B)` | Disco 2, cara B |
| `(Part 1 of 3)` | Parte 1 |
| `(Tape 2 Side A)` | Cinta 2, cara A |

- Solo cuenta si la seña no dice nada más: «Magic Disk 4» es una revista.
- Las caras se numeran seguidas: la A del segundo disco es la tercera.
- «Disco» y «parte» no se mezclan: un juego que está en dos partes y también en dos discos son dos versiones.
- Hay discos que se numeran desde el 0. Va el primero, y no se confunde con «sin número» (`ZERO`).
- En Amiga, los juegos preparados para disco duro se llaman todos igual, «`AlienBreed2_v1.4_AGA_0044`»: sale «Alien Breed 2», y lo demás dice qué versión es (`whdload`, en `Titles.kt`). Si es una palabra sola se separa solo a partir de tres: «SimCity» se llama así.
- En X68000 el nombre dice a veces cómo llama el juego a cada disco: «`(Disk 3 of 4)(Disk 2)`». Al cambiarlo sale así, «Disco 3 «Disk 2»», porque es lo que se pide en pantalla (`discTag`).
- En Spectrum, `(48k)`, `(128k)`, `(+2a)` y `(+3)` salen como «Para el de 128K».

## Nombres cortos
En Arcade, NAOMI, NES, Game Gear, SG-1000 y SuperGrafx hay colecciones con nombres de ocho letras («`aliensynj.zip`»). `ShortNames`, en `Names.kt`, los traduce con tres listas que van dentro de la app. La de NAOMI sale del código de Flycast, y las otras dos, de FinalBurn Neo:
- `arcade.tsv`, la de siempre;
- `naomi.tsv`, con 353 de NAOMI y Atomiswave. Dice también cuáles iban en disco, que son 105. Se renueva con `herramientas/naomi.js`;
- `cortos.tsv`, con 6.636 nombres de NES, Game Gear, SG-1000, SuperGrafx, ColecoVision, Channel F y MSX. Se renueva con `herramientas/cortos.js`.

De una colección real, los 970 nombres cortos de NES y Game Gear quedaron resueltos.

## Quién representa al juego
`Index` guarda un archivo por juego, y es el que sale en las listas. Se elige por este orden:
1. los que ya están en la consola;
2. la versión que se eligió la última vez (`picks`);
3. la que mejor encaja: español primero, luego Europa, y al final las copias con fallos.

Un archivo descargado puede tener otro nombre que el de la nube. Por eso `Index` recibe de dónde salió cada uno (`origins`) y lo cuenta como la misma versión.

## La pantalla
`Versions`, en `VersionsUi.kt`. Es la misma en los dos temas. Con L2 y R2 se salta de apartado, con X se quita una versión de la consola.

## Cuánto cuesta
En un ordenador, 56.025 archivos se reparten en 28.434 juegos en 0,2 segundos la primera vez, y en 0,03 si el número y el orden ya vienen en la lista guardada. Por eso se guardan en `preparada.tsv`: [[D32 La lista de la nube se guarda preparada]]. Las versiones de un juego se calculan al abrir su lista.

## Al tocar las reglas
Las pruebas están en `EditionsTest.kt`, `TitlesTest.kt` e `IndexTest.kt`. Con una lista real a mano, conviene mirar además tres cosas: los grupos con títulos distintos, los parecidos que se han quedado fuera y las señas que no se entienden.
