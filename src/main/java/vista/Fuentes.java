package vista;

import javafx.scene.Scene;
import javafx.scene.text.Font;

/** Carga las tipografías del juego (carpeta /fuentes de resources). */
final class Fuentes {
    static {
        for (String archivo : new String[]{"AlegreyaSC-Regular", "AlegreyaSC-Bold", "Rye-Regular"}) {
            var url = Fuentes.class.getResource("/fuentes/" + archivo + ".ttf");
            if (url != null) Font.loadFont(url.toExternalForm(), 14);
        }
    }

    private Fuentes() { }

    static void aplicar(Scene escena) {
        escena.getStylesheets().add("data:text/css,.root%7B-fx-font-family%3A%27Alegreya%20SC%27%3B%7D");
    }
}