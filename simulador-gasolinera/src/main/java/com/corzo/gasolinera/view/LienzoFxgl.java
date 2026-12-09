package com.corzo.gasolinera.view;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.Entity;
import javafx.scene.Node;

/** Implementación de {@link Lienzo} con entidades de FXGL: cada dibujo es una entidad del mundo. */
final class LienzoFxgl implements Lienzo {

    @Override
    public Capa agregar(Node nodo, double x, double y) {
        Entity entidad = FXGL.entityBuilder().at(x, y).view(nodo).buildAndAttach();
        return new Capa() {
            @Override
            public void mover(double nuevaX, double nuevaY) {
                entidad.setPosition(nuevaX, nuevaY);
            }

            @Override
            public void quitar() {
                entidad.removeFromWorld();
            }
        };
    }
}
