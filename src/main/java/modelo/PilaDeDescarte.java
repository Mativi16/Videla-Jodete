package modelo;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.io.Serializable;


public class PilaDeDescarte implements Serializable {
    private final Stack<Carta> cartas;
    private static final long serialVersionUID = 1L;
    public PilaDeDescarte() {
        cartas = new Stack<>();
    }
    public void ponerCarta(Carta carta) {
        cartas.push(carta);
    }
    public Carta verUltimaCarta() {
        if (cartas.isEmpty()) return null;
        return cartas.peek();
    }
    public List<Carta> getCartasMenosUltima() {
        List<Carta> copia = new ArrayList<>(this.cartas);
        if (!copia.isEmpty()) {
            copia.remove(copia.size() - 1); // Quitamos la última
        }
        return copia;
    }

    // Vacía la pila y deja solo la carta que se le pasa
    public void reiniciarCon(Carta cartaSuperior) {
        this.cartas.clear();
        this.cartas.add(cartaSuperior);
    }

}