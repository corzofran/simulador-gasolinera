package com.corzo.gasolinera.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Sala de espera de capacidad limitada: MONITOR (ReentrantLock + Condition) que resuelve el
 * problema del BARBERO DORMILÓN. Los despachadores duermen mientras la sala está vacía y se
 * despiertan cuando llega un cliente; si la sala está llena, el cliente se va.
 *
 * @param <T> tipo de elemento que espera (en la simulación, {@link Cliente})
 */
public final class SalaDeEspera<T> {

    private final int capacidad;
    private final Deque<T> fila = new ArrayDeque<>();
    private final ReentrantLock cerrojo = new ReentrantLock(true);
    private final Condition hayClientes = cerrojo.newCondition();
    private int maximo;

    public SalaDeEspera(int capacidad) {
        if (capacidad < 1) {
            throw new IllegalArgumentException("La capacidad debe ser al menos 1");
        }
        this.capacidad = capacidad;
    }

    /** Intenta entrar a la fila. Devuelve false (sin esperar) si la sala está llena. */
    public boolean intentarEntrar(T cliente) {
        cerrojo.lock();
        try {
            if (fila.size() >= capacidad) {
                return false;
            }
            fila.addLast(cliente);
            maximo = Math.max(maximo, fila.size());
            hayClientes.signal();
            return true;
        } finally {
            cerrojo.unlock();
        }
    }

    /** Toma al primer cliente si lo hay; si no, devuelve null sin bloquear. */
    public T tomarSiHay() {
        cerrojo.lock();
        try {
            return fila.pollFirst();
        } finally {
            cerrojo.unlock();
        }
    }

    /** Duerme hasta que haya un cliente (la espera está dentro de un while). */
    public T tomarEsperando() throws InterruptedException {
        cerrojo.lockInterruptibly();
        try {
            while (fila.isEmpty()) {
                hayClientes.await();
            }
            return fila.pollFirst();
        } finally {
            cerrojo.unlock();
        }
    }

    public int tamano() {
        cerrojo.lock();
        try {
            return fila.size();
        } finally {
            cerrojo.unlock();
        }
    }

    public int capacidad() {
        return capacidad;
    }

    /** Mayor longitud que alcanzó la fila. */
    public int maximo() {
        cerrojo.lock();
        try {
            return maximo;
        } finally {
            cerrojo.unlock();
        }
    }
}
