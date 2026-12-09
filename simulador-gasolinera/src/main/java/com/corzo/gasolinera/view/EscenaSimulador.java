package com.corzo.gasolinera.view;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import com.corzo.gasolinera.model.Simulacion;
import com.corzo.gasolinera.viewmodel.ActorVista;
import com.corzo.gasolinera.viewmodel.BombaVista;
import com.corzo.gasolinera.viewmodel.SimuladorViewModel;
import javafx.collections.ListChangeListener;
import javafx.scene.Group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Vista de la gasolinera: cada actor es una entidad que se mueve hacia el lugar que le corresponde
 * según su estado, y los recursos (bombas, sala de espera, barra de tickets) muestran su ocupación.
 * Aquí NO hay lógica de simulación: solo se observa al ViewModel.
 */
final class EscenaSimulador {

    private final SimuladorViewModel vm;
    private final Lienzo lienzo;
    private final Map<ActorVista, ActorGrafico> actores = new HashMap<>();
    private final Map<BombaVista, Lienzo.Capa> bombas = new HashMap<>();
    private final List<Lienzo.Capa> decorado = new ArrayList<>();
    private Geometria geo;
    private TicketsGrafico tickets;

    EscenaSimulador(SimuladorViewModel vm, Lienzo lienzo) {
        this.vm = vm;
        this.lienzo = lienzo;
        lienzo.agregar(Escenario.fondo(), 0, 0);

        vm.bombasVista().addListener((ListChangeListener<BombaVista>) cambio -> {
            while (cambio.next()) {
                if (cambio.wasRemoved()) {
                    cambio.getRemoved().forEach(this::quitarBomba);
                }
                if (cambio.wasAdded()) {
                    cambio.getAddedSubList().forEach(this::crearBomba);
                }
            }
        });
        vm.actores().addListener((ListChangeListener<ActorVista>) cambio -> {
            while (cambio.next()) {
                if (cambio.wasRemoved()) {
                    cambio.getRemoved().forEach(this::quitarActor);
                }
                if (cambio.wasAdded()) {
                    cambio.getAddedSubList().forEach(this::crearActor);
                }
            }
        });
        vm.estadoProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo == Simulacion.Estado.CREADA) {
                limpiarDecorado();
            }
        });
        vm.ticketsEnBarraProperty().addListener((obs, a, n) -> {
            if (tickets != null) {
                tickets.setCantidad(n.intValue());
            }
        });
    }

    // ================= decorado dependiente de la configuración =================

    /** Se construye justo antes de crear el primer elemento, para que quede debajo de ellos. */
    private void asegurarDecorado() {
        if (geo != null) {
            return;
        }
        geo = new Geometria(vm.bombasProperty().get(), vm.despachadoresProperty().get(),
                vm.cajerosProperty().get(), vm.capacidadSalaProperty().get(), vm.capacidadBarraProperty().get());
        decorado.add(lienzo.agregar(Escenario.decorado(geo), 0, 0));
        tickets = new TicketsGrafico(geo.capBarra(), geo.altoRanuraTicket());
        decorado.add(lienzo.agregar(tickets.nodo(), 934, 164));
    }

    private void limpiarDecorado() {
        decorado.forEach(Lienzo.Capa::quitar);
        decorado.clear();
        geo = null;
        tickets = null;
    }

    // ================= bombas =================

    private void crearBomba(BombaVista bomba) {
        asegurarDecorado();
        BombaGrafica grafica = new BombaGrafica(bomba.getIndice() + 1, 82);
        Lienzo.Capa capa = lienzo.agregar(grafica.nodo(), geo.xBomba(bomba.getIndice()), Geometria.Y_ISLA);
        bomba.ocupadaProperty().addListener((obs, a, ocupada) -> grafica.setOcupada(ocupada));
        grafica.setOcupada(bomba.isOcupada());
        bombas.put(bomba, capa);
    }

    private void quitarBomba(BombaVista bomba) {
        Lienzo.Capa capa = bombas.remove(bomba);
        if (capa != null) {
            capa.quitar();
        }
    }

    // ================= actores =================

    private void crearActor(ActorVista actor) {
        asegurarDecorado();
        double[] inicio = switch (actor.getTipo()) {
            case CLIENTE -> Geometria.ENTRADA;
            case DESPACHADOR -> geo.posDescanso(actor.getId() - 1);
            case CAJERO -> new double[]{geo.xCajero(actor.getId() - 1), Geometria.Y_CAJERO};
        };
        ActorGrafico grafico = new ActorGrafico(actor, lienzo, inicio[0], inicio[1]);
        actores.put(actor, grafico);
        actor.estadoProperty().addListener((obs, anterior, nuevo) -> grafico.pintar());
    }

    private void quitarActor(ActorVista actor) {
        ActorGrafico grafico = actores.remove(actor);
        if (grafico != null) {
            grafico.quitar();
        }
    }

    /** Se llama en cada cuadro: mueve cada actor hacia su destino. */
    void actualizar(double tpf) {
        if (geo == null) {
            return;
        }
        Map<EstadoActor, List<ActorGrafico>> clientesPorEstado = new EnumMap<>(EstadoActor.class);
        for (ActorGrafico a : actores.values()) {
            if (a.actor.getTipo() == ActorTipo.CLIENTE && a.actor.getEstado() != null) {
                clientesPorEstado.computeIfAbsent(a.actor.getEstado(), k -> new ArrayList<>()).add(a);
            }
        }
        clientesPorEstado.values().forEach(l -> l.sort(Comparator.comparingInt(a -> a.actor.getOrden())));

        List<ActorVista> terminados = new ArrayList<>();
        for (ActorGrafico a : actores.values()) {
            double[] destino = destino(a, clientesPorEstado);
            a.avanzar(destino[0], destino[1], anguloEstacionado(a.actor.getEstado()), tpf);
            if (salio(a)) {
                terminados.add(a.actor);
            }
        }
        terminados.forEach(this::quitarActor);
    }

    private static boolean salio(ActorGrafico a) {
        if (a.actor.getTipo() != ActorTipo.CLIENTE) {
            return false;
        }
        EstadoActor e = a.actor.getEstado();
        return (e == EstadoActor.FINALIZADO && a.x() > 1300) || (e == EstadoActor.SE_FUE && a.x() < -100);
    }

    private static double anguloEstacionado(EstadoActor estado) {
        if (estado == null) {
            return Double.NaN;
        }
        return switch (estado) {
            case CARGANDO, PAGANDO -> -90;
            case EN_FILA, ESPERANDO_BOMBA, ESPERANDO_COBRO -> 0;
            default -> Double.NaN;
        };
    }

    private static int posicionEn(Map<EstadoActor, List<ActorGrafico>> grupos, EstadoActor estado, ActorGrafico a) {
        List<ActorGrafico> lista = grupos.get(estado);
        return lista == null ? 0 : Math.max(0, lista.indexOf(a));
    }

    private double[] destino(ActorGrafico a, Map<EstadoActor, List<ActorGrafico>> clientesPorEstado) {
        ActorVista actor = a.actor;
        EstadoActor estado = actor.getEstado();
        int recurso = Math.max(0, actor.getRecurso());
        int indice = actor.getId() - 1;
        if (estado == null) {
            return new double[]{a.x(), a.y()};
        }
        switch (actor.getTipo()) {
            case CLIENTE: {
                int k = posicionEn(clientesPorEstado, estado, a);
                switch (estado) {
                    case EN_FILA:
                        return geo.posFila(k);
                    case ESPERANDO_BOMBA:
                        return geo.posManiobra(k);
                    case CARGANDO:
                        return new double[]{geo.xBomba(recurso), Geometria.Y_BAHIA};
                    case ESPERANDO_COBRO:
                        return geo.posEsperaCobro(k);
                    case PAGANDO:
                        return new double[]{geo.xCajero(recurso), Geometria.Y_PAGO};
                    case SE_FUE:
                        return Geometria.SALIDA_IZQUIERDA;
                    case FINALIZADO: {
                        // primero baja a la carretera y luego sale hacia la derecha
                        if (a.etapa() == 0 && a.distancia(a.x(), Geometria.Y_CARRIL_SALIDA) < 8) {
                            a.siguienteEtapa();
                        }
                        return a.etapa() == 0
                                ? new double[]{a.x(), Geometria.Y_CARRIL_SALIDA}
                                : new double[]{1380, 576};
                    }
                    default:
                        return new double[]{a.x(), a.y()};
                }
            }
            case DESPACHADOR:
                switch (estado) {
                    case ESPERANDO_BOMBA:
                    case LIBRE:
                        return geo.posDespachadorListo(indice);
                    case ATENDIENDO:
                        return geo.posAtendiendo(recurso);
                    case BARRA_LLENA:
                        return geo.posBarraLlena(indice);
                    default: // DORMIDO
                        return geo.posDescanso(indice);
                }
            default: // CAJERO
                return new double[]{geo.xCajero(indice), Geometria.Y_CAJERO};
        }
    }
}
