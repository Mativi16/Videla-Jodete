package Main;

import Modelo.Juego;
import Persistencia.Repositorio;
import ar.edu.unlu.rmimvc.servidor.Servidor;

import java.rmi.RemoteException;
import java.util.Scanner;

public class MainServidor {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Repositorio repositorio = new Repositorio();

        System.out.print("IP de este equipo (127.0.0.1 si es una prueba local): ");
        String ip = sc.nextLine().trim();
        int puerto = pedirEntero(sc, "Puerto (1024-65535)", 1024, 65535);

        try {
            Juego modelo = crearModelo(sc, repositorio);
            new Servidor(ip, puerto).iniciar(modelo);
            System.out.println("Servidor listo en " + ip + ":" + puerto + ".");
        } catch (Exception e) {
            System.out.println("No se pudo iniciar el servidor: " + e.getMessage());
        }
    }

    /** Retoma la partida guardada si el usuario quiere; si no, arma una nueva. */
    private static Juego crearModelo(Scanner sc, Repositorio repositorio) throws RemoteException {
        if (repositorio.hayPartidaGuardada() && confirmar(sc, "Hay una partida guardada. ¿Querés retomarla?")) {
            try {
                Juego juego = repositorio.cargarPartida();
                juego.restaurar(repositorio);
                System.out.println("Partida cargada. Esperando que se reconecten: "
                        + juego.getNombresParticipantes());
                return juego;
            } catch (IllegalStateException e) {
                System.out.println("No se pudo cargar la partida guardada: " + e.getMessage());
            }
        }
        int jugadores = pedirEntero(sc, "Cantidad de jugadores (2-5)", 2, 5);
        System.out.println("Esperando " + jugadores + " jugadores...");
        return new Juego(jugadores, repositorio);
    }

    private static boolean confirmar(Scanner sc, String pregunta) {
        System.out.print(pregunta + " (s/n): ");
        String respuesta = sc.nextLine().trim().toLowerCase();
        return respuesta.equals("s") || respuesta.equals("si");
    }

    private static int pedirEntero(Scanner sc, String pregunta, int minimo, int maximo) {
        while (true) {
            System.out.print(pregunta + ": ");
            try {
                int n = Integer.parseInt(sc.nextLine().trim());
                if (n >= minimo && n <= maximo) return n;
            } catch (NumberFormatException ignored) {
                // se repite la pregunta
            }
            System.out.println("Valor inválido.");
        }
    }
}