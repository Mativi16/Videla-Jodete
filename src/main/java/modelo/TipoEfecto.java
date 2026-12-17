package modelo;

public enum TipoEfecto {
    SIN_EFECTO("") {
        @Override
        public void aplicar(Juego juego) { }
    },
    ROBAR_DOS("ROBA 2") {
        @Override
        public void aplicar(Juego juego) {
            juego.robarCartas(juego.getSiguienteJugador(), 2);
        }
    },
    ROBAR_CINCO_Y_CAMBIAR_PALO("ROBA 5 + PALO") {
        @Override
        public void aplicar(Juego juego) {
            juego.robarCartas(juego.getSiguienteJugador(), 5);
            juego.esperarEleccionDePalo();
        }
    },
    SALTEAR("SALTEA") {
        @Override
        public void aplicar(Juego juego) {
            juego.avanzarTurnoInterno();
            juego.notificar(Evento.SALTEAR_JUGADOR);
        }
    },
    CAMBIO_SENTIDO("CAMBIA SENTIDO") {
        @Override
        public void aplicar(Juego juego) {
            juego.setSentidoHorario(!juego.isSentidoHorario());
            juego.notificar(Evento.CAMBIO_SENTIDO);
        }
    },
    REPETIR_TURNO("OTRA VEZ") {
        @Override
        public void aplicar(Juego juego) {
            juego.setDebeRepetir(true);
            juego.notificar(Evento.REPETIR_TURNO);
        }
    },
    CAMBIO_PALO("CAMBIA PALO") {
        @Override
        public void aplicar(Juego juego) {
            juego.esperarEleccionDePalo();
        }
    };

    private final String descripcion;

    TipoEfecto(String descripcion) {
        this.descripcion = descripcion;
    }

    /** Texto corto que las vistas muestran en la carta. Vacío si la carta no tiene efecto. */
    public String getDescripcion() {
        return descripcion;
    }

    public abstract void aplicar(Juego juego);
}