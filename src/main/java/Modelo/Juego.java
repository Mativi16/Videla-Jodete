package Modelo;

import Persistencia.Repositorio;
import ar.edu.unlu.rmimvc.observer.ObservableRemoto;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class Juego extends ObservableRemoto implements IJuego, Serializable {
    private static final long serialVersionUID = 1L;
    private static final int CARTAS_INICIALES = 5;
    private static final int CARTAS_DE_PENALIZACION = 2;
    private static final int MINIMO_PARA_CONTINUAR = 3;

    private final int cantidadEsperada;
    private final List<Jugador> participantes = new ArrayList<>();
    private final List<Jugador> jugadores = new ArrayList<>();
    private final Reglas reglas = new Reglas();
    private Mazo mazo = new Mazo();
    private PilaDeDescarte pila = new PilaDeDescarte();

    private boolean enCurso;
    private int indiceJugadorActual;
    private boolean sentidoHorario = true;
    private boolean juegoTerminado;
    private boolean debeRepetirTurno;
    private boolean esperandoPalo;
    private Palo paloActivo;
    private Jugador ganador;
    private Jugador jugadorAfectado;
    private int cantidadAfectada;

    // Lo que NO se guarda en el archivo: se vuelve a crear al cargar la partida.
    private transient Repositorio repositorio;
    private transient Ranking ranking;
    private transient Set<String> conectados = nuevoConjuntoDeNombres();
    private transient boolean guardada;
    private transient boolean cerrada;

    public Juego(int cantidadEsperada, Repositorio repositorio) throws RemoteException {
        this.cantidadEsperada = cantidadEsperada;
        restaurar(repositorio);
    }

    /** Reconecta el modelo con el almacenamiento. Se usa al crearlo y al cargar una partida guardada. */
    public void restaurar(Repositorio repositorio) {
        this.repositorio = repositorio;
        this.ranking = repositorio.cargarRanking();
    }

    private static Set<String> nuevoConjuntoDeNombres() {
        return new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        conectados = nuevoConjuntoDeNombres(); // al cargar, nadie está conectado todavía
    }

    // ============================ OPERACIONES REMOTAS ============================
    // Las que modifican el estado son synchronized: RMI atiende cada llamada en un hilo distinto.
    // Las consultas NO lo son: así un cliente puede consultar mientras el modelo lo está notificando.

    @Override
    public synchronized void agregarJugador(String nombre) {
        String limpio = (nombre == null) ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (enCurso) {
            reconectar(limpio);
            return;
        }
        for (Jugador j : participantes) {
            if (j.getNombre().equalsIgnoreCase(limpio)) {
                throw new IllegalArgumentException("Ya hay un jugador con ese nombre.");
            }
        }

        Jugador nuevo = new Jugador(limpio);
        participantes.add(nuevo);
        jugadores.add(nuevo);
        conectados.add(nuevo.getNombre());
        registrarAfectado(nuevo, conectados.size()); // el Narrador lo usa para anunciar quién entró
        notificar(Evento.JUGADOR_CONECTADO);

        if (participantes.size() == cantidadEsperada) {
            iniciarPartida();
        }
    }

    /** En una partida ya empezada solo pueden volver los jugadores que estaban en ella. */
    private void reconectar(String nombre) {
        Jugador jugador = buscarParticipante(nombre);
        if (jugador == null) {
            throw new IllegalStateException("La partida ya comenzó y no hay ningún jugador con ese nombre. "
                    + "Para retomar una partida guardada, usá el mismo nombre con el que jugabas.");
        }
        if (conectados.contains(jugador.getNombre())) {
            throw new IllegalArgumentException("Ese jugador ya está conectado.");
        }
        conectados.add(jugador.getNombre());
        registrarAfectado(jugador, conectados.size());
        notificar(Evento.JUGADOR_CONECTADO);

        if (conectados.size() == participantes.size()) {
            notificar(Evento.PARTIDA_REANUDADA);
        }
    }

    @Override
    public synchronized boolean jugarCarta(String nombre, int indice, boolean dijoJodete) {
        Jugador jugador = buscarJugador(nombre);
        if (jugador == null || !ejecutarJugada(jugador, indice)) {
            return false;
        }
        if (!juegoTerminado && jugador.getMano().size() == 1 && !dijoJodete) {
            penalizarJugador(jugador);
        }
        return true;
    }

    @Override
    public synchronized void robarYPasar(String nombre) {
        Jugador jugador = buscarJugador(nombre);
        if (jugador == null || !puedeActuar(jugador)) return;
        darCartas(jugador, 1);
        notificar(Evento.CARTA_TOMADA);
        cerrarTurno();
    }

    @Override
    public synchronized void elegirPalo(String nombre, Palo palo) {
        Jugador jugador = buscarJugador(nombre);
        if (jugador == null || jugador != getJugadorActual() || !esperandoPalo) return;
        if (palo == null || palo == Palo.COMODIN) return;
        paloActivo = palo;
        esperandoPalo = false;
        notificar(Evento.PALO_ELEGIDO);
        cerrarTurno();
    }

    @Override
    public List<Carta> getMano(String nombre) {
        Jugador jugador = buscarJugador(nombre);
        return jugador == null ? new ArrayList<Carta>() : new ArrayList<>(jugador.getMano());
    }

    @Override
    public List<Ranking.Entrada> getTop5() {
        return ranking.top();
    }

    // ============================ GUARDAR ============================

    @Override
    public synchronized boolean guardarPartida(String nombre) {
        Jugador jugador = buscarParticipante(nombre);
        if (jugador == null || !enCurso || guardada || !puedeGuardarse()) return false;
        try {
            repositorio.guardarPartida(this);
        } catch (IllegalStateException e) {
            System.err.println("No se pudo guardar la partida: " + e.getMessage() + " / " + e.getCause());
            return false;
        }
        guardada = true; // desde ahora la partida queda congelada
        registrarAfectado(jugador, 0); // el Narrador lo usa para anunciar quién guardó
        notificar(Evento.PARTIDA_GUARDADA);
        return true;
    }

    // ============================ FLUJO DE LA PARTIDA ============================

    private void iniciarPartida() {
        enCurso = true;
        for (int i = 0; i < CARTAS_INICIALES; i++) {
            for (Jugador j : jugadores) {
                j.agregarCarta(sacarDelMazo());
            }
        }
        Carta primera = sacarDelMazo();
        while (primera.esComodin()) {
            mazo.agregarCarta(primera);
            mazo.shuffle();
            primera = sacarDelMazo();
        }
        pila.ponerCarta(primera);
        paloActivo = primera.getPalo();
        notificar(Evento.INICIO_PARTIDA);
    }

    private boolean ejecutarJugada(Jugador jugador, int indice) {
        if (!puedeActuar(jugador)) return false;
        if (indice < 0 || indice >= jugador.getMano().size()) return false;

        Carta carta = jugador.getMano().get(indice);
        if (!reglas.puedeJugar(carta, pila.verUltimaCarta(), paloActivo)) return false;

        jugador.getMano().remove(indice);
        pila.ponerCarta(carta);
        if (!carta.esComodin()) {
            paloActivo = carta.getPalo();
        }
        notificar(Evento.CARTA_JUGADA);

        if (jugador.sinCartas()) {
            ganador = jugador;
            juegoTerminado = true;
            registrarVictoria();
            notificar(Evento.JUEGO_TERMINADO);
            return true;
        }

        carta.aplicarEfecto(this);

        if (!esperandoPalo) {
            cerrarTurno();
        }
        return true;
    }

    private boolean puedeActuar(Jugador jugador) {
        return enCurso && !guardada && !juegoTerminado && !esperandoPalo && jugador == getJugadorActual();
    }

    private void penalizarJugador(Jugador jugador) {
        darCartas(jugador, CARTAS_DE_PENALIZACION);
        registrarAfectado(jugador, CARTAS_DE_PENALIZACION);
        notificar(Evento.PENALIZACION);
    }

    private void registrarVictoria() {
        try {
            ranking.registrarVictoria(ganador.getNombre());
            repositorio.guardarRanking(ranking);
            repositorio.borrarPartida(); // una partida terminada ya no se puede retomar
        } catch (IllegalStateException e) {
            System.err.println("No se pudo actualizar el ranking: " + e.getMessage());
        }
    }

    // ============================ FIN DE PARTIDA ============================

    /** Hay ganador y todavía quedan al menos dos jugadores para seguir compitiendo. */
    public boolean puedeContinuar() {
        return juegoTerminado && jugadores.size() >= MINIMO_PARA_CONTINUAR;
    }

    /** El ganador sale de la ronda y el resto sigue con sus cartas. */
    @Override
    public synchronized void continuarPartida(String nombre) {
        if (!esGanador(nombre) || cerrada || !puedeContinuar()) return;

        int indiceGanador = jugadores.indexOf(ganador);
        jugadores.remove(indiceGanador);
        indiceJugadorActual = sentidoHorario
                ? indiceGanador % jugadores.size()
                : (indiceGanador - 1 + jugadores.size()) % jugadores.size();

        ganador = null;
        juegoTerminado = false;
        notificar(Evento.AVANCE_TURNO);
    }

    /** Nueva partida con los mismos jugadores, mazo nuevo y manos vacías. */
    @Override
    public synchronized void reiniciarPartida(String nombre) {
        if (!esGanador(nombre) || cerrada) return;

        mazo = new Mazo();
        pila = new PilaDeDescarte();
        jugadores.clear();
        jugadores.addAll(participantes);
        for (Jugador j : jugadores) {
            j.vaciarMano();
        }
        indiceJugadorActual = 0;
        sentidoHorario = true;
        juegoTerminado = false;
        debeRepetirTurno = false;
        esperandoPalo = false;
        ganador = null;
        jugadorAfectado = null;
        cantidadAfectada = 0;
        iniciarPartida();
    }

    @Override
    public synchronized void cerrarPartida(String nombre) {
        if (!esGanador(nombre) || cerrada) return;
        cerrada = true;
        notificar(Evento.PARTIDA_CERRADA);
    }

    private boolean esGanador(String nombre) {
        return juegoTerminado && ganador != null && ganador.getNombre().equals(nombre);
    }

    // ============================ USADOS POR LOS EFECTOS ============================

    public void robarCartas(Jugador jugador, int cantidad) {
        darCartas(jugador, cantidad);
        registrarAfectado(jugador, cantidad);
        notificar(Evento.CARTAS_ROBADAS);
    }

    public void esperarEleccionDePalo() {
        esperandoPalo = true;
        notificar(Evento.CAMBIO_PALO);
    }

    public void avanzarTurnoInterno() {
        int paso = sentidoHorario ? 1 : -1;
        indiceJugadorActual = (indiceJugadorActual + paso + jugadores.size()) % jugadores.size();
    }

    public void setDebeRepetir(boolean valor) { this.debeRepetirTurno = valor; }

    public void setSentidoHorario(boolean valor) {
        this.sentidoHorario = valor;
        if (jugadores.size() == 2) {
            this.debeRepetirTurno = true;
        }
    }

    // ============================ PRIVADOS ============================

    private void cerrarTurno() {
        if (debeRepetirTurno) {
            debeRepetirTurno = false;
        } else {
            avanzarTurnoInterno();
        }
        notificar(Evento.AVANCE_TURNO);
    }

    private void darCartas(Jugador jugador, int cantidad) {
        for (int i = 0; i < cantidad; i++) {
            Carta carta = sacarDelMazo();
            if (carta != null) {
                jugador.agregarCarta(carta);
            }
        }
    }

    private Carta sacarDelMazo() {
        if (mazo.estaVacio()) {
            for (Carta c : pila.getCartasMenosUltima()) {
                mazo.agregarCarta(c);
            }
            mazo.shuffle();
            pila.reiniciarCon(pila.verUltimaCarta());
        }
        return mazo.tomarCarta(); // null solo si no queda ninguna carta en juego
    }

    private void registrarAfectado(Jugador jugador, int cantidad) {
        jugadorAfectado = jugador;
        cantidadAfectada = cantidad;
    }

    /** Busca entre los que siguen en la ronda. */
    private Jugador buscarJugador(String nombre) {
        for (Jugador j : jugadores) {
            if (j.getNombre().equals(nombre)) return j;
        }
        return null;
    }

    /** Busca entre todos los que empezaron la partida, incluso los que ya salieron de la ronda. */
    private Jugador buscarParticipante(String nombre) {
        for (Jugador j : participantes) {
            if (j.getNombre().equalsIgnoreCase(nombre)) return j;
        }
        return null;
    }

    // ============================ CONSULTAS ============================

    public boolean isSentidoHorario() { return sentidoHorario; }
    public boolean isJuegoTerminado() { return juegoTerminado; }
    public boolean isEsperandoPalo() { return esperandoPalo; }
    public boolean puedeGuardarse() { return !juegoTerminado && !esperandoPalo; } // lo usa Repositorio
    public Palo getPaloActivo() { return paloActivo; }
    public Carta getCartaSuperior() { return pila.verUltimaCarta(); }
    public Jugador getGanador() { return ganador; }
    public Jugador getJugadorAfectado() { return jugadorAfectado; }
    public int getCantidadAfectada() { return cantidadAfectada; }
    public int getCantidadEsperada() { return cantidadEsperada; }
    public Jugador getJugadorActual() { return jugadores.get(indiceJugadorActual); }

    public Jugador getSiguienteJugador() {
        int paso = sentidoHorario ? 1 : -1;
        return jugadores.get((indiceJugadorActual + paso + jugadores.size()) % jugadores.size());
    }

    public Map<String, Integer> getCartasPorJugador() {
        Map<String, Integer> resultado = new LinkedHashMap<>();
        for (Jugador j : jugadores) {
            resultado.put(j.getNombre(), j.getMano().size());
        }
        return resultado;
    }

    public List<String> getNombresParticipantes() {
        List<String> nombres = new ArrayList<>();
        for (Jugador j : participantes) {
            nombres.add(j.getNombre());
        }
        return nombres;
    }

    // ============================ NOTIFICACIÓN ============================

    /** Envía a todos los observadores remotos una foto del estado actual junto con el evento. */
    public void notificar(Evento evento) {
        try {
            notificarObservadores(new Notificacion(evento, this));
        } catch (Exception e) {
            System.err.println("No se pudo notificar a un observador (" + evento + "):");
            e.printStackTrace();
        }
    }
}