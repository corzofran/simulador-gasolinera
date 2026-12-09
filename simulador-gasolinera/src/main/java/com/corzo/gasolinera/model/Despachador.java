package com.corzo.gasolinera.model;

import java.util.Locale;

/**
 * Despachador: toma clientes de la sala de espera (barbero dormilón), ocupa una bomba
 * (semáforo), carga el combustible y deja el ticket en la barra (productor-consumidor).
 *
 * <p>Libera la bomba ANTES de depositar el ticket: así una barra llena nunca mantiene
 * bombas ocupadas y no se forma una cadena de espera circular.
 */
public final class Despachador implements Runnable {

    private final int id;
    private final Entorno entorno;

    public Despachador(int id, Entorno entorno) {
        this.id = id;
        this.entorno = entorno;
    }

    @Override
    public void run() {
        ControlSimulacion control = entorno.control();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                control.puntoSeguro();
                Cliente cliente = entorno.sala().tomarSiHay();
                if (cliente == null) {
                    entorno.publicar(TipoEvento.DESPACHADOR_DUERME, ActorTipo.DESPACHADOR, id,
                            EstadoActor.DORMIDO, -1, "Despachador " + id + " duerme: no hay clientes");
                    cliente = entorno.sala().tomarEsperando();
                    control.puntoSeguro();
                }
                atender(cliente);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void atender(Cliente cliente) throws InterruptedException {
        Bombas bombas = entorno.bombas();

        entorno.publicar(TipoEvento.DESPACHADOR_TOMA_CLIENTE, ActorTipo.CLIENTE, cliente.id(),
                EstadoActor.ESPERANDO_BOMBA, -1, null);
        entorno.publicar(TipoEvento.DESPACHADOR_TOMA_CLIENTE, ActorTipo.DESPACHADOR, id,
                EstadoActor.ESPERANDO_BOMBA, -1,
                "Despachador " + id + " toma al cliente " + cliente.id() + " y espera una bomba libre");

        int bomba = bombas.ocupar(); // semáforo: puede bloquear si todas las bombas están en uso
        try {
            entorno.estadisticas().registrarEsperaBomba(entorno.ahoraMs() - cliente.llegadaMs());
            entorno.publicar(TipoEvento.BOMBA_OCUPADA, ActorTipo.CLIENTE, cliente.id(),
                    EstadoActor.CARGANDO, bomba,
                    String.format(Locale.ROOT, "Cliente %d carga %.0f litros en la bomba %d",
                            cliente.id(), cliente.litros(), bomba + 1));
            entorno.publicar(TipoEvento.BOMBA_OCUPADA, ActorTipo.DESPACHADOR, id,
                    EstadoActor.ATENDIENDO, bomba, null);

            entorno.control().dormir(cliente.tiempoServicioMs());
            entorno.estadisticas().registrarServicio(cliente.litros());
        } finally {
            bombas.liberar(bomba);
        }

        Ticket ticket = new Ticket(cliente, id, bomba, cliente.litros(), cliente.importe(), entorno.ahoraMs());
        entorno.publicar(TipoEvento.SERVICIO_TERMINADO, ActorTipo.CLIENTE, cliente.id(),
                EstadoActor.ESPERANDO_COBRO, -1,
                "Cliente " + cliente.id() + " termina de cargar; la bomba " + (bomba + 1) + " queda libre");

        if (!entorno.barra().depositarSiHayEspacio(ticket)) {
            entorno.publicar(TipoEvento.BARRA_LLENA, ActorTipo.DESPACHADOR, id, EstadoActor.BARRA_LLENA, -1,
                    "Despachador " + id + " espera: la barra de tickets está llena");
            entorno.barra().depositar(ticket); // monitor: espera la condición "no llena"
        }
        entorno.publicar(TipoEvento.TICKET_DEPOSITADO, ActorTipo.DESPACHADOR, id, EstadoActor.LIBRE, -1,
                "Despachador " + id + " deja el ticket del cliente " + cliente.id() + " en la barra");
    }
}
