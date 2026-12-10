package vista;

import modelo.Carta;
import modelo.Palo;
import modelo.Ranking;

import java.util.List;
import java.util.Map;

public interface IVista {
    void mostrarMensaje(String mensaje);
    void mostrarAviso(String aviso);
    void mostrarCartaSuperior(Carta carta, Palo paloActivo);
    void mostrarMano(String dueno, List<Carta> mano);
    void mostrarJugadores(Map<String, Integer> cartasPorJugador, String jugadorActual);
    void mostrarRanking(List<Ranking.Entrada> top);
    boolean preguntarSiDijoJodete();
    Palo pedirNuevoPalo();
    OpcionFin preguntarFinDePartida(String ganador, boolean puedeContinuar, List<Ranking.Entrada> top);
}