package com.corzo.gasolinera.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Barra de tickets: buffer acotado implementado como MONITOR (ReentrantLock con las condiciones
 * {@code noLlena} y {@code noVacia}). Resuelve el problema PRODUCTOR-CONSUMIDOR: los despachadores
 * (productores) dejan tickets y los cajeros (consumidores) los cobran.
 *
 * <p>El estado compartido (la cola) es privado: solo se accede a través de los métodos del monitor.
 *
 * @param <T> tipo de ticket (en la simulación, {@link Ticket})
 */
public final class BarraDeTickets<T> {

    private final int capacidad;
    private final Deque<T> buffer = new ArrayDeque<>();
    private final ReentrantLock cerrojo = new ReentrantLock(true);
    private final Condition noLlena = cerrojo.newCondition();
    private final Condition noVacia = cerrojo.newCondition();
    private int maximo;

    public BarraDeTickets(int capacidad) {
        if (capacidad < 1) {
            throw new IllegalArgumentException("La capacidad debe ser al menos 1");
        }
        this.capacidad = capacidad;
    }

    /** Deposita un ticket; si la barra está llena, espera a que haya espacio. */
    public void depositar(T ticket) throws InterruptedException {
        Objects.requireNonNull(ticket);
        cerrojo.lockInterruptibly();
        try {
            while (buffer.size() == capacidad) {
                noLlena.await();
            }
            agregar(ticket);
        } finally {
            cerrojo.unlock();
        }
    }

    /** Deposita sin esperar; devuelve false si la barra está llena. */
    public boolean depositarSiHayEspacio(T ticket) {
        Objects.requireNonNull(ticket);
        cerrojo.lock();
        try {
            if (buffer.size() == capacidad) {
                return false;
            }
            agregar(ticket);
            return true;
        } finally {
            cerrojo.unlock();
        }
    }

    /** Toma el ticket más antiguo; si la barra está vacía, espera a que llegue uno. */
    public T tomar() throws InterruptedException {
        cerrojo.lockInterruptibly();
        try {
            while (buffer.isEmpty()) {
                noVacia.await();
            }
            return extraer();
        } finally {
            cerrojo.unlock();
        }
    }

    /** Toma un ticket sin esperar; devuelve null si la barra está vacía. */
    public T tomarSiHay() {
        cerrojo.lock();
        try {
            return buffer.isEmpty() ? null : extraer();
        } finally {
            cerrojo.unlock();
        }
    }

    // Se invocan siempre con el cerrojo tomado.
    private void agregar(T ticket) {
        buffer.addLast(ticket);
        maximo = Math.max(maximo, buffer.size());
        noVacia.signal();
    }

    private T extraer() {
        T ticket = buffer.removeFirst();
        noLlena.signal();
        return ticket;
    }

    public int tamano() {
        cerrojo.lock();
        try {
            return buffer.size();
        } finally {
            cerrojo.unlock();
        }
    }

    public int capacidad() {
        return capacidad;
    }

    /** Mayor número de tickets que hubo al mismo tiempo en la barra. */
    public int maximo() {
        cerrojo.lock();
        try {
            return maximo;
        } finally {
            cerrojo.unlock();
        }
    }
}
