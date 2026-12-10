package Controlador;

import Modelo.Carta;
import Modelo.Evento;
import Modelo.IJuego;
import Modelo.Notificacion;
import Modelo.Palo;
import Modelo.Ranking;
import Modelo.Reglas;
import Vista.IVista;
import Vista.OpcionFin;
import ar.edu.unlu.rmimvc.cliente.IControladorRemoto;
import ar.edu.unlu.rmimvc.observer.IObservableRemoto;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public abstract class ControladorRemoto implements IControladorRemoto {
    private static final int SEGUNDOS_ENTRE_CONTROLES = 3;

    protected final IVista vista;
    protected final String nombre;
    private final Reglas reglas = new Reglas();
    private final Narrador narrador = new Narrador();
    private final AtomicBoolean conexionPerdida = new AtomicBoolean(false);
    private ScheduledExecutorService control;
    private IJuego modelo;
    private volatile Notificacion ultima;
    private volatile List<Carta> mano = new ArrayList<>();

    protected ControladorRemoto(IVista vista, String nombre) {
        this.vista = vista;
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

    protected boolean sinConexion() {
        return conexionPerdida.get();
    }

    protected boolean estaPausada() {
        Notificacion n = ultima;
        return n != null && n.isPausada();
    }

    // ============================ NOTIFICACIONES DEL MODELO ============================

    @Override
    public void actualizar(IObservableRemoto modeloRemoto, Object arg) {
        try {
            procesar(arg);
        } catch (RuntimeException e) {
            e.printStackTrace(); // temporal: para ver dónde falla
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

    protected List<Carta> getMano() {
        return mano;
    }

    // ============================ ACCIONES DEL JUGADOR ============================

    /** @return true si el modelo aceptó la jugada. */
    protected boolean jugarCarta(int indice) {
        Notificacion n = ultima;
        List<Carta> actual = mano;
        if (!puedeActuarAhora(n)) return false;

        if (indice < 0 || indice >= actual.size()
                || !reglas.puedeJugar(actual.get(indice), n.getCartaSuperior(), n.getPaloActivo())) {
            vista.mostrarMensaje("❌ Esa carta no se puede jugar.");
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

    protected void robar() {
        if (!puedeActuarAhora(ultima)) return;
        try {
            modelo.robarYPasar(nombre);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    protected void elegirPalo(Palo palo) {
        try {
            modelo.elegirPalo(nombre, palo);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    /** @return true si el servidor guardó la partida. */
    protected boolean guardar() {
        try {
            boolean guardada = modelo.guardarPartida(nombre);
            if (!guardada) {
                vista.mostrarMensaje("❌ La partida no se puede guardar en este momento.");
            }
            return guardada;
        } catch (RemoteException e) {
            errorDeConexion(e);
            return false;
        }
    }

    /** Se ejecuta en el hilo que corresponda a cada interfaz (lo decide alTerminar en las subclases). */
    protected void resolverFinDePartida(Notificacion n) {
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
            vista.mostrarMensaje("⏸ La partida está en pausa.");
            return false;
        }
        if (!esMiTurno(n)) {
            vista.mostrarMensaje("❌ Todavía no es tu turno.");
            return false;
        }
        return true;
    }

    private boolean esMiTurno(Notificacion n) {
        return n != null && n.isEnCurso() && !n.isJuegoTerminado() && !n.isEsperandoPalo()
                && !n.isPausada() && nombre.equals(n.getJugadorActual());
    }

    private void errorDeConexion(RemoteException e) {
        e.printStackTrace();
        vista.mostrarMensaje("❌ Error de comunicación con el servidor: " + e.getMessage());
    }

    // ============================ LO QUE DIFIERE ENTRE INTERFACES ============================

    protected abstract void mostrarEstado(Notificacion n);
    protected abstract void turnoDeJugada(Notificacion n);
    protected abstract void turnoDePalo();
    protected abstract void alTerminar(Notificacion n);
}