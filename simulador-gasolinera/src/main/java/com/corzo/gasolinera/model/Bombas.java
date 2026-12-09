package com.corzo.gasolinera.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.function.DoubleSupplier;

/**
 * Bombas de gasolina: N unidades idénticas de un recurso. Es el caso típico de un
 * SEMÁFORO CONTADOR: el semáforo (con N permisos, justo/FIFO) limita cuántos despachadores
 * pueden cargar a la vez y el arreglo {@code ocupada} indica cuál bomba concreta les tocó.
 *
 * <p>Quien llama a {@link #ocupar()} DEBE llamar a {@link #liberar(int)} en un bloque
 * {@code finally}.
 */
public final class Bombas {

    private final Semaphore permisos;
    private final boolean[] ocupada;
    private final double[] inicioUso;
    private final double[] usoAcumuladoMs;
    private final DoubleSupplier reloj;
    private final Object cerrojo = new Object();
    private int ocupadas;

    public Bombas(int cantidad, DoubleSupplier reloj) {
        if (cantidad < 1) {
            throw new IllegalArgumentException("Debe haber al menos una bomba");
        }
        this.permisos = new Semaphore(cantidad, true); // justo: evita inanición
        this.ocupada = new boolean[cantidad];
        this.inicioUso = new double[cantidad];
        this.usoAcumuladoMs = new double[cantidad];
        this.reloj = reloj;
    }

    /** Espera un permiso y devuelve el índice (0..N-1) de la bomba asignada. */
    public int ocupar() throws InterruptedException {
        permisos.acquire();
        synchronized (cerrojo) {
            for (int i = 0; i < ocupada.length; i++) {
                if (!ocupada[i]) {
                    ocupada[i] = true;
                    inicioUso[i] = reloj.getAsDouble();
                    ocupadas++;
                    return i;
                }
            }
        }
        // Inalcanzable: hay tantos permisos como bombas.
        permisos.release();
        throw new IllegalStateException("Se obtuvo un permiso pero no hay bomba libre");
    }

    public void liberar(int indice) {
        synchronized (cerrojo) {
            if (!ocupada[indice]) {
                throw new IllegalStateException("La bomba " + indice + " no estaba ocupada");
            }
            usoAcumuladoMs[indice] += reloj.getAsDouble() - inicioUso[indice];
            ocupada[indice] = false;
            ocupadas--;
        }
        permisos.release();
    }

    public int cantidad() {
        return ocupada.length;
    }

    public int ocupadas() {
        synchronized (cerrojo) {
            return ocupadas;
        }
    }

    public int permisosDisponibles() {
        return permisos.availablePermits();
    }

    /** Foto del estado de cada bomba (true = ocupada). */
    public List<Boolean> estado() {
        synchronized (cerrojo) {
            List<Boolean> copia = new ArrayList<>(ocupada.length);
            for (boolean o : ocupada) {
                copia.add(o);
            }
            return copia;
        }
    }

    /** Porcentaje de tiempo simulado que cada bomba estuvo ocupada. */
    public List<Double> usoPorcentaje(double duracionMs) {
        synchronized (cerrojo) {
            double ahora = reloj.getAsDouble();
            List<Double> uso = new ArrayList<>(ocupada.length);
            for (int i = 0; i < ocupada.length; i++) {
                double ms = usoAcumuladoMs[i] + (ocupada[i] ? ahora - inicioUso[i] : 0);
                uso.add(duracionMs <= 0 ? 0.0 : Math.min(100.0, ms * 100.0 / duracionMs));
            }
            return uso;
        }
    }
}
