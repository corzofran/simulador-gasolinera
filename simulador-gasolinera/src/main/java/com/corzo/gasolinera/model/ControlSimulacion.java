package com.corzo.gasolinera.model;

/**
 * Control compartido por todos los hilos: pausa/reanudación, velocidad y reloj simulado.
 *
 * <p>La pausa es cooperativa: cada actor llama a {@link #puntoSeguro()} (directamente o a través
 * de {@link #dormir(double)}) y se bloquea con {@code wait()} mientras la simulación está pausada.
 * No se usa {@code Thread.suspend()} ni {@code Thread.resume()}.
 *
 * <p>El reloj simulado avanza a la velocidad configurada y se congela durante la pausa, de modo
 * que las métricas de tiempo no se distorsionan por pausas ni por cambios de velocidad.
 */
public final class ControlSimulacion {

    private static final long TRAMO_MS = 20;
    private static final double VELOCIDAD_MAXIMA = 100.0;

    private final Object cerrojo = new Object();
    private boolean pausada;
    private boolean relojActivo;
    private volatile double velocidad = 1.0;
    private double acumuladoMs;
    private long marcaNanos;

    // ---- reloj simulado ----

    public void iniciarReloj() {
        synchronized (cerrojo) {
            acumuladoMs = 0;
            marcaNanos = System.nanoTime();
            relojActivo = true;
        }
    }

    public void detenerReloj() {
        synchronized (cerrojo) {
            acumular();
            relojActivo = false;
        }
    }

    /** Milisegundos simulados transcurridos desde el inicio (sin contar pausas). */
    public double ahoraMs() {
        synchronized (cerrojo) {
            acumular();
            return acumuladoMs;
        }
    }

    /** Debe llamarse con {@code cerrojo} tomado y ANTES de cambiar pausa o velocidad. */
    private void acumular() {
        long ahora = System.nanoTime();
        if (relojActivo && !pausada) {
            acumuladoMs += (ahora - marcaNanos) / 1_000_000.0 * velocidad;
        }
        marcaNanos = ahora;
    }

    // ---- pausa / reanudación ----

    public void pausar() {
        synchronized (cerrojo) {
            acumular();
            pausada = true;
        }
    }

    public void reanudar() {
        synchronized (cerrojo) {
            acumular();
            pausada = false;
            cerrojo.notifyAll();
        }
    }

    public boolean estaPausada() {
        synchronized (cerrojo) {
            return pausada;
        }
    }

    /** Punto seguro: bloquea al hilo mientras la simulación esté en pausa. */
    public void puntoSeguro() throws InterruptedException {
        synchronized (cerrojo) {
            while (pausada) {
                cerrojo.wait();
            }
        }
    }

    // ---- velocidad ----

    public void setVelocidad(double nueva) {
        if (!(nueva > 0) || nueva > VELOCIDAD_MAXIMA) {
            throw new IllegalArgumentException("La velocidad debe estar entre 0 (excluido) y " + VELOCIDAD_MAXIMA);
        }
        synchronized (cerrojo) {
            acumular();
            velocidad = nueva;
        }
    }

    public double velocidad() {
        return velocidad;
    }

    /**
     * Espera {@code ms} milisegundos SIMULADOS. Se divide en tramos cortos para poder pausarse,
     * reaccionar a cambios de velocidad en vivo y responder a una interrupción.
     */
    public void dormir(double ms) throws InterruptedException {
        double restante = ms;
        while (restante > 0) {
            puntoSeguro();
            double v = velocidad;
            long real = Math.max(1, Math.min(TRAMO_MS, Math.round(restante / v)));
            Thread.sleep(real);
            restante -= real * v;
        }
    }
}
