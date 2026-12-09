package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlSimulacionTest {

    @Test
    @Timeout(10)
    void elHiloSeBloqueaEnPausaYContinuaAlReanudar() throws Exception {
        ControlSimulacion control = new ControlSimulacion();
        control.pausar();
        AtomicBoolean paso = new AtomicBoolean();
        CountDownLatch fin = new CountDownLatch(1);
        Thread hilo = new Thread(() -> {
            try {
                control.puntoSeguro();
                paso.set(true);
            } catch (InterruptedException ignorada) {
                Thread.currentThread().interrupt();
            } finally {
                fin.countDown();
            }
        });
        hilo.start();

        Thread.sleep(200);
        assertFalse(paso.get(), "El hilo no debía pasar el punto seguro en pausa");
        control.reanudar();
        assertTrue(fin.await(5, TimeUnit.SECONDS));
        assertTrue(paso.get());
    }

    @Test
    @Timeout(10)
    void unaInterrupcionDespiertaAlHiloEnPausa() throws Exception {
        ControlSimulacion control = new ControlSimulacion();
        control.pausar();
        AtomicBoolean interrumpido = new AtomicBoolean();
        Thread hilo = new Thread(() -> {
            try {
                control.puntoSeguro();
            } catch (InterruptedException e) {
                interrumpido.set(true);
            }
        });
        hilo.start();
        Thread.sleep(100);
        hilo.interrupt();
        hilo.join(5000);
        assertFalse(hilo.isAlive());
        assertTrue(interrumpido.get());
    }

    @Test
    void elRelojSimuladoSeCongelaEnPausa() throws Exception {
        ControlSimulacion control = new ControlSimulacion();
        control.iniciarReloj();
        Thread.sleep(100);
        control.pausar();
        double congelado = control.ahoraMs();
        Thread.sleep(200);
        assertEquals(congelado, control.ahoraMs(), 1.0);
        control.reanudar();
        Thread.sleep(100);
        assertTrue(control.ahoraMs() > congelado + 50);
    }

    @Test
    void laVelocidadEscalaElRelojSimulado() throws Exception {
        ControlSimulacion control = new ControlSimulacion();
        control.setVelocidad(4.0);
        control.iniciarReloj();
        Thread.sleep(250);
        double simulado = control.ahoraMs();
        assertTrue(simulado > 600, "A 4x deberían pasar ~1000 ms simulados, pasaron " + simulado);
    }

    @Test
    @Timeout(10)
    void dormirEsMasRapidoConMayorVelocidad() throws Exception {
        ControlSimulacion control = new ControlSimulacion();
        control.setVelocidad(10.0);
        long inicio = System.nanoTime();
        control.dormir(1000); // 1 s simulado = ~100 ms reales
        long realMs = (System.nanoTime() - inicio) / 1_000_000;
        assertTrue(realMs < 600, "Tardó " + realMs + " ms reales");
    }

    @Test
    void rechazaVelocidadesInvalidas() {
        ControlSimulacion control = new ControlSimulacion();
        assertThrows(IllegalArgumentException.class, () -> control.setVelocidad(0));
        assertThrows(IllegalArgumentException.class, () -> control.setVelocidad(-1));
        assertThrows(IllegalArgumentException.class, () -> control.setVelocidad(1000));
    }
}
