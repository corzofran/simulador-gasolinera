package com.corzo.gasolinera.view;

import com.almasb.fxgl.dsl.FXGL;
import com.corzo.gasolinera.viewmodel.SimuladorViewModel;

/** Coloca en la pantalla de FXGL los paneles que construye {@link ConstructorUI}. */
final class PanelesUI {

    private final SimuladorViewModel vm;

    PanelesUI(SimuladorViewModel vm) {
        this.vm = vm;
    }

    void montar() {
        ConstructorUI ui = new ConstructorUI(vm);
        FXGL.addUINode(ui.encabezado(), 0, 0);
        FXGL.addUINode(ui.controles(), 16, 70);
        FXGL.addUINode(ui.bitacora(), 16, 610);
        FXGL.addUINode(ui.leyenda(), 964, 610);
        FXGL.addUINode(ui.oscurecedor(), 0, 0);
        FXGL.addUINode(ui.configuracion(), 280, 88);
        FXGL.addUINode(ui.resumen(), 280, 72);
    }
}
