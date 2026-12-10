package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.Serializable;


public class Mazo implements Serializable {
    private final List<Carta> cartas;
    private static final long serialVersionUID = 1L;

    public Mazo() {
        cartas = new ArrayList<>();
        for (Palo palo : Palo.values()) {
            if (palo == Palo.COMODIN) continue;
            for (int numero = 1; numero <= 12; numero++) {
                cartas.add(new Carta(numero, palo, FabricaDeEfectos.paraNumero(numero)));
            }
        }
        cartas.add(new Carta(0, Palo.COMODIN, TipoEfecto.ROBAR_CINCO_Y_CAMBIAR_PALO));
        cartas.add(new Carta(0, Palo.COMODIN, TipoEfecto.ROBAR_CINCO_Y_CAMBIAR_PALO));
        shuffle();
    }

    public void shuffle() {
        Collections.shuffle(this.cartas);
    }

    public Carta tomarCarta() {
        if (cartas.isEmpty()) return null;
        return cartas.remove(0);
    }

    public boolean estaVacio() {
        return cartas.isEmpty();
    }

    /**
     * Permite volver a cargar cartas en el mazo al reciclar la pila de descarte
     */
    public void agregarCarta(Carta carta) {
        if (carta != null) {
            cartas.add(carta);
        }
    }
}