package modelo;

import java.io.Serializable;

public class Reglas implements Serializable {
    private static final long serialVersionUID = 1L;
    public boolean puedeJugar(Carta cartaAJugar, Carta cartaSuperior, Palo paloActivo) {
        if (cartaAJugar == null || cartaSuperior == null) return false;
        if (cartaAJugar.esComodin()) return true;
        Palo paloAEmparejar = (paloActivo != null) ? paloActivo : cartaSuperior.getPalo();
        return cartaAJugar.getPalo() == paloAEmparejar
                || cartaAJugar.getNumero() == cartaSuperior.getNumero();
    }

}
