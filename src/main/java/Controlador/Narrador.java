package Controlador;

import Modelo.Evento;
import Modelo.Notificacion;

import java.util.EnumSet;
import java.util.Set;

/** Traduce los eventos del modelo a texto. Lo comparten la consola y la gráfica. */
public class Narrador {
    private static final Set<Evento> AVISOS = EnumSet.of(
            Evento.CARTAS_ROBADAS, Evento.CAMBIO_PALO, Evento.PALO_ELEGIDO,
            Evento.CAMBIO_SENTIDO, Evento.REPETIR_TURNO, Evento.SALTEAR_JUGADOR,
            Evento.PENALIZACION);

    /** Los avisos son los eventos de cartas con efecto, que merecen destacarse. */
    public boolean esAviso(Evento evento) {
        return AVISOS.contains(evento);
    }

    /** @return el texto del evento, o null si no se informa. */
    public String describir(Notificacion n) {
        String actual = n.getJugadorActual();

        switch (n.getEvento()) {
            case JUGADOR_CONECTADO:
            return n.getJugadorAfectado() + " se conectó ("
                    + n.getCantidadAfectada() + "/" + n.getCantidadEsperada() + ").";
            case PARTIDA_REANUDADA:
                return "▶ Se retoma la partida. Turno de " + actual + ".";
            case PARTIDA_GUARDADA:
                return  n.getJugadorAfectado() + " guardó la partida. Para retomarla, el servidor la carga "
                        + "y los jugadores se reconectan con el mismo nombre. Ya podés cerrar la ventana.";
            case INICIO_PARTIDA:
                return "¡Comienza la partida! Empieza " + actual + ".";
            case CARTA_JUGADA:
                return actual + " jugó " + n.getCartaSuperior() + ".";
            case CARTA_TOMADA:
                return actual + " tomó una carta del mazo.";
            case CARTAS_ROBADAS:
                return "¡" + n.getJugadorAfectado() + " debe robar " + n.getCantidadAfectada() + " cartas!";
            case CAMBIO_PALO:
                return "¡Cambio de palo! " + actual + " elige el nuevo palo.";
            case PALO_ELEGIDO:
                return "El palo activo ahora es " + n.getPaloActivo() + ".";
            case CAMBIO_SENTIDO:
                return describirCambioDeSentido(n, actual);
            case REPETIR_TURNO:
                return "¡" + actual + " juega de nuevo!";
            case SALTEAR_JUGADOR:
                // En este momento el turno actual es el del jugador salteado.
                return "¡Se saltea el turno de " + actual + "!";
            case PENALIZACION:
                return "¡" + n.getJugadorAfectado() + " no cantó JODETE! Toma "
                        + n.getCantidadAfectada() + " cartas de penalización.";
            case AVANCE_TURNO:
                return "Turno de " + actual + ".";
            case JUEGO_TERMINADO:
                return "🏆 ¡Ganó " + n.getGanador() + "!";
            case PARTIDA_CERRADA:
                return  n.getGanador() + " terminó la partida. ¡Gracias por jugar! Ya podés cerrar la ventana.";
            default:
                return null;
        }
    }

    private String describirCambioDeSentido(Notificacion n, String actual) {
        String sentido = n.isSentidoHorario() ? "horario ➡️" : "anti-horario ⬅️";
        String texto = "¡Cambio de sentido! Ahora el juego va en sentido " + sentido + ".";
        if (n.getCartasPorJugador().size() == 2) {
            texto += " " + actual + " juega de nuevo.";
        }
        return texto;
    }
}