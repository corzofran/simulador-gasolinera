package com.corzo.gasolinera.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Parámetros configurables de la simulación. El constructor valida todos los valores y lanza
 * {@link IllegalArgumentException} con la lista de errores encontrados.
 *
 * @param tiempoLlegadaMs  tiempo promedio (simulado) entre llegadas de clientes
 * @param tiempoServicioMs tiempo promedio (simulado) de una carga de combustible
 * @param tiempoCobroMs    tiempo promedio (simulado) que tarda un cajero en cobrar
 * @param semilla          semilla del generador aleatorio; 0 = aleatoria en cada ejecución
 */
public record ParametrosSimulacion(
        int clientes,
        int despachadores,
        int cajeros,
        int bombas,
        int capacidadSala,
        int capacidadBarra,
        int tiempoLlegadaMs,
        int tiempoServicioMs,
        int tiempoCobroMs,
        long semilla) {

    public static final double PRECIO_LITRO = 24.50;

    public ParametrosSimulacion {
        List<String> errores = validar(clientes, despachadores, cajeros, bombas, capacidadSala,
                capacidadBarra, tiempoLlegadaMs, tiempoServicioMs, tiempoCobroMs);
        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errores));
        }
    }

    public static ParametrosSimulacion porDefecto() {
        return new ParametrosSimulacion(30, 3, 2, 3, 6, 4, 1200, 4000, 1500, 0);
    }

    public static List<String> validar(int clientes, int despachadores, int cajeros, int bombas,
                                       int capacidadSala, int capacidadBarra,
                                       int tiempoLlegadaMs, int tiempoServicioMs, int tiempoCobroMs) {
        List<String> errores = new ArrayList<>();
        rango(errores, "Clientes", clientes, 1, 200);
        rango(errores, "Despachadores", despachadores, 1, 8);
        rango(errores, "Cajeros", cajeros, 1, 4);
        rango(errores, "Bombas", bombas, 1, 6);
        rango(errores, "Capacidad de la sala de espera", capacidadSala, 1, 20);
        rango(errores, "Capacidad de la barra de tickets", capacidadBarra, 1, 10);
        rango(errores, "Tiempo de llegada (ms)", tiempoLlegadaMs, 10, 60_000);
        rango(errores, "Tiempo de servicio (ms)", tiempoServicioMs, 10, 60_000);
        rango(errores, "Tiempo de cobro (ms)", tiempoCobroMs, 10, 60_000);
        return errores;
    }

    private static void rango(List<String> errores, String campo, int valor, int min, int max) {
        if (valor < min || valor > max) {
            errores.add(campo + " debe estar entre " + min + " y " + max + " (se capturó " + valor + ").");
        }
    }
}
