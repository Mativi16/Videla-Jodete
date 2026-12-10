package Modelo;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class Ranking implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int TAMANIO_TOP = 5;

    // Sin distinguir mayúsculas: "Ana" y "ana" son la misma persona.
    private final Map<String, Integer> victorias = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public void registrarVictoria(String nombre) {
        victorias.merge(nombre.trim(), 1, Integer::sum);
    }

    /** Los mejores jugadores, de más a menos victorias (empates por orden alfabético). */
    public List<Entrada> top() {
        return victorias.entrySet().stream()
                .sorted((a, b) -> {
                    int porVictorias = Integer.compare(b.getValue(), a.getValue());
                    return porVictorias != 0 ? porVictorias : a.getKey().compareToIgnoreCase(b.getKey());
                })
                .limit(TAMANIO_TOP)
                .map(e -> new Entrada(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    public static class Entrada implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String nombre;
        private final int victorias;

        public Entrada(String nombre, int victorias) {
            this.nombre = nombre;
            this.victorias = victorias;
        }

        public String getNombre() { return nombre; }
        public int getVictorias() { return victorias; }
    }
}