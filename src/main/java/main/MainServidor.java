package main;

import modelo.Juego;
import persistencia.Repositorio;
import vista.VistaMenu;
import ar.edu.unlu.rmimvc.servidor.Servidor;
import javafx.application.Platform;

import java.util.concurrent.CompletableFuture;

public class MainServidor {
    public static void main(String[] args) {
        Repositorio repositorio = new Repositorio();
        Platform.startup(() -> { });
        Platform.setImplicitExit(false); // cerrar una ventana no apaga JavaFX por sí solo

        VistaMenu.DatosServidor datos = enJavaFX(() -> pedirConfiguracion(repositorio));
        if (datos == null) {
            Platform.exit();
            return;
        }

        try {
            Juego modelo;
            if (datos.retomar()) {
                modelo = repositorio.cargarPartida();
                modelo.restaurar(repositorio);
                System.out.println("Partida cargada. Esperando que se reconecten: "
                        + modelo.getNombresParticipantes());
            } else {
                modelo = new Juego(datos.jugadores(), repositorio);
                System.out.println("Esperando " + datos.jugadores() + " jugadores...");
            }
            new Servidor(datos.ip(), datos.puerto()).iniciar(modelo);
            System.out.println("Servidor listo en " + datos.ip() + ":" + datos.puerto() + ".");
        } catch (Exception e) {
            enJavaFX(() -> {
                new VistaMenu().mostrarError("No se pudo iniciar el servidor: " + e.getMessage());
                return null;
            });
        }
        Platform.exit();
    }

    /** Menú y formulario. @return null si se eligió salir. */
    private static VistaMenu.DatosServidor pedirConfiguracion(Repositorio repositorio) {
        VistaMenu menu = new VistaMenu();
        while (menu.mostrarMenuServidor(() -> repositorio.cargarRanking().top())) {
            VistaMenu.DatosServidor datos = menu.pedirDatosServidor(repositorio.hayPartidaGuardada());
            if (datos != null) return datos;
        }
        return null;
    }

    /** Ejecuta la tarea en el hilo de JavaFX y espera el resultado. */
    private static <T> T enJavaFX(java.util.function.Supplier<T> tarea) {
        CompletableFuture<T> resultado = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                resultado.complete(tarea.get());
            } catch (RuntimeException e) {
                resultado.completeExceptionally(e);
            }
        });
        return resultado.join();
    }
}