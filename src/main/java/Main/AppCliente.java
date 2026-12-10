package Main;

import Controlador.ControladorRemotoConsola;
import Controlador.ControladorRemotoFX;
import Red.DatosConexion;
import Vista.TipoInterfaz;
import Vista.VistaConsola;
import Vista.VistaGrafica;
import Vista.VistaMenu;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class AppCliente extends Application {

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
        vista.setOnHidden(e -> System.exit(0)); // RMI mantiene vivo el proceso: se cierra al cerrar la ventana

        ControladorRemotoFX controlador = new ControladorRemotoFX(vista, datos.getNombre());
        Cliente cliente = new Cliente(datos.getIpLocal(), datos.getPuertoLocal(),
                datos.getIpServidor(), datos.getPuertoServidor());
        try {
            cliente.iniciar(controlador);
            controlador.unirse();
            vista.show();
        } catch (Exception e) {
            menu.mostrarError("No se pudo conectar: " + e.getMessage());
            Platform.exit();
        }
    }

    // ============================ CONSOLA ============================

    private void iniciarConsola() {
        VistaConsola vista = new VistaConsola();
        vista.setOnHidden(e -> System.exit(0));
        vista.show();

        // La entrada bloquea hasta que el usuario escribe: no puede correr en el hilo de JavaFX
        new Thread(() -> conectarConsola(vista)).start();
    }

    private void conectarConsola(VistaConsola vista) {
        DatosConexion datos = vista.pedirDatosConexion();
        ControladorRemotoConsola controlador = new ControladorRemotoConsola(vista, datos.getNombre());
        Cliente cliente = new Cliente(datos.getIpLocal(), datos.getPuertoLocal(),
                datos.getIpServidor(), datos.getPuertoServidor());
        try {
            cliente.iniciar(controlador);
            controlador.unirse();
            vista.mostrarMensaje("Conectado. Esperando a los demás jugadores...");
        } catch (Exception e) {
            vista.mostrarMensaje("❌ No se pudo conectar: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}