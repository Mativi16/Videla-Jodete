package Controlador;

import Modelo.Carta;
import Modelo.Notificacion;
import Vista.VistaConsola;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ControladorRemotoConsola extends ControladorRemoto {
    private static final String SEPARADOR = "\n-------------------------------------------";

    private final VistaConsola vistaConsola;
    private final ExecutorService entrada = Executors.newSingleThreadExecutor();

    public ControladorRemotoConsola(VistaConsola vista, String nombre) {
        super(vista, nombre);
        this.vistaConsola = vista;
    }

    @Override
    protected void mostrarEstado(Notificacion n) {
        // En consola el estado se imprime solo cuando es tu turno (ver pedirJugada).
    }

    @Override
    protected void turnoDeJugada(Notificacion n) {
        entrada.submit(() -> {
            try {
                pedirJugada(n);
            } catch (RuntimeException e) {
                e.printStackTrace(); // temporal: sin esto, los errores de este hilo se pierden
            }
        });
    }

    private void pedirJugada(Notificacion n) {
        List<Carta> mano = getMano();
        vistaConsola.mostrarMensaje(SEPARADOR);
        vistaConsola.mostrarCartaSuperior(n.getCartaSuperior(), n.getPaloActivo());
        vistaConsola.mostrarJugadores(n.getCartasPorJugador(), n.getJugadorActual());
        vistaConsola.mostrarMano(nombre, mano);

        while (true) {
            int opcion = vistaConsola.pedirCartaEnRed(mano.size());
            if (opcion == -1) {
                if (guardar()) return;
            } else if (opcion == 0) {
                robar();
                return;
            } else if (jugarCarta(opcion - 1)) {
                return;
            }
        }
    }

    @Override
    protected void turnoDePalo() {
        entrada.submit(() -> elegirPalo(vistaConsola.pedirNuevoPalo()));
    }

    @Override
    protected void alTerminar(Notificacion n) {
        entrada.submit(() -> {
            try {
                resolverFinDePartida(n);
            } catch (RuntimeException e) {
                e.printStackTrace(); // temporal
            }
        });
    }
}