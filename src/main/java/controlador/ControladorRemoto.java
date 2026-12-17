package controlador;

import modelo.Carta;
import modelo.Evento;
import modelo.IJuego;
import modelo.Notificacion;
import modelo.Palo;
import modelo.Ranking;
import modelo.Reglas;
import vista.IVista;
import vista.OpcionFin;
import vista.VistaConsola;
import vista.VistaGrafica;
import javafx.application.Platform;
import ar.edu.unlu.rmimvc.cliente.IControladorRemoto;
import ar.edu.unlu.rmimvc.observer.IObservableRemoto;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Controlador único: sirve tanto a la vista gráfica como a la de consola. */
public class ControladorRemoto implements IControladorRemoto {
    private static final int SEGUNDOS_ENTRE_CONTROLES = 3;

    private static final Logger LOG = Logger.getLogger(ControladorRemoto.class.getName());
    private static final String SEPARADOR = "\n-------------------------------------------";

    private final IVista vista;
    private final VistaGrafica grafica;   // solo una de las dos vistas específicas está presente
    private final VistaConsola consola;
    private final String nombre;
    private final ExecutorService entrada = Executors.newSingleThreadExecutor(); // la consola bloquea esperando al usuario
    private final Reglas reglas = new Reglas();
    private final Narrador narrador = new Narrador();
    private final AtomicBoolean conexionPerdida = new AtomicBoolean(false);
    private ScheduledExecutorService control;
    private IJuego modelo;
    private volatile Notificacion ultima;
    private volatile List<Carta> mano = new ArrayList<>();

    public ControladorRemoto(VistaGrafica vista, String nombre) {
        this.vista = vista;
        this.grafica = vista;
        this.consola = null;
        this.nombre = nombre;
        vista.setAlElegirCarta(this::jugarCarta);
        vista.setAlRobar(this::robar);
        vista.setAlGuardar(this::guardar);
    }

    public ControladorRemoto(VistaConsola vista, String nombre) {
        this.vista = vista;
        this.grafica = null;
        this.consola = vista;
        this.nombre = nombre;
    }

    // ============================ CONEXIÓN ============================

    @Override
    public <T extends IObservableRemoto> void setModeloRemoto(T modeloRemoto) {
        this.modelo = (IJuego) modeloRemoto;
    }

    /** Se anota en la sala. Se llama después de que el Cliente enlazó el controlador con el modelo. */
    public void unirse() throws RemoteException {
        modelo.agregarJugador(nombre, this);
        vigilarServidor();
    }

    /** Avisa al servidor que este jugador se va. Si el servidor ya no responde, no pasa nada. */
    public void desconectar() {
        try {
            modelo.desconectar(nombre);
        } catch (Exception e) {
            // el servidor ya no está, o ya nos dio de baja
        }
    }

    /** Consulta liviana cada pocos segundos: si falla, el servidor se cayó. */
    private void vigilarServidor() {
        control = Executors.newSingleThreadScheduledExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "control-del-servidor");
            hilo.setDaemon(true);
            return hilo;
        });
        control.scheduleWithFixedDelay(() -> {
            try {
                modelo.getMano(nombre);
            } catch (RemoteException e) {
                servidorCaido();
            }
        }, SEGUNDOS_ENTRE_CONTROLES, SEGUNDOS_ENTRE_CONTROLES, TimeUnit.SECONDS);
    }

    private void servidorCaido() {
        if (conexionPerdida.compareAndSet(false, true)) {
            control.shutdown();
            vista.mostrarAviso("Se perdió la conexión con el servidor. Cerrá la ventana para salir.");
        }
    }

    // ============================ NOTIFICACIONES DEL MODELO ============================

    @Override
    public void actualizar(IObservableRemoto modeloRemoto, Object arg) {
        try {
            procesar(arg);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Error al procesar una notificación", e);
        }
    }

    private void procesar(Object arg) {
        if (!(arg instanceof Notificacion)) return; // por ejemplo, el latido que manda el servidor
        Notificacion n = (Notificacion) arg;
        ultima = n;

        try {
            mano = modelo.getMano(nombre);
        } catch (RemoteException e) {
            errorDeConexion(e);
            return;
        }

        String texto = narrador.describir(n);
        if (texto != null) {
            if (narrador.esAviso(n.getEvento())) {
                vista.mostrarAviso(texto);
            } else {
                vista.mostrarMensaje(texto);
            }
        }

        Evento evento = n.getEvento();
        if (evento == Evento.JUGADOR_CONECTADO || evento == Evento.JUGADOR_DESCONECTADO
                || evento == Evento.PARTIDA_CERRADA || evento == Evento.PARTIDA_GUARDADA) return;

        mostrarEstado(n);
        if (n.isJuegoTerminado()) {
            alTerminar(n);
            return;
        }
        if (n.isPausada() || !nombre.equals(n.getJugadorActual())) return;

        if (n.isEsperandoPalo()) {
            if (evento == Evento.CAMBIO_PALO) turnoDePalo();
        } else if (evento == Evento.INICIO_PARTIDA || evento == Evento.AVANCE_TURNO
                || evento == Evento.PARTIDA_REANUDADA) {
            turnoDeJugada(n);
        }
    }

    private List<Carta> getMano() {
        return mano;
    }

    // ============================ ACCIONES DEL JUGADOR ============================

    /** @return true si el modelo aceptó la jugada. */
    private boolean jugarCarta(int indice) {
        Notificacion n = ultima;
        List<Carta> actual = mano;
        if (!puedeActuarAhora(n)) return false;

        if (indice < 0 || indice >= actual.size()
                || !reglas.puedeJugar(actual.get(indice), n.getCartaSuperior(), n.getPaloActivo())) {
            vista.mostrarMensaje("Error: esa carta no se puede jugar.");
            return false;
        }
        // Si después de jugar queda una sola carta, hay que cantar JODETE
        boolean dijoJodete = actual.size() != 2 || vista.preguntarSiDijoJodete();
        try {
            return modelo.jugarCarta(nombre, indice, dijoJodete);
        } catch (RemoteException e) {
            errorDeConexion(e);
            return false;
        }
    }

    private void robar() {
        if (!puedeActuarAhora(ultima)) return;
        try {
            modelo.robarYPasar(nombre);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    private void elegirPalo(Palo palo) {
        try {
            modelo.elegirPalo(nombre, palo);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    /** @return true si el servidor guardó la partida. */
    private boolean guardar() {
        try {
            boolean guardada = modelo.guardarPartida(nombre);
            if (!guardada) {
                vista.mostrarMensaje("Error: la partida no se puede guardar en este momento.");
            }
            return guardada;
        } catch (RemoteException e) {
            errorDeConexion(e);
            return false;
        }
    }

    private void resolverFinDePartida(Notificacion n) {
        List<Ranking.Entrada> top;
        try {
            top = modelo.getTop5();
        } catch (RemoteException e) {
            errorDeConexion(e);
            return;
        }

        if (!n.getGanador().equals(nombre)) {
            vista.mostrarRanking(top);
            vista.mostrarMensaje("Esperando que " + n.getGanador() + " decida cómo seguir...");
            return;
        }

        OpcionFin opcion = vista.preguntarFinDePartida(n.getGanador(), n.isPuedeContinuar(), top);
        try {
            switch (opcion) {
                case CONTINUAR:
                    modelo.continuarPartida(nombre);
                    break;
                case REINICIAR:
                    modelo.reiniciarPartida(nombre);
                    break;
                default:
                    modelo.cerrarPartida(nombre);
            }
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    private boolean puedeActuarAhora(Notificacion n) {
        if (n != null && n.isPausada()) {
            vista.mostrarMensaje("La partida está en pausa.");
            return false;
        }
        if (!esMiTurno(n)) {
            vista.mostrarMensaje("Error: todavía no es tu turno.");
            return false;
        }
        return true;
    }

    private boolean esMiTurno(Notificacion n) {
        return n != null && n.isEnCurso() && !n.isJuegoTerminado() && !n.isEsperandoPalo()
                && !n.isPausada() && nombre.equals(n.getJugadorActual());
    }

    private void errorDeConexion(RemoteException e) {
        LOG.log(Level.WARNING, "Error de comunicación con el servidor", e);
        vista.mostrarMensaje("Error: no hay comunicación con el servidor: " + e.getMessage());
    }

    // ============================ LO QUE DIFIERE ENTRE INTERFACES ============================

    /** La gráfica redibuja todo; la consola imprime el estado solo cuando es tu turno. */
    private void mostrarEstado(Notificacion n) {
        if (grafica == null) return;
        grafica.mostrarCartaSuperior(n.getCartaSuperior(), n.getPaloActivo());
        grafica.mostrarJugadores(n.getCartasPorJugador(), n.getJugadorActual());
        grafica.mostrarMano(nombre, getMano());
    }

    /** En la gráfica se juega clickeando; en la consola hay que preguntar. */
    private void turnoDeJugada(Notificacion n) {
        if (consola == null) return;
        entrada.submit(() -> {
            try {
                pedirJugada(n);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Error al pedir la jugada", e);
            }
        });
    }

    private void pedirJugada(Notificacion n) {
        List<Carta> mano = getMano();
        consola.mostrarMensaje(SEPARADOR);
        consola.mostrarCartaSuperior(n.getCartaSuperior(), n.getPaloActivo());
        consola.mostrarJugadores(n.getCartasPorJugador(), n.getJugadorActual());
        consola.mostrarMano(nombre, mano);

        while (true) {
            int opcion = consola.pedirCartaEnRed(mano.size());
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

    private void turnoDePalo() {
        if (consola != null) {
            entrada.submit(() -> elegirPalo(consola.pedirNuevoPalo()));
        } else {
            // El callback llega por un hilo de RMI: el diálogo tiene que abrirse en el hilo de JavaFX
            Platform.runLater(() -> elegirPalo(grafica.pedirNuevoPalo()));
        }
    }

    private void alTerminar(Notificacion n) {
        if (consola != null) {
            entrada.submit(() -> {
                try {
                    resolverFinDePartida(n);
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "Error al resolver el fin de la partida", e);
                }
            });
        } else {
            Platform.runLater(() -> resolverFinDePartida(n));
        }
    }
}