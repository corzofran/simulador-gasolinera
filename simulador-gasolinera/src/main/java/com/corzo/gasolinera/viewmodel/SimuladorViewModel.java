package com.corzo.gasolinera.viewmodel;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import com.corzo.gasolinera.model.EventoSimulacion;
import com.corzo.gasolinera.model.ParametrosSimulacion;
import com.corzo.gasolinera.model.ResumenEstadisticas;
import com.corzo.gasolinera.model.Simulacion;
import com.corzo.gasolinera.model.SimulacionListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Function;

/**
 * ViewModel: se suscribe al modelo como observador, traduce los eventos a estado observable
 * (propiedades de JavaFX) y expone los comandos. No importa FXGL ni {@code javafx.scene}.
 *
 * <p>Los eventos llegan desde los hilos de los actores; cada uno se reenvía al {@code ejecutorUI}
 * (en la aplicación, {@code Platform::runLater}) para que TODO cambio de estado observable ocurra
 * en el hilo de JavaFX. En las pruebas se inyecta un ejecutor directo.
 */
public final class SimuladorViewModel {

    private static final int MAX_BITACORA = 300;

    private final Executor ejecutorUI;
    private final Function<ParametrosSimulacion, Simulacion> fabrica;
    private volatile Simulacion simulacion;

    // ---- configuración (se edita antes de iniciar) ----
    private final IntegerProperty clientes = new SimpleIntegerProperty(30);
    private final IntegerProperty despachadores = new SimpleIntegerProperty(3);
    private final IntegerProperty cajeros = new SimpleIntegerProperty(2);
    private final IntegerProperty bombas = new SimpleIntegerProperty(3);
    private final IntegerProperty capacidadSala = new SimpleIntegerProperty(6);
    private final IntegerProperty capacidadBarra = new SimpleIntegerProperty(4);
    private final IntegerProperty tiempoLlegadaMs = new SimpleIntegerProperty(1200);
    private final IntegerProperty tiempoServicioMs = new SimpleIntegerProperty(4000);
    private final IntegerProperty tiempoCobroMs = new SimpleIntegerProperty(1500);
    private final LongProperty semilla = new SimpleLongProperty(0);
    private final DoubleProperty velocidad = new SimpleDoubleProperty(1.0);

    // ---- estado observable ----
    private final ObjectProperty<Simulacion.Estado> estado = new SimpleObjectProperty<>(Simulacion.Estado.CREADA);
    private final StringProperty error = new SimpleStringProperty("");
    private final IntegerProperty colaEspera = new SimpleIntegerProperty();
    private final IntegerProperty ticketsEnBarra = new SimpleIntegerProperty();
    private final IntegerProperty bombasOcupadas = new SimpleIntegerProperty();
    private final IntegerProperty atendidos = new SimpleIntegerProperty();
    private final IntegerProperty cobrados = new SimpleIntegerProperty();
    private final IntegerProperty abandonos = new SimpleIntegerProperty();
    private final DoubleProperty tiempoSimuladoMs = new SimpleDoubleProperty();
    private final ObjectProperty<ResumenEstadisticas> resumen = new SimpleObjectProperty<>();
    private final ObservableList<String> bitacora = FXCollections.observableArrayList();
    private final ObservableList<ActorVista> actores = FXCollections.observableArrayList();
    private final ObservableList<BombaVista> bombasVista = FXCollections.observableArrayList();
    private final Map<String, ActorVista> indiceActores = new HashMap<>();
    private int contadorOrden;

    // ---- comandos disponibles ----
    private final BooleanProperty puedeIniciar = new SimpleBooleanProperty(true);
    private final BooleanProperty puedePausar = new SimpleBooleanProperty(false);
    private final BooleanProperty puedeReanudar = new SimpleBooleanProperty(false);
    private final BooleanProperty puedeDetener = new SimpleBooleanProperty(false);

    public SimuladorViewModel(Executor ejecutorUI) {
        this(ejecutorUI, Simulacion::new);
    }

    public SimuladorViewModel(Executor ejecutorUI, Function<ParametrosSimulacion, Simulacion> fabrica) {
        this.ejecutorUI = ejecutorUI;
        this.fabrica = fabrica;
    }

    // ================= comandos =================

    /** Valida la configuración y arranca la simulación. Devuelve false si hay errores. */
    public boolean iniciar() {
        if (estado.get() != Simulacion.Estado.CREADA) {
            return false;
        }
        ParametrosSimulacion parametros;
        try {
            parametros = new ParametrosSimulacion(clientes.get(), despachadores.get(), cajeros.get(),
                    bombas.get(), capacidadSala.get(), capacidadBarra.get(), tiempoLlegadaMs.get(),
                    tiempoServicioMs.get(), tiempoCobroMs.get(), semilla.get());
        } catch (IllegalArgumentException ex) {
            error.set(ex.getMessage());
            return false;
        }
        error.set("");
        limpiar(parametros);

        Simulacion nueva = fabrica.apply(parametros);
        nueva.setVelocidad(velocidad.get());
        nueva.agregarListener(new Observador(nueva));
        simulacion = nueva;
        fijarEstado(Simulacion.Estado.EJECUTANDO); // antes de arrancar: los eventos ya pueden llegar
        nueva.iniciar();
        return true;
    }

    public void pausar() {
        Simulacion s = simulacion;
        if (s != null && estado.get() == Simulacion.Estado.EJECUTANDO) {
            s.pausar();
            fijarEstado(s.estado());
        }
    }

    public void reanudar() {
        Simulacion s = simulacion;
        if (s != null && estado.get() == Simulacion.Estado.PAUSADA) {
            s.reanudar();
            fijarEstado(s.estado());
        }
    }

    public void detener() {
        Simulacion s = simulacion;
        if (s != null && (estado.get() == Simulacion.Estado.EJECUTANDO || estado.get() == Simulacion.Estado.PAUSADA)) {
            s.detener();
            resumen.set(s.resumen());
            fijarEstado(s.estado());
        }
    }

    /** Cambia la velocidad en vivo (0.5x, 1x, 2x, 4x...). */
    public void cambiarVelocidad(double factor) {
        velocidad.set(factor);
        Simulacion s = simulacion;
        if (s != null) {
            s.setVelocidad(factor);
        }
    }

    /** Vuelve a la pantalla de configuración. */
    public void nuevaSimulacion() {
        Simulacion s = simulacion;
        if (s != null) {
            s.detener();
        }
        simulacion = null;
        limpiarEstadoObservable();
        error.set("");
        fijarEstado(Simulacion.Estado.CREADA);
    }

    /** Cierre de la aplicación: detiene los hilos sin tocar propiedades observables. */
    public void cerrar() {
        Simulacion s = simulacion;
        if (s != null) {
            s.detener();
        }
    }

    // ================= observador =================

    private final class Observador implements SimulacionListener {
        private final Simulacion origen;

        Observador(Simulacion origen) {
            this.origen = origen;
        }

        @Override
        public void onEvento(EventoSimulacion evento) {
            ejecutorUI.execute(() -> {
                if (origen == simulacion) { // ignora eventos tardíos de una simulación anterior
                    aplicar(evento);
                }
            });
        }
    }

    private void aplicar(EventoSimulacion e) {
        colaEspera.set(e.colaEspera());
        ticketsEnBarra.set(e.ticketsEnBarra());
        bombasOcupadas.set(e.bombasOcupadas());
        tiempoSimuladoMs.set(e.tiempoMs());
        List<Boolean> fotoBombas = e.bombas();
        for (int i = 0; i < bombasVista.size() && i < fotoBombas.size(); i++) {
            bombasVista.get(i).ocupadaProperty().set(fotoBombas.get(i));
        }

        if (e.actorTipo() != null && e.estado() != null) {
            ActorVista actor = obtenerOCrear(e.actorTipo(), e.actorId(), e.estado());
            actor.recursoProperty().set(e.recurso());
            actor.estadoProperty().set(e.estado());
        }

        switch (e.tipo()) {
            case SERVICIO_TERMINADO -> atendidos.set(atendidos.get() + 1);
            case COBRO_TERMINADO -> cobrados.set(cobrados.get() + 1);
            case CLIENTE_ABANDONA -> abandonos.set(abandonos.get() + 1);
            case SIMULACION_FINALIZADA -> {
                Simulacion s = simulacion;
                resumen.set(s.resumen());
                fijarEstado(Simulacion.Estado.FINALIZADA);
            }
            default -> { }
        }

        if (e.mensaje() != null) {
            agregarBitacora(String.format(Locale.ROOT, "[%6.1fs] %s", e.tiempoMs() / 1000.0, e.mensaje()));
        }
    }

    private ActorVista obtenerOCrear(ActorTipo tipo, int id, EstadoActor estadoInicial) {
        String clave = tipo + "-" + id;
        ActorVista actor = indiceActores.get(clave);
        if (actor == null) {
            actor = new ActorVista(tipo, id, contadorOrden++, estadoInicial);
            indiceActores.put(clave, actor);
            actores.add(actor);
        }
        return actor;
    }

    private void agregarBitacora(String linea) {
        bitacora.add(linea);
        while (bitacora.size() > MAX_BITACORA) {
            bitacora.remove(0);
        }
    }

    private void fijarEstado(Simulacion.Estado nuevo) {
        // Los comandos se actualizan ANTES que el estado: quien observe el estado ya los ve al día.
        puedeIniciar.set(nuevo == Simulacion.Estado.CREADA);
        puedePausar.set(nuevo == Simulacion.Estado.EJECUTANDO);
        puedeReanudar.set(nuevo == Simulacion.Estado.PAUSADA);
        puedeDetener.set(nuevo == Simulacion.Estado.EJECUTANDO || nuevo == Simulacion.Estado.PAUSADA);
        estado.set(nuevo);
    }

    private void limpiar(ParametrosSimulacion p) {
        limpiarEstadoObservable();
        for (int i = 0; i < p.bombas(); i++) {
            bombasVista.add(new BombaVista(i));
        }
        for (int i = 1; i <= p.despachadores(); i++) {
            obtenerOCrear(ActorTipo.DESPACHADOR, i, EstadoActor.LIBRE);
        }
        for (int i = 1; i <= p.cajeros(); i++) {
            obtenerOCrear(ActorTipo.CAJERO, i, EstadoActor.LIBRE);
        }
    }

    private void limpiarEstadoObservable() {
        actores.clear();
        bombasVista.clear();
        indiceActores.clear();
        bitacora.clear();
        contadorOrden = 0;
        colaEspera.set(0);
        ticketsEnBarra.set(0);
        bombasOcupadas.set(0);
        atendidos.set(0);
        cobrados.set(0);
        abandonos.set(0);
        tiempoSimuladoMs.set(0);
        resumen.set(null);
    }

    /** Texto del resumen final (o parcial si se detuvo antes de terminar). */
    public String textoResumen() {
        ResumenEstadisticas r = resumen.get();
        if (r == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(estado.get() == Simulacion.Estado.DETENIDA ? "RESUMEN PARCIAL (simulación detenida)\n\n"
                : "RESUMEN DE LA SIMULACIÓN\n\n");
        sb.append(String.format(Locale.ROOT, "Duración simulada:            %.1f s%n", r.duracionMs() / 1000.0));
        sb.append(String.format(Locale.ROOT, "Clientes totales:             %d%n", r.clientesTotales()));
        sb.append(String.format(Locale.ROOT, "Clientes atendidos:           %d%n", r.atendidos()));
        sb.append(String.format(Locale.ROOT, "Clientes cobrados:            %d%n", r.cobrados()));
        sb.append(String.format(Locale.ROOT, "Clientes que se fueron:       %d%n", r.abandonos()));
        sb.append(String.format(Locale.ROOT, "Espera promedio por bomba:    %.1f s%n", r.esperaPromedioBombaMs() / 1000.0));
        sb.append(String.format(Locale.ROOT, "Espera promedio de cobro:     %.1f s%n", r.esperaPromedioCobroMs() / 1000.0));
        sb.append(String.format(Locale.ROOT, "Litros despachados:           %.0f L%n", r.litrosTotales()));
        sb.append(String.format(Locale.ROOT, "Ingresos:                     $%.2f%n", r.ingresosTotales()));
        sb.append(String.format(Locale.ROOT, "Fila máxima / barra máxima:   %d / %d%n", r.maxFila(), r.maxBarra()));
        for (int i = 0; i < r.usoBombasPct().size(); i++) {
            sb.append(String.format(Locale.ROOT, "Uso de la bomba %d:           %.1f %%%n", i + 1, r.usoBombasPct().get(i)));
        }
        return sb.toString();
    }

    // ================= propiedades para la vista =================

    public IntegerProperty clientesProperty() { return clientes; }
    public IntegerProperty despachadoresProperty() { return despachadores; }
    public IntegerProperty cajerosProperty() { return cajeros; }
    public IntegerProperty bombasProperty() { return bombas; }
    public IntegerProperty capacidadSalaProperty() { return capacidadSala; }
    public IntegerProperty capacidadBarraProperty() { return capacidadBarra; }
    public IntegerProperty tiempoLlegadaMsProperty() { return tiempoLlegadaMs; }
    public IntegerProperty tiempoServicioMsProperty() { return tiempoServicioMs; }
    public IntegerProperty tiempoCobroMsProperty() { return tiempoCobroMs; }
    public LongProperty semillaProperty() { return semilla; }
    public DoubleProperty velocidadProperty() { return velocidad; }

    public ObjectProperty<Simulacion.Estado> estadoProperty() { return estado; }
    public StringProperty errorProperty() { return error; }
    public IntegerProperty colaEsperaProperty() { return colaEspera; }
    public IntegerProperty ticketsEnBarraProperty() { return ticketsEnBarra; }
    public IntegerProperty bombasOcupadasProperty() { return bombasOcupadas; }
    public IntegerProperty atendidosProperty() { return atendidos; }
    public IntegerProperty cobradosProperty() { return cobrados; }
    public IntegerProperty abandonosProperty() { return abandonos; }
    public DoubleProperty tiempoSimuladoMsProperty() { return tiempoSimuladoMs; }
    public ObjectProperty<ResumenEstadisticas> resumenProperty() { return resumen; }
    public ObservableList<String> bitacora() { return bitacora; }
    public ObservableList<ActorVista> actores() { return actores; }
    public ObservableList<BombaVista> bombasVista() { return bombasVista; }

    public BooleanProperty puedeIniciarProperty() { return puedeIniciar; }
    public BooleanProperty puedePausarProperty() { return puedePausar; }
    public BooleanProperty puedeReanudarProperty() { return puedeReanudar; }
    public BooleanProperty puedeDetenerProperty() { return puedeDetener; }
}
