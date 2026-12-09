package com.corzo.gasolinera.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de integración del modelo completo (sin interfaz gráfica). */
class SimulacionTest {

    private static final double VELOCIDAD_RAPIDA = 50.0;

    private static ParametrosSimulacion parametros(int clientes, int despachadores, int cajeros, int bombas,
                                                   int sala, int barra) {
        return new ParametrosSimulacion(clientes, despachadores, cajeros, bombas, sala, barra, 400, 1000, 500, 7);
    }

    private static Simulacion correr(ParametrosSimulacion p, List<EventoSimulacion> eventos) throws Exception {
        Simulacion s = new Simulacion(p);
        s.setVelocidad(VELOCIDAD_RAPIDA);
        s.agregarListener(eventos::add);
        s.iniciar();
        assertTrue(s.esperarFin(30_000), "La simulación no terminó a tiempo (¿interbloqueo?)");
        return s;
    }

    @Test
    @Timeout(60)
    void todosLosClientesSonCobradosOSeVan() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        Simulacion s = correr(parametros(40, 3, 2, 3, 20, 4), eventos);
        ResumenEstadisticas r = s.resumen();

        assertEquals(Simulacion.Estado.FINALIZADA, s.estado());
        assertEquals(40, r.atendidos() + r.abandonos(), "Cada cliente debe atenderse o irse");
        assertEquals(r.atendidos(), r.cobrados(), "Todo cliente atendido debe pagar");
        assertTrue(r.litrosTotales() > 0);
        assertTrue(r.ingresosTotales() > 0);
    }

    @Test
    @Timeout(60)
    void sinAbandonosSiLaSalaEsSuficientementeGrande() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        Simulacion s = correr(parametros(25, 2, 2, 2, 20, 5), eventos);
        assertEquals(0, s.resumen().abandonos());
        assertEquals(25, s.resumen().cobrados());
    }

    @Test
    @Timeout(60)
    void conSalaPequenaYMuchosClientesAlgunosSeVan() throws Exception {
        ParametrosSimulacion p = new ParametrosSimulacion(40, 1, 1, 1, 1, 1, 10, 2000, 1000, 3);
        Simulacion s = new Simulacion(p);
        s.setVelocidad(100.0);
        s.iniciar();
        assertTrue(s.esperarFin(30_000));
        ResumenEstadisticas r = s.resumen();
        assertTrue(r.abandonos() > 0, "Con sala de 1 lugar y llegadas rápidas deben existir abandonos");
        assertEquals(40, r.atendidos() + r.abandonos());
    }

    @Test
    @Timeout(60)
    void losRecursosNuncaExcedenSuCapacidad() throws Exception {
        ParametrosSimulacion p = parametros(40, 4, 2, 2, 6, 3);
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        correr(p, eventos);

        synchronized (eventos) {
            assertFalse(eventos.isEmpty());
            for (EventoSimulacion e : eventos) {
                assertTrue(e.colaEspera() <= p.capacidadSala(), "Sala excedida: " + e.colaEspera());
                assertTrue(e.ticketsEnBarra() <= p.capacidadBarra(), "Barra excedida: " + e.ticketsEnBarra());
                assertTrue(e.bombasOcupadas() <= p.bombas(), "Más bombas ocupadas que existentes");
            }
        }
    }

    @Test
    @Timeout(60)
    void losTiemposDeLosEventosNuncaRetroceden() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        correr(parametros(20, 2, 2, 2, 10, 3), eventos);
        double anterior = -1;
        synchronized (eventos) {
            for (EventoSimulacion e : eventos) {
                assertTrue(e.tiempoMs() >= anterior, "El tiempo retrocedió");
                anterior = e.tiempoMs();
            }
        }
    }

    @Test
    @Timeout(60)
    void cadaClienteTieneUnCicloDeVidaCoherente() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        correr(parametros(15, 2, 2, 2, 15, 3), eventos);
        int llegadas = 0;
        int salidas = 0;
        int cobros = 0;
        synchronized (eventos) {
            for (EventoSimulacion e : eventos) {
                switch (e.tipo()) {
                    case CLIENTE_LLEGA -> llegadas++;
                    case CLIENTE_SALE -> salidas++;
                    case COBRO_TERMINADO -> cobros++;
                    default -> { }
                }
            }
        }
        assertEquals(15, llegadas);
        assertEquals(15, salidas);
        assertEquals(15, cobros);
    }

    @Test
    @Timeout(60)
    void alFinalizarNoQuedanHilosVivos() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        Simulacion s = correr(parametros(12, 3, 2, 2, 12, 3), eventos);
        long limite = System.currentTimeMillis() + 5000;
        while (s.hilosActivos() > 0 && System.currentTimeMillis() < limite) {
            Thread.sleep(20);
        }
        assertEquals(0, s.hilosActivos());
    }

    @Test
    @Timeout(60)
    void detenerTerminaTodosLosHilosDeFormaOrdenada() throws Exception {
        ParametrosSimulacion p = new ParametrosSimulacion(100, 3, 2, 3, 10, 4, 500, 4000, 1500, 1);
        Simulacion s = new Simulacion(p);
        s.iniciar();
        Thread.sleep(400);
        assertTrue(s.hilosActivos() > 0);

        s.detener();
        assertEquals(Simulacion.Estado.DETENIDA, s.estado());
        assertEquals(0, s.hilosActivos(), "Quedaron hilos activos tras detener");
    }

    @Test
    @Timeout(60)
    void detenerFuncionaTambienDuranteLaPausa() throws Exception {
        ParametrosSimulacion p = new ParametrosSimulacion(60, 3, 2, 3, 10, 4, 300, 3000, 1500, 1);
        Simulacion s = new Simulacion(p);
        s.iniciar();
        Thread.sleep(300);
        s.pausar();
        assertEquals(Simulacion.Estado.PAUSADA, s.estado());
        s.detener();
        assertEquals(0, s.hilosActivos());
    }

    @Test
    @Timeout(60)
    void alPausarNoSePublicanEventosNuevosYAlReanudarContinua() throws Exception {
        ParametrosSimulacion p = new ParametrosSimulacion(40, 2, 2, 2, 10, 4, 200, 2000, 1000, 5);
        Simulacion s = new Simulacion(p);
        AtomicInteger contador = new AtomicInteger();
        s.agregarListener(e -> contador.incrementAndGet());
        s.setVelocidad(20.0);
        s.iniciar();
        Thread.sleep(300);

        s.pausar();
        Thread.sleep(400); // margen para que los hilos lleguen a su punto seguro
        int enPausa = contador.get();
        Thread.sleep(500);
        assertEquals(enPausa, contador.get(), "Se publicaron eventos con la simulación en pausa");

        s.reanudar();
        assertTrue(s.esperarFin(30_000), "No terminó después de reanudar");
        assertTrue(contador.get() > enPausa);
        assertEquals(40, s.resumen().atendidos() + s.resumen().abandonos());
    }

    @Test
    @Timeout(60)
    void noSePuedeIniciarDosVecesLaMismaSimulacion() throws Exception {
        Simulacion s = new Simulacion(parametros(5, 1, 1, 1, 5, 2));
        s.setVelocidad(VELOCIDAD_RAPIDA);
        s.iniciar();
        assertThrows(IllegalStateException.class, s::iniciar);
        assertTrue(s.esperarFin(30_000));
    }

    @Test
    @Timeout(120)
    void variasConfiguracionesTerminanSinInterbloqueo() throws Exception {
        int[][] configuraciones = {
                {30, 1, 1, 1, 3, 1},   // recursos mínimos: máxima contención
                {30, 8, 1, 1, 5, 1},   // muchos despachadores, un cajero y barra de 1
                {30, 1, 4, 6, 5, 10},  // muchas bombas, un solo despachador
                {50, 6, 4, 2, 20, 2},  // pocas bombas para muchos despachadores
                {30, 3, 2, 6, 1, 4},   // sala de un solo lugar
        };
        for (int[] c : configuraciones) {
            ParametrosSimulacion p = new ParametrosSimulacion(c[0], c[1], c[2], c[3], c[4], c[5], 100, 600, 300, 11);
            Simulacion s = new Simulacion(p);
            s.setVelocidad(100.0);
            s.iniciar();
            assertTrue(s.esperarFin(40_000), "Posible interbloqueo con configuración " + java.util.Arrays.toString(c));
            ResumenEstadisticas r = s.resumen();
            assertEquals(c[0], r.atendidos() + r.abandonos(), "Clientes perdidos en " + java.util.Arrays.toString(c));
            assertEquals(r.atendidos(), r.cobrados());
        }
    }

    @Test
    @Timeout(60)
    void elUsoDeLasBombasEstaEntreCeroYCien() throws Exception {
        List<EventoSimulacion> eventos = Collections.synchronizedList(new ArrayList<>());
        Simulacion s = correr(parametros(20, 3, 2, 3, 10, 4), eventos);
        for (double uso : s.resumen().usoBombasPct()) {
            assertTrue(uso >= 0 && uso <= 100, "Uso fuera de rango: " + uso);
        }
        assertEquals(3, s.resumen().usoBombasPct().size());
    }
}
