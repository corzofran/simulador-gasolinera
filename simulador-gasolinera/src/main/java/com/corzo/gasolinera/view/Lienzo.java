package com.corzo.gasolinera.view;

import javafx.scene.Node;

/**
 * Superficie donde se colocan los dibujos. Aísla a FXGL: la aplicación usa {@link LienzoFxgl}
 * (cada dibujo es una entidad FXGL) y las vistas previas o pruebas pueden usar otra implementación.
 */
interface Lienzo {

    /** Agrega un nodo en (x, y). Lo agregado después se dibuja encima de lo agregado antes. */
    Capa agregar(Node nodo, double x, double y);

    interface Capa {
        void mover(double x, double y);

        void quitar();
    }
}
