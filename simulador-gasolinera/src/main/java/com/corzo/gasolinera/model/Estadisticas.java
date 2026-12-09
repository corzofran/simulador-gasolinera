package com.corzo.gasolinera.model;

import java.util.List;

/**
 * Contadores de la simulación. Es un monitor sencillo ({@code synchronized}): todas las
 * actualizaciones son atómicas. También permite esperar (wait/notifyAll) a que todos los
 * clientes terminen, que es lo que usa el coordinador para saber cuándo finalizar.
 */
public final class Estadisticas {

    private int atendidos;
    private int cobrados;
    private int abandonos;
    private int clientesTerminados;
    private double esperaBombaTotal;
    private int esperaBombaN;
    private double esperaCobroTotal;
    private int esperaCobroN;
    private double litros;
    private double ingresos;

    public synchronized void registrarEsperaBomba(double ms) {
        esperaBombaTotal += ms;
        esperaBombaN++;
    }

    public synchronized void registrarServicio(double litrosCargados) {
        atendidos++;
        litros += litrosCargados;
    }

    public synchronized void registrarEsperaCobro(double ms) {
        esperaCobroTotal += ms;
        esperaCobroN++;
    }

    public synchronized void registrarCobro(double importe) {
        cobrados++;
        ingresos += importe;
    }

    public synchronized void registrarAbandono() {
        abandonos++;
    }

    /** Un cliente terminó su ciclo de vida (pagó o se fue). */
    public synchronized void registrarClienteTerminado() {
        clientesTerminados++;
        notifyAll();
    }

    /** Bloquea hasta que {@code total} clientes hayan terminado. */
    public synchronized void esperarClientesTerminados(int total) throws InterruptedException {
        while (clientesTerminados < total) {
            wait();
        }
    }

    public synchronized int atendidos() {
        return atendidos;
    }

    public synchronized int cobrados() {
        return cobrados;
    }

    public synchronized int abandonos() {
        return abandonos;
    }

    public synchronized int clientesTerminados() {
        return clientesTerminados;
    }

    public synchronized ResumenEstadisticas resumen(int clientesTotales, int maxFila, int maxBarra,
                                                    List<Double> usoBombas, double duracionMs) {
        return new ResumenEstadisticas(
                clientesTotales, atendidos, cobrados, abandonos,
                esperaBombaN == 0 ? 0 : esperaBombaTotal / esperaBombaN,
                esperaCobroN == 0 ? 0 : esperaCobroTotal / esperaCobroN,
                litros, ingresos, usoBombas, maxFila, maxBarra, duracionMs);
    }
}
