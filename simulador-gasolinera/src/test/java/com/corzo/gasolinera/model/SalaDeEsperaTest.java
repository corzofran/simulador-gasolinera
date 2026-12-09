package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifica el monitor del barbero dormilón: duerme si está vacía y rechaza si está llena. */
class SalaDeEsperaTest {

    @Test
    void rechazaClientesCuandoEstaLlena() {
        SalaDeEspera<String> sala = new SalaDeEspera<>(2);
        assertTrue(sala.intentarEntrar("a"));
        assertTrue(sala.intentarEntrar("b"));
        assertFalse(sala.intentarEntrar("c"));
        assertEquals(2, sala.tamano());
        assertEquals(2, sala.maximo());
    }

    @Test
    void atiendeEnOrdenDeLlegada() throws Exception {
        SalaDeEspera<String> sala = new SalaDeEspera<>(3);
        sala.intentarEntrar("a");
        sala.intentarEntrar("b");
        assertEquals("a", sala.tomarEsperando());
        assertEquals("b", sala.tomarSiHay());
        assertNull(sala.tomarSiHay());
    }

    @Test
    void noAceptaCapacidadInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new SalaDeEspera<String>(0));
    }

    @Test
    @Timeout(10)
    void elDespachadorDuermeHastaQueLlegaUnCliente() throws Exception {
        SalaDeEspera<String> sala = new SalaDeEspera<>(2);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        Future<String> despachador = pool.submit(sala::tomarEsperando);
        Thread.sleep(200);
        assertFalse(despachador.isDone(), "Debía seguir dormido con la sala vacía");
        sala.intentarEntrar("cliente");
        assertEquals("cliente", despachador.get(5, TimeUnit.SECONDS));
        pool.shutdownNow();
    }

    @Test
    @Timeout(10)
    void cadaClienteLoTomaUnSoloDespachador() throws Exception {
        SalaDeEspera<Integer> sala = new SalaDeEspera<>(10);
        int despachadores = 4;
        ExecutorService pool = Executors.newFixedThreadPool(despachadores);
        java.util.List<Future<Integer>> tomados = new java.util.ArrayList<>();
        for (int i = 0; i < despachadores; i++) {
            tomados.add(pool.submit(sala::tomarEsperando));
        }
        Thread.sleep(150);
        for (int c = 0; c < despachadores; c++) {
            sala.intentarEntrar(c);
        }
        java.util.Set<Integer> distintos = new java.util.HashSet<>();
        for (Future<Integer> f : tomados) {
            distintos.add(f.get(5, TimeUnit.SECONDS));
        }
        pool.shutdownNow();
        assertEquals(despachadores, distintos.size(), "Un cliente fue tomado por dos despachadores");
    }
}
