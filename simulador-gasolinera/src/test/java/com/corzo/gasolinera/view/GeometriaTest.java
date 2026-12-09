package com.corzo.gasolinera.view;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La geometría es pura (sin JavaFX): se prueba que todo quede dentro de la pantalla y sin encimarse. */
class GeometriaTest {

    private static void dentro(double[] p, String que) {
        assertTrue(p[0] >= 0 && p[0] <= Geometria.ANCHO && p[1] >= 64 && p[1] <= 604,
                que + " fuera de la escena: " + p[0] + ", " + p[1]);
    }

    @Test
    void lasBombasQuedanCentradasYDentroDeLaMarquesina() {
        for (int n = 1; n <= 6; n++) {
            Geometria g = new Geometria(n, 3, 2, 6, 4);
            double izq = Geometria.CENTRO_MARQUESINA - g.anchoMarquesina() / 2;
            double der = Geometria.CENTRO_MARQUESINA + g.anchoMarquesina() / 2;
            assertTrue(izq >= 300, "La marquesina invade la zona de la izquierda con " + n + " bombas");
            assertTrue(der <= 900, "La marquesina invade la tienda con " + n + " bombas");
            for (int i = 0; i < n; i++) {
                assertTrue(g.xBomba(i) > izq && g.xBomba(i) < der);
                if (i > 0) {
                    assertTrue(g.xBomba(i) - g.xBomba(i - 1) >= 70, "Bombas demasiado juntas");
                }
            }
        }
    }

    @Test
    void laFilaDeLaSalaTieneUnLugarDistintoPorCadaCapacidad() {
        for (int cap = 1; cap <= 20; cap++) {
            Geometria g = new Geometria(3, 3, 2, cap, 4);
            Set<String> lugares = new HashSet<>();
            for (int k = 0; k < cap; k++) {
                double[] p = g.posFila(k);
                dentro(p, "Lugar " + k + " de la sala (cap " + cap + ")");
                assertTrue(p[0] >= 16 && p[0] <= 336 && p[1] >= 376 && p[1] <= 500, "Fuera de la zona de la sala");
                lugares.add(p[0] + "," + p[1]);
            }
            assertEquals(cap, lugares.size(), "Lugares repetidos con capacidad " + cap);
        }
    }

    @Test
    void elPersonalTieneLugaresDistintosYVisibles() {
        Geometria g = new Geometria(6, 8, 4, 20, 10);
        Set<String> descanso = new HashSet<>();
        Set<String> listos = new HashSet<>();
        Set<String> barra = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            dentro(g.posDescanso(i), "Descanso " + i);
            dentro(g.posDespachadorListo(i), "Listo " + i);
            dentro(g.posBarraLlena(i), "Barra llena " + i);
            descanso.add(g.posDescanso(i)[0] + "," + g.posDescanso(i)[1]);
            listos.add(g.posDespachadorListo(i)[0] + "," + g.posDespachadorListo(i)[1]);
            barra.add(g.posBarraLlena(i)[0] + "," + g.posBarraLlena(i)[1]);
        }
        assertEquals(8, descanso.size());
        assertEquals(8, listos.size());
        assertEquals(8, barra.size());
    }

    @Test
    void losCajerosQuedanDentroDeLaTiendaYSeparados() {
        for (int n = 1; n <= 4; n++) {
            Geometria g = new Geometria(3, 3, n, 6, 4);
            for (int i = 0; i < n; i++) {
                assertTrue(g.xCajero(i) > 940 && g.xCajero(i) < 1264);
                if (i > 0) {
                    assertTrue(g.xCajero(i) - g.xCajero(i - 1) >= 60, "Cajeros demasiado juntos");
                }
            }
        }
    }

    @Test
    void lasFilasDeEsperaDeBombaYCobroNoSeSalenDeLaPantalla() {
        Geometria g = new Geometria(3, 8, 2, 20, 10);
        for (int k = 0; k < 40; k++) {
            dentro(g.posManiobra(k), "Maniobra " + k);
            dentro(g.posEsperaCobro(k), "Espera de cobro " + k);
        }
    }

    @Test
    void laRanuraDeTicketNuncaSuperaElEspacioDisponible() {
        for (int cap = 1; cap <= 10; cap++) {
            Geometria g = new Geometria(3, 3, 2, 6, cap);
            assertTrue(g.altoRanuraTicket() * cap <= 186, "La bandeja se sale con capacidad " + cap);
        }
    }

    @Test
    void valoresInvalidosSeAjustanAlMinimo() {
        Geometria g = new Geometria(0, 0, 0, 0, 0);
        assertEquals(1, g.bombas());
        assertEquals(1, g.cajeros());
        assertEquals(1, g.capSala());
    }
}
