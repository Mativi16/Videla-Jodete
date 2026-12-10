package modelo;

import ar.edu.unlu.rmimvc.observer.IObservableRemoto;
import ar.edu.unlu.rmimvc.observer.IObservadorRemoto;

import java.rmi.RemoteException;
import java.util.List;

public interface IJuego extends IObservableRemoto {
    /** Entra a la sala; en una partida empezada, vuelve a ocupar el lugar del mismo nombre. */
    void agregarJugador(String nombre, IObservadorRemoto observador) throws RemoteException;

    /** Avisa que el jugador se va. Si el cliente muere sin avisar, el servidor lo detecta solo. */
    void desconectar(String nombre) throws RemoteException;

    /** @return true si la jugada fue válida. */
    boolean jugarCarta(String nombre, int indice, boolean dijoJodete) throws RemoteException;

    void robarYPasar(String nombre) throws RemoteException;

    void elegirPalo(String nombre, Palo palo) throws RemoteException;

    /** Cada cliente pide solo su propia mano. */
    List<Carta> getMano(String nombre) throws RemoteException;

    List<Ranking.Entrada> getTop5() throws RemoteException;

    /** @return true si el servidor guardó la partida. */
    boolean guardarPartida(String nombre) throws RemoteException;

    // Las tres siguientes solo las acepta el modelo si las pide el ganador.
    void continuarPartida(String nombre) throws RemoteException;

    void reiniciarPartida(String nombre) throws RemoteException;

    void cerrarPartida(String nombre) throws RemoteException;
}