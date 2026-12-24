---
tipo: decision
tags: [decision, emuladores, nube]
resumen: "La BIOS de Satellaview se trae del grupo propio con el primer juego, y el nombre del jugador se pone una vez para todos"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D47 · Satellaview con su BIOS y un solo nombre

**Decisión:** los juegos de Satellaview se abren desde el programa de aquel aparato, como en la época. La app pone su BIOS si está entre los juegos de quien la usa, y comparte la memoria del aparato entre todos.

## Qué era
Un accesorio de la Super Nintendo que bajaba juegos por satélite en Japón, de 1995 a 2000. Al encenderlo salía un pueblo, y cada juego se abría entrando en una casa.

## Por qué
- **Sin su BIOS (`BS-X.bin`) la pantalla se queda en negro.** El emulador la necesita aunque el juego esté entero.
- **La primera vez pide un nombre,** en japonés. Hacerlo en cada juego sería pesado.

## Cómo se hizo
- **Se reconoce por dentro** (`satellite`, en `Loader.kt`), con la misma comprobación que hace el emulador. El nombre del tema no vale: hay `.bs` también en el tema de Super Nintendo.
- **La BIOS se pone sola** si está en la carpeta de juegos, o en el grupo, entre los de Super Nintendo. En el grupo se trae con el primer juego que la necesita (`town`, en `Telegram.kt`). Si no aparece, sale el botón de siempre: [[D36 Instalar la BIOS con un botón]].
- Si hay varias, primero la que no limita cuántas veces se abre un juego (algunos venían con las veces contadas); luego, la original.
- **La memoria del aparato** se guarda con cada juego y también en `Satellaview.comun`. Un juego que aún no tiene partida empieza con una copia de esa.

La app sigue sin traer ninguna BIOS ni buscarla en internet: solo coge la que ya está entre los juegos de quien la usa.

## Cómo se juega
1. La primera vez, escribir un nombre: una letra, START, y A tres veces.
2. En el título, A. El personaje sale delante de la casa: arriba para entrar, y A.
3. Las siguientes, la partida sigue donde estaba, como en todas.

## Qué se descartó
- **Saltarse el pueblo** añadiendo una cabecera al juego. El emulador sigue arrancando desde la BIOS.
- **Una sola memoria para todos los juegos.** Al seguir una partida antigua de uno se machacaría lo guardado en otro. Por eso cada uno tiene la suya y la común solo sirve para empezar.
- **Decidir por el nombre del tema.** Quedarían fuera los que están en el de Super Nintendo.

Relacionado: [[Partida]], [[Descargas de la nube]], [[D46 Qué va en la misma consola]].
