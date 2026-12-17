package modelo;

import java.io.Serializable;

public class Carta implements Serializable {
    private final int numero;
    private final Palo palo;
    private final TipoEfecto efecto;

    public Carta(int numero, Palo palo, TipoEfecto efecto) {
        this.numero = numero;
        this.palo = palo;
        this.efecto = efecto;
    }

    public void aplicarEfecto(Juego juego) { efecto.aplicar(juego); }

    public boolean esComodin() { return palo == Palo.COMODIN; }

    public int getNumero() { return numero; }
    public Palo getPalo() { return palo; }
    public TipoEfecto getEfecto() { return efecto; }

    @Override
    public String toString() {
        return esComodin() ? "¡COMODÍN!" : numero + " de " + palo;
    }
}