package com.corzo.gasolinera.view;

import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import com.almasb.fxgl.dsl.FXGL;
import com.corzo.gasolinera.viewmodel.SimuladorViewModel;
import javafx.application.Platform;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

/** Aplicación FXGL: crea el ViewModel y conecta la escena y los paneles a él. */
public final class SimuladorApp extends GameApplication {

    public static final int ANCHO = 1280;
    public static final int ALTO = 720;

    private SimuladorViewModel vm;
    private EscenaSimulador escena;

    @Override
    protected void initSettings(GameSettings settings) {
        settings.setWidth(ANCHO);
        settings.setHeight(ALTO);
        settings.setTitle("Simulador concurrente - Gasolinera");
        settings.setVersion("1.0");
    }

    @Override
    protected void initGame() {
        FXGL.getGameScene().setBackgroundColor(Paleta.FONDO_APP);

        // Toda actualización del ViewModel se ejecuta en el hilo de JavaFX.
        vm = new SimuladorViewModel(Platform::runLater);
        escena = new EscenaSimulador(vm, new LienzoFxgl());

        // Red de seguridad: si la JVM termina, los hilos de la simulación se interrumpen.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> vm.cerrar(), "sim-cierre"));
    }

    @Override
    protected void initUI() {
        new PanelesUI(vm).montar();

        // Al cerrar la ventana se detienen ordenadamente todos los hilos de la simulación.
        Platform.runLater(() -> {
            for (Window ventana : Window.getWindows()) {
                ventana.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> vm.cerrar());
            }
        });
    }

    @Override
    protected void onUpdate(double tpf) {
        escena.actualizar(tpf);
    }
}
