package com.corzo.gasolinera.model;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Cajero: consume tickets de la barra (monitor), cobra y avisa al cliente que ya puede irse. */
public final class Cajero implements Runnable {

    private final int id;
    private final Entorno entorno;

    public Cajero(int id, Entorno entorno) {
        this.id = id;
        this.entorno = entorno;
    }

    @Override
    public void run() {
        ControlSimulacion control = entorno.control();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                control.puntoSeguro();
                Ticket ticket = entorno.barra().tomarSiHay();
                if (ticket == null) {
                    entorno.publicar(TipoEvento.CAJERO_ESPERA, ActorTipo.CAJERO, id,
                            EstadoActor.ESPERANDO_TICKET, -1, null);
                    ticket = entorno.barra().tomar(); // monitor: espera la condición "no vacía"
                    control.puntoSeguro();
                }
                cobrar(ticket);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void cobrar(Ticket ticket) throws InterruptedException {
        Cliente cliente = ticket.cliente();
        entorno.estadisticas().registrarEsperaCobro(entorno.ahoraMs() - ticket.creadoMs());

        entorno.publicar(TipoEvento.TICKET_TOMADO, ActorTipo.CLIENTE, cliente.id(),
                EstadoActor.PAGANDO, id - 1, null);
        entorno.publicar(TipoEvento.TICKET_TOMADO, ActorTipo.CAJERO, id, EstadoActor.COBRANDO, -1,
                "Cajero " + id + " empieza a cobrar al cliente " + cliente.id());

        double variacion = ThreadLocalRandom.current().nextDouble(0.8, 1.2);
        entorno.control().dormir(entorno.parametros().tiempoCobroMs() * variacion);

        entorno.estadisticas().registrarCobro(ticket.importe());
        entorno.publicar(TipoEvento.COBRO_TERMINADO, ActorTipo.CAJERO, id, EstadoActor.LIBRE, -1,
                String.format(Locale.ROOT, "Cajero %d cobró $%.2f al cliente %d", id, ticket.importe(), cliente.id()));

        cliente.marcarCobrado(); // despierta al hilo del cliente
    }
}
