package com.corzo.gasolinera.model;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Contexto compartido por todos los actores: parámetros, recursos compartidos, estadísticas y
 * la lista de observadores. Es el único punto por el que el modelo publica eventos.
 *
 * <p>Regla de oro contra interbloqueos: NINGÚN hilo llama a {@link #publicar} mientras tiene
 * tomado el cerrojo de otro recurso. Así el único orden de cerrojos posible es
 * "notificación -> recurso", que nunca forma ciclos.
 */
public final class Entorno {

    private final ParametrosSimulacion parametros;
    private final ControlSimulacion control = new ControlSimulacion();
    private final SalaDeEspera<Cliente> sala;
    private final Bombas bombas;
    private final BarraDeTickets<Ticket> barra;
    private final Estadisticas estadisticas = new Estadisticas();
    private final List<SimulacionListener> listeners = new CopyOnWriteArrayList<>();
    private final Object cerrojoNotificacion = new Object();

    public Entorno(ParametrosSimulacion parametros) {
        this.parametros = parametros;
        this.sala = new SalaDeEspera<>(parametros.capacidadSala());
        this.bombas = new Bombas(parametros.bombas(), control::ahoraMs);
        this.barra = new BarraDeTickets<>(parametros.capacidadBarra());
    }

    public ParametrosSimulacion parametros() {
        return parametros;
    }

    public ControlSimulacion control() {
        return control;
    }

    public SalaDeEspera<Cliente> sala() {
        return sala;
    }

    public Bombas bombas() {
        return bombas;
    }

    public BarraDeTickets<Ticket> barra() {
        return barra;
    }

    public Estadisticas estadisticas() {
        return estadisticas;
    }

    public double ahoraMs() {
        return control.ahoraMs();
    }

    public void agregarListener(SimulacionListener listener) {
        listeners.add(listener);
    }

    public void quitarListener(SimulacionListener listener) {
        listeners.remove(listener);
    }

    /**
     * Publica un evento. La foto de los recursos y la notificación se hacen dentro del mismo
     * bloque sincronizado para que los observadores reciban los eventos en el mismo orden en que
     * se tomaron las fotos.
     */
    public void publicar(TipoEvento tipo, ActorTipo actorTipo, int actorId, EstadoActor estado,
                         int recurso, String mensaje) {
        synchronized (cerrojoNotificacion) {
            EventoSimulacion evento = new EventoSimulacion(tipo, actorTipo, actorId, estado, recurso,
                    mensaje, control.ahoraMs(), sala.tamano(), barra.tamano(), bombas.estado());
            for (SimulacionListener listener : listeners) {
                try {
                    listener.onEvento(evento);
                } catch (RuntimeException ex) {
                    System.err.println("Un observador lanzó una excepción: " + ex);
                }
            }
        }
    }
}
