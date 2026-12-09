package com.corzo.gasolinera.model;

import java.util.List;

/**
 * Evento inmutable que el modelo publica a sus observadores.
 *
 * <p>Cada evento describe el cambio de UN actor (actorTipo/actorId/estado) y además trae una
 * "foto" del estado de los recursos tomada en el instante de publicarlo. Como la foto y la
 * notificación ocurren dentro del mismo bloque sincronizado, el orden en que se reciben los
 * eventos coincide con el orden de las fotos: la vista nunca muestra un recurso con datos viejos.
 *
 * @param estado  nuevo estado del actor; {@code null} si el evento solo refresca contadores
 * @param recurso índice de la bomba (CARGANDO/ATENDIENDO) o del cajero (PAGANDO); -1 si no aplica
 * @param mensaje texto para la bitácora; {@code null} si el evento no se registra
 */
public record EventoSimulacion(
        TipoEvento tipo,
        ActorTipo actorTipo,
        int actorId,
        EstadoActor estado,
        int recurso,
        String mensaje,
        double tiempoMs,
        int colaEspera,
        int ticketsEnBarra,
        List<Boolean> bombas) {

    public EventoSimulacion {
        bombas = List.copyOf(bombas);
    }

    public int bombasOcupadas() {
        int n = 0;
        for (boolean ocupada : bombas) {
            if (ocupada) {
                n++;
            }
        }
        return n;
    }
}
