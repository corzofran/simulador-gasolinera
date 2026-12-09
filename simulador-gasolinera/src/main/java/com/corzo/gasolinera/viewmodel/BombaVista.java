package com.corzo.gasolinera.viewmodel;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

/** Estado observable de una bomba (libre u ocupada). */
public final class BombaVista {

    private final int indice;
    private final BooleanProperty ocupada = new SimpleBooleanProperty(false);

    BombaVista(int indice) {
        this.indice = indice;
    }

    public int getIndice() {
        return indice;
    }

    public BooleanProperty ocupadaProperty() {
        return ocupada;
    }

    public boolean isOcupada() {
        return ocupada.get();
    }
}
