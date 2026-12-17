package vista;

import modelo.Carta;
import modelo.Palo;
import modelo.Ranking;
import red.DatosConexion;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/** Consola simulada en una ventana: salida con colores y una línea de entrada. */
public class VistaConsola extends Stage implements IVista {
    private static final Palo[] PALOS_ELEGIBLES = {Palo.OROS, Palo.COPAS, Palo.ESPADAS, Palo.BASTOS};

    private static final String FONDO = "#1e1e2e";
    private static final String BARRA = "#181825";
    private static final String TEXTO = "#cdd6f4";
    private static final String GRIS = "#7f849c";
    private static final String DORADO = "#f9e2af";
    private static final String CIAN = "#89dceb";
    private static final String VERDE = "#a6e3a1";
    private static final String ROJO = "#f38ba8";
    private static final String AZUL = "#89b4fa";
    private static final String VIOLETA = "#cba6f7";
    private static final String NARANJA = "#fab387";

    private final TextFlow flujo = new TextFlow();
    private final ScrollPane desplazamiento = new ScrollPane(flujo);
    private final TextField entrada = new TextField();
    private final BlockingQueue<String> lineas = new LinkedBlockingQueue<>();

    public VistaConsola() {
        Label titulo = new Label("JODETE  ·  Consola");
        titulo.setMaxWidth(Double.MAX_VALUE);
        titulo.setStyle("-fx-background-color: " + BARRA + "; -fx-text-fill: " + DORADO + ";"
                + "-fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 10 16 10 16;");

        flujo.setPadding(new Insets(12));
        flujo.setLineSpacing(3);
        desplazamiento.setFitToWidth(true);
        desplazamiento.setStyle("-fx-background: " + FONDO + "; -fx-background-color: " + FONDO + ";");
        flujo.heightProperty().addListener((obs, viejo, nuevo) -> desplazamiento.setVvalue(1.0));

        entrada.setPromptText("▶ Escribí acá y presioná Enter");
        entrada.setStyle("-fx-background-color: " + BARRA + "; -fx-text-fill: " + VERDE + ";"
                + "-fx-prompt-text-fill: " + GRIS + "; -fx-font-family: 'Consolas'; -fx-font-size: 15px;"
                + "-fx-padding: 10 14 10 14; -fx-border-color: #313244 transparent transparent transparent;");
        entrada.setOnAction(e -> {
            String texto = entrada.getText();
            entrada.clear();
            linea("› " + texto, GRIS, false);
            lineas.add(texto);
        });

        BorderPane root = new BorderPane();
        root.setTop(titulo);
        root.setCenter(desplazamiento);
        root.setBottom(entrada);

        setScene(new Scene(root, 900, 640));
        setTitle("Jodete - Consola");
        setOnShown(e -> entrada.requestFocus());
    }

    // ============================ SALIDA CON COLOR ============================

    private void escribir(String texto, String color, boolean negrita) {
        Platform.runLater(() -> {
            Text fragmento = new Text(texto);
            fragmento.setFill(Color.web(color));
            fragmento.setFont(Font.font("Consolas", negrita ? FontWeight.BOLD : FontWeight.NORMAL, 15));
            flujo.getChildren().add(fragmento);
        });
    }

    private void linea(String texto, String color, boolean negrita) {
        escribir(texto + "\n", color, negrita);
    }

    private String colorDelPalo(Palo palo) {
        switch (palo) {
            case OROS:    return DORADO;
            case COPAS:   return ROJO;
            case ESPADAS: return AZUL;
            case BASTOS:  return VERDE;
            default:      return VIOLETA; // comodín
        }
    }

    // ============================ ENTRADA ============================

    /** Bloquea hasta que el usuario escribe una línea: no se puede llamar desde el hilo de JavaFX. */
    private String leerLinea() {
        try {
            return lineas.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }

    private String preguntar(String pregunta) {
        lineas.clear(); // se descarta lo que se haya tipeado fuera de turno
        escribir(pregunta, VERDE, true);
        return leerLinea().trim();
    }

    private String pedirTexto(String pregunta) {
        while (true) {
            String texto = preguntar(pregunta);
            if (!texto.isEmpty()) return texto;
            linea("No puede estar vacío.", ROJO, false);
        }
    }

    private int pedirNumero(String pregunta, int minimo, int maximo) {
        while (true) {
            try {
                int opcion = Integer.parseInt(preguntar(pregunta));
                if (opcion >= minimo && opcion <= maximo) return opcion;
                linea("Número fuera de rango. Intente nuevamente.", ROJO, false);
            } catch (NumberFormatException e) {
                linea("Entrada inválida. Ingrese un número.", ROJO, false);
            }
        }
    }

    private boolean pedirConfirmacion(String pregunta) {
        String respuesta = preguntar(pregunta + " (s/n): ").toLowerCase();
        return respuesta.equals("s") || respuesta.equals("si");
    }

    // ============================ IVista ============================

    @Override
    public void mostrarMensaje(String mensaje) {
        String limpio = mensaje.trim();
        if (limpio.matches("-+")) {
            linea(mensaje, GRIS, false);                  // separadores
        } else if (limpio.startsWith("Error")) {
            linea(mensaje, ROJO, true);                   // errores
        } else if (limpio.startsWith("¡GANÓ")) {
            linea(mensaje, DORADO, true);                 // victoria
        } else {
            linea(mensaje, TEXTO, false);
        }
    }

    @Override
    public void mostrarAviso(String aviso) {
        linea("   >>> " + aviso + " <<<", NARANJA, true);
    }

    @Override
    public void mostrarCartaSuperior(Carta carta, Palo paloActivo) {
        escribir("\nCarta superior: ", GRIS, false);
        if (carta == null) {
            escribir("NINGUNA", ROJO, true);
        } else {
            escribir(carta.toString(), colorDelPalo(carta.getPalo()), true);
        }
        if (paloActivo != null) {
            escribir("   Palo activo: ", GRIS, false);
            escribir(paloActivo.toString(), colorDelPalo(paloActivo), true);
        }
        escribir("\n", TEXTO, false);
    }

    @Override
    public void mostrarMano(String dueno, List<Carta> mano) {
        linea("\nMano de " + dueno + ":", CIAN, true);
        for (int i = 0; i < mano.size(); i++) {
            escribir("  " + (i + 1) + ") ", GRIS, false);
            linea(mano.get(i).toString(), colorDelPalo(mano.get(i).getPalo()), true);
        }
        linea("  0) Tomar carta", GRIS, false);
    }

    @Override
    public void mostrarJugadores(Map<String, Integer> cartasPorJugador, String jugadorActual) {
        escribir("Jugadores: ", GRIS, false);
        for (Map.Entry<String, Integer> e : cartasPorJugador.entrySet()) {
            boolean esActual = e.getKey().equals(jugadorActual);
            escribir((esActual ? "▶ " : "") + e.getKey(), esActual ? DORADO : AZUL, esActual);
            escribir(" (" + e.getValue() + ")   ", GRIS, false);
        }
        escribir("\n", TEXTO, false);
    }

    @Override
    public boolean preguntarSiDijoJodete() {
        return pedirConfirmacion("¿Cantaste JODETE?");
    }

    @Override
    public Palo pedirNuevoPalo() {
        linea("Seleccione el nuevo palo:", CIAN, true);
        for (int i = 0; i < PALOS_ELEGIBLES.length; i++) {
            escribir("  " + (i + 1) + ") ", GRIS, false);
            linea(PALOS_ELEGIBLES[i].toString(), colorDelPalo(PALOS_ELEGIBLES[i]), true);
        }
        int opcion = pedirNumero("Ingrese número de palo: ", 1, PALOS_ELEGIBLES.length);
        return PALOS_ELEGIBLES[opcion - 1];
    }

    @Override
    public OpcionFin preguntarFinDePartida(String ganador, boolean puedeContinuar, List<Ranking.Entrada> top) {
        linea("\n===========================================", DORADO, true);
        linea("   ¡GANÓ " + ganador.toUpperCase() + "!", DORADO, true);
        linea("===========================================", DORADO, true);
        mostrarRanking(top);

        linea("\n¿Cómo seguimos? Decidís vos, porque ganaste:", CIAN, true);
        List<OpcionFin> opciones = OpcionFin.disponibles(puedeContinuar);
        for (int i = 0; i < opciones.size(); i++) {
            escribir("  " + (i + 1) + ") ", GRIS, false);
            linea(opciones.get(i).getTexto(), TEXTO, false);
        }
        int opcion = pedirNumero("Elegí una opción: ", 1, opciones.size());
        return opciones.get(opcion - 1);
    }
    @Override
    public void mostrarRanking(List<Ranking.Entrada> top) {
        linea("\n------ TOP 5 ------", DORADO, true);
        if (top.isEmpty()) {
            linea("Todavía no hay partidas registradas.", GRIS, false);
            return;
        }
        for (int i = 0; i < top.size(); i++) {
            Ranking.Entrada e = top.get(i);
            linea((i + 1) + ". " + e.getNombre() + " - " + e.getVictorias() + " victorias", TEXTO, false);
        }
    }
    // ============================ ESPECÍFICOS DE CONSOLA ============================

    public int pedirCartaEnRed(int cantidadCartas) {
        return pedirNumero("Número de carta a jugar (0 para tomar, -1 para guardar y salir): ",
                -1, cantidadCartas);
    }

    public DatosConexion pedirDatosConexion() {
        linea("------ CONECTARSE AL SERVIDOR ------", CIAN, true);
        String ipServidor = pedirTexto("IP del servidor (127.0.0.1 si es local): ");
        int puertoServidor = pedirNumero("Puerto del servidor: ", 1024, 65535);
        String ipLocal = pedirTexto("IP de este equipo (127.0.0.1 si es local): ");
        int puertoLocal = pedirNumero("Puerto de este equipo (distinto en cada cliente): ", 1024, 65535);
        String nombre = pedirTexto("Tu nombre: ");
        return new DatosConexion(ipServidor, puertoServidor, ipLocal, puertoLocal, nombre);
    }

}