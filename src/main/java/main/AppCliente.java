package main;

import controlador.ControladorRemoto;
import controlador.ControladorRemotoConsola;
import controlador.ControladorRemotoFX;
import red.DatosConexion;
import vista.TipoInterfaz;
import vista.VistaConsola;
import vista.VistaGrafica;
import vista.VistaMenu;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class AppCliente extends Application {
    private volatile ControladorRemoto controlador;

    @Override
    public void start(Stage primaryStage) {
        VistaMenu menu = new VistaMenu();
        TipoInterfaz tipo = menu.elegirInterfaz();
        if (tipo == null) {
            Platform.exit();
            return;
        }
        if (tipo == TipoInterfaz.CONSOLA) {
            iniciarConsola();
        } else {
            iniciarGrafica(menu);
        }
    }

    // ============================ INTERFAZ GRÁFICA ============================

    private void iniciarGrafica(VistaMenu menu) {
        DatosConexion datos = menu.pedirDatosConexion();
        if (datos == null) {
            Platform.exit();
            return;
        }

        VistaGrafica vista = new VistaGrafica();
        vista.setTitle("Jodete - " + datos.getNombre());
        vista.setOnHidden(e -> salir());

        ControladorRemotoFX nuevo = new ControladorRemotoFX(vista, datos.getNombre());
        controlador = nuevo;
        try {
            conectar(nuevo, datos);
            vista.show();
        } catch (Exception e) {
            menu.mostrarError("No se pudo conectar: " + e.getMessage());
            Platform.exit();
        }
    }

    // ============================ CONSOLA ============================

    private void iniciarConsola() {
        VistaConsola vista = new VistaConsola();
        vista.setOnHidden(e -> salir());
        vista.show();

        // La entrada bloquea hasta que el usuario escribe: no puede correr en el hilo de JavaFX
        new Thread(() -> conectarConsola(vista)).start();
    }

    private void conectarConsola(VistaConsola vista) {
        DatosConexion datos = vista.pedirDatosConexion();
        ControladorRemotoConsola nuevo = new ControladorRemotoConsola(vista, datos.getNombre());
        controlador = nuevo;
        try {
            conectar(nuevo, datos);
            vista.mostrarMensaje("Conectado. Esperando a los demás jugadores...");
        } catch (Exception e) {
            vista.mostrarMensaje("❌ No se pudo conectar: " + e.getMessage());
        }
    }

    // ============================ COMÚN ============================

    private void conectar(ControladorRemoto nuevo, DatosConexion datos) throws Exception {
        Cliente cliente = new Cliente(datos.getIpLocal(), datos.getPuertoLocal(),
                datos.getIpServidor(), datos.getPuertoServidor());
        cliente.iniciar(nuevo);
        nuevo.unirse();
    }

    /** RMI mantiene vivo el proceso: se cierra a mano, avisando antes al servidor. */
    private void salir() {
        ControladorRemoto actual = controlador;
        if (actual != null) {
            Thread aviso = new Thread(actual::desconectar);
            aviso.setDaemon(true);
            aviso.start();
            try {
                aviso.join(1500); // si el servidor no responde, no se espera más
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}