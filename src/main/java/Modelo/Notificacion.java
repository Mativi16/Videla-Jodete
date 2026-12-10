package Modelo;

import java.io.Serializable;
import java.util.Map;

/** Foto del estado del juego que el modelo envía a los observadores con cada evento. */
public class Notificacion implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Evento evento;
    private final Carta cartaSuperior;
    private final Palo paloActivo;
    private final String jugadorActual;
    private final boolean esperandoPalo;
    private final boolean juegoTerminado;
    private final boolean sentidoHorario;
    private final boolean puedeContinuar;
    private final boolean pausada;
    private final boolean enCurso;
    private final String ganador;
    private final String jugadorAfectado;
    private final int cantidadAfectada;
    private final int cantidadEsperada;
    private final Map<String, Integer> cartasPorJugador; // de los rivales solo se informa la cantidad

    Notificacion(Evento evento, Juego juego) {
        this.evento = evento;
        this.cartaSuperior = juego.getCartaSuperior();
        this.paloActivo = juego.getPaloActivo();
        this.jugadorActual = juego.getNombreJugadorActual(); // puede ser null en la sala de espera vacía
        this.esperandoPalo = juego.isEsperandoPalo();
        this.juegoTerminado = juego.isJuegoTerminado();
        this.sentidoHorario = juego.isSentidoHorario();
        this.puedeContinuar = juego.puedeContinuar();
        this.pausada = juego.isPausada();
        this.enCurso = juego.isEnCurso();
        this.ganador = juego.getGanador() == null ? null : juego.getGanador().getNombre();
        this.jugadorAfectado = juego.getJugadorAfectado() == null ? null : juego.getJugadorAfectado().getNombre();
        this.cantidadAfectada = juego.getCantidadAfectada();
        this.cantidadEsperada = juego.getCantidadEsperada();
        this.cartasPorJugador = juego.getCartasPorJugador();
    }

    public Evento getEvento() { return evento; }
    public Carta getCartaSuperior() { return cartaSuperior; }
    public Palo getPaloActivo() { return paloActivo; }
    public String getJugadorActual() { return jugadorActual; }
    public boolean isEsperandoPalo() { return esperandoPalo; }
    public boolean isJuegoTerminado() { return juegoTerminado; }
    public boolean isSentidoHorario() { return sentidoHorario; }
    public boolean isPuedeContinuar() { return puedeContinuar; }
    public boolean isPausada() { return pausada; }
    public boolean isEnCurso() { return enCurso; }
    public String getGanador() { return ganador; }
    public String getJugadorAfectado() { return jugadorAfectado; }
    public int getCantidadAfectada() { return cantidadAfectada; }
    public int getCantidadEsperada() { return cantidadEsperada; }
    public Map<String, Integer> getCartasPorJugador() { return cartasPorJugador; }
}