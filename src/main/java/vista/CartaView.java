package vista;

import javafx.stage.Screen;

import modelo.Carta;
import modelo.Palo;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.PixelReader;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Muestra las cartas de la baraja española.
 * Si existe la imagen de la carta en la carpeta de recursos (/cartas/palo_numero.png, por ejemplo
 * oros_1.png, comodin.png, dorso.png) se usa esa imagen. Si falta, la carta se dibuja con formas vectoriales.
 * El tamaño base es de 150 de alto, y se agranda o achica con el factor de escala.
 */
public final class CartaView {
    private static final double ANCHO = 100;
    private static final double ALTO = 150;

    private static final Color PAPEL = Color.web("#fbf5e6");
    private static final Color TINTA = Color.web("#3a2e24");
    private static final Color DORADO = Color.web("#f6d365");
    private static final String FUENTE = "Alegreya SC";
    private static final String CARPETA_IMAGENES = "/cartas/";

    /** Las imágenes se leen una sola vez. Optional.empty() significa que ese archivo no existe. */
    private static final Map<String, Optional<Image>> IMAGENES = new HashMap<>();

    /** Posición de cada símbolo en el centro de la carta, según su número (índice = número). */
    private static final double[][][] SIMBOLOS = {
            null,
            {{50, 75}},
            {{50, 40}, {50, 106}},
            {{50, 40}, {50, 75}, {50, 106}},
            {{32, 44}, {68, 44}, {32, 104}, {68, 104}},
            {{32, 44}, {68, 44}, {50, 75}, {32, 104}, {68, 104}},
            {{32, 44}, {68, 44}, {32, 75}, {68, 75}, {32, 104}, {68, 104}},
            {{32, 44}, {68, 44}, {50, 60}, {32, 75}, {68, 75}, {32, 104}, {68, 104}},
            {{32, 44}, {68, 44}, {50, 60}, {32, 75}, {68, 75}, {50, 90}, {32, 104}, {68, 104}},
            {{32, 40}, {68, 40}, {32, 63}, {68, 63}, {50, 75}, {32, 87}, {68, 87}, {32, 106}, {68, 106}}
    };

    private static final String ROMBOS = construirRombos();

    private CartaView() { }

    // ============================ CARTAS ============================

    /** Carta boca arriba. Con escala 1 mide 100 x 150. */
    public static Node frente(Carta carta, double escala) {
        Optional<Image> imagen = imagen(nombreDeArchivo(carta), escala);
        if (imagen.isPresent()) {
            return conImagen(imagen.get(), escala);
        }
        Pane pane = nuevoPane();
        if (carta.esComodin()) {
            dibujarComodin(pane, carta);
        } else {
            dibujarComun(pane, carta);
        }
        return envolver(pane, escala);
    }

    /** Carta boca abajo. */
    public static Node dorso(double escala) {
        Optional<Image> imagen = imagen("dorso", escala);
        if (imagen.isPresent()) {
            return conImagen(imagen.get(), escala);
        }
        Pane pane = nuevoPane();

        Rectangle tapiz = rectangulo(6, 6, 88, 138, 12);
        tapiz.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#1d3f8f")), new Stop(1, Color.web("#0e1f4d"))));

        SVGPath rombos = new SVGPath();
        rombos.setContent(ROMBOS);
        rombos.setFill(Color.web("#2c57b5"));
        rombos.setClip(rectangulo(7, 7, 86, 136, 10)); // los rombos no se salen del tapiz

        Rectangle borde = rectangulo(6, 6, 88, 138, 12);
        borde.setFill(Color.TRANSPARENT);
        borde.setStroke(DORADO);
        borde.setStrokeWidth(2);

        Ellipse medallon = new Ellipse(50, 75, 24, 30);
        medallon.setFill(Color.web("#0e1f4d"));
        medallon.setStroke(DORADO);
        medallon.setStrokeWidth(2.5);

        pane.getChildren().addAll(fondo(PAPEL, TINTA, 2), tapiz, rombos, borde, medallon,
                texto("J", 50, 86, Font.font("Alegreya SC", FontWeight.BOLD, 32), DORADO));
        return envolver(pane, escala);
    }

    /** Ícono vectorial del palo listo para usar en botones o diálogos. */
    public static Node iconoPalo(Palo palo, double lado) {
        Pane contenedor = new Pane();
        contenedor.setPrefSize(lado, lado);
        contenedor.setMinSize(lado, lado);
        contenedor.setMaxSize(lado, lado);
        contenedor.getChildren().add(icono(palo, lado / 2, lado / 2, lado));
        return contenedor;
    }

    // ============================ CARTAS CON IMAGEN ============================

    private static String nombreDeArchivo(Carta carta) {
        if (carta.esComodin()) return "comodin";
        return carta.getPalo().name().toLowerCase(Locale.ROOT) + "_" + carta.getNumero();
    }

    private static Optional<Image> imagen(String nombre, double escala) {
        // Píxeles reales que va a ocupar la carta (contempla el zoom de Windows / pantallas HiDPI)
        int alto = (int) Math.round(ALTO * escala * Screen.getPrimary().getOutputScaleY());
        return IMAGENES.computeIfAbsent(nombre + "@" + alto, clave -> cargar(nombre, alto));
    }

    private static Optional<Image> cargar(String nombre, int alto) {
        try (InputStream flujo = CartaView.class.getResourceAsStream(CARPETA_IMAGENES + nombre + ".png")) {
            if (flujo == null) return Optional.empty();
            Image imagen = new Image(flujo);
            if (imagen.isError()) return Optional.empty();
            if (imagen.getHeight() > alto) {
                // Achicar al cargar, con filtrado suave, evita los bordes dentados
                String url = CartaView.class.getResource(CARPETA_IMAGENES + nombre + ".png").toExternalForm();
                imagen = new Image(url, 0, alto, true, true);
            }
            return Optional.of(imagen);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** La imagen de la carta. */
    private static Node conImagen(Image imagen, double escala) {
        ImageView vista = new ImageView(imagen);
        vista.setPreserveRatio(true);
        vista.setSmooth(true);
        vista.setFitHeight(ALTO * escala);

        vista.setViewport(sinMargen(imagen));
        StackPane contenedor = new StackPane(vista);
        Group grupo = new Group(contenedor);
        grupo.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.55)));
        return grupo;
    }

    /** Rectángulo de la imagen sin el margen transparente, para que todas las cartas se vean del mismo tamaño. */
    private static Rectangle2D sinMargen(Image imagen) {
        int ancho = (int) imagen.getWidth();
        int alto = (int) imagen.getHeight();
        PixelReader pixeles = imagen.getPixelReader();
        int x1 = ancho, y1 = alto, x2 = -1, y2 = -1;
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                if ((pixeles.getArgb(x, y) >>> 24) > 200) { // ignora transparencia y sombras suaves
                    x1 = Math.min(x1, x);
                    y1 = Math.min(y1, y);
                    x2 = Math.max(x2, x);
                    y2 = Math.max(y2, y);
                }
            }
        }
        if (x2 < 0) return new Rectangle2D(0, 0, ancho, alto);
        return new Rectangle2D(x1, y1, x2 - x1 + 1, y2 - y1 + 1);
    }

    // ============================ DISEÑO DE CADA TIPO ============================

    private static void dibujarComun(Pane pane, Carta carta) {
        Palo palo = carta.getPalo();
        Color color = color(palo);
        int numero = carta.getNumero();

        pane.getChildren().add(fondo(PAPEL, TINTA, 2));
        pane.getChildren().add(marco(color));
        pane.getChildren().add(texto(String.valueOf(numero), 14, 26, fuente(17), color));
        pane.getChildren().add(icono(palo, 14, 38, 13));

        if (numero <= 9) {
            for (double[] posicion : SIMBOLOS[numero]) {
                pane.getChildren().add(icono(palo, posicion[0], posicion[1], numero == 1 ? 52 : 24));
            }
        } else {
            Circle medallon = new Circle(50, 74, 34);
            medallon.setFill(color.deriveColor(0, 1, 1, 0.10));
            medallon.setStroke(color);
            medallon.setStrokeWidth(2.5);
            pane.getChildren().addAll(medallon,
                    icono(palo, 50, 53, 20),
                    texto(String.valueOf(numero), 50, 88, fuente(28), color),
                    texto(nombreDeFigura(numero), 50, 100, fuente(7.5), color));
        }
        agregarEtiquetaDeEfecto(pane, carta, 12, 127, 76, 13, color, Color.WHITE);
    }

    private static void dibujarComodin(Pane pane, Carta carta) {
        Paint violeta = new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#5b2d91")), new Stop(1, Color.web("#2a1250")));

        Polygon estrella = new Polygon();
        for (int i = 0; i < 10; i++) {
            double radio = (i % 2 == 0) ? 30 : 12;
            double angulo = -Math.PI / 2 + i * Math.PI / 5;
            estrella.getPoints().addAll(50 + radio * Math.cos(angulo), 72 + radio * Math.sin(angulo));
        }
        estrella.setFill(DORADO);
        estrella.setStroke(Color.web("#a87a10"));
        estrella.setStrokeWidth(2.5);
        estrella.setStrokeLineJoin(StrokeLineJoin.ROUND);

        pane.getChildren().addAll(fondo(violeta, DORADO, 2.5), marco(DORADO), estrella,
                texto("COMODÍN", 50, 26, fuente(11), DORADO));
        agregarEtiquetaDeEfecto(pane, carta, 14, 120, 72, 14, DORADO, Color.web("#3a1d63"));
    }

    private static void agregarEtiquetaDeEfecto(Pane pane, Carta carta, double x, double y,
                                                double ancho, double alto, Color fondo, Color letra) {
        String descripcion = carta.getEfecto() == null ? "" : carta.getEfecto().getDescripcion();
        if (descripcion.isEmpty()) return;

        Rectangle cinta = rectangulo(x, y, ancho, alto, alto);
        cinta.setFill(fondo);
        pane.getChildren().addAll(cinta, texto(descripcion, x + ancho / 2, y + alto - 3.7, fuente(7), letra));
    }

    // ============================ SÍMBOLOS DE LOS PALOS ============================

    /** Dibuja el palo en una caja de 100 x 100 y la ubica centrada en (cx, cy) con el lado indicado. */
    private static Node icono(Palo palo, double cx, double cy, double lado) {
        Color color = color(palo);
        Color oscuro = oscuro(palo);
        Group simbolo = new Group();

        switch (palo) {
            case OROS:
                simbolo.getChildren().addAll(
                        circulo(44, color, oscuro, 5),
                        circulo(30, null, oscuro, 4),
                        circulo(13, Color.web("#f3d27a"), oscuro, 4));
                break;
            case COPAS:
                simbolo.getChildren().addAll(
                        figura("M 12 12 L 88 12 C 88 54 68 66 50 66 C 32 66 12 54 12 12 Z", color, oscuro, 4),
                        linea("M 22 24 L 78 24", Color.web("#f0b0b0"), 5, 0.7),
                        figura("M 43 64 L 57 64 L 55 82 L 45 82 Z", color, oscuro, 4),
                        figura("M 26 96 C 26 87 40 82 50 82 C 60 82 74 87 74 96 Z", color, oscuro, 4));
                break;
            case ESPADAS:
                simbolo.getChildren().addAll(
                        figura("M 50 2 C 57 14 59 26 59 38 L 59 64 L 41 64 L 41 38 C 41 26 43 14 50 2 Z", color, oscuro, 4),
                        linea("M 50 12 L 50 60", Color.web("#bcd6f2"), 3, 0.8),
                        figura("M 14 64 L 86 64 C 86 74 78 77 70 75 L 30 75 C 22 77 14 74 14 64 Z", color, oscuro, 4),
                        figura("M 45 75 L 55 75 L 55 89 L 45 89 Z", color, oscuro, 4),
                        circulo(50, 94, 6, color, oscuro, 4));
                break;
            default: { // BASTOS: un garrote en diagonal
                Color brote = Color.web("#a8e0b0");
                Group garrote = new Group(
                        figura("M 40 4 C 47 -2 61 -1 66 8 C 71 18 66 30 61 42 L 58 94 C 58 99 42 99 42 94 "
                                + "L 39 42 C 34 30 33 14 40 4 Z", color, oscuro, 4),
                        linea("M 46 50 C 50 54 54 54 56 50", oscuro, 3, 1),
                        linea("M 45 70 C 49 74 53 74 55 70", oscuro, 3, 1),
                        circulo(49, 16, 3.5, brote, null, 0),
                        circulo(58, 24, 3, brote, null, 0),
                        circulo(51, 32, 2.6, brote, null, 0));
                garrote.getTransforms().add(new Rotate(32, 50, 50));
                simbolo.getChildren().add(garrote);
            }
        }

        double k = lado / 100.0;
        simbolo.getTransforms().add(new Scale(k, k, 0, 0));
        simbolo.setLayoutX(cx - lado / 2);
        simbolo.setLayoutY(cy - lado / 2);
        return simbolo;
    }

    // ============================ COLORES Y TEXTOS ============================

    private static Color color(Palo palo) {
        switch (palo) {
            case OROS:    return Color.web("#c8921a");
            case COPAS:   return Color.web("#b3262e");
            case ESPADAS: return Color.web("#1f5fa8");
            case BASTOS:  return Color.web("#2f7d3a");
            default:      return Color.web("#8e44ad");
        }
    }

    private static Color oscuro(Palo palo) {
        switch (palo) {
            case OROS:    return Color.web("#7a5208");
            case COPAS:   return Color.web("#6e1218");
            case ESPADAS: return Color.web("#0f3463");
            case BASTOS:  return Color.web("#175022");
            default:      return Color.web("#3a1d63");
        }
    }

    private static String nombreDeFigura(int numero) {
        switch (numero) {
            case 10: return "SOTA";
            case 11: return "CABALLO";
            default: return "REY";
        }
    }

    // ============================ AUXILIARES ============================

    private static Pane nuevoPane() {
        Pane pane = new Pane();
        pane.setPrefSize(ANCHO, ALTO);
        pane.setMinSize(ANCHO, ALTO);
        pane.setMaxSize(ANCHO, ALTO);
        return pane;
    }

    /** El Group hace que el tamaño que ven los contenedores sea el ya escalado. */
    private static Node envolver(Pane pane, double escala) {
        pane.setScaleX(escala);
        pane.setScaleY(escala);
        Group grupo = new Group(pane);
        grupo.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.55)));
        return grupo;
    }

    private static Rectangle rectangulo(double x, double y, double ancho, double alto, double redondeo) {
        Rectangle r = new Rectangle(x, y, ancho, alto);
        r.setArcWidth(redondeo);
        r.setArcHeight(redondeo);
        return r;
    }

    private static Rectangle fondo(Paint relleno, Paint borde, double grosor) {
        Rectangle r = rectangulo(1, 1, 98, 148, 18);
        r.setFill(relleno);
        r.setStroke(borde);
        r.setStrokeWidth(grosor);
        return r;
    }

    private static Rectangle marco(Color color) {
        Rectangle r = rectangulo(6, 6, 88, 138, 12);
        r.setFill(Color.TRANSPARENT);
        r.setStroke(color);
        r.setStrokeWidth(1.2);
        r.setOpacity(0.55);
        return r;
    }

    private static Circle circulo(double radio, Color relleno, Color borde, double grosor) {
        return circulo(50, 50, radio, relleno, borde, grosor);
    }

    private static Circle circulo(double cx, double cy, double radio, Color relleno, Color borde, double grosor) {
        Circle c = new Circle(cx, cy, radio);
        c.setFill(relleno == null ? Color.TRANSPARENT : relleno);
        if (borde != null) {
            c.setStroke(borde);
            c.setStrokeWidth(grosor);
        }
        return c;
    }

    private static SVGPath figura(String contorno, Color relleno, Color borde, double grosor) {
        SVGPath p = new SVGPath();
        p.setContent(contorno);
        p.setFill(relleno);
        p.setStroke(borde);
        p.setStrokeWidth(grosor);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return p;
    }

    private static SVGPath linea(String trazo, Color color, double grosor, double opacidad) {
        SVGPath p = new SVGPath();
        p.setContent(trazo);
        p.setFill(Color.TRANSPARENT);
        p.setStroke(color);
        p.setStrokeWidth(grosor);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setOpacity(opacidad);
        return p;
    }

    private static Font fuente(double tamano) {
        return Font.font(FUENTE, FontWeight.BOLD, tamano);
    }

    /** Texto centrado horizontalmente en cx, con la línea base en y. */
    private static Text texto(String contenido, double cx, double y, Font fuente, Color color) {
        Text t = new Text(contenido);
        t.setFont(fuente);
        t.setFill(color);
        t.setX(cx - t.getLayoutBounds().getWidth() / 2);
        t.setY(y);
        return t;
    }

    private static String construirRombos() {
        StringBuilder trazo = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 10; j++) {
                double cx = 14 + i * 14;
                double cy = 14 + j * 14;
                trazo.append(String.format(Locale.US, "M %.1f %.1f L %.1f %.1f L %.1f %.1f L %.1f %.1f Z ",
                        cx, cy - 5, cx + 5, cy, cx, cy + 5, cx - 5, cy));
            }
        }
        return trazo.toString();
    }
}