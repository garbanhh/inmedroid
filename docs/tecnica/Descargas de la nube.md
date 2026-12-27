---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Qué pasa al elegir un juego de la nube, con comprimidos, trozos y discos"
creada: 2026-12-23
actualizada: 2026-12-25
---
# Descargas de la nube

Si el juego tiene varias versiones, primero se elige una. → [[D34 Un juego, todas sus versiones]]

1. Entra en una cola. Se baja uno cada vez. Los discos de una misma versión van seguidos, y la ficha dice por cuál va. Con el primero ya se puede empezar a jugar: el aviso dice «ya está el disco 1 de 2», y «listo para jugar» solo sale cuando están todos.
2. Se mira si hay sitio: hace falta el tamaño del juego más 200 MB, y también en la memoria de la consola si los juegos van en una tarjeta.
3. TDLib lo baja a la memoria de la app y se copia a la carpeta de su consola con el nombre `….descargando`. Solo al terminar recibe el suyo, para que nadie lo tome por un juego entero. Mientras tanto está apuntado como de la app: si queda un resto, solo se quita si consta ahí. → [[D12 La carpeta de juegos solo se lee]]
4. Sale en la lista al momento, sin volver a mirar la carpeta.

Si Telegram corta la descarga, se sigue sola desde donde iba (`fetch`, en `Telegram.kt`). Si se corta tres veces más sin avanzar nada, se avisa. Cuando a un juego en la consola le falta un disco, su ficha lleva el botón «Versiones», y desde ahí se pide.

Sigue con la pantalla apagada y mientras se juega (`Downloads.kt`). Si la app se cierra, continúa donde iba.

## Verlas, pausarlas y quitarlas
En Ajustes → Nube → «Descargas». → [[D50 Pausar sin perder lo bajado]]
- **En pausa** no se borra nada de lo que ha llegado, tampoco al limpiar los restos. Se queda en pausa al cerrar la app, hasta que se diga «Seguir».
- **Al quitar una** se borra lo que llevaba. Tarda unos segundos en notarse en el espacio, porque antes hay que cerrar la conexión con Telegram.
- **Las que fallan** se quedan en la lista con su causa, y con A se prueba otra vez.
- El tiempo que falta sale de los últimos segundos (`Stream`, en `Flow.kt`).

## Comprimidos
Se abren al llegar y **solo se queda el juego**. → [[D18 Descomprimir al descargar]]
- **Conserva el nombre de la nube.** Si dentro hay un solo archivo, se guarda con ese nombre, salvo que ya haya partidas con el de dentro. Si hay varias pistas, los archivos no cambian y es la app la que recuerda el nombre. → [[D35 El juego se llama como en la nube]]
- `.zip` y `.7z`: si el emulador los abre así, se dejan.
- **El `.zip` se abre con Commons Compress**, no con lo que trae Android. Casi todos los de más de 1,8 GB llevan al final una ficha para archivos grandes (ZIP64), y Android los da por rotos aunque estén bien. → [[Problemas y soluciones]]
- `.rar`: con libarchive (`Rar.kt`), también en partes. Si falta la última, los datos se acaban sin avisar; por eso se cuentan los bytes.
- `.001`, `.002`…: se pegan.
- **Un `.zip` dentro de un `.rar`** se abre también, sin guardarlo antes (`nested`, en `Cloud.kt`). Así vienen muchos de Wii. La primera pasada, la que mira qué hay, se para en cuanto da con el juego: si no, habría que leer 4 GB dos veces.
- Los de Arcade, NAOMI y Atomiswave no se abren: su emulador necesita el `.zip`.

## Lo que se trae además
- De un `.cue`, `.gdi` o `.m3u`, los archivos que nombra.
- En Arcade, la BIOS de la placa y el juego original, si están en el grupo.
- **En Satellaview, la BIOS del aparato,** con el primer juego que la necesita y si está entre los de Super Nintendo del grupo. Se elige la mejor de las que haya. Si no puede ser, el juego se queda igual y al abrirlo se pide. → [[D47 Satellaview con su BIOS y un solo nombre]]
- **En ColecoVision y Channel F, su BIOS,** igual: con el primer juego y si está en su tema. → [[D36 Instalar la BIOS con un botón]]
- Las que estén en el tema «BIOS» no esperan a ningún juego: [[D72 Las BIOS en su propio tema]].
- **En NAOMI, el disco,** si el juego iba en uno. El `.zip` solo trae su llave: si el disco no está en el grupo, se dice cuál falta y no se baja nada.

## Cuando no sirve
Protegido con contraseña, incompleto, sin ningún juego dentro, en `.cia` o cifrado: se explica la causa, se borra lo bajado y no se deja nada a medias. Lo mismo si está dañado o si se acaba el sitio.

## Que quepa de verdad
El tamaño del paso 2 es el del archivo comprimido, y al abrirlo puede ocupar mucho más. Por eso también se vigila al escribir:
- **Cada 32 MB** se mira cuánto queda. Con menos de 100 MB se para, se borra lo escrito y se avisa: «No queda sitio para este juego».
- **Al terminar** se obliga a Android a guardarlo en el disco (`fsync`) antes de dar el juego por bueno. En la carpeta de juegos, con la memoria llena, acepta lo que se le escribe y tira lo que no cabe sin decir nada. Un juego de 4,6 GB quedó en 2 GB, con su tamaño entero a la vista y «listo para jugar».
- **La lista de lo descargado** se escribe aparte y luego se cambia por la buena. Antes, con la memoria llena se quedaba vacía, y la app ya no dejaba quitar esos juegos.

Se descartó preguntar el tamaño antes de abrir: en un `.7z` o un `.rar` partido puede no saberse hasta el final.

## Que no se quede nada ocupando sitio
Lo que baja TDLib va a una carpeta de la app que no se ve en ningún sitio, y un juego puede ocupar varios gigas. Se borra siempre que falle algo que no sea la conexión.

Si se corta la conexión, lo que ha llegado se guarda una hora, por si se vuelve a pedir. Y al abrir la app, o al cerrarse la conexión con Telegram, si no hay nada en la cola se borra lo que quede ahí (`sweep`, en `Telegram.kt`). Así se recupera también lo que dejaron las versiones anteriores.

## Quitarlo de la consola
«Quitar de la consola» borra solo lo que la app creó al descargarlo, archivo por archivo. La carpeta, solo si queda vacía: si hay algo más, se deja y se dice. Lo que no se pueda borrar sigue apuntado, para volver a probar.

Antes de preguntar mira si el juego sigue en el grupo (`still`, en `Telegram.kt`), porque alguien puede haberlo borrado. → [[D43 Quitar un juego y nada más]]

Solo sale en los juegos que vinieron de ahí. Si el juego va en varios discos, los quita todos. En la lista de versiones se hace con X, y solo quita esa.
