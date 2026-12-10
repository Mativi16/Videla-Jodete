package Vista;

import java.util.Arrays;
import java.util.List;

public enum OpcionFin {
    CONTINUAR("Seguir jugando esta partida"),
    REINICIAR("Nueva partida"),
    SALIR("Terminar Partida");

    private final String texto;

    OpcionFin(String texto) { this.texto = texto; }

    public String getTexto() { return texto; }

    /** Seguir esta partida solo tiene sentido si quedan jugadores suficientes. */
    public static List<OpcionFin> disponibles(boolean puedeContinuar) {
        return puedeContinuar ? Arrays.asList(values()) : Arrays.asList(REINICIAR, SALIR);
    }
}