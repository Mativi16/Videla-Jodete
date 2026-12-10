package Modelo;

import java.util.Map;

public final class FabricaDeEfectos {
    private static final Map<Integer, TipoEfecto> EFECTOS_POR_NUMERO = Map.of(
            2, TipoEfecto.ROBAR_DOS,
            4, TipoEfecto.REPETIR_TURNO,
            7, TipoEfecto.REPETIR_TURNO,
            10, TipoEfecto.CAMBIO_PALO,
            11, TipoEfecto.SALTEAR,
            12, TipoEfecto.CAMBIO_SENTIDO
    );

    private FabricaDeEfectos() { }

    public static TipoEfecto paraNumero(int numero) {
        return EFECTOS_POR_NUMERO.getOrDefault(numero, TipoEfecto.SIN_EFECTO);
    }
}