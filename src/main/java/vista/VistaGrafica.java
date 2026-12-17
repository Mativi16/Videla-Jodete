package vista;

import modelo.Carta;
import modelo.Palo;
import modelo.Ranking;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntConsumer;

public class VistaGrafica extends Stage implements IVista {
    private static final double ESCALA_MANO = 1.8;
    private static final double ESCALA_MESA = 1.6;

    private static final String RUTA_FONDO_MESA = "/imagenes/fondo.jpeg";
    private static final String FONDO_MESA =
            "-fx-background-color: radial-gradient(center 50% 50%, radius 80%, #1f6b3a, #0d3b20);";
    private static final String ESTILO_PANEL =
            "-fx-background-color: rgba(28, 16, 8, 0.62); -fx-background-radius: 14;";

    private final Label lblTurno = new Label("JODETE");
    private final HBox zonaJugadores = new HBox(10);
    private final Label lblPalo = new Label("PALO ACTIVO: ---");
    private final StackPane zonaPila = new StackPane();
    private final VBox zonaMazo = new VBox(8);
    private final VBox zonaAvisos = new VBox(6);
    private final HBox contenedorMano = new HBox(10);
    private final ListView<String> logEventos = new ListView<>();
    private final Button btnGuardar = new Button("Guardar partida");

    private IntConsumer alElegirCarta = i -> { };

    public VistaGrafica() {
        BorderPane root = new BorderPane();
        aplicarFondoMesa(root);
        root.setTop(armarEncabezado());
        root.setCenter(armarMesa());
        root.setRight(armarLog());
        root.setBottom(armarMano());

        setScene(new Scene(root, 1280, 820));
        Fuentes.aplicar(getScene());
        setMinWidth(1000);
        setMinHeight(720);
        setTitle("Jodete");
    }

    // ============================ ARMADO DE LA PANTALLA ============================

    private VBox armarEncabezado() {
        lblTurno.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #fff7e6;"
                + "-fx-background-color: rgba(28, 16, 8, 0.58); -fx-padding: 4 16 4 16; -fx-background-radius: 16;");
        zonaJugadores.setAlignment(Pos.CENTER);

        VBox encabezado = new VBox(6, lblTurno, zonaJugadores);
        encabezado.setAlignment(Pos.CENTER);
        // El logo del fondo ocupa el 21% superior y se estira con la ventana
        encabezado.paddingProperty().bind(Bindings.createObjectBinding(
                () -> new Insets(getHeight() > 0 ? getHeight() * 0.22 : 172, 0, 4, 0), heightProperty()));
        return encabezado;
    }

    private VBox armarMesa() {
        // El mazo se dibuja como una pila de cartas boca abajo y se clickea para robar
        StackPane mazoVisual = new StackPane();
        for (int i = 2; i >= 0; i--) {
            Node dorso = CartaView.dorso(ESCALA_MESA);
            dorso.setTranslateX(-i * 3);
            dorso.setTranslateY(-i * 3);
            mazoVisual.getChildren().add(dorso);
        }
        zonaMazo.getChildren().addAll(mazoVisual, etiquetaDeMesa("ROBAR"));
        zonaMazo.setAlignment(Pos.CENTER);
        zonaMazo.setCursor(Cursor.HAND);
        agregarEfectoHover(zonaMazo, -8);

        VBox zonaCartaSuperior = new VBox(8, zonaPila, etiquetaDeMesa("EN MESA"));
        zonaCartaSuperior.setAlignment(Pos.CENTER);

        HBox cartas = new HBox(50, zonaMazo, zonaCartaSuperior);
        cartas.setAlignment(Pos.CENTER);

        estilizarPalo(null);

        zonaAvisos.setAlignment(Pos.BOTTOM_CENTER);
        zonaAvisos.setFillWidth(false); // el cartel se ajusta al texto y no se estira
        zonaAvisos.setMinHeight(46); // reserva el lugar para que la mesa no "salte"

        VBox mesa = new VBox(12, zonaAvisos, cartas, lblPalo);
        mesa.setAlignment(Pos.CENTER);
        return mesa;
    }

    private VBox armarLog() {
        Label titulo = new Label("HISTORIAL");
        titulo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");

        logEventos.setStyle("-fx-control-inner-background: transparent; -fx-background-color: transparent;");
        logEventos.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String texto, boolean vacio) {
                super.updateItem(texto, vacio);
                setText(vacio ? null : texto);
                setWrapText(true);
                setPrefWidth(0);
                setStyle("-fx-background-color: transparent; -fx-text-fill: #fff7e6; -fx-font-size: 13px;");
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
        BorderPane.setMargin(panel, new Insets(28, 28, 20, 0));
        return panel;
    }

    private ScrollPane armarMano() {
        contenedorMano.setAlignment(Pos.CENTER);
        contenedorMano.setPadding(new Insets(24, 20, 18, 20));

        ScrollPane scroll = new ScrollPane(contenedorMano);
        scroll.setFitToHeight(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: rgba(28, 16, 8, 0.45);");
        scroll.viewportBoundsProperty().addListener((obs, viejo, nuevo) ->
                contenedorMano.setMinWidth(nuevo.getWidth()));
        return scroll;
    }

    // ============================ CALLBACKS HACIA EL CONTROLADOR ============================

    public void setAlElegirCarta(IntConsumer accion) { this.alElegirCarta = accion; }

    public void setAlRobar(Runnable accion) { zonaMazo.setOnMouseClicked(e -> accion.run()); }

    public void setAlGuardar(Runnable accion) { btnGuardar.setOnAction(e -> accion.run()); }

    // ============================ IVista ============================

    @Override
    public void mostrarMensaje(String mensaje) {
        Platform.runLater(() -> logEventos.getItems().add(0, mensaje));
    }

    @Override
    public void mostrarAviso(String aviso) {
        Platform.runLater(() -> {
            logEventos.getItems().add(0, "" + aviso);

            Label cartel = new Label(aviso);
            cartel.setWrapText(true);
            cartel.setMaxWidth(560);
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
                    ? CartaView.frente(carta, ESCALA_MESA)
                    : new Label("---"));
            estilizarPalo(paloActivo);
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
                Node carta = CartaView.frente(copia.get(i), ESCALA_MANO);
                carta.setCursor(Cursor.HAND);
                carta.setOnMouseClicked(e -> alElegirCarta.accept(indice));
                agregarEfectoHover(carta, -18);
                contenedorMano.getChildren().add(carta);
            }
        });
    }

    @Override
    public void mostrarJugadores(Map<String, Integer> cartasPorJugador, String jugadorActual) {
        Map<String, Integer> copia = new LinkedHashMap<>(cartasPorJugador);
        Platform.runLater(() -> {
            zonaJugadores.getChildren().clear();
            for (Map.Entry<String, Integer> e : copia.entrySet()) {
                boolean esActual = e.getKey().equals(jugadorActual);
                Label ficha = new Label((esActual ? "▶ " : "") + e.getKey() + "  ·  " + e.getValue());
                ficha.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 4 14 4 14;"
                        + "-fx-background-radius: 16;"
                        + (esActual
                        ? "-fx-background-color: #ffd700; -fx-text-fill: #3a2a00;"
                        : "-fx-background-color: rgba(28, 16, 8, 0.60); -fx-text-fill: #fff7e6;"));
                zonaJugadores.getChildren().add(ficha);
            }
        });
    }

    @Override
    public void mostrarRanking(List<Ranking.Entrada> top) {
        Platform.runLater(() -> {
            Stage dialogo = new Stage();
            Button btnCerrar = botonDialogo("CERRAR", "#1e568a", "#286dae", "#fffaf0", "#c99a3b");
            btnCerrar.setDefaultButton(true);
            btnCerrar.setCancelButton(true);
            btnCerrar.setOnAction(e -> dialogo.close());

            armarDialogo(dialogo, "RANKING", "TOP 5", "Mejores jugadores históricos",
                    Modality.NONE, armarTarjetaRanking(top), btnCerrar);
            dialogo.show(); // sin bloquear: la partida puede seguir mientras está abierto
        });
    }

    @Override
    public boolean preguntarSiDijoJodete() {
        AtomicBoolean dijoJodete = new AtomicBoolean(false);
        Stage dialogo = new Stage();

        Button btnSi = botonDialogo("SÍ, CANTÉ JODETE", "#1e568a", "#286dae", "#fffaf0", "#c99a3b");
        btnSi.setDefaultButton(true);
        btnSi.setOnAction(e -> {
            dijoJodete.set(true);
            dialogo.close();
        });

        Button btnNo = botonDialogo("NO CANTÉ", "#a93226", "#c0392b", "#fffaf0", "#7b241c");
        btnNo.setCancelButton(true);
        btnNo.setOnAction(e -> dialogo.close());

        armarDialogo(dialogo, "Regla del Jodete", "¡TE QUEDA UNA SOLA CARTA!",
                "¿Cantaste JODETE antes de bajar?", Modality.APPLICATION_MODAL, null, btnNo, btnSi);
        Platform.runLater(btnSi::requestFocus);
        dialogo.showAndWait();
        return dijoJodete.get();
    }

    @Override
    public Palo pedirNuevoPalo() {
        AtomicReference<Palo> elegido = new AtomicReference<>(Palo.OROS);
        Stage dialogo = new Stage();

        Palo[] palos = {Palo.OROS, Palo.COPAS, Palo.ESPADAS, Palo.BASTOS};
        GridPane grilla = new GridPane();
        grilla.setHgap(12);
        grilla.setVgap(12);
        grilla.setAlignment(Pos.CENTER);

        for (int i = 0; i < palos.length; i++) {
            Palo palo = palos[i];
            Button boton = botonPalo(palo);
            boton.setOnAction(e -> {
                elegido.set(palo);
                dialogo.close();
            });
            grilla.add(boton, i % 2, i / 2);
        }

        armarDialogo(dialogo, "Cambio de palo", "CAMBIO DE PALO",
                "Elegí el nuevo palo para la mesa", Modality.APPLICATION_MODAL, grilla);
        dialogo.showAndWait();
        return elegido.get();
    }

    @Override
    public OpcionFin preguntarFinDePartida(String ganador, boolean puedeContinuar, List<Ranking.Entrada> top) {
        AtomicReference<OpcionFin> elegido = new AtomicReference<>(OpcionFin.SALIR);
        Stage dialogo = new Stage();

        VBox botones = new VBox(10);
        botones.setAlignment(Pos.CENTER);
        botones.setMaxWidth(310);
        for (OpcionFin opcion : OpcionFin.disponibles(puedeContinuar)) {
            boolean esSalir = opcion == OpcionFin.SALIR;
            Button boton = esSalir
                    ? botonDialogo(opcion.getTexto(), "#f2e5c8", "#e7d4ab", "#7d352b", "#c88c82")
                    : botonDialogo(opcion.getTexto(), "#1e568a", "#286dae", "#fffaf0", "#c99a3b");
            boton.setMaxWidth(Double.MAX_VALUE);
            if (esSalir) boton.setCancelButton(true);
            boton.setOnAction(e -> {
                elegido.set(opcion);
                dialogo.close();
            });
            botones.getChildren().add(boton);
        }

        VBox cuerpo = new VBox(16, armarTarjetaRanking(top), botones);
        cuerpo.setAlignment(Pos.CENTER);

        armarDialogo(dialogo, "Fin de la partida", "¡GANASTE, " + ganador.toUpperCase(Locale.ROOT) + "!",
                "¿Cómo seguimos? Decidís vos.", Modality.APPLICATION_MODAL, cuerpo);
        dialogo.showAndWait();
        return elegido.get();
    }

    // ============================ AUXILIARES ============================

    private void armarDialogo(Stage dialogo, String tituloVentana, String encabezadoTexto, String subtituloTexto,
                              Modality modalidad, Node cuerpo, Button... botones) {
        if (getScene() != null) {
            dialogo.initOwner(this);
        }
        dialogo.initModality(modalidad);
        dialogo.setResizable(false);
        dialogo.setTitle(tituloVentana);

        Label titulo = new Label(encabezadoTexto);
        titulo.setWrapText(true);
        titulo.setMaxWidth(360);
        titulo.setStyle("-fx-font-family: 'Alegreya SC'; -fx-font-size: 20px; -fx-font-weight: bold;"
                + "-fx-text-fill: #3a2416; -fx-alignment: center;");

        Region separador = new Region();
        separador.setPrefSize(180, 2);
        separador.setMaxWidth(180);
        separador.setStyle("-fx-background-color: #c99a3b;");

        VBox contenido = new VBox(12, titulo, separador);
        contenido.setAlignment(Pos.CENTER);

        if (subtituloTexto != null && !subtituloTexto.isEmpty()) {
            Label subtitulo = new Label(subtituloTexto);
            subtitulo.setWrapText(true);
            subtitulo.setMaxWidth(360);
            subtitulo.setStyle("-fx-font-size: 14px; -fx-text-fill: #6d543b; -fx-alignment: center;");
            contenido.getChildren().add(subtitulo);
        }
        if (cuerpo != null) {
            contenido.getChildren().add(cuerpo);
        }
        if (botones.length > 0) {
            HBox filaBotones = new HBox(12, botones);
            filaBotones.setAlignment(Pos.CENTER);
            filaBotones.setPadding(new Insets(4, 0, 0, 0));
            contenido.getChildren().add(filaBotones);
        }

        StackPane marcoInterno = new StackPane(contenido);
        marcoInterno.setPadding(new Insets(24, 28, 24, 28));
        marcoInterno.setStyle("-fx-background-color: #faf2e0;"
                + "-fx-border-color: #c99a3b; -fx-border-width: 2.5;");

        StackPane marcoExterno = new StackPane(marcoInterno);
        marcoExterno.setPadding(new Insets(5));
        marcoExterno.setStyle("-fx-background-color: #4b2b18;");

        dialogo.setScene(new Scene(marcoExterno));
        Fuentes.aplicar(dialogo.getScene());
    }

    private VBox armarTarjetaRanking(List<Ranking.Entrada> top) {
        Label tituloTop = new Label("TOP 5");
        tituloTop.setStyle("-fx-font-family: 'Alegreya SC'; -fx-font-size: 14px; -fx-font-weight: bold;"
                + "-fx-text-fill: #3a2416;");

        VBox tarjeta = new VBox(8, tituloTop);
        tarjeta.setAlignment(Pos.CENTER);
        tarjeta.setPadding(new Insets(12, 16, 12, 16));
        tarjeta.setMinWidth(300);
        tarjeta.setStyle("-fx-background-color: rgba(255, 251, 242, 0.90);"
                + "-fx-border-color: #c99a3b; -fx-border-width: 1.5;"
                + "-fx-border-radius: 12; -fx-background-radius: 12;");

        if (top.isEmpty()) {
            Label vacio = new Label("Todavía no hay partidas registradas.");
            vacio.setStyle("-fx-font-size: 13px; -fx-text-fill: #6d543b;");
            tarjeta.getChildren().add(vacio);
            return tarjeta;
        }

        String[] coloresPuesto = {"#d99a00", "#7f8c8d", "#b87333", "#6d543b", "#6d543b"};
        for (int i = 0; i < top.size(); i++) {
            Ranking.Entrada entrada = top.get(i);
            Label puesto = new Label("#" + (i + 1));
            puesto.setMinWidth(30);
            puesto.setAlignment(Pos.CENTER);
            puesto.setStyle("-fx-background-color: " + coloresPuesto[Math.min(i, coloresPuesto.length - 1)] + ";"
                    + "-fx-text-fill: #fffaf0; -fx-font-weight: bold; -fx-font-size: 12px;"
                    + "-fx-padding: 2 7 2 7; -fx-background-radius: 10;");

            Label nombre = new Label(entrada.getNombre());
            nombre.setMaxWidth(Double.MAX_VALUE);
            nombre.setStyle("-fx-font-size: 13.5px; -fx-font-weight: bold; -fx-text-fill: #3a2416;");
            HBox.setHgrow(nombre, Priority.ALWAYS);

            Label victorias = new Label(entrada.getVictorias() + (entrada.getVictorias() == 1 ? " victoria" : " victorias"));
            victorias.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #6d543b;"
                    + "-fx-background-color: #f2e5c8; -fx-padding: 2 9 2 9; -fx-background-radius: 10;");

            HBox fila = new HBox(10, puesto, nombre, victorias);
            fila.setAlignment(Pos.CENTER_LEFT);
            tarjeta.getChildren().add(fila);
        }
        return tarjeta;
    }

    private Button botonPalo(Palo palo) {
        String color = colorDelPalo(palo);
        Label etiqueta = new Label(palo.name());
        etiqueta.setStyle("-fx-font-family: 'Alegreya SC'; -fx-font-size: 14px; -fx-font-weight: bold;"
                + "-fx-text-fill: #3a2416;");

        VBox interior = new VBox(6, CartaView.iconoPalo(palo, 38), etiqueta);
        interior.setAlignment(Pos.CENTER);

        Button boton = new Button();
        boton.setGraphic(interior);
        boton.setPrefSize(136, 94);
        boton.setCursor(Cursor.HAND);

        String base = "-fx-background-color: #fffbf2; -fx-border-color: " + color + "; -fx-border-width: 2;"
                + "-fx-border-radius: 12; -fx-background-radius: 12;";
        String hover = "-fx-background-color: #f3e6cc; -fx-border-color: " + color + "; -fx-border-width: 2.6;"
                + "-fx-border-radius: 12; -fx-background-radius: 12;";
        aplicarHoverBoton(boton, base, hover);
        boton.setEffect(new DropShadow(6, Color.rgb(58, 36, 22, 0.18)));
        return boton;
    }

    private Button botonDialogo(String texto, String fondo, String fondoHover, String colorTexto, String borde) {
        Button boton = new Button(texto.toUpperCase(Locale.ROOT));
        boton.setCursor(Cursor.HAND);
        String comun = "-fx-text-fill: " + colorTexto + "; -fx-font-weight: bold; -fx-font-size: 13px;"
                + "-fx-border-color: " + borde + "; -fx-border-width: 1.6; -fx-border-radius: 10;"
                + "-fx-background-radius: 10; -fx-padding: 9 18 9 18;";
        aplicarHoverBoton(boton, "-fx-background-color: " + fondo + ";" + comun,
                "-fx-background-color: " + fondoHover + ";" + comun);
        return boton;
    }

    private void aplicarHoverBoton(Button boton, String estiloBase, String estiloHover) {
        boton.setStyle(estiloBase);
        boton.setOnMouseEntered(e -> boton.setStyle(estiloHover));
        boton.setOnMouseExited(e -> boton.setStyle(estiloBase));
    }

    private void aplicarFondoMesa(BorderPane root) {
        try (InputStream flujo = VistaGrafica.class.getResourceAsStream(RUTA_FONDO_MESA)) {
            if (flujo != null) {
                Image imagen = new Image(flujo);
                if (!imagen.isError()) {
                    BackgroundSize tamano = new BackgroundSize(1.0, 1.0, true, true, false, false);
                    root.setBackground(new Background(new BackgroundImage(
                            imagen, BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT,
                            BackgroundPosition.CENTER, tamano)));
                    return;
                }
            }
        } catch (Exception ignored) {
            // Si falta la imagen, se usa el paño verde de respaldo
        }
        root.setStyle(FONDO_MESA);
    }

    private Label etiquetaDeMesa(String texto) {
        Label etiqueta = new Label(texto);
        etiqueta.setStyle("-fx-text-fill: #fff7e6; -fx-font-size: 12.5px; -fx-font-weight: bold;"
                + "-fx-background-color: rgba(28, 16, 8, 0.62); -fx-padding: 3 12 3 12; -fx-background-radius: 12;");
        return etiqueta;
    }

    /** La insignia del palo activo toma el color del palo; sin palo, queda gris. */
    private void estilizarPalo(Palo palo) {
        lblPalo.setText("PALO ACTIVO: " + (palo != null ? palo : "---"));
        lblPalo.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;"
                + "-fx-padding: 6 16 6 16; -fx-background-radius: 20;"
                + "-fx-background-color: " + (palo != null ? colorDelPalo(palo) : "#555555") + ";");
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