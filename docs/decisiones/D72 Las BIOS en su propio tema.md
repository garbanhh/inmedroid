---
tipo: decision
tags: [decision, nube, emuladores]
resumen: "Las BIOS que el usuario deja en un tema de su grupo se bajan y se colocan solas"
creada: 2026-12-27
actualizada: 2026-12-27
estado: vigente
---
# D72 · Las BIOS en su propio tema

**Decisión:** si en el grupo de Telegram hay un tema que se llama «BIOS», la app baja lo que haya en él y pone cada archivo en su consola, sin preguntar nada.

## Por qué
Instalar las BIOS a mano son más de diez consolas, una a una: [[D36 Instalar la BIOS con un botón]]. Se pidió poder dejarlas todas juntas en un tema y que la app las cogiera sola. Así, además, una consola nueva o recién borrada queda lista solo con leer el grupo.

La app sigue sin buscar ninguna BIOS fuera: son las que ha subido quien la usa, a su propio grupo.

## Cómo se hizo
**El tema** se reconoce por la palabra «BIOS», en mayúsculas o minúsculas, siempre que no nombre además una consola (`biosTopic`, en `Cloud.kt`). Si en «Temas y consolas» se le elige una consola, deja de ser el de las BIOS.

**Cuándo.** Al acabar de leer el grupo: un par de veces al día, o al pulsar «Buscar nuevos» (`stock`, en `Telegram.kt`). Solo se baja lo que no se ha mirado ya. Si una BIOS puesta desaparece, se vuelve a traer.

**De qué consola es** cada archivo se sabe por lo que lleva dentro, con las mismas señas que al instalarla a mano (`biosAny`, en `Bios.kt`). Hay dos diferencias, porque aquí nadie dice de cuál es:
- En Famicom, Master System, Game Gear, Dreamcast, Atari Lynx y Atari 5200, a mano vale cualquier archivo que mida lo justo. Aquí tiene que decirlo también el nombre o, en Famicom, la suma.
- En Arcade no basta con que lleve una pieza suelta de Neo Geo. La de Neo Geo CD la lleva, y no es esa.

Si viene comprimida, se miran todas las que traiga dentro.

**Nunca cambia una que ya esté puesta.** Cuando hay varias para el mismo sitio se queda la primera: antes las que se llaman como siempre y, de las de Satellaview, la que mejor va. En PlayStation 2 y Neo Geo CD, si ya hay una, no se añade otra.

**Qué ha pasado con cada una** se ve en Ajustes → Nube → Telegram → BIOS: la consola en la que está, «Ya hay otra puesta» o «No la reconozco». Se guarda en `bios.tsv`: [[Datos que guarda la app]]. Lo que no se reconoce se vuelve a mirar cuando cambia la versión de la app, que puede haber aprendido.

## Qué se descartó
- **Preguntar de qué consola es cada una.** Era lo que se quería evitar.
- **Fiarse del nombre.** En el grupo hay más de setenta archivos que se llaman «BIOS» y son de copiadoras y trucos de Super Nintendo.
- **Buscarlas por todos los temas.** Las hay repetidas y malas entre los juegos. En su tema están las que ha elegido el usuario.
- **Que cambie las que ya hay.** Una que va bien no se arriesga.
- **Encender el logo de arranque** en las consolas que lo tienen como ajuste. Instalándola a mano sí se enciende, porque se ha pedido para esa consola.
- **Quitarla de la consola si se borra del tema.** El usuario puede estar ordenando el grupo.

## Consecuencias
- Los archivos de ese tema no salen como juegos ni cuentan entre los que no se ven.
- Una consola nueva que use BIOS tiene que reconocerse también sin decir cuál es. Hay que añadirla a las pruebas de `BiosTest`.

Relacionado: [[Telegram]], [[Nube]], [[D47 Satellaview con su BIOS y un solo nombre]].
