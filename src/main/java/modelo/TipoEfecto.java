package modelo;

public enum TipoEfecto {
    SIN_EFECTO {
        @Override
        public void aplicar(Juego juego) { }
    },
    ROBAR_DOS {
        @Override
        public void aplicar(Juego juego) {
            juego.robarCartas(juego.getSiguienteJugador(), 2);
        }
    },
    ROBAR_CINCO_Y_CAMBIAR_PALO {
        @Override
        public void aplicar(Juego juego) {
            juego.robarCartas(juego.getSiguienteJugador(), 5);
            juego.esperarEleccionDePalo();
        }
    },
    SALTEAR {
        @Override
        public void aplicar(Juego juego) {
            juego.avanzarTurnoInterno();
            juego.notificar(Evento.SALTEAR_JUGADOR);
        }
    },
    CAMBIO_SENTIDO {
        @Override
        public void aplicar(Juego juego) {
            juego.setSentidoHorario(!juego.isSentidoHorario());
            juego.notificar(Evento.CAMBIO_SENTIDO);
        }
    },
    REPETIR_TURNO {
        @Override
        public void aplicar(Juego juego) {
            juego.setDebeRepetir(true);
            juego.notificar(Evento.REPETIR_TURNO);
        }
    },
    CAMBIO_PALO {
        @Override
        public void aplicar(Juego juego) {
            juego.esperarEleccionDePalo();
        }
    };

    public abstract void aplicar(Juego juego);
}