package com.corzo.gasolinera.model;

/**
 * Cliente (vehículo): llega, se forma en la sala de espera (o se va si está llena), espera a que
 * un despachador lo atienda y no sale hasta que un cajero le cobra.
 *
 * <p>La espera del cobro es un monitor intrínseco ({@code synchronized} + {@code wait/notifyAll}).
 */
public final class Cliente implements Runnable {

    private static final double LITROS_PROMEDIO = 35.0;

    private final int id;
    private final double retardoLlegadaMs;
    private final double litros;
    private final Entorno entorno;
    private volatile double llegadaMs;
    private boolean cobrado; // protegido por this

    public Cliente(int id, double retardoLlegadaMs, double litros, Entorno entorno) {
        this.id = id;
        this.retardoLlegadaMs = retardoLlegadaMs;
        this.litros = litros;
        this.entorno = entorno;
    }

    public int id() {
        return id;
    }

    public double litros() {
        return litros;
    }

    public double importe() {
        return litros * ParametrosSimulacion.PRECIO_LITRO;
    }

    /** Tiempo simulado que tarda la carga: proporcional a los litros pedidos. */
    public double tiempoServicioMs() {
        return entorno.parametros().tiempoServicioMs() * litros / LITROS_PROMEDIO;
    }

    public double llegadaMs() {
        return llegadaMs;
    }

    @Override
    public void run() {
        try {
            entorno.control().dormir(retardoLlegadaMs);
            llegadaMs = entorno.ahoraMs();

            // Se publica ANTES de entrar a la fila: así ningún despachador puede publicar un estado
            // posterior de este cliente antes de que se publique EN_FILA.
            entorno.publicar(TipoEvento.CLIENTE_LLEGA, ActorTipo.CLIENTE, id, EstadoActor.EN_FILA, -1,
                    "Cliente " + id + " llega y busca lugar en la sala de espera");

            if (!entorno.sala().intentarEntrar(this)) {
                entorno.estadisticas().registrarAbandono();
                entorno.publicar(TipoEvento.CLIENTE_ABANDONA, ActorTipo.CLIENTE, id, EstadoActor.SE_FUE, -1,
                        "Cliente " + id + " se va: la sala de espera está llena");
                return;
            }
            // Solo refresca contadores (estado null): el estado del cliente ya puede haber cambiado.
            entorno.publicar(TipoEvento.CLIENTE_EN_FILA, ActorTipo.CLIENTE, id, null, -1, null);

            esperarCobro();
            entorno.publicar(TipoEvento.CLIENTE_SALE, ActorTipo.CLIENTE, id, EstadoActor.FINALIZADO, -1,
                    "Cliente " + id + " pagó y se retira");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            entorno.estadisticas().registrarClienteTerminado();
        }
    }

    /** Lo llama el cajero cuando termina de cobrar. */
    public synchronized void marcarCobrado() {
        cobrado = true;
        notifyAll();
    }

    private synchronized void esperarCobro() throws InterruptedException {
        while (!cobrado) {
            wait();
        }
    }
}
