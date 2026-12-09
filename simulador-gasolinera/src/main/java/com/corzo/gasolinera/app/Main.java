package com.corzo.gasolinera.app;

import com.almasb.fxgl.app.GameApplication;
import com.corzo.gasolinera.view.SimuladorApp;

/**
 * Punto de arranque. Se usa una clase aparte (que NO extiende Application) para que la
 * aplicación también arranque desde IntelliJ sin configurar el module-path de JavaFX.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        GameApplication.launch(SimuladorApp.class, args);
    }
}
