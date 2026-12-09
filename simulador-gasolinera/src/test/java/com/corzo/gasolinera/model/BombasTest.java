package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BombasTest {

    private static double reloj() {
        return System.nanoTime() / 1_000_000.0;
    }

    @Test
    @Timeout(30)
    void nuncaHayMasUsuariosQueBombasYNuncaSeRepiteUnaBomba() throws Exception {
        int n = 3;
        Bombas bombas = new Bombas(n, BombasTest::reloj);
        AtomicInteger dentro = new AtomicInteger();
        AtomicInteger maximo = new AtomicInteger();
        AtomicInteger repetidas = new AtomicInteger();
        Set<Integer> enUso = ConcurrentHashMap.newKeySet();

        ExecutorService pool = Executors.newFixedThreadPool(12);
        List<Future<?>> tareas = new ArrayList<>();
        for (int t = 0; t < 40; t++) {
            tareas.add(pool.submit(() -> {
                int bomba = bombas.ocupar();
                try {
                    if (!enUso.add(bomba)) {
                        repetidas.incrementAndGet();
                    }
                    maximo.accumulateAndGet(dentro.incrementAndGet(), Math::max);
                    Thread.sleep(5);
                } finally {
                    enUso.remove(bomba);
                    dentro.decrementAndGet();
                    bombas.liberar(bomba);
                }
                return null;
            }));
        }
        for (Future<?> f : tareas) {
            f.get(20, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertTrue(maximo.get() <= n, "Más usuarios que bombas: " + maximo.get());
        assertEquals(0, repetidas.get(), "Dos clientes recibieron la misma bomba");
        assertEquals(n, bombas.permisosDisponibles());
        assertEquals(0, bombas.ocupadas());
    }

    @Test
    void liberarUnaBombaLibreLanzaExcepcion() {
        Bombas bombas = new Bombas(2, BombasTest::reloj);
        assertThrows(IllegalStateException.class, () -> bombas.liberar(0));
    }

    @Test
    @Timeout(10)
    void ocuparBloqueaCuandoNoHayBombasLibres() throws Exception {
        Bombas bombas = new Bombas(1, BombasTest::reloj);
        int primera = bombas.ocupar();

        ExecutorService pool = Executors.newSingleThreadExecutor();
        Future<Integer> segunda = pool.submit(bombas::ocupar);
        Thread.sleep(200);
        assertTrue(!segunda.isDone(), "El segundo ocupar() debía esperar");

        bombas.liberar(primera);
        assertEquals(0, segunda.get(5, TimeUnit.SECONDS));
        pool.shutdownNow();
    }

    @Test
    void elEstadoReflejaLasBombasOcupadas() throws Exception {
        Bombas bombas = new Bombas(3, BombasTest::reloj);
        int a = bombas.ocupar();
        assertEquals(1, bombas.ocupadas());
        assertTrue(bombas.estado().get(a));
        bombas.liberar(a);
        assertEquals(0, bombas.ocupadas());
        assertTrue(!bombas.estado().get(a));
    }
}
