package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParametrosSimulacionTest {

    @Test
    void losValoresPorDefectoSonValidos() {
        assertDoesNotThrow(ParametrosSimulacion::porDefecto);
    }

    @Test
    void rechazaValoresFueraDeRangoYListaTodosLosErrores() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ParametrosSimulacion(0, 99, 0, 7, 0, 11, 1, 1, 1, 0));
        String mensaje = ex.getMessage();
        assertTrue(mensaje.contains("Clientes"));
        assertTrue(mensaje.contains("Despachadores"));
        assertTrue(mensaje.contains("Cajeros"));
        assertTrue(mensaje.contains("Bombas"));
        assertTrue(mensaje.contains("sala de espera"));
        assertTrue(mensaje.contains("barra de tickets"));
        assertEquals(9, mensaje.split("\n").length);
    }

    @Test
    void aceptaLosLimitesExactos() {
        assertDoesNotThrow(() -> new ParametrosSimulacion(1, 1, 1, 1, 1, 1, 10, 10, 10, 5));
        assertDoesNotThrow(() -> new ParametrosSimulacion(200, 8, 4, 6, 20, 10, 60_000, 60_000, 60_000, 0));
    }

    @Test
    void validarDevuelveListaVaciaSiTodoEsCorrecto() {
        assertTrue(ParametrosSimulacion.validar(5, 2, 2, 2, 3, 3, 100, 100, 100).isEmpty());
    }
}
