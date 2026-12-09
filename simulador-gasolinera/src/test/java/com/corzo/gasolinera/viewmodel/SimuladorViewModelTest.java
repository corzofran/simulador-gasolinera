package com.corzo.gasolinera.viewmodel;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.Simulacion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del ViewModel SIN interfaz gráfica: el ejecutor de la UI se inyecta como
 * {@code Runnable::run}, así los eventos se aplican directamente y no hace falta JavaFX en marcha.
 */
class SimuladorViewModelTest {

    private static SimuladorViewModel nuevo() {
        SimuladorViewModel vm = new SimuladorViewModel(Runnable::run);
        vm.clientesProperty().set(12);
        vm.despachadoresProperty().set(2);
        vm.cajerosProperty().set(2);
        vm.bombasProperty().set(2);
        vm.capacidadSalaProperty().set(12);
        vm.capacidadBarraProperty().set(3);
        vm.tiempoLlegadaMsProperty().set(200);
        vm.tiempoServicioMsProperty().set(800);
        vm.tiempoCobroMsProperty().set(400);
        vm.semillaProperty().set(9);
        vm.cambiarVelocidad(50.0);
        return vm;
    }

    private static void esperar(BooleanSupplier condicion, long timeoutMs) throws InterruptedException {
        long limite = System.currentTimeMillis() + timeoutMs;
        while (!condicion.getAsBoolean() && System.currentTimeMillis() < limite) {
            Thread.sleep(20);
        }
        assertTrue(condicion.getAsBoolean(), "La condición no se cumplió a tiempo");
    }

    @Test
    void alInicioSoloSePuedeIniciar() {
        SimuladorViewModel vm = nuevo();
        assertEquals(Simulacion.Estado.CREADA, vm.estadoProperty().get());
        assertTrue(vm.puedeIniciarProperty().get());
        assertFalse(vm.puedePausarProperty().get());
        assertFalse(vm.puedeReanudarProperty().get());
        assertFalse(vm.puedeDetenerProperty().get());
    }

    @Test
    void unaConfiguracionInvalidaNoIniciaYMuestraElError() {
        SimuladorViewModel vm = nuevo();
        vm.clientesProperty().set(0);
        vm.bombasProperty().set(99);

        assertFalse(vm.iniciar());
        assertEquals(Simulacion.Estado.CREADA, vm.estadoProperty().get());
        assertTrue(vm.errorProperty().get().contains("Clientes"));
        assertTrue(vm.errorProperty().get().contains("Bombas"));
        assertTrue(vm.actores().isEmpty());
    }

    @Test
    @Timeout(60)
    void alIniciarCreaLosActoresFijosYHabilitaLosComandos() throws Exception {
        SimuladorViewModel vm = nuevo();
        vm.clientesProperty().set(60);
        vm.tiempoLlegadaMsProperty().set(500);
        vm.cambiarVelocidad(1.0);
        try {
            assertTrue(vm.iniciar());
            assertEquals(Simulacion.Estado.EJECUTANDO, vm.estadoProperty().get());
            assertEquals(2, vm.bombasVista().size());
            long despachadores = vm.actores().stream().filter(a -> a.getTipo() == ActorTipo.DESPACHADOR).count();
            long cajeros = vm.actores().stream().filter(a -> a.getTipo() == ActorTipo.CAJERO).count();
            assertEquals(2L, despachadores);
            assertEquals(2L, cajeros);
            assertTrue(vm.puedePausarProperty().get());
            assertTrue(vm.puedeDetenerProperty().get());
            assertFalse(vm.puedeIniciarProperty().get());
        } finally {
            vm.cerrar();
        }
    }

    @Test
    @Timeout(60)
    void laSimulacionCompletaActualizaContadoresYResumen() throws Exception {
        SimuladorViewModel vm = nuevo();
        assertTrue(vm.iniciar());
        esperar(() -> vm.estadoProperty().get() == Simulacion.Estado.FINALIZADA, 30_000);

        assertEquals(12, vm.cobradosProperty().get() + vm.abandonosProperty().get());
        assertEquals(vm.atendidosProperty().get(), vm.cobradosProperty().get());
        assertNotNull(vm.resumenProperty().get());
        assertEquals(12, vm.resumenProperty().get().clientesTotales());
        assertTrue(vm.textoResumen().contains("RESUMEN DE LA SIMULACIÓN"));
        assertFalse(vm.bitacora().isEmpty());
        assertFalse(vm.puedeDetenerProperty().get());
        assertEquals(0, vm.ticketsEnBarraProperty().get());
        assertEquals(0, vm.bombasOcupadasProperty().get());
        vm.cerrar();
    }

    @Test
    @Timeout(60)
    void pausarYReanudarCambianElEstadoYLosComandos() throws Exception {
        SimuladorViewModel vm = nuevo();
        vm.clientesProperty().set(60);
        vm.tiempoLlegadaMsProperty().set(1000);
        vm.cambiarVelocidad(1.0);
        try {
            assertTrue(vm.iniciar());
            vm.pausar();
            assertEquals(Simulacion.Estado.PAUSADA, vm.estadoProperty().get());
            assertTrue(vm.puedeReanudarProperty().get());
            assertFalse(vm.puedePausarProperty().get());

            vm.reanudar();
            assertEquals(Simulacion.Estado.EJECUTANDO, vm.estadoProperty().get());
            assertTrue(vm.puedePausarProperty().get());
        } finally {
            vm.cerrar();
        }
    }

    @Test
    @Timeout(60)
    void detenerDejaElEstadoDetenidaYGeneraResumenParcial() throws Exception {
        SimuladorViewModel vm = nuevo();
        vm.clientesProperty().set(100);
        vm.tiempoLlegadaMsProperty().set(1000);
        vm.cambiarVelocidad(1.0);
        assertTrue(vm.iniciar());
        Thread.sleep(300);

        vm.detener();
        assertEquals(Simulacion.Estado.DETENIDA, vm.estadoProperty().get());
        assertNotNull(vm.resumenProperty().get());
        assertTrue(vm.textoResumen().contains("PARCIAL"));
        assertFalse(vm.puedeDetenerProperty().get());
    }

    @Test
    @Timeout(60)
    void nuevaSimulacionRegresaALaConfiguracionYLimpiaElEstado() throws Exception {
        SimuladorViewModel vm = nuevo();
        assertTrue(vm.iniciar());
        esperar(() -> vm.estadoProperty().get() == Simulacion.Estado.FINALIZADA, 30_000);

        vm.nuevaSimulacion();
        assertEquals(Simulacion.Estado.CREADA, vm.estadoProperty().get());
        assertTrue(vm.actores().isEmpty());
        assertTrue(vm.bitacora().isEmpty());
        assertEquals(0, vm.cobradosProperty().get());
        assertTrue(vm.puedeIniciarProperty().get());

        assertTrue(vm.iniciar(), "Debe poder lanzarse otra simulación");
        esperar(() -> vm.estadoProperty().get() == Simulacion.Estado.FINALIZADA, 30_000);
        vm.cerrar();
    }

    @Test
    @Timeout(60)
    void laBitacoraTieneUnTopeDeLineas() throws Exception {
        SimuladorViewModel vm = nuevo();
        vm.clientesProperty().set(80);
        vm.capacidadSalaProperty().set(20);
        vm.tiempoLlegadaMsProperty().set(50);
        vm.cambiarVelocidad(100.0);
        assertTrue(vm.iniciar());
        esperar(() -> vm.estadoProperty().get() == Simulacion.Estado.FINALIZADA, 40_000);
        assertTrue(vm.bitacora().size() <= 300);
        vm.cerrar();
    }
}
