package persistencia;

import modelo.Juego;
import modelo.Ranking;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class Repositorio {
    private static final Path ARCHIVO_PARTIDA = Paths.get("partida.sav");
    private static final Path ARCHIVO_RANKING = Paths.get("ranking.dat");

    // ============================ PARTIDA ============================

    public void guardarPartida(Juego juego) {
        if (!juego.puedeGuardarse()) {
            throw new IllegalStateException("La partida no se puede guardar en este momento.");
        }
        escribir(ARCHIVO_PARTIDA, juego);
    }

    public boolean hayPartidaGuardada() {
        return Files.exists(ARCHIVO_PARTIDA);
    }

    public Juego cargarPartida() {
        return leer(ARCHIVO_PARTIDA, Juego.class);
    }

    public void borrarPartida() {
        try {
            Files.deleteIfExists(ARCHIVO_PARTIDA);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo borrar la partida guardada.", e);
        }
    }

    // ============================ RANKING ============================

    public void guardarRanking(Ranking ranking) {
        escribir(ARCHIVO_RANKING, ranking);
    }

    public Ranking cargarRanking() {
        if (!Files.exists(ARCHIVO_RANKING)) return new Ranking();
        try {
            return leer(ARCHIVO_RANKING, Ranking.class);
        } catch (IllegalStateException e) {
            return new Ranking(); // archivo dañado: se empieza de cero antes que cerrar el programa
        }
    }

    // ============================ ENTRADA / SALIDA ============================

    private void escribir(Path archivo, Object objeto) {
        Path temporal = Paths.get(archivo + ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporal)))) {
                out.writeObject(objeto);
            }
            Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar " + archivo, e);
        }
    }

    private <T> T leer(Path archivo, Class<T> tipo) {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(archivo)))) {
            return tipo.cast(in.readObject());
        } catch (IOException | ClassNotFoundException | LinkageError e) {
            throw new IllegalStateException("No se pudo leer " + archivo, e);
        }
    }
}