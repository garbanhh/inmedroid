---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Cómo se conecta, qué puede pedir, cómo lee la lista y qué guarda"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Telegram

Usa **TDLib**, la pieza oficial de Telegram, que se descarga la primera vez y se comprueba con su SHA-256. → [[D15 Telegram con TDLib y la clave de cada uno]], [[D16 TDLib fabricada en GitHub]]

## Solo lee
Todo lo que se le puede pedir a Telegram está en una lista cerrada, `ALLOWED`, en `Td.kt`. Cualquier otra petición se rechaza en la propia app. No hay ninguna que escriba, cambie o borre en un grupo. (`deleteFile` borra la copia temporal de la consola, no el mensaje.)

**No se añade nada a esa lista que escriba o borre.**

## Conectar
1. La clave (`api_id` y `api_hash`) se lee de `telegram.txt`, en la carpeta de juegos.
2. Se entra con un código QR desde el móvil y, si la hay, con la contraseña, que no se guarda.
3. Se elige el grupo. Qué grupos salen: [[D17 Qué grupos de Telegram se enseñan]].

La sesión se abre cuando hace falta y se cierra a los 20 segundos de no usarla, para no gastar memoria mientras se juega. También si se sigue en su pantalla, una vez elegido el grupo.

«Desconectar» cierra la sesión en Telegram y borra lo que hay en la consola. Si Telegram no contesta en 20 segundos, se borra igual y la app lo dice: la sesión puede seguir abierta, y se cierra desde el móvil, en Ajustes → Dispositivos.

Si la sesión se cierra desde el móvil, el grupo elegido y su lista se quedan. Al volver a la pantalla de Telegram sale el código (`lapsed`, en `Telegram.kt`), y al entrar se lee solo lo nuevo. Hasta la 0.31 había que elegir el grupo otra vez y releerlo entero.

## Leer la lista
- Primero los temas; después, los archivos de cien en cien, del más nuevo al más viejo.
- La primera vez se lee entera. Si se corta, sigue por donde iba.
- Después solo lo nuevo, un par de veces al día o al pulsar «Buscar nuevos».
- Si Telegram pide esperar, se espera lo que diga.
- **Lo que alguien borra del grupo no se ve** al buscar nuevos, porque solo se pregunta por lo último. Para eso está «Quitar borrados» (`sift`): mira el grupo entero otra vez y quita de la lista lo que falta. No toca nada hasta haberlo visto todo, y si Telegram enseña menos del 90 % de lo que dice tener, lo deja como estaba. No es automático porque en un grupo enorme tarda como la primera vez.
- Si al descargar un juego resulta que ya no está, se quita solo ese.

Con un grupo enorme, además:
- Se lee por tandas de unos 15.000 archivos, y entre una y otra se cierra la conexión para soltar la memoria. → [[D31 Telegram se lee por tandas]]
- Lo leído se escribe en el disco desde una cola aparte, nunca desde el hilo que dibuja.
- Mientras se lee, la pantalla se renueva como mucho cada 2,5 segundos, y más despacio si juntar la lista cuesta.
- La lista de archivos solo está en el disco. En la memoria quedan los juegos que salen de ella.
- El tamaño total, y qué se ha descargado ya, se guardan calculados.

Un tema cuyo nombre no se reconoce se puede asignar a mano en «Temas y consolas».

El tema que se llama «BIOS» no lleva juegos: lo que hay en él se baja al acabar de leer y se pone en su consola. → [[D72 Las BIOS en su propio tema]]

## Qué se guarda
En la zona privada de la app, fuera de las copias de seguridad de Android: ver [[Datos que guarda la app]].

Descargar un juego: [[Descargas de la nube]].
