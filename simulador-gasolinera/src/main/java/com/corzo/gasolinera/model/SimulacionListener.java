package com.corzo.gasolinera.model;

/**
 * Observador del modelo (patrón Observer). El modelo no sabe quién lo escucha.
 *
 * <p>Se invoca desde los hilos de los actores, así que la implementación debe ser rápida y
 * nunca tocar la interfaz gráfica directamente.
 */
@FunctionalInterface
public interface SimulacionListener {
    void onEvento(EventoSimulacion evento);
}
