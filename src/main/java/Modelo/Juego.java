package Modelo;

import Persistencia.Repositorio;
import ar.edu.unlu.rmimvc.observer.IObservadorRemoto;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;


public class Juego extends ObservableRemoto implements IJuego, Serializable {
    private static final long serialVersionUID = 1L;
    private static final int CARTAS_INICIALES = 5;
    private static final int CARTAS_DE_PENALIZACION = 2;
    private static final int MINIMO_PARA_CONTINUAR = 3;
    private static final int SEGUNDOS_ENTRE_CONTROLES = 2;
    private static final String LATIDO = "LATIDO";
    private static final Logger LOG = Logger.getLogger(Juego.class.getName());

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
    private transient Set<String> conectados;
    private transient Map<String, IObservadorRemoto> observadoresPorNombre;
    private transient ScheduledExecutorService vigilante;
    private transient boolean pausada;
    private transient boolean cerrada;

    public Juego(int cantidadEsperada, Repositorio repositorio) throws RemoteException {
        this.cantidadEsperada = cantidadEsperada;
        inicializarTransitorios();
        restaurar(repositorio);
    }

    /** Reconecta el modelo con el almacenamiento. Se usa al crearlo y al cargar una partida guardada. */
    public void restaurar(Repositorio repositorio) {
        this.repositorio = repositorio;
        this.ranking = repositorio.cargarRanking();
        iniciarVigilancia();
    }

    private void inicializarTransitorios() {
        conectados = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        observadoresPorNombre = new ConcurrentHashMap<>();
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        inicializarTransitorios();
        pausada = true; // al cargar, la partida espera a que se reconecten todos los jugadores
    }

    // ============================ OBSERVADORES ============================
    // La lista de la librería no está sincronizada: se protege con el mismo candado del modelo.

    @Override
    public synchronized void agregarObservador(IObservadorRemoto o) throws RemoteException {
        super.agregarObservador(o);
    }

    @Override
    public synchronized void removerObservador(IObservadorRemoto o) throws RemoteException {
        super.removerObservador(o);
    }

    // ============================ CONEXIONES ============================
    // Las operaciones que modifican el estado son synchronized: RMI atiende cada llamada en un hilo distinto.
    // Las consultas NO lo son: así un cliente puede consultar mientras el modelo lo está notificando.

    @Override
    public synchronized void agregarJugador(String nombre, IObservadorRemoto observador) {
        String limpio = (nombre == null) ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            throw rechazar(observador, new IllegalArgumentException("El nombre no puede estar vacío."));
        }
        if (enCurso) {
            reconectar(limpio, observador);
            return;
        }
        for (Jugador j : participantes) {
            if (j.getNombre().equalsIgnoreCase(limpio)) {
                throw rechazar(observador, new IllegalArgumentException("Ya hay un jugador con ese nombre."));
            }
        }

        Jugador nuevo = new Jugador(limpio);
        participantes.add(nuevo);
        jugadores.add(nuevo);
        registrarConexion(nuevo, observador);
        registrarAfectado(nuevo, conectados.size()); // el Narrador lo usa para anunciar quién entró
        notificar(Evento.JUGADOR_CONECTADO);

        if (participantes.size() == cantidadEsperada) {
            iniciarPartida();
        }
    }

    /** En una partida ya empezada solo pueden volver los jugadores que estaban en ella. */
    private void reconectar(String nombre, IObservadorRemoto observador) {
        Jugador jugador = buscarParticipante(nombre);
        if (jugador == null) {
            throw rechazar(observador, new IllegalStateException(
                    "La partida ya comenzó y no hay ningún jugador con ese nombre. "
                            + "Para retomar una partida, usá el mismo nombre con el que jugabas."));
        }
        if (conectados.contains(jugador.getNombre())) {
            throw rechazar(observador, new IllegalArgumentException("Ese jugador ya está conectado."));
        }
        registrarConexion(jugador, observador);
        registrarAfectado(jugador, conectados.size());
        notificar(Evento.JUGADOR_CONECTADO);

        if (pausada && todosConectados()) {
            pausada = false;
            notificar(Evento.PARTIDA_REANUDADA);
        }
    }

    @Override
    public synchronized void desconectar(String nombre) {
        Jugador jugador = buscarParticipante(nombre);
        if (jugador == null || !conectados.remove(jugador.getNombre())) {
            return; // no estaba conectado, o ya se lo dio de baja
        }
        olvidarObservador(jugador.getNombre());
        registrarAfectado(jugador, 0); // el Narrador lo usa para anunciar quién se fue

        if (!enCurso) {                                     // sala de espera: el lugar queda libre
            participantes.remove(jugador);
            jugadores.remove(jugador);
        } else if (juegoTerminado) {                        // ya no hay quién decida cómo seguir
            cerrada = true;
        } else if (jugadores.contains(jugador) && !pausada) {
            pausarPorDesconexion();
        }
        notificar(Evento.JUGADOR_DESCONECTADO);
    }

    /** La partida se congela y se guarda sola, para retomarla cuando el jugador vuelva. */
    private void pausarPorDesconexion() {
        pausada = true;
        if (esperandoPalo) {                                // una partida con elección pendiente no se puede guardar
            esperandoPalo = false;                          // se cancela y se conserva el palo vigente
            cerrarTurno();
        }
        if (puedeGuardarse()) {
            try {
                repositorio.guardarPartida(this);
            } catch (IllegalStateException e) {
                LOG.log(Level.WARNING, "No se pudo guardar la partida al pausarla", e);
            }
        }
    }

    private void registrarConexion(Jugador jugador, IObservadorRemoto observador) {
        conectados.add(jugador.getNombre());
        observadoresPorNombre.put(jugador.getNombre(), observador);
    }

    /** Saca al observador de la lista de la librería: si queda uno caído, rompe las notificaciones. */
    private void olvidarObservador(String nombre) {
        IObservadorRemoto observador = observadoresPorNombre.remove(nombre);
        quitarDeLaLista(observador);
    }

    private void quitarDeLaLista(IObservadorRemoto observador) {
        if (observador == null) return;
        try {
            removerObservador(observador);
        } catch (Exception e) {
            LOG.warning("No se pudo quitar un observador: " + e);
        }
    }

    /** Un cliente cuya conexión se rechaza no puede quedar en la lista de observadores. */
    private RuntimeException rechazar(IObservadorRemoto observador, RuntimeException motivo) {
        quitarDeLaLista(observador);
        return motivo;
    }

    private boolean todosConectados() {
        for (Jugador j : jugadores) {
            if (!conectados.contains(j.getNombre())) return false;
        }
        return true;
    }

    // ============================ VIGILANCIA ============================

    private void iniciarVigilancia() {
        if (vigilante != null) return;
        vigilante = Executors.newSingleThreadScheduledExecutor(tarea -> {
            Thread hilo = new Thread(tarea, "vigilante-de-conexiones");
            hilo.setDaemon(true);
            return hilo;
        });
        vigilante.scheduleWithFixedDelay(this::verificarConexiones,
                SEGUNDOS_ENTRE_CONTROLES, SEGUNDOS_ENTRE_CONTROLES, TimeUnit.SECONDS);
    }

    /** Le manda un latido a cada cliente; el que no responde se da de baja. */
    private void verificarConexiones() {
        try {
            for (Map.Entry<String, IObservadorRemoto> e : new ArrayList<>(observadoresPorNombre.entrySet())) {
                try {
                    e.getValue().actualizar(this, LATIDO);
                } catch (Exception caido) {
                    desconectar(e.getKey());
                }
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Error en la vigilancia de conexiones", e); // no debe cortar la tarea periódica
        }
    }

    // ============================ JUGADAS ============================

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
        if (jugador == null || pausada || jugador != getJugadorActual() || !esperandoPalo) return;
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

    @@Override
    public synchronized boolean guardarPartida(String nombre) {
        Jugador jugador = buscarParticipante(nombre);
        if (jugador == null || !enCurso || pausada || !puedeGuardarse()) return false;
        try {
            repositorio.guardarPartida(this);
        } catch (IllegalStateException e) {
            LOG.log(Level.WARNING, "No se pudo guardar la partida", e);
            return false;
        }
        pausada = true; // desde ahora la partida queda congelada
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
        return enCurso && !pausada && !juegoTerminado && !esperandoPalo && jugador == getJugadorActual();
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
            LOG.log(Level.WARNING, "No se pudo actualizar el ranking", e);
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
            if (j.getNombre().equalsIgnoreCase(nombre)) return j;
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
    public boolean isPausada() { return pausada; }
    public boolean isEnCurso() { return enCurso; }
    public boolean puedeGuardarse() { return !juegoTerminado && !esperandoPalo; } // lo usa Repositorio
    public Palo getPaloActivo() { return paloActivo; }
    public Carta getCartaSuperior() { return pila.verUltimaCarta(); }
    public Jugador getGanador() { return ganador; }
    public Jugador getJugadorAfectado() { return jugadorAfectado; }
    public int getCantidadAfectada() { return cantidadAfectada; }
    public int getCantidadEsperada() { return cantidadEsperada; }
    public Jugador getJugadorActual() { return jugadores.get(indiceJugadorActual); }

    /** @return el nombre, o null si todavía no hay jugadores (sala de espera vacía). */
    public String getNombreJugadorActual() {
        return jugadores.isEmpty() ? null : jugadores.get(indiceJugadorActual).getNombre();
    }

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
            // Lo más probable es un cliente caído: la librería corta el envío al primero que falla.
            LOG.warning("No se pudo notificar el evento " + evento + ": " + e);
            if (vigilante != null) {
                vigilante.execute(this::verificarConexiones); // se busca y da de baja al caído enseguida
            }
        }
    }
}