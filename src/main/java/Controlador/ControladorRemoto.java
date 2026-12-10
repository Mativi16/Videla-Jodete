package Controlador;

import Modelo.Carta;
import Modelo.Evento;
import Modelo.IJuego;
import Modelo.Notificacion;
import Modelo.Palo;
import Modelo.Reglas;
import Modelo.Ranking;
import Vista.OpcionFin;
import Vista.IVista;
import ar.edu.unlu.rmimvc.cliente.IControladorRemoto;
import ar.edu.unlu.rmimvc.observer.IObservableRemoto;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public abstract class ControladorRemoto implements IControladorRemoto {
    protected final IVista vista;
    protected final String nombre;
    private final Reglas reglas = new Reglas();
    private final Narrador narrador = new Narrador();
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
        modelo.agregarJugador(nombre);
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
        if (!(arg instanceof Notificacion)) return;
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
        if (evento == Evento.JUGADOR_CONECTADO || evento == Evento.PARTIDA_CERRADA
                || evento == Evento.PARTIDA_GUARDADA) return;



        mostrarEstado(n);
        if (n.isJuegoTerminado()) {
            alTerminar(n);
            return;
        }
        if (!n.getJugadorActual().equals(nombre)) return;

        if (n.isEsperandoPalo()) {
            if (n.getEvento() == Evento.CAMBIO_PALO) turnoDePalo();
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
        if (!esMiTurno(n)) {
            vista.mostrarMensaje(" Todavía no es tu turno.");
            return false;
        }
        if (indice < 0 || indice >= actual.size()
                || !reglas.puedeJugar(actual.get(indice), n.getCartaSuperior(), n.getPaloActivo())) {
            vista.mostrarMensaje(" Esa carta no se puede jugar.");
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
        if (!esMiTurno(ultima)) {
            vista.mostrarMensaje(" Todavía no es tu turno.");
            return;
        }
        try {
            modelo.robarYPasar(nombre);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }
    /** @return true si el servidor guardó la partida. */
    protected boolean guardar() {
        try {
            boolean guardada = modelo.guardarPartida(nombre);
            if (!guardada) {
                vista.mostrarMensaje(" La partida no se puede guardar en este momento.");
            }
            return guardada;
        } catch (RemoteException e) {
            errorDeConexion(e);
            return false;
        }
    }

    protected void elegirPalo(Palo palo) {
        try {
            modelo.elegirPalo(nombre, palo);
        } catch (RemoteException e) {
            errorDeConexion(e);
        }
    }

    private boolean esMiTurno(Notificacion n) {
        return n != null && !n.isJuegoTerminado() && !n.isEsperandoPalo()
                && n.getJugadorActual().equals(nombre);
    }

    private void errorDeConexion(RemoteException e) {
        e.printStackTrace(); // queda en la pestaña Run del IDE
        vista.mostrarMensaje(" ERROR DE COMUNICACIÓN CON EL SERVIDOR: " + e.getMessage());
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

    // ============================ LO QUE DIFIERE ENTRE INTERFACES ============================

    protected abstract void mostrarEstado(Notificacion n);
    protected abstract void turnoDeJugada(Notificacion n);
    protected abstract void turnoDePalo();
    protected abstract void alTerminar(Notificacion n);
}