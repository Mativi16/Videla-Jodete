package Vista;

import Modelo.Ranking;
import Red.DatosConexion;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.List;

/** Pantallas previas a la partida: selector de interfaz, formulario de conexión, ranking y errores. */
public class VistaMenu {

    /** @return la interfaz elegida, o null si el usuario salió. */
    public TipoInterfaz elegirInterfaz() {
        ButtonType consola = new ButtonType("Consola", ButtonBar.ButtonData.OK_DONE);
        ButtonType grafica = new ButtonType("Gráfica", ButtonBar.ButtonData.OK_DONE);
        ButtonType salir = new ButtonType("Salir", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert dialogo = new Alert(Alert.AlertType.NONE, "", consola, grafica, salir);
        dialogo.setTitle("Jodete");
        dialogo.setHeaderText("¿Con qué interfaz querés jugar?");

        ButtonType elegido = dialogo.showAndWait().orElse(salir);
        if (elegido == consola) return TipoInterfaz.CONSOLA;
        if (elegido == grafica) return TipoInterfaz.GRAFICA;
        return null;
    }

    /** @return los datos para conectarse, o null si se canceló. */
    public DatosConexion pedirDatosConexion() {
        TextField ipServidor = new TextField("127.0.0.1");
        TextField puertoServidor = new TextField("8888");
        TextField ipLocal = new TextField("127.0.0.1");
        TextField puertoLocal = new TextField("8001");
        TextField nombre = new TextField();

        GridPane grilla = new GridPane();
        grilla.setHgap(10);
        grilla.setVgap(10);
        grilla.addRow(0, new Label("IP del servidor:"), ipServidor);
        grilla.addRow(1, new Label("Puerto del servidor:"), puertoServidor);
        grilla.addRow(2, new Label("IP de este equipo:"), ipLocal);
        grilla.addRow(3, new Label("Puerto de este equipo:"), puertoLocal);
        grilla.addRow(4, new Label("Tu nombre:"), nombre);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Jodete en red");
        dialogo.setHeaderText("Conectarse al servidor");
        dialogo.getDialogPane().setContent(grilla);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        while (true) {
            if (dialogo.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return null;
            try {
                int pServidor = Integer.parseInt(puertoServidor.getText().trim());
                int pLocal = Integer.parseInt(puertoLocal.getText().trim());
                String jugador = nombre.getText().trim();
                if (!jugador.isEmpty()) {
                    return new DatosConexion(ipServidor.getText().trim(), pServidor,
                            ipLocal.getText().trim(), pLocal, jugador);
                }
                mostrarError("Ingresá un nombre.");
            } catch (NumberFormatException e) {
                mostrarError("Los puertos deben ser números.");
            }
        }
    }

    public void mostrarRanking(List<Ranking.Entrada> top) {
        StringBuilder texto = new StringBuilder();
        if (top.isEmpty()) {
            texto.append("Todavía no hay partidas registradas.");
        }
        for (int i = 0; i < top.size(); i++) {
            Ranking.Entrada e = top.get(i);
            texto.append(i + 1).append(". ").append(e.getNombre())
                    .append(" - ").append(e.getVictorias()).append(" victorias\n");
        }
        Alert dialogo = new Alert(Alert.AlertType.INFORMATION, texto.toString().trim(), ButtonType.CLOSE);
        dialogo.setTitle("Ranking");
        dialogo.setHeaderText("🏆 TOP 5");
        dialogo.showAndWait();
    }

    public void mostrarError(String mensaje) {
        Alert dialogo = new Alert(Alert.AlertType.ERROR, mensaje, ButtonType.OK);
        dialogo.setHeaderText(null);
        dialogo.showAndWait();
    }
}