package Vista;
import Modelo.Ranking;
import Modelo.Carta;
import Modelo.Jugador;
import Modelo.Palo;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.LinkedHashMap;
import java.util.Map;


import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class VistaGrafica extends Stage implements IVista {
    private static final double ANCHO_MANO = 96;
    private static final double ALTO_MANO = 140;
    private static final double ANCHO_MESA = 120;
    private static final double ALTO_MESA = 175;

    private static final String FONDO_MESA =
            "-fx-background-color: radial-gradient(center 50% 50%, radius 80%, #1f6b3a, #0d3b20);";
    private static final String ESTILO_PANEL =
            "-fx-background-color: rgba(0,0,0,0.30); -fx-background-radius: 14;";

    private final Label lblTurno = new Label("JODETE");
    private final Label lblPalo = new Label("PALO ACTIVO: ---");
    private final StackPane zonaPila = new StackPane();
    private final HBox contenedorMano = new HBox(10);
    private final ListView<String> logEventos = new ListView<>();
    private final Button btnMazo = new Button("ROBAR\nDEL MAZO");
    private final Button btnGuardar = new Button("Guardar y salir");
    private final VBox zonaAvisos = new VBox(6);
    private final Label lblJugadores = new Label();

    private IntConsumer alElegirCarta = i -> { };

    public VistaGrafica() {
        BorderPane root = new BorderPane();
        root.setStyle(FONDO_MESA);
        root.setTop(armarEncabezado());
        root.setCenter(armarMesa());
        root.setRight(armarLog());
        root.setBottom(armarMano());

        setScene(new Scene(root, 1100, 720));
        setMinWidth(900);
        setMinHeight(620);
        setTitle("Jodete");
    }

    // ============================ ARMADO DE LA PANTALLA ============================

    private VBox armarEncabezado() {
        Label titulo = new Label("J O D E T E");
        titulo.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: #ffd700;"
                + "-fx-effect: dropshadow(gaussian, black, 6, 0.5, 0, 2);");
        lblTurno.setStyle("-fx-font-size: 20px; -fx-text-fill: white;");
        lblJugadores.setStyle("-fx-font-size: 15px; -fx-text-fill: #ffd700;");

        VBox encabezado = new VBox(4, titulo, lblTurno, lblJugadores);
        encabezado.setAlignment(Pos.CENTER);
        encabezado.setPadding(new Insets(16, 0, 4, 0));
        return encabezado;
    }

    private VBox armarMesa() {
        btnMazo.setPrefSize(ANCHO_MESA, ALTO_MESA);
        btnMazo.setCursor(Cursor.HAND);
        btnMazo.setStyle("-fx-background-color: linear-gradient(to bottom right, #1d3f8f, #0e1f4d);"
                + "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 15px;"
                + "-fx-text-alignment: center; -fx-background-radius: 12;"
                + "-fx-border-color: white; -fx-border-width: 3; -fx-border-radius: 12;");
        btnMazo.setEffect(new DropShadow(12, Color.BLACK));
        agregarEfectoHover(btnMazo, -6);

        lblPalo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;"
                + "-fx-padding: 6 16 6 16; -fx-background-radius: 20; -fx-background-color: #555;");

        HBox cartas = new HBox(40, btnMazo, zonaPila);
        cartas.setAlignment(Pos.CENTER);

        zonaAvisos.setAlignment(Pos.BOTTOM_CENTER);
        zonaAvisos.setMinHeight(110); // reserva el lugar para que la mesa no "salte"

        VBox mesa = new VBox(22, zonaAvisos, cartas, lblPalo);
        mesa.setAlignment(Pos.CENTER);
        return mesa;
    }

    private VBox armarLog() {
        Label titulo = new Label("Historial");
        titulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");

        logEventos.setStyle("-fx-control-inner-background: transparent; -fx-background-color: transparent;");
        logEventos.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String texto, boolean vacio) {
                super.updateItem(texto, vacio);
                setText(vacio ? null : texto);
                setWrapText(true);
                setPrefWidth(0);
                setStyle("-fx-background-color: transparent; -fx-text-fill: #e8f5e9; -fx-font-size: 13px;");
            }
        });
        VBox.setVgrow(logEventos, Priority.ALWAYS);

        btnGuardar.setMaxWidth(Double.MAX_VALUE);
        btnGuardar.setCursor(Cursor.HAND);
        btnGuardar.setStyle("-fx-background-color: #ffd700; -fx-text-fill: #3a2a00;"
                + "-fx-font-weight: bold; -fx-background-radius: 10;");

        VBox panel = new VBox(8, titulo, logEventos, btnGuardar);
        panel.setPadding(new Insets(12));
        panel.setPrefWidth(270);
        panel.setStyle(ESTILO_PANEL);
        BorderPane.setMargin(panel, new Insets(10, 16, 10, 0));
        return panel;
    }

    private ScrollPane armarMano() {
        contenedorMano.setAlignment(Pos.CENTER);
        contenedorMano.setPadding(new Insets(26, 20, 16, 20));

        ScrollPane scroll = new ScrollPane(contenedorMano);
        scroll.setFitToHeight(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: rgba(0,0,0,0.30);");
        scroll.viewportBoundsProperty().addListener((obs, viejo, nuevo) ->
                contenedorMano.setMinWidth(nuevo.getWidth()));
        return scroll;
    }

    // ============================ CALLBACKS HACIA EL CONTROLADOR ============================

    public void setAlElegirCarta(IntConsumer accion) { this.alElegirCarta = accion; }

    public void setAlRobar(Runnable accion) { btnMazo.setOnAction(e -> accion.run()); }

    public void setAlGuardar(Runnable accion) { btnGuardar.setOnAction(e -> accion.run()); }

    // ============================ IVista ============================

    @Override
    public void mostrarMensaje(String mensaje) {
        Platform.runLater(() -> logEventos.getItems().add(0, mensaje));
    }

    @Override
    public void mostrarRanking(List<Ranking.Entrada> top) {
        Platform.runLater(() -> {
            Alert dialogo = new Alert(Alert.AlertType.INFORMATION, textoRanking(top), ButtonType.CLOSE);
            dialogo.setTitle("Ranking");
            dialogo.setHeaderText("🏆 TOP 5");
            dialogo.show(); // sin bloquear: la partida puede seguir mientras está abierto
        });
    }

    @Override
    public OpcionFin preguntarFinDePartida(String ganador, boolean puedeContinuar, List<Ranking.Entrada> top) {
        Map<ButtonType, OpcionFin> botones = new LinkedHashMap<>();
        for (OpcionFin opcion : OpcionFin.disponibles(puedeContinuar)) {
            ButtonBar.ButtonData tipo = (opcion == OpcionFin.SALIR)
                    ? ButtonBar.ButtonData.CANCEL_CLOSE
                    : ButtonBar.ButtonData.OK_DONE;
            botones.put(new ButtonType(opcion.getTexto(), tipo), opcion);
        }

        Alert dialogo = new Alert(Alert.AlertType.NONE, "", botones.keySet().toArray(new ButtonType[0]));
        dialogo.setTitle("Fin de la partida");
        dialogo.setHeaderText("🏆 ¡Ganaste, " + ganador + "!");
        dialogo.setContentText("¿Cómo seguimos? Decidís vos.\n\n🏆 TOP 5\n" + textoRanking(top));

        return dialogo.showAndWait().map(botones::get).orElse(OpcionFin.SALIR);
    }

    private String textoRanking(List<Ranking.Entrada> top) {
        if (top.isEmpty()) return "Todavía no hay partidas registradas.";
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < top.size(); i++) {
            Ranking.Entrada e = top.get(i);
            texto.append(i + 1).append(". ").append(e.getNombre())
                    .append(" - ").append(e.getVictorias()).append(" victorias\n");
        }
        return texto.toString().trim();
    }

    @Override
    public void mostrarAviso(String aviso) {
        Platform.runLater(() -> {
            logEventos.getItems().add(0, "⚡ " + aviso);

            Label cartel = new Label(aviso);
            cartel.setStyle("-fx-background-color: #ffd700; -fx-text-fill: #3a2a00;"
                    + "-fx-font-size: 16px; -fx-font-weight: bold;"
                    + "-fx-padding: 6 18 6 18; -fx-background-radius: 20;");
            cartel.setEffect(new DropShadow(8, Color.BLACK));
            zonaAvisos.getChildren().add(cartel);

            FadeTransition desvanecer = new FadeTransition(Duration.seconds(0.6), cartel);
            desvanecer.setToValue(0);
            desvanecer.setOnFinished(e -> zonaAvisos.getChildren().remove(cartel));
            new SequentialTransition(new PauseTransition(Duration.seconds(3)), desvanecer).play();
        });
    }

    @Override
    public void mostrarCartaSuperior(Carta carta, Palo paloActivo) {
        Platform.runLater(() -> {
            zonaPila.getChildren().setAll(carta != null
                    ? crearCarta(carta, ANCHO_MESA, ALTO_MESA)
                    : new Label("---"));

            lblPalo.setText("PALO ACTIVO: " + (paloActivo != null ? paloActivo : "---"));
            String color = paloActivo != null ? colorDelPalo(paloActivo) : "#555555";
            lblPalo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;"
                    + "-fx-padding: 6 16 6 16; -fx-background-radius: 20;"
                    + "-fx-background-color: " + color + ";");
        });
    }

    @Override
    public void mostrarMano(String dueno, List<Carta> mano) {
        List<Carta> copia = new ArrayList<>(mano); // copia: se dibuja más tarde
        Platform.runLater(() -> {
            lblTurno.setText("Mano de " + dueno + "  ·  " + copia.size() + " cartas");
            contenedorMano.getChildren().clear();
            for (int i = 0; i < copia.size(); i++) {
                final int indice = i;
                StackPane carta = crearCarta(copia.get(i), ANCHO_MANO, ALTO_MANO);
                carta.setCursor(Cursor.HAND);
                carta.setOnMouseClicked(e -> alElegirCarta.accept(indice));
                agregarEfectoHover(carta, -18);
                contenedorMano.getChildren().add(carta);
            }
        });
    }
    @Override
    public void mostrarJugadores(Map<String, Integer> cartasPorJugador, String jugadorActual) {
        StringBuilder texto = new StringBuilder();
        for (Map.Entry<String, Integer> e : cartasPorJugador.entrySet()) {
            if (texto.length() > 0) texto.append("   ·   ");
            texto.append(e.getKey().equals(jugadorActual) ? "▶ " : "")
                    .append(e.getKey()).append(" (").append(e.getValue()).append(")");
        }
        Platform.runLater(() -> lblJugadores.setText(texto.toString()));
    }


    @Override
    public boolean preguntarSiDijoJodete() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "¿Cantaste JODETE?", ButtonType.YES, ButtonType.NO);
        alert.setTitle("Regla del Jodete");
        alert.setHeaderText("¡Te queda una sola carta!");
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    @Override
    public Palo pedirNuevoPalo() {
        ButtonType oros = new ButtonType("OROS");
        ButtonType copas = new ButtonType("COPAS");
        ButtonType espadas = new ButtonType("ESPADAS");
        ButtonType bastos = new ButtonType("BASTOS");

        Alert dialogo = new Alert(Alert.AlertType.NONE, "", oros, copas, espadas, bastos);
        dialogo.setTitle("Cambio de palo");
        dialogo.setHeaderText("Elegí el nuevo palo para la mesa:");

        ButtonType elegido = dialogo.showAndWait().orElse(oros);
        if (elegido == copas) return Palo.COPAS;
        if (elegido == espadas) return Palo.ESPADAS;
        if (elegido == bastos) return Palo.BASTOS;
        return Palo.OROS;
    }


    // ============================ DISEÑO DE CARTAS ============================

    private StackPane crearCarta(Carta carta, double ancho, double alto) {
        String color = colorDelPalo(carta.getPalo());

        Label banda = new Label(carta.esComodin() ? "COMODÍN" : carta.getPalo().toString());
        banda.setMaxWidth(Double.MAX_VALUE);
        banda.setAlignment(Pos.CENTER);
        banda.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-font-size: " + (ancho * 0.12) + "px;"
                + "-fx-padding: 5 0 5 0; -fx-background-radius: 7 7 0 0;");

        Label numero = new Label(carta.esComodin() ? "★" : String.valueOf(carta.getNumero()));
        numero.setStyle("-fx-font-size: " + (ancho * 0.55) + "px; -fx-font-weight: bold;"
                + "-fx-text-fill: " + color + ";");
        StackPane centro = new StackPane(numero);
        VBox.setVgrow(centro, Priority.ALWAYS);

        VBox contenido = new VBox(banda, centro);
        contenido.setStyle("-fx-background-color: #fffdf5; -fx-background-radius: 10;"
                + "-fx-border-color: " + color + "; -fx-border-width: 3; -fx-border-radius: 10;");

        StackPane tarjeta = new StackPane(contenido);
        tarjeta.setPrefSize(ancho, alto);
        tarjeta.setMinSize(ancho, alto);
        tarjeta.setMaxSize(ancho, alto);
        tarjeta.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.6)));
        return tarjeta;
    }

    private String colorDelPalo(Palo palo) {
        switch (palo) {
            case OROS:    return "#d99a00";
            case COPAS:   return "#c0392b";
            case ESPADAS: return "#2c6fbb";
            case BASTOS:  return "#2e8b57";
            default:      return "#8e44ad"; // comodín
        }
    }

    private void agregarEfectoHover(Node nodo, double desplazamiento) {
        nodo.setOnMouseEntered(e -> nodo.setTranslateY(desplazamiento));
        nodo.setOnMouseExited(e -> nodo.setTranslateY(0));
    }
}