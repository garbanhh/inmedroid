---
tipo: decision
tags: [decision, nube, rendimiento]
resumen: "Cada 15.000 archivos se cierra la conexión y se abre otra, y se devuelve a Android la memoria que sobra"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D31 · Telegram se lee por tandas

**Decisión:** al leer un grupo enorme, cada 150 páginas (unos 15.000 archivos) se cierra TDLib y se abre otra vez. Al cerrarla se le dice a Android que recupere la memoria.

## Por qué
TDLib guarda en la memoria todos los mensajes que lee y no los suelta hasta que se cierra. Con 110.000 archivos la app llegaba a **498 MB**, de los que 412 eran de TDLib. La [[Consola de referencia]] tiene 4 GB para todo.

Y cerrarla no bastaba. A los 45 segundos seguía ocupando 362 MB: la app solo usaba 20, pero el resto se lo quedaba «por si acaso». Es como trabaja el repartidor de memoria de Android.

## Qué se descartó
- **Activar la base de datos de mensajes de TDLib** (`use_message_database`), que sí le deja soltar los viejos. Escribiría todos los mensajes en el disco de la consola: más lento, más desgaste, y guardaría cosas que la app no necesita.
- **Leer en otro proceso** y cerrarlo al acabar. Funciona, pero obliga a pasar todo de un proceso a otro.
- **Pedirle a TDLib que olvide antes** (`setOption`). No hace caso si no hay base de datos, y habría que ampliar la lista de lo que se puede pedir. → [[Telegram]]

## Cómo se hizo
- `read` devuelve `true` cuando lleva una tanda (`LEG`), y quien la llama cierra y vuelve a empezar. La lectura ya sabía seguir por donde iba, así que no hizo falta más.
- Al elegir el grupo se suelta la conexión con la que se buscó. Al principio no se hacía: seguía abierta, las tandas no cerraban nada y la memoria subía igual. Solo pasaba en la primera lectura, que es justo la que importa, y se vio al probarla desde cero.
- Si a la vez se está descargando un juego, no se cierra: se sigue leyendo con la misma conexión.
- `Puente.trim` llama a `mallopt(M_PURGE)`. Existe desde Android 9; en Android 8 no hace nada.
- Con el grupo ya elegido, la conexión se cierra a los 20 segundos aunque se siga en la pantalla de Telegram. Antes se quedaba abierta.
- La app tampoco guarda ya en memoria la lista de archivos, solo los juegos que salen de ella. Se lee del disco cuando hace falta.

## Consecuencias
- Cada tanda cuesta volver a conectar: un segundo o dos.
- Las medidas están en [[Rendimiento]].
