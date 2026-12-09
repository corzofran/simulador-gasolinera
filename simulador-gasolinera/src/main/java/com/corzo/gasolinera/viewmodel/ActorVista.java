package com.corzo.gasolinera.viewmodel;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Estado observable de un actor, listo para que la vista lo enlace. */
public final class ActorVista {

    private final ActorTipo tipo;
    private final int id;
    private final int orden;
    private final ObjectProperty<EstadoActor> estado = new SimpleObjectProperty<>();
    private final IntegerProperty recurso = new SimpleIntegerProperty(-1);

    ActorVista(ActorTipo tipo, int id, int orden, EstadoActor estadoInicial) {
        this.tipo = tipo;
        this.id = id;
        this.orden = orden;
        this.estado.set(estadoInicial);
    }

    public ActorTipo getTipo() {
        return tipo;
    }

    public int getId() {
        return id;
    }

    /** Orden de aparición (sirve a la vista para ordenar las filas). */
    public int getOrden() {
        return orden;
    }

    public ObjectProperty<EstadoActor> estadoProperty() {
        return estado;
    }

    public EstadoActor getEstado() {
        return estado.get();
    }

    /** Índice de la bomba o del cajero con el que interactúa; -1 si ninguno. */
    public IntegerProperty recursoProperty() {
        return recurso;
    }

    public int getRecurso() {
        return recurso.get();
    }
}
