# Jodete

Alumno: Matias Videla (196660)

Juego de cartas en red para 2 a 5 jugadores, con baraja española. Se juega con una interfaz gráfica (JavaFX) o por consola, y ambas pueden convivir en la misma partida. Está hecho en Java con arquitectura MVC y comunicación remota mediante RMI.

## Características

- Partidas de 2 a 5 jugadores conectados por red.
- Dos interfaces intercambiables: gráfica y consola.
- Menú de servidor con opciones para jugar, ver rankings y salir.
- Ranking con el top 5 de jugadores con más victorias.
- Guardado y reanudación de partidas.
- Pausa automática si un jugador se desconecta; la partida se reanuda cuando vuelve con el mismo nombre.
- Al terminar una partida se puede continuar, reiniciar o salir.

## Reglas del juego

### Objetivo

Ser el primer jugador en quedarse sin cartas.

### Preparación

- Se usa una baraja española de 50 cartas: 48 naipes (del 1 al 12 en cada palo) y 2 comodines.
- Cada jugador recibe 5 cartas al comenzar. Se da vuelta la primera carta del mazo y comienza la partida.

### Cómo se juega

- En su turno, el jugador debe descartar una carta que coincida en número o en palo con la última carta jugada.
- Si no tiene una carta para jugar, toma una carta del mazo y pasa el turno.
- Cuando el mazo se agota, se reutilizan las cartas de la pila de descarte.

### Cartas especiales

| Carta | Efecto |
|---|---|
| 2 | El jugador siguiente toma 2 cartas del mazo. |
| 4 | El jugador que la juega vuelve a jugar. |
| 7 | El jugador que la juega vuelve a jugar. |
| 10 | Permite cambiar el palo. |
| 11 | Saltea el turno del siguiente jugador. |
| 12 | Cambia el sentido del juego. Con 2 jugadores funciona como un salteo. |
| Comodín | Se puede jugar sobre cualquier carta. El jugador siguiente toma 5 cartas y quien lo juega elige el nuevo palo. |

### ¡JODETE!

Cuando a un jugador le queda una sola carta, debe anunciarlo. Si no lo hace, recibe una penalización de 2 cartas.

### Fin del juego

La partida termina cuando un jugador se descarta todas sus cartas. Ese jugador gana y suma una victoria en el ranking.

## Requisitos

- Java 24.
- Maven (se incluye el wrapper `mvnw`).
- JavaFX 21 y la librería `rmimvc`, que se obtienen como dependencias de Maven.

## Cómo ejecutar

Desde el IDE, ejecutá las clases `main` del proyecto.

1. Servidor: ejecutá `MainServidor`.
   - Elegí JUGAR e ingresá la IP del equipo, el puerto (por defecto `8888`) y la cantidad de jugadores.
   - Si hay una partida guardada, podés marcar Retomar la partida guardada.
2. Clientes: ejecutá `MainLauncherCliente` una vez por jugador.
   - Elegí la interfaz (gráfica o consola) e ingresá tu nombre, la IP y el puerto del servidor, y tu IP y puerto local.

Recomendaciones:

- Si ejecutás varios clientes desde IntelliJ, activá Allow multiple instances en la configuración de ejecución.
- Cada cliente necesita un puerto local distinto (por ejemplo `8001`, `8002`) y un nombre distinto.
- Para jugar entre computadoras distintas, usá la IP de red de cada equipo (no `127.0.0.1`) y permití Java en el firewall de Windows.

## Estructura del proyecto

```
src/main/java
├── modelo         Reglas y estado del juego (Juego, Carta, Mazo, Jugador, Reglas...)
├── persistencia   Guardado de partida y ranking (Repositorio)
├── controlador    ControladorRemoto y Narrador
├── vista          Interfaz gráfica, consola, menús y dibujo de cartas
├── red            Datos de conexión
└── main           Puntos de entrada del servidor y del cliente
src/main/resources
├── cartas         Imágenes de la baraja
├── imagenes       Fondos del menú y de la mesa
└── fuentes        Tipografías del juego
```

## Archivos que genera el juego

- `partida.sav`: partida guardada.
- `ranking.dat`: historial de victorias.

Se crean en la carpeta desde donde se ejecuta el servidor.

## Tecnologías

- Java 24
- JavaFX 21
- Java RMI (con la librería `rmimvc`)
- Maven
