package com.corzo.gasolinera.view;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import com.corzo.gasolinera.model.ResumenEstadisticas;
import com.corzo.gasolinera.model.Simulacion;
import com.corzo.gasolinera.viewmodel.SimuladorViewModel;
import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

import java.net.URL;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Construye los paneles de la interfaz (JavaFX puro, sin FXGL): encabezado, controles, bitácora,
 * leyenda, configuración y resumen. Solo enlaza propiedades del ViewModel e invoca sus comandos.
 */
final class ConstructorUI {

    static final double ANCHO = 1280;
    static final double ALTO = 720;

    private final SimuladorViewModel vm;
    private final String css;

    ConstructorUI(SimuladorViewModel vm) {
        this.vm = vm;
        URL recurso = ConstructorUI.class.getResource("estilo.css");
        this.css = recurso == null ? null : recurso.toExternalForm();
    }

    // ================= utilidades =================

    private <T extends Parent> T estilizar(T nodo) {
        if (css != null) {
            nodo.getStylesheets().add(css);
        }
        return nodo;
    }

    private void visibleCuando(Node nodo, Predicate<Simulacion.Estado> condicion) {
        nodo.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> condicion.test(vm.estadoProperty().get()), vm.estadoProperty()));
        nodo.managedProperty().bind(nodo.visibleProperty());
    }

    private static Label etiqueta(String texto, String clase) {
        Label l = new Label(texto);
        l.getStyleClass().add(clase);
        return l;
    }

    private static SVGPath icono(String contenido, Color color) {
        SVGPath p = new SVGPath();
        p.setContent(contenido);
        p.setFill(color);
        return p;
    }

    private static final String ICONO_PLAY = "M0,0 L11,6.5 L0,13 Z";
    private static final String ICONO_PAUSA = "M0,0 H4 V13 H0 Z M7,0 H11 V13 H7 Z";
    private static final String ICONO_STOP = "M0,0 H12 V12 H0 Z";

    private static String nombreEstado(Simulacion.Estado estado) {
        return switch (estado) {
            case CREADA -> "Configuración";
            case EJECUTANDO -> "Ejecutando";
            case PAUSADA -> "En pausa";
            case DETENIDA -> "Detenida";
            case FINALIZADA -> "Finalizada";
        };
    }

    private static Color colorSimulacion(Simulacion.Estado estado) {
        return switch (estado) {
            case CREADA -> Color.web("#6b7690");
            case EJECUTANDO -> Color.web("#1f9d55");
            case PAUSADA -> Color.web("#d98e0b");
            case DETENIDA -> Color.web("#c0392b");
            case FINALIZADA -> Color.web("#2b7fd6");
        };
    }

    // ================= encabezado =================

    Node encabezado() {
        HBox raiz = estilizar(new HBox(12));
        raiz.getStyleClass().add("hud");
        raiz.setPrefSize(ANCHO, 60);
        raiz.setMinSize(ANCHO, 60);
        raiz.setMaxSize(ANCHO, 60);

        StackPane logo = new StackPane(Dibujos.logoGota(1.0));
        logo.setMinSize(38, 38);
        VBox titulos = new VBox(0, etiqueta("GASOLINERA", "titulo-hud"), etiqueta("Simulador concurrente", "sub-hud"));
        titulos.setAlignment(Pos.CENTER_LEFT);

        Label chip = new Label();
        chip.getStyleClass().add("chip");
        chip.textProperty().bind(Bindings.createStringBinding(
                () -> nombreEstado(vm.estadoProperty().get()).toUpperCase(Locale.ROOT), vm.estadoProperty()));
        chip.styleProperty().bind(Bindings.createStringBinding(
                () -> "-fx-background-color: " + Paleta.css(colorSimulacion(vm.estadoProperty().get())) + ";",
                vm.estadoProperty()));

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);

        HBox tarjetas = new HBox(8,
                tarjeta("SALA DE ESPERA", () -> vm.colaEsperaProperty().get() + " / " + vm.capacidadSalaProperty().get(),
                        "#9fb0c8", vm.colaEsperaProperty(), vm.capacidadSalaProperty()),
                tarjeta("BOMBAS EN USO", () -> vm.bombasOcupadasProperty().get() + " / " + vm.bombasProperty().get(),
                        "#4cd37b", vm.bombasOcupadasProperty(), vm.bombasProperty()),
                tarjeta("TICKETS", () -> vm.ticketsEnBarraProperty().get() + " / " + vm.capacidadBarraProperty().get(),
                        "#ffd54f", vm.ticketsEnBarraProperty(), vm.capacidadBarraProperty()),
                tarjeta("ATENDIDOS", () -> String.valueOf(vm.atendidosProperty().get()),
                        "#3fb6ff", vm.atendidosProperty()),
                tarjeta("COBRADOS", () -> String.valueOf(vm.cobradosProperty().get()),
                        "#b57cf0", vm.cobradosProperty()),
                tarjeta("SE FUERON", () -> String.valueOf(vm.abandonosProperty().get()),
                        "#ff5c5c", vm.abandonosProperty()),
                tarjeta("TIEMPO", () -> String.format(Locale.ROOT, "%.1f s", vm.tiempoSimuladoMsProperty().get() / 1000.0),
                        "#f2a516", vm.tiempoSimuladoMsProperty()));
        visibleCuando(tarjetas, estado -> estado != Simulacion.Estado.CREADA);

        raiz.getChildren().addAll(logo, titulos, chip, espacio, tarjetas);
        raiz.setAlignment(Pos.CENTER_LEFT);
        return raiz;
    }

    private Node tarjeta(String titulo, Supplier<String> valor, String acento, javafx.beans.Observable... dependencias) {
        Label v = etiqueta("", "tarjeta-valor");
        v.textProperty().bind(Bindings.createStringBinding(valor::get, dependencias));
        VBox caja = new VBox(0, etiqueta(titulo, "tarjeta-etiqueta"), v);
        caja.getStyleClass().add("tarjeta");
        caja.setStyle("-fx-border-color: transparent transparent transparent " + acento + ";");
        return caja;
    }

    // ================= controles =================

    Node controles() {
        Button pausar = boton("Pausar", ICONO_PAUSA, "btn");
        pausar.setOnAction(e -> vm.pausar());
        pausar.disableProperty().bind(vm.puedePausarProperty().not());

        Button reanudar = boton("Reanudar", ICONO_PLAY, "btn");
        reanudar.setOnAction(e -> vm.reanudar());
        reanudar.disableProperty().bind(vm.puedeReanudarProperty().not());

        Button detener = boton("Detener", ICONO_STOP, "btn-peligro");
        detener.setOnAction(e -> vm.detener());
        detener.disableProperty().bind(vm.puedeDetenerProperty().not());

        Label velocidad = etiqueta("Velocidad", "sub-hud");
        HBox segmento = new HBox(0);
        ToggleGroup grupo = new ToggleGroup();
        double[] factores = {0.5, 1, 2, 4};
        for (int i = 0; i < factores.length; i++) {
            double factor = factores[i];
            ToggleButton b = new ToggleButton((factor == 0.5 ? "0.5" : String.valueOf((int) factor)) + "×");
            b.getStyleClass().add("vel");
            if (i == 0) {
                b.getStyleClass().add("primero");
            }
            if (i == factores.length - 1) {
                b.getStyleClass().add("ultimo");
            }
            b.setToggleGroup(grupo);
            b.setSelected(factor == vm.velocidadProperty().get());
            b.setOnAction(e -> {
                if (!b.isSelected()) {
                    b.setSelected(true); // siempre debe haber una velocidad elegida
                }
                vm.cambiarVelocidad(factor);
            });
            segmento.getChildren().add(b);
        }

        HBox barra = estilizar(new HBox(8, pausar, reanudar, detener, velocidad, segmento));
        barra.getStyleClass().add("toolbar");
        barra.setAlignment(Pos.CENTER_LEFT);
        visibleCuando(barra, estado -> estado == Simulacion.Estado.EJECUTANDO || estado == Simulacion.Estado.PAUSADA);
        return barra;
    }

    private static Button boton(String texto, String iconoSvg, String clase) {
        Button b = new Button(texto);
        b.getStyleClass().add(clase);
        b.setGraphic(icono(iconoSvg, Color.WHITE));
        b.setGraphicTextGap(7);
        return b;
    }

    // ================= bitácora y leyenda =================

    Node bitacora() {
        ListView<String> lista = new ListView<>(vm.bitacora());
        lista.getStyleClass().add("bitacora");
        lista.setPrefHeight(70);
        lista.setFocusTraversable(false);
        lista.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean vacio) {
                super.updateItem(item, vacio);
                if (vacio || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                setTextFill(colorLinea(item));
            }
        });
        vm.bitacora().addListener((ListChangeListener<String>) c -> {
            if (!lista.getItems().isEmpty()) {
                lista.scrollTo(lista.getItems().size() - 1);
            }
        });

        VBox panel = estilizar(new VBox(4, etiqueta("BITÁCORA DE EVENTOS", "panel-mini-titulo"), lista));
        panel.getStyleClass().add("panel-bajo");
        panel.setPrefSize(932, 98);
        panel.setMaxSize(932, 98);
        visibleCuando(panel, estado -> estado != Simulacion.Estado.CREADA);
        return panel;
    }

    private static Color colorLinea(String linea) {
        if (linea.contains("se va")) {
            return Color.web("#ff8a80");
        }
        if (linea.contains("cobró") || linea.contains("pagó")) {
            return Color.web("#8ee59a");
        }
        if (linea.contains("duerme")) {
            return Color.web("#a9b6ff");
        }
        if (linea.contains("llena") || linea.contains("espera")) {
            return Color.web("#ffcc80");
        }
        if (linea.contains("carga") || linea.contains("termina")) {
            return Color.web("#ffe082");
        }
        return Color.web("#d5dbe8");
    }

    Node leyenda() {
        GridPane rejilla = new GridPane();
        rejilla.setHgap(14);
        rejilla.setVgap(4);
        EstadoActor[] estados = {EstadoActor.EN_FILA, EstadoActor.ESPERANDO_BOMBA, EstadoActor.CARGANDO,
                EstadoActor.ESPERANDO_COBRO, EstadoActor.PAGANDO};
        String[] textos = {"En fila", "Espera bomba", "Cargando", "Espera cobro", "Pagando"};
        for (int i = 0; i < estados.length; i++) {
            rejilla.add(punto(Paleta.colorEstado(ActorTipo.CLIENTE, estados[i]), textos[i]), i % 2, i / 2);
        }
        rejilla.add(punto(Color.web("#4cf08a"), "Bomba libre"), 1, 2);

        VBox panel = estilizar(new VBox(5, etiqueta("INDICADOR DE LOS AUTOS", "panel-mini-titulo"), rejilla));
        panel.getStyleClass().add("panel-bajo");
        panel.setPrefSize(300, 98);
        panel.setMaxSize(300, 98);
        visibleCuando(panel, estado -> estado != Simulacion.Estado.CREADA);
        return panel;
    }

    private static Node punto(Color color, String texto) {
        Circle c = new Circle(5, color);
        c.setStroke(Color.rgb(0, 0, 0, 0.5));
        HBox h = new HBox(6, c, etiqueta(texto, "leyenda"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    // ================= superposición oscura =================

    Node oscurecedor() {
        Rectangle r = new Rectangle(ANCHO, ALTO, Color.rgb(7, 9, 15, 0.64));
        visibleCuando(r, estado -> estado == Simulacion.Estado.CREADA
                || estado == Simulacion.Estado.FINALIZADA || estado == Simulacion.Estado.DETENIDA);
        return r;
    }

    // ================= configuración =================

    Node configuracion() {
        StackPane logo = new StackPane(Dibujos.logoGota(1.15));
        logo.setMinSize(46, 46);
        VBox titulos = new VBox(2, etiqueta("Configuración de la simulación", "panel-titulo"),
                etiqueta("Define los actores, las capacidades y los tiempos antes de iniciar", "panel-sub"));
        HBox encabezado = new HBox(14, logo, titulos);
        encabezado.setAlignment(Pos.CENTER_LEFT);

        GridPane rejilla = new GridPane();
        rejilla.setHgap(18);
        rejilla.setVgap(10);
        campo(rejilla, 0, 0, "Clientes", "1 - 200", vm.clientesProperty());
        campo(rejilla, 0, 2, "Despachadores", "1 - 8", vm.despachadoresProperty());
        campo(rejilla, 1, 0, "Cajeros", "1 - 4", vm.cajerosProperty());
        campo(rejilla, 1, 2, "Bombas", "1 - 6", vm.bombasProperty());
        campo(rejilla, 2, 0, "Capacidad sala de espera", "1 - 20", vm.capacidadSalaProperty());
        campo(rejilla, 2, 2, "Capacidad barra de tickets", "1 - 10", vm.capacidadBarraProperty());
        campo(rejilla, 3, 0, "Entre llegadas (ms)", "10 - 60000", vm.tiempoLlegadaMsProperty());
        campo(rejilla, 3, 2, "Tiempo de carga (ms)", "10 - 60000", vm.tiempoServicioMsProperty());
        campo(rejilla, 4, 0, "Tiempo de cobro (ms)", "10 - 60000", vm.tiempoCobroMsProperty());
        campoLargo(rejilla, 4, 2, "Semilla (0 = azar)", "0 - 1000000", vm.semillaProperty());

        Label error = etiqueta("", "error");
        error.setWrapText(true);
        error.setMaxWidth(640);
        error.textProperty().bind(vm.errorProperty());
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.textProperty().isNotEmpty());

        Button iniciar = boton("Iniciar simulación", ICONO_PLAY, "boton-primario");
        iniciar.setDefaultButton(true);
        iniciar.setMinWidth(Region.USE_PREF_SIZE);
        iniciar.setOnAction(e -> vm.iniciar());
        iniciar.disableProperty().bind(vm.puedeIniciarProperty().not());
        Label nota = etiqueta("Se validan los valores antes de iniciar.\nCada actor corre en su propio hilo.", "panel-sub");
        HBox pie = new HBox(18, iniciar, nota);
        pie.setAlignment(Pos.CENTER_LEFT);

        VBox panel = estilizar(new VBox(16, encabezado, rejilla, error, pie));
        panel.getStyleClass().add("panel");
        panel.setPrefWidth(720);
        panel.setMaxWidth(720);
        visibleCuando(panel, estado -> estado == Simulacion.Estado.CREADA);
        return panel;
    }

    private void campo(GridPane rejilla, int fila, int columna, String nombre, String rango, IntegerProperty propiedad) {
        Spinner<Integer> spinner = new Spinner<>(0, 100_000, propiedad.get(), 1);
        spinner.getValueFactory().valueProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo != null) {
                propiedad.set(nuevo);
            }
        });
        agregarCampo(rejilla, fila, columna, nombre, rango, spinner);
    }

    private void campoLargo(GridPane rejilla, int fila, int columna, String nombre, String rango, LongProperty propiedad) {
        Spinner<Integer> spinner = new Spinner<>(0, 1_000_000, (int) propiedad.get(), 1);
        spinner.getValueFactory().valueProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo != null) {
                propiedad.set(nuevo);
            }
        });
        agregarCampo(rejilla, fila, columna, nombre, rango, spinner);
    }

    private void agregarCampo(GridPane rejilla, int fila, int columna, String nombre, String rango, Spinner<Integer> spinner) {
        spinner.setEditable(true);
        spinner.setPrefWidth(118);
        confirmarAlPerderFoco(spinner);
        VBox etiquetas = new VBox(0, etiqueta(nombre, "campo-etiqueta"), etiqueta("rango " + rango, "campo-rango"));
        etiquetas.setAlignment(Pos.CENTER_LEFT);
        etiquetas.setPrefWidth(196);
        etiquetas.setMinWidth(196);
        rejilla.add(etiquetas, columna, fila);
        rejilla.add(spinner, columna + 1, fila);
    }

    /** Un Spinner editable solo toma el texto escrito al confirmar: se confirma al salir del campo. */
    private static void confirmarAlPerderFoco(Spinner<Integer> spinner) {
        spinner.focusedProperty().addListener((obs, tenia, tiene) -> {
            if (!tiene) {
                try {
                    spinner.getValueFactory().setValue(Integer.parseInt(spinner.getEditor().getText().trim()));
                } catch (NumberFormatException ex) {
                    spinner.getEditor().setText(String.valueOf(spinner.getValue()));
                }
            }
        });
    }

    // ================= resumen =================

    Node resumen() {
        VBox panel = estilizar(new VBox(16));
        panel.getStyleClass().add("panel");
        panel.setPrefWidth(720);
        panel.setMaxWidth(720);
        visibleCuando(panel, estado -> estado == Simulacion.Estado.FINALIZADA || estado == Simulacion.Estado.DETENIDA);

        vm.estadoProperty().addListener((obs, anterior, nuevo) -> {
            if (nuevo == Simulacion.Estado.FINALIZADA || nuevo == Simulacion.Estado.DETENIDA) {
                reconstruirResumen(panel, nuevo);
            }
        });
        return panel;
    }

    private void reconstruirResumen(VBox panel, Simulacion.Estado estado) {
        panel.getChildren().clear();
        ResumenEstadisticas r = vm.resumenProperty().get();
        if (r == null) {
            return;
        }
        boolean parcial = estado == Simulacion.Estado.DETENIDA;

        StackPane logo = new StackPane(Dibujos.logoGota(1.15));
        logo.setMinSize(46, 46);
        VBox titulos = new VBox(2,
                etiqueta(parcial ? "Resumen parcial (simulación detenida)" : "Resumen de la simulación", "panel-titulo"),
                etiqueta(String.format(Locale.ROOT, "Duración simulada: %.1f s  ·  fila máxima: %d  ·  barra máxima: %d",
                        r.duracionMs() / 1000.0, r.maxFila(), r.maxBarra()), "panel-sub"));
        HBox encabezado = new HBox(14, logo, titulos);
        encabezado.setAlignment(Pos.CENTER_LEFT);

        GridPane kpis = new GridPane();
        kpis.setHgap(14);
        kpis.setVgap(12);
        String[][] datos = {
                {String.valueOf(r.clientesTotales()), "Clientes totales", "#9fb0c8"},
                {String.valueOf(r.atendidos()), "Atendidos", "#3fb6ff"},
                {String.valueOf(r.cobrados()), "Cobrados", "#b57cf0"},
                {String.valueOf(r.abandonos()), "Se fueron", "#ff5c5c"},
                {String.format(Locale.ROOT, "%.1f s", r.esperaPromedioBombaMs() / 1000.0), "Espera prom. bomba", "#ffd54f"},
                {String.format(Locale.ROOT, "%.1f s", r.esperaPromedioCobroMs() / 1000.0), "Espera prom. cobro", "#ff9f43"},
                {String.format(Locale.ROOT, "%.0f L", r.litrosTotales()), "Litros despachados", "#4cd37b"},
                {String.format(Locale.US, "$%,.2f", r.ingresosTotales()), "Ingresos", "#f2a516"}};
        for (int i = 0; i < datos.length; i++) {
            VBox kpi = new VBox(2, etiqueta(datos[i][0], "kpi-valor"), etiqueta(datos[i][1], "kpi-etiqueta"));
            kpi.getStyleClass().add("kpi");
            kpi.setPrefWidth(154);
            kpi.setMinWidth(Region.USE_PREF_SIZE);
            kpi.setStyle("-fx-border-color: " + datos[i][2] + " transparent transparent transparent;");
            kpis.add(kpi, i % 4, i / 4);
        }

        VBox usos = new VBox(7, etiqueta("USO DE CADA BOMBA", "panel-mini-titulo"));
        for (int i = 0; i < r.usoBombasPct().size(); i++) {
            double pct = r.usoBombasPct().get(i);
            Label nombre = etiqueta("Bomba " + (i + 1), "campo-etiqueta");
            nombre.setPrefWidth(70);
            ProgressBar barra = new ProgressBar(pct / 100.0);
            barra.setPrefWidth(500);
            barra.setPrefHeight(14);
            Label valor = etiqueta(String.format(Locale.ROOT, "%.1f %%", pct), "kpi-etiqueta");
            HBox fila = new HBox(10, nombre, barra, valor);
            fila.setAlignment(Pos.CENTER_LEFT);
            usos.getChildren().add(fila);
        }

        Button nueva = boton("Nueva simulación", ICONO_PLAY, "boton-primario");
        nueva.setMinWidth(Region.USE_PREF_SIZE);
        nueva.setOnAction(e -> vm.nuevaSimulacion());

        panel.getChildren().addAll(encabezado, kpis, usos, nueva);
    }

    // ================= utilidades visibles para pruebas =================

    static Insets margen(double v) {
        return new Insets(v);
    }
}
