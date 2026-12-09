package com.corzo.gasolinera.model;

import java.util.List;

/** Métricas de la simulación (tiempos en milisegundos simulados). */
public record ResumenEstadisticas(
        int clientesTotales,
        int atendidos,
        int cobrados,
        int abandonos,
        double esperaPromedioBombaMs,
        double esperaPromedioCobroMs,
        double litrosTotales,
        double ingresosTotales,
        List<Double> usoBombasPct,
        int maxFila,
        int maxBarra,
        double duracionMs) {

    public ResumenEstadisticas {
        usoBombasPct = List.copyOf(usoBombasPct);
    }
}
