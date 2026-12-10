package Controlador;

import Modelo.Notificacion;
import Vista.VistaGrafica;
import javafx.application.Platform;

public class ControladorRemotoFX extends ControladorRemoto {
    private final VistaGrafica vistaGrafica;

    public ControladorRemotoFX(VistaGrafica vista, String nombre) {
        super(vista, nombre);
        this.vistaGrafica = vista;
        vista.setAlElegirCarta(this::jugarCarta);
        vista.setAlRobar(this::robar);
        vista.setAlGuardar(this::guardar);
    }

    @Override
    protected void mostrarEstado(Notificacion n) {
        vistaGrafica.mostrarCartaSuperior(n.getCartaSuperior(), n.getPaloActivo());
        vistaGrafica.mostrarJugadores(n.getCartasPorJugador(), n.getJugadorActual());
        vistaGrafica.mostrarMano(nombre, getMano());
    }

    @Override
    protected void turnoDeJugada(Notificacion n) {
        // Nada que hacer: el jugador elige clickeando una carta o el mazo.
    }

    @Override
    protected void turnoDePalo() {
        // El callback llega por un hilo de RMI: el diálogo tiene que abrirse en el hilo de JavaFX.
        Platform.runLater(() -> elegirPalo(vistaGrafica.pedirNuevoPalo()));
    }

    @Override
    protected void alTerminar(Notificacion n) {
        Platform.runLater(() -> resolverFinDePartida(n));
    }
}