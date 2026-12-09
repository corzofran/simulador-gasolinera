package com.corzo.gasolinera.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fachada del modelo: crea y arranca los hilos de los actores, ofrece los comandos
 * (iniciar, pausar, reanudar, velocidad, detener) y registra observadores.
 *
 * <p>No conoce JavaFX ni FXGL: se puede ejecutar y probar sin interfaz gráfica.
 */
public final class Simulacion {

    public enum Estado { CREADA, EJECUTANDO, PAUSADA, DETENIDA, FINALIZADA }

    private static final long ESPERA_HILO_MS = 3000;

    private final ParametrosSimulacion parametros;
    private final Entorno entorno;
    private final List<Thread> hilosClientes = new ArrayList<>();
    private final List<Thread> hilosServicio = new ArrayList<>(); // despachadores y cajeros
    private Thread coordinador;
    private volatile Estado estado = Estado.CREADA;

    public Simulacion(ParametrosSimulacion parametros) {
        this.parametros = parametros;
        this.entorno = new Entorno(parametros);
    }

    public ParametrosSimulacion parametros() {
        return parametros;
    }

    public Estado estado() {
        return estado;
    }

    public void agregarListener(SimulacionListener listener) {
        entorno.agregarListener(listener);
    }

    public void quitarListener(SimulacionListener listener) {
        entorno.quitarListener(listener);
    }

    public void setVelocidad(double factor) {
        entorno.control().setVelocidad(factor);
    }

    /** Crea y arranca un hilo por actor más un hilo coordinador. */
    public void iniciar() {
        synchronized (this) {
            if (estado != Estado.CREADA) {
                throw new IllegalStateException("La simulación ya fue iniciada");
            }
            estado = Estado.EJECUTANDO;
        }
        entorno.control().iniciarReloj();

        Random azar = parametros.semilla() == 0 ? new Random() : new Random(parametros.semilla());
        double llegada = 0;
        for (int i = 1; i <= parametros.clientes(); i++) {
            llegada += parametros.tiempoLlegadaMs() * (0.5 + azar.nextDouble());
            double litros = 10 + azar.nextInt(51); // 10..60 litros
            hilosClientes.add(crearHilo("sim-cliente-" + i, new Cliente(i, llegada, litros, entorno)));
        }
        for (int i = 1; i <= parametros.despachadores(); i++) {
            hilosServicio.add(crearHilo("sim-despachador-" + i, new Despachador(i, entorno)));
        }
        for (int i = 1; i <= parametros.cajeros(); i++) {
            hilosServicio.add(crearHilo("sim-cajero-" + i, new Cajero(i, entorno)));
        }
        coordinador = crearHilo("sim-coordinador", this::coordinar);

        entorno.publicar(TipoEvento.SIMULACION_INICIADA, null, 0, null, -1, "Simulación iniciada");
        hilosServicio.forEach(Thread::start);
        hilosClientes.forEach(Thread::start);
        coordinador.start();
    }

    private static Thread crearHilo(String nombre, Runnable tarea) {
        return Thread.ofPlatform().daemon(true).name(nombre).unstarted(tarea);
    }

    public void pausar() {
        synchronized (this) {
            if (estado != Estado.EJECUTANDO) {
                return;
            }
            estado = Estado.PAUSADA;
        }
        entorno.control().pausar();
        entorno.publicar(TipoEvento.SIMULACION_PAUSADA, null, 0, null, -1, "Simulación en pausa");
    }

    public void reanudar() {
        synchronized (this) {
            if (estado != Estado.PAUSADA) {
                return;
            }
            estado = Estado.EJECUTANDO;
        }
        entorno.control().reanudar();
        entorno.publicar(TipoEvento.SIMULACION_REANUDADA, null, 0, null, -1, "Simulación reanudada");
    }

    /** Termina todos los hilos de forma ordenada (interrupción) y espera a que mueran. */
    public void detener() {
        synchronized (this) {
            if (estado != Estado.EJECUTANDO && estado != Estado.PAUSADA) {
                return;
            }
            estado = Estado.DETENIDA;
        }
        entorno.control().detenerReloj();
        entorno.control().reanudar(); // por si había hilos esperando en la pausa
        interrumpirYEsperar(hilosClientes);
        interrumpirYEsperar(hilosServicio);
        interrumpirYEsperar(List.of(coordinador));
        entorno.publicar(TipoEvento.SIMULACION_DETENIDA, null, 0, null, -1, "Simulación detenida");
    }

    private void interrumpirYEsperar(List<Thread> hilos) {
        hilos.forEach(Thread::interrupt);
        for (Thread hilo : hilos) {
            try {
                hilo.join(ESPERA_HILO_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** Hilo coordinador: espera a que todos los clientes terminen y cierra la simulación. */
    private void coordinar() {
        try {
            entorno.estadisticas().esperarClientesTerminados(parametros.clientes());
            synchronized (this) {
                if (estado != Estado.EJECUTANDO && estado != Estado.PAUSADA) {
                    return;
                }
                estado = Estado.FINALIZADA;
            }
            entorno.control().detenerReloj();
            interrumpirYEsperar(hilosServicio);
            entorno.publicar(TipoEvento.SIMULACION_FINALIZADA, null, 0, null, -1, "Simulación finalizada");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Espera a que el coordinador termine (solo para pruebas). Devuelve true si terminó a tiempo. */
    public boolean esperarFin(long timeoutMs) throws InterruptedException {
        Thread c = coordinador;
        if (c == null) {
            return false;
        }
        c.join(timeoutMs);
        return !c.isAlive();
    }

    /** Número de hilos de la simulación que siguen vivos. */
    public int hilosActivos() {
        int vivos = 0;
        List<Thread> todos = new ArrayList<>(hilosClientes);
        todos.addAll(hilosServicio);
        if (coordinador != null) {
            todos.add(coordinador);
        }
        for (Thread t : todos) {
            if (t.isAlive()) {
                vivos++;
            }
        }
        return vivos;
    }

    public ResumenEstadisticas resumen() {
        double duracion = entorno.control().ahoraMs();
        List<Double> uso = entorno.bombas().usoPorcentaje(duracion);
        return entorno.estadisticas().resumen(parametros.clientes(), entorno.sala().maximo(),
                entorno.barra().maximo(), uso, duracion);
    }
}
