package vista;

import modelo.Ranking;
import red.DatosConexion;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Pantallas previas a la partida: selector de interfaz, formulario de conexión y errores. */
public class VistaMenu {
    private static final double ANCHO_MENU = 540;
    private static final double ALTO_MENU = 720;
    private static final String RUTA_FONDO = "/imagenes/fondo_menu.jpg";

    private static final String COLOR_CREMA = "#faf2e0";
    private static final String COLOR_TINTA = "#3a2416";
    private static final String COLOR_DORADO = "#c99a3b";
    private static final String COLOR_AZUL = "#1e568a";
    private static final String COLOR_AZUL_HOVER = "#286dae";
    private static final String COLOR_BOTON_SEC = "#f2e5c8";
    private static final String COLOR_BOTON_SEC_HOVER = "#e7d4ab";
    private static final String COLOR_ROJO = "#a93226";

    private static final String[] FUENTES_FILETEADO = {"Rye", "Alegreya SC"};

    private static final String ESTILO_CAMPO = "-fx-background-color: #fffdf7; -fx-text-fill: " + COLOR_TINTA + ";"
            + "-fx-border-color: #ccb382; -fx-border-radius: 8; -fx-background-radius: 8;"
            + "-fx-padding: 8 10 8 10; -fx-font-size: 13.5px;";

    private static final String ESTILO_CAMPO_FOCO = "-fx-background-color: #ffffff; -fx-text-fill: " + COLOR_TINTA + ";"
            + "-fx-border-color: " + COLOR_AZUL + "; -fx-border-width: 1.6; -fx-border-radius: 8;"
            + "-fx-background-radius: 8; -fx-padding: 7.4 9.4 7.4 9.4; -fx-font-size: 13.5px;";

    private Image fondoCargado;

    /** @return la interfaz elegida, o null si el usuario salió. */
    public TipoInterfaz elegirInterfaz() {
        AtomicReference<TipoInterfaz> resultado = new AtomicReference<>();
        Stage stage = new Stage();

        VBox encabezado = armarEncabezado("JODETE", "¿Con qué interfaz querés jugar?");

        Button btnGrafica = botonOpcion("INTERFAZ GRÁFICA", true);
        Button btnConsola = botonOpcion("INTERFAZ DE CONSOLA", false);
        Button btnSalir = botonSalir("SALIR");
        btnSalir.setCancelButton(true);

        btnGrafica.setOnAction(e -> {
            resultado.set(TipoInterfaz.GRAFICA);
            stage.close();
        });
        btnConsola.setOnAction(e -> {
            resultado.set(TipoInterfaz.CONSOLA);
            stage.close();
        });
        btnSalir.setOnAction(e -> stage.close());

        VBox opciones = new VBox(16, btnGrafica, btnConsola);
        opciones.setAlignment(Pos.CENTER);
        opciones.setMaxWidth(320);

        VBox contenido = new VBox(28, encabezado, opciones, btnSalir);
        contenido.setAlignment(Pos.CENTER);

        configurarVentanaMenu(stage, "Jodete - Menú Principal", contenido);
        Platform.runLater(btnGrafica::requestFocus);
        stage.showAndWait();
        return resultado.get();
    }

    /** Menú del servidor. @return true si se eligió jugar, false si se salió. */
    public boolean mostrarMenuServidor(Supplier<List<Ranking.Entrada>> ranking) {
        AtomicBoolean jugar = new AtomicBoolean(false);
        Stage stage = new Stage();

        VBox encabezado = armarEncabezado("JODETE", "Servidor");

        Button btnJugar = botonOpcion("JUGAR", true);
        Button btnRanking = botonOpcion("VER RANKINGS", false);
        Button btnSalir = botonSalir("SALIR");
        btnSalir.setCancelButton(true);

        btnJugar.setOnAction(e -> {
            jugar.set(true);
            stage.close();
        });
        btnRanking.setOnAction(e -> mostrarRankings(ranking.get()));
        btnSalir.setOnAction(e -> stage.close());

        VBox opciones = new VBox(16, btnJugar, btnRanking);
        opciones.setAlignment(Pos.CENTER);
        opciones.setMaxWidth(320);

        VBox contenido = new VBox(28, encabezado, opciones, btnSalir);
        contenido.setAlignment(Pos.CENTER);

        configurarVentanaMenu(stage, "Jodete - Servidor", contenido);
        Platform.runLater(btnJugar::requestFocus);
        stage.showAndWait();
        return jugar.get();
    }

    private void mostrarRankings(List<Ranking.Entrada> top) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);

        VBox lista = new VBox(10);
        lista.setAlignment(Pos.CENTER);
        lista.setPadding(new Insets(18));
        lista.setMaxWidth(355);
        lista.setStyle("-fx-background-color: rgba(255, 251, 242, 0.90);"
                + "-fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.5;"
                + "-fx-border-radius: 14; -fx-background-radius: 14;");

        String estiloFila = "-fx-font-family: 'Alegreya SC'; -fx-font-size: 15px; -fx-font-weight: bold;"
                + "-fx-text-fill: " + COLOR_TINTA + ";";
        for (int i = 0; i < top.size(); i++) {
            Ranking.Entrada entrada = top.get(i);
            Label fila = new Label("#" + (i + 1) + "  " + entrada.getNombre() + "  —  " + entrada.getVictorias()
                    + (entrada.getVictorias() == 1 ? " victoria" : " victorias"));
            fila.setStyle(estiloFila);
            lista.getChildren().add(fila);
        }
        if (top.isEmpty()) {
            Label vacio = new Label("Todavía no hay partidas registradas.");
            vacio.setStyle(estiloFila);
            vacio.setWrapText(true);
            lista.getChildren().add(vacio);
        }

        Button btnVolver = botonAccion("VOLVER", true);
        btnVolver.setCancelButton(true);
        btnVolver.setOnAction(e -> stage.close());

        VBox contenido = new VBox(20, armarEncabezado("JODETE", "Top 5 de jugadores"), lista, btnVolver);
        contenido.setAlignment(Pos.CENTER);

        configurarVentanaMenu(stage, "Jodete - Rankings", contenido);
        stage.showAndWait();
    }

    public record DatosServidor(String ip, int puerto, int jugadores, boolean retomar) { }

    /** @return la configuración del servidor, o null si se volvió al menú. */
    public DatosServidor pedirDatosServidor(boolean hayPartidaGuardada) {
        AtomicReference<DatosServidor> resultado = new AtomicReference<>();
        Stage stage = new Stage();

        TextField ip = crearCampo("127.0.0.1", "IP de este equipo");
        TextField puerto = crearCampo("8888", "Puerto");
        TextField jugadores = crearCampo("2", "2 a 5");
        CheckBox retomar = new CheckBox("Retomar la partida guardada");
        retomar.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: " + COLOR_TINTA + ";");
        retomar.setVisible(hayPartidaGuardada);
        retomar.setManaged(hayPartidaGuardada);
        VBox campoJugadores = campoEtiquetado("Cantidad de jugadores (2-5)", jugadores);
        campoJugadores.disableProperty().bind(retomar.selectedProperty());

        Label lblError = new Label();
        lblError.setWrapText(true);
        lblError.setVisible(false);
        lblError.setManaged(false);
        lblError.setStyle("-fx-text-fill: " + COLOR_ROJO + "; -fx-font-size: 12.5px; -fx-font-weight: bold;");

        VBox tarjeta = new VBox(12, campoEtiquetado("IP de este equipo", ip),
                campoEtiquetado("Puerto (1024-65535)", puerto), campoJugadores, retomar, lblError);
        tarjeta.setPadding(new Insets(18));
        tarjeta.setMaxWidth(355);
        tarjeta.setStyle("-fx-background-color: rgba(255, 251, 242, 0.86);"
                + "-fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.5;"
                + "-fx-border-radius: 14; -fx-background-radius: 14;");
        tarjeta.setEffect(new DropShadow(10, Color.rgb(58, 36, 22, 0.14)));

        Button btnIniciar = botonAccion("INICIAR SERVIDOR", true);
        btnIniciar.setDefaultButton(true);
        Button btnVolver = botonAccion("VOLVER", false);
        btnVolver.setCancelButton(true);

        btnIniciar.setOnAction(e -> {
            try {
                int p = Integer.parseInt(puerto.getText().trim());
                int n = retomar.isSelected() ? 0 : Integer.parseInt(jugadores.getText().trim());
                if (ip.getText().trim().isEmpty() || p < 1024 || p > 65535
                        || (!retomar.isSelected() && (n < 2 || n > 5))) {
                    mostrarErrorEnFormulario(lblError, "Revisá la IP, el puerto y la cantidad de jugadores.");
                    return;
                }
                resultado.set(new DatosServidor(ip.getText().trim(), p, n, retomar.isSelected()));
                stage.close();
            } catch (NumberFormatException ex) {
                mostrarErrorEnFormulario(lblError, "El puerto y los jugadores deben ser números.");
            }
        });
        btnVolver.setOnAction(e -> stage.close());

        HBox botones = new HBox(12, btnVolver, btnIniciar);
        botones.setAlignment(Pos.CENTER);

        VBox contenido = new VBox(18, armarEncabezado("JODETE", "Configurar servidor"), tarjeta, botones);
        contenido.setAlignment(Pos.CENTER);

        configurarVentanaMenu(stage, "Jodete - Servidor", contenido);
        Platform.runLater(puerto::requestFocus);
        stage.showAndWait();
        return resultado.get();
    }

    /** @return los datos para conectarse, o null si se canceló. */
    public DatosConexion pedirDatosConexion() {
        AtomicReference<DatosConexion> resultado = new AtomicReference<>();
        Stage stage = new Stage();

        VBox encabezado = armarEncabezado("JODETE", "Conectarse al servidor");

        TextField nombre = crearCampo("", "Ej: Mati");
        TextField ipServidor = crearCampo("127.0.0.1", "IP del servidor");
        TextField puertoServidor = crearCampo("8888", "Puerto");
        TextField ipLocal = crearCampo("127.0.0.1", "IP local");
        TextField puertoLocal = crearCampo("8001", "Puerto");

        GridPane grilla = new GridPane();
        grilla.setHgap(12);
        grilla.setVgap(10);

        ColumnConstraints colIzq = new ColumnConstraints();
        colIzq.setHgrow(Priority.ALWAYS);
        ColumnConstraints colDer = new ColumnConstraints();
        colDer.setPrefWidth(105);
        colDer.setMinWidth(95);
        grilla.getColumnConstraints().addAll(colIzq, colDer);

        VBox campoNombre = campoEtiquetado("Tu nombre", nombre);
        grilla.add(campoNombre, 0, 0, 2, 1);
        grilla.add(campoEtiquetado("IP del servidor", ipServidor), 0, 1);
        grilla.add(campoEtiquetado("Puerto", puertoServidor), 1, 1);
        grilla.add(campoEtiquetado("IP de este equipo", ipLocal), 0, 2);
        grilla.add(campoEtiquetado("Puerto local", puertoLocal), 1, 2);

        Label lblError = new Label();
        lblError.setWrapText(true);
        lblError.setVisible(false);
        lblError.setManaged(false);
        lblError.setStyle("-fx-text-fill: " + COLOR_ROJO + "; -fx-font-size: 12.5px; -fx-font-weight: bold;");

        VBox tarjetaFormulario = new VBox(12, grilla, lblError);
        tarjetaFormulario.setPadding(new Insets(18));
        tarjetaFormulario.setMaxWidth(355);
        tarjetaFormulario.setStyle("-fx-background-color: rgba(255, 251, 242, 0.86);"
                + "-fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.5;"
                + "-fx-border-radius: 14; -fx-background-radius: 14;");
        tarjetaFormulario.setEffect(new DropShadow(10, Color.rgb(58, 36, 22, 0.14)));

        Button btnConectar = botonAccion("CONECTAR Y JUGAR", true);
        btnConectar.setDefaultButton(true);
        Button btnCancelar = botonAccion("VOLVER", false);
        btnCancelar.setCancelButton(true);

        btnConectar.setOnAction(e -> {
            try {
                int pServidor = Integer.parseInt(puertoServidor.getText().trim());
                int pLocal = Integer.parseInt(puertoLocal.getText().trim());
                String jugador = nombre.getText().trim();
                if (jugador.isEmpty()) {
                    mostrarErrorEnFormulario(lblError, "Ingresá un nombre para entrar a la mesa.");
                    nombre.requestFocus();
                    return;
                }
                resultado.set(new DatosConexion(
                        ipServidor.getText().trim(), pServidor,
                        ipLocal.getText().trim(), pLocal, jugador
                ));
                stage.close();
            } catch (NumberFormatException ex) {
                mostrarErrorEnFormulario(lblError, "Los puertos deben ser números válidos.");
            }
        });
        btnCancelar.setOnAction(e -> stage.close());

        HBox botones = new HBox(12, btnCancelar, btnConectar);
        botones.setAlignment(Pos.CENTER);

        VBox contenido = new VBox(18, encabezado, tarjetaFormulario, botones);
        contenido.setAlignment(Pos.CENTER);

        configurarVentanaMenu(stage, "Jodete en red - Conexión", contenido);
        Platform.runLater(nombre::requestFocus);
        stage.showAndWait();
        return resultado.get();
    }

    public void mostrarError(String mensaje) {
        Stage dialogo = new Stage();
        dialogo.initModality(Modality.APPLICATION_MODAL);
        dialogo.setResizable(false);
        dialogo.setTitle("Jodete - Aviso");

        Label titulo = new Label("NO SE PUDO CONTINUAR");
        titulo.setStyle("-fx-font-family: 'Alegreya SC'; -fx-font-size: 18px; -fx-font-weight: bold;"
                + "-fx-text-fill: " + COLOR_ROJO + ";");

        Region separador = new Region();
        separador.setPrefSize(160, 2);
        separador.setMaxWidth(160);
        separador.setStyle("-fx-background-color: " + COLOR_DORADO + ";");

        Label detalle = new Label(mensaje);
        detalle.setWrapText(true);
        detalle.setMaxWidth(340);
        detalle.setStyle("-fx-font-size: 13.5px; -fx-text-fill: " + COLOR_TINTA + "; -fx-alignment: center;");

        Button btnAceptar = botonAccion("ACEPTAR", true);
        btnAceptar.setDefaultButton(true);
        btnAceptar.setCancelButton(true);
        btnAceptar.setOnAction(e -> dialogo.close());

        VBox interior = new VBox(12, titulo, separador, detalle, btnAceptar);
        interior.setAlignment(Pos.CENTER);
        interior.setPadding(new Insets(24, 28, 22, 28));
        interior.setStyle("-fx-background-color: " + COLOR_CREMA + ";"
                + "-fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 2.5;");

        StackPane raiz = new StackPane(interior);
        raiz.setPadding(new Insets(5));
        raiz.setStyle("-fx-background-color: #4b2b18;");

        dialogo.setScene(new Scene(raiz));
        Fuentes.aplicar(dialogo.getScene());
        dialogo.showAndWait();
    }

    // ============================ ARMADO VISUAL ============================

    private void configurarVentanaMenu(Stage stage, String titulo, Node contenido) {
        StackPane raiz = new StackPane(contenido);
        raiz.setPadding(new Insets(84, 72, 84, 72));
        raiz.setBackground(crearFondoMenu());

        Scene escena = new Scene(raiz, ANCHO_MENU, ALTO_MENU);
        stage.setScene(escena);
        Fuentes.aplicar(escena);
        stage.setTitle(titulo);
        stage.setResizable(false);
    }

    private VBox armarEncabezado(String tituloPrincipal, String subtituloTexto) {
        StackPane titulo = crearTituloFileteado(tituloPrincipal);
        HBox cintaPatria = crearCintaDecorativa();

        Label subtitulo = new Label(subtituloTexto);
        subtitulo.setWrapText(true);
        subtitulo.setStyle("-fx-font-family: 'Alegreya SC'; -fx-font-size: 16px;"
                + "-fx-text-fill: " + COLOR_TINTA + ";");

        VBox encabezado = new VBox(6, titulo, cintaPatria, subtitulo);
        encabezado.setAlignment(Pos.CENTER);
        return encabezado;
    }

    /** Titulo con estilo fileteado porteño: letra condensada, sombra 3D, contorno y brillo crema. */
    private StackPane crearTituloFileteado(String texto) {
        Font fuente = fuenteFileteado(64);

        Text sombra = new Text(texto);
        sombra.setFont(fuente);
        sombra.setFill(Color.web("#231108"));
        sombra.setTranslateX(3.5);
        sombra.setTranslateY(4);
        sombra.setEffect(new DropShadow(5, Color.rgb(35, 17, 8, 0.35)));

        Text bordeOscuro = new Text(texto);
        bordeOscuro.setFont(fuente);
        bordeOscuro.setFill(Color.TRANSPARENT);
        bordeOscuro.setStroke(Color.web("#2f160b"));
        bordeOscuro.setStrokeWidth(4.5);
        bordeOscuro.setStrokeType(StrokeType.OUTSIDE);

        Text frente = new Text(texto);
        frente.setFont(fuente);
        frente.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#f59b78")),
                new Stop(0.45, Color.web("#df5b42")),
                new Stop(1.0, Color.web("#9c281c"))
        ));
        frente.setStroke(Color.web("#fff7e8"));
        frente.setStrokeWidth(1.6);
        frente.setStrokeType(StrokeType.INSIDE);

        StackPane contenedor = new StackPane(sombra, bordeOscuro, frente);
        contenedor.setAlignment(Pos.CENTER);
        return contenedor;
    }

    private Font fuenteFileteado(double tamano) {
        List<String> disponibles = Font.getFamilies();
        for (String familia : FUENTES_FILETEADO) {
            if (disponibles.contains(familia)) {
                return Font.font(familia, FontWeight.BOLD, tamano);
            }
        }
        return Font.font("Alegreya SC", FontWeight.BOLD, tamano);
    }

    private HBox crearCintaDecorativa() {
        Region lineaIzq = crearLineaDorada();
        Region lineaDer = crearLineaDorada();

        Region celeste1 = crearFranja("#74acdf");
        Region blanco = crearFranja("#ffffff");
        Region celeste2 = crearFranja("#74acdf");
        VBox escarapela = new VBox(celeste1, blanco, celeste2);
        escarapela.setStyle("-fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1;"
                + "-fx-border-radius: 3; -fx-background-radius: 3;");

        HBox separador = new HBox(10, lineaIzq, escarapela, lineaDer);
        separador.setAlignment(Pos.CENTER);
        separador.setPadding(new Insets(2, 0, 6, 0));
        return separador;
    }

    private Region crearLineaDorada() {
        Region linea = new Region();
        linea.setPrefSize(68, 1.5);
        linea.setMaxHeight(1.5);
        linea.setStyle("-fx-background-color: " + COLOR_DORADO + ";");
        return linea;
    }

    private Region crearFranja(String color) {
        Region franja = new Region();
        franja.setPrefSize(38, 3.5);
        franja.setStyle("-fx-background-color: " + color + ";");
        return franja;
    }

    private Button botonOpcion(String titulo, boolean primario) {
        Button boton = new Button(titulo.toUpperCase(Locale.ROOT));
        boton.setMaxWidth(Double.MAX_VALUE);
        boton.setCursor(Cursor.HAND);

        String colorTexto = primario ? "#fffaf0" : COLOR_TINTA;
        String base = (primario
                ? "-fx-background-color: " + COLOR_AZUL + "; -fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.8;"
                : "-fx-background-color: " + COLOR_BOTON_SEC + "; -fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.6;")
                + "-fx-text-fill: " + colorTexto + "; -fx-font-family: 'Alegreya SC'; -fx-font-size: 16.5px;"
                + "-fx-font-weight: bold; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 16 20 16 20;";

        String hover = (primario
                ? "-fx-background-color: " + COLOR_AZUL_HOVER + "; -fx-border-color: #e6be63; -fx-border-width: 1.8;"
                : "-fx-background-color: " + COLOR_BOTON_SEC_HOVER + "; -fx-border-color: #a87b22; -fx-border-width: 1.6;")
                + "-fx-text-fill: " + colorTexto + "; -fx-font-family: 'Alegreya SC'; -fx-font-size: 16.5px;"
                + "-fx-font-weight: bold; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 16 20 16 20;";

        aplicarHover(boton, base, hover);
        boton.setEffect(new DropShadow(8, Color.rgb(58, 36, 22, 0.20)));
        return boton;
    }

    private Button botonAccion(String texto, boolean primario) {
        Button boton = new Button(texto.toUpperCase(Locale.ROOT));
        boton.setCursor(Cursor.HAND);

        String base = primario
                ? "-fx-background-color: " + COLOR_AZUL + "; -fx-text-fill: #fffaf0; -fx-font-weight: bold;"
                + "-fx-font-size: 13.5px; -fx-border-color: " + COLOR_DORADO + "; -fx-border-width: 1.5;"
                + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 9 20 9 20;"
                : "-fx-background-color: " + COLOR_BOTON_SEC + "; -fx-text-fill: " + COLOR_TINTA + "; -fx-font-weight: bold;"
                + "-fx-font-size: 13.5px; -fx-border-color: #b88b36; -fx-border-width: 1.3;"
                + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 9 18 9 18;";

        String hover = primario
                ? "-fx-background-color: " + COLOR_AZUL_HOVER + "; -fx-text-fill: #fffaf0; -fx-font-weight: bold;"
                + "-fx-font-size: 13.5px; -fx-border-color: #e6be63; -fx-border-width: 1.5;"
                + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 9 20 9 20;"
                : "-fx-background-color: " + COLOR_BOTON_SEC_HOVER + "; -fx-text-fill: " + COLOR_TINTA + "; -fx-font-weight: bold;"
                + "-fx-font-size: 13.5px; -fx-border-color: #9b7121; -fx-border-width: 1.3;"
                + "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 9 18 9 18;";

        aplicarHover(boton, base, hover);
        return boton;
    }

    private Button botonSalir(String texto) {
        Button boton = new Button(texto.toUpperCase(Locale.ROOT));
        boton.setCursor(Cursor.HAND);

        String base = "-fx-background-color: rgba(255, 250, 240, 0.65); -fx-text-fill: " + COLOR_ROJO + ";"
                + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-border-color: #c88c82;"
                + "-fx-border-radius: 18; -fx-background-radius: 18; -fx-padding: 7 26 7 26;";
        String hover = "-fx-background-color: #f6ded9; -fx-text-fill: " + COLOR_ROJO + ";"
                + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-border-color: " + COLOR_ROJO + ";"
                + "-fx-border-radius: 18; -fx-background-radius: 18; -fx-padding: 7 26 7 26;";

        aplicarHover(boton, base, hover);
        return boton;
    }

    private void aplicarHover(Button boton, String estiloBase, String estiloHover) {
        boton.setStyle(estiloBase);
        boton.setOnMouseEntered(e -> boton.setStyle(estiloHover));
        boton.setOnMouseExited(e -> boton.setStyle(estiloBase));
    }

    private TextField crearCampo(String valorInicial, String placeholder) {
        TextField campo = new TextField(valorInicial);
        campo.setPromptText(placeholder);
        campo.setStyle(ESTILO_CAMPO);
        campo.focusedProperty().addListener((obs, antes, enfocado) ->
                campo.setStyle(enfocado ? ESTILO_CAMPO_FOCO : ESTILO_CAMPO));
        return campo;
    }

    private VBox campoEtiquetado(String texto, TextField campo) {
        Label etiqueta = new Label(texto);
        etiqueta.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + COLOR_TINTA + ";");
        return new VBox(4, etiqueta, campo);
    }

    private void mostrarErrorEnFormulario(Label lblError, String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private Background crearFondoMenu() {
        Image imagen = obtenerFondo();
        if (imagen != null) {
            BackgroundSize tamano = new BackgroundSize(ANCHO_MENU, ALTO_MENU, false, false, false, false);
            return new Background(new BackgroundImage(
                    imagen, BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT,
                    BackgroundPosition.CENTER, tamano
            ));
        }
        return new Background(new BackgroundFill(Color.web(COLOR_CREMA), CornerRadii.EMPTY, Insets.EMPTY));
    }

    private Image obtenerFondo() {
        if (fondoCargado != null) return fondoCargado;
        try (InputStream flujo = VistaMenu.class.getResourceAsStream(RUTA_FONDO)) {
            if (flujo == null) return null;
            Image imagen = new Image(flujo);
            if (!imagen.isError()) {
                fondoCargado = imagen;
            }
        } catch (Exception ignored) {
            // Si falta el recurso, se usa el color crema de respaldo
        }
        return fondoCargado;
    }
}