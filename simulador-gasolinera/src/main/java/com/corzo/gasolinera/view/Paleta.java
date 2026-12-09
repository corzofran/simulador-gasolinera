package com.corzo.gasolinera.view;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import javafx.scene.paint.Color;

/** Colores y textos compartidos por el escenario y los paneles. */
final class Paleta {

    static final Color FONDO_APP = Color.web("#10141d");
    static final Color ROJO_MARCA = Color.web("#d93a2f");
    static final Color AMBAR = Color.web("#f2a516");

    private static final Color[] AUTOS = {
            Color.web("#e53935"), Color.web("#1e88e5"), Color.web("#43a047"), Color.web("#fdd835"),
            Color.web("#8e24aa"), Color.web("#fb8c00"), Color.web("#00acc1"), Color.web("#f5f5f5"),
            Color.web("#6d4c41"), Color.web("#3949ab"), Color.web("#c0ca33"), Color.web("#d81b60")
    };

    private Paleta() {
    }

    static Color colorAuto(int id) {
        return AUTOS[Math.floorMod(id - 1, AUTOS.length)];
    }

    /** Color del indicador de estado de un actor. */
    static Color colorEstado(ActorTipo tipo, EstadoActor estado) {
        if (estado == null) {
            return Color.web("#cfd8dc");
        }
        return switch (estado) {
            case EN_FILA -> Color.web("#9fb0c8");
            case ESPERANDO_BOMBA -> Color.web("#ffd54f");
            case CARGANDO -> Color.web("#4cd37b");
            case ESPERANDO_COBRO -> Color.web("#ff9f43");
            case PAGANDO -> Color.web("#b57cf0");
            case SE_FUE -> Color.web("#ff5c5c");
            case FINALIZADO -> Color.web("#3ddbc0");
            case DORMIDO -> Color.web("#8f9bff");
            case ATENDIENDO -> Color.web("#3fb6ff");
            case BARRA_LLENA -> Color.web("#ff5c5c");
            case ESPERANDO_TICKET -> Color.web("#4cd37b");
            case COBRANDO -> Color.web("#ff9f43");
            case LIBRE -> Color.web("#cfd8dc");
        };
    }

    /** Texto corto del estado, para las etiquetas sobre el personal. */
    static String textoEstado(ActorTipo tipo, EstadoActor estado) {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case DORMIDO -> "dormido";
            case ESPERANDO_BOMBA, ESPERANDO_TICKET -> "espera";
            case ATENDIENDO -> "atiende";
            case BARRA_LLENA -> "barra llena";
            case LIBRE -> "libre";
            case COBRANDO -> "cobra";
            default -> estado.name().toLowerCase().replace('_', ' ');
        };
    }

    static String css(Color c) {
        return String.format("#%02x%02x%02x", (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
    }
}
