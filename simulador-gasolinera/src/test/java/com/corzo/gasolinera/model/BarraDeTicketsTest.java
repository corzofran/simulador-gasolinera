package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifica el monitor productor-consumidor: sin pérdidas, sin duplicados y sin pasar la capacidad. */
class BarraDeTicketsTest {

    @Test
    void respetaOrdenFifo() throws Exception {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(3);
        barra.depositar(1);
        barra.depositar(2);
        barra.depositar(3);
        assertEquals(1, barra.tomar());
        assertEquals(2, barra.tomar());
        assertEquals(3, barra.tomar());
    }

    @Test
    void depositarSinEsperaDevuelveFalseSiEstaLlena() {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(2);
        assertTrue(barra.depositarSiHayEspacio(1));
        assertTrue(barra.depositarSiHayEspacio(2));
        assertFalse(barra.depositarSiHayEspacio(3));
        assertEquals(2, barra.tamano());
    }

    @Test
    void tomarSinEsperaDevuelveNullSiEstaVacia() {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(2);
        assertNull(barra.tomarSiHay());
    }

    @Test
    void noAceptaCapacidadInvalidaNiTicketsNulos() {
        assertThrows(IllegalArgumentException.class, () -> new BarraDeTickets<Integer>(0));
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(1);
        assertThrows(NullPointerException.class, () -> barra.depositar(null));
    }

    @Test
    @Timeout(10)
    void elConsumidorEsperaCuandoEstaVacia() throws Exception {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(2);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        Future<Integer> consumidor = pool.submit(barra::tomar);
        Thread.sleep(200);
        assertFalse(consumidor.isDone(), "El consumidor debía esperar con la barra vacía");
        barra.depositar(42);
        assertEquals(42, consumidor.get(5, TimeUnit.SECONDS));
        pool.shutdownNow();
    }

    @Test
    @Timeout(10)
    void elProductorEsperaCuandoEstaLlena() throws Exception {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(1);
        barra.depositar(1);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        Future<?> productor = pool.submit(() -> {
            barra.depositar(2);
            return null;
        });
        Thread.sleep(200);
        assertFalse(productor.isDone(), "El productor debía esperar con la barra llena");
        assertEquals(1, barra.tomar());
        productor.get(5, TimeUnit.SECONDS);
        assertEquals(2, barra.tomar());
        pool.shutdownNow();
    }

    @Test
    @Timeout(10)
    void unaInterrupcionLiberaAlHiloBloqueado() throws Exception {
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(1);
        List<Boolean> interrumpido = Collections.synchronizedList(new ArrayList<>());
        Thread hilo = new Thread(() -> {
            try {
                barra.tomar();
            } catch (InterruptedException e) {
                interrumpido.add(true);
            }
        });
        hilo.start();
        Thread.sleep(150);
        hilo.interrupt();
        hilo.join(5000);
        assertFalse(hilo.isAlive());
        assertEquals(1, interrumpido.size());
    }

    @Test
    @Timeout(60)
    void variosProductoresYConsumidoresNoPierdenNiDuplicanTickets() throws Exception {
        int productores = 4;
        int consumidores = 3;
        int porProductor = 300;
        int total = productores * porProductor;
        int capacidad = 5;
        BarraDeTickets<Integer> barra = new BarraDeTickets<>(capacidad);

        Set<Integer> recibidos = Collections.synchronizedSet(new HashSet<>());
        List<Integer> duplicados = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(productores + consumidores);
        List<Future<?>> tareas = new ArrayList<>();

        for (int p = 0; p < productores; p++) {
            int base = p * porProductor;
            tareas.add(pool.submit(() -> {
                for (int i = 0; i < porProductor; i++) {
                    barra.depositar(base + i);
                    if (barra.tamano() > capacidad) {
                        throw new IllegalStateException("Se excedió la capacidad de la barra");
                    }
                }
                return null;
            }));
        }
        int porConsumidor = total / consumidores;
        for (int c = 0; c < consumidores; c++) {
            int cuota = c == consumidores - 1 ? total - porConsumidor * (consumidores - 1) : porConsumidor;
            tareas.add(pool.submit(() -> {
                for (int i = 0; i < cuota; i++) {
                    Integer ticket = barra.tomar();
                    if (!recibidos.add(ticket)) {
                        duplicados.add(ticket);
                    }
                }
                return null;
            }));
        }
        for (Future<?> tarea : tareas) {
            tarea.get(50, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertEquals(total, recibidos.size(), "Se perdieron tickets");
        assertTrue(duplicados.isEmpty(), "Tickets entregados dos veces: " + duplicados);
        assertEquals(0, barra.tamano());
        assertTrue(barra.maximo() <= capacidad);
    }
}
