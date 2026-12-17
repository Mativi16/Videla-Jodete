package modelo;

import java.util.*;
import java.io.Serializable;

public class Jugador implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String nombre;
    private final List<Carta> mano;
    public Jugador(String nombre) {
        this.nombre = nombre;
        mano = new ArrayList<>();
    }
    public void vaciarMano() {
        mano.clear();
    }
    public void agregarCarta(Carta unaCarta) {
        mano.add(unaCarta);
    }
    public List<Carta> getMano() {
        return mano;
    }
    public boolean sinCartas() {
        return mano.isEmpty();
    }
    public String getNombre() {
        return nombre;
    }
}
