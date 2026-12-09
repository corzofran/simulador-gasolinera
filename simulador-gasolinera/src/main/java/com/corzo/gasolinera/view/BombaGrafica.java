package com.corzo.gasolinera.view;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.QuadCurve;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Text;

/** Isla con su bomba de gasolina (origen en el centro de la isla). Muestra libre/ocupada y la manguera. */
final class BombaGrafica {

    private final Group nodo = new Group();
    private final Circle led = new Circle(0, -16.5, 2.8);
    private final Text pantalla;
    private final Group manguera = new Group();

    BombaGrafica(int numero, double largoManguera) {
        Rectangle isla = Dibujos.rect(-24, -48, 48, 96, 16, Dibujos.vertical(Color.web("#cdd2dc"), Color.web("#aeb5c2")));
        isla.setStroke(Color.web("#7d8699"));
        isla.setStrokeWidth(2);
        Rectangle borde = Dibujos.rect(-20.5, -44.5, 41, 89, 12, Color.TRANSPARENT);
        borde.setStroke(Color.web("#f2c94c"));
        borde.getStrokeDashArray().addAll(6.0, 4.0);

        // manguera (oculta mientras la bomba está libre)
        QuadCurve cable = new QuadCurve(0, 10, 30, 52, 6, largoManguera);
        cable.setFill(Color.TRANSPARENT);
        cable.setStroke(Color.web("#14171d"));
        cable.setStrokeWidth(4);
        cable.setStrokeLineCap(StrokeLineCap.ROUND);
        QuadCurve brillo = new QuadCurve(0, 10, 30, 52, 6, largoManguera);
        brillo.setFill(Color.TRANSPARENT);
        brillo.setStroke(Color.web("#f2c94c"));
        brillo.setStrokeWidth(1.2);
        brillo.getStrokeDashArray().addAll(5.0, 5.0);
        Rectangle pistola = Dibujos.rect(3, largoManguera - 4, 7, 9, 2, Color.web("#d93a2f"));
        manguera.getChildren().addAll(cable, brillo, pistola);
        manguera.setVisible(false);

        Rectangle cuerpo = Dibujos.rect(-15, -38, 30, 50, 8, Dibujos.horizontal(Color.web("#e5473c"), Color.web("#b52a20")));
        cuerpo.setStroke(Color.web("#7e1b14"));
        Rectangle visor = Dibujos.rect(-11, -34, 22, 12, 3, Color.web("#0e1a12"));
        visor.setStroke(Color.BLACK);
        pantalla = Dibujos.texto("LIBRE", 7.5, Color.web("#4cf08a"), true);
        pantalla.setX(-pantalla.getLayoutBounds().getWidth() / 2);
        pantalla.setY(-28);
        Text etiqueta = Dibujos.textoCentrado("B" + numero, 11, Color.WHITE, true, 0, 2);
        Rectangle soporteIzq = Dibujos.rect(-19.5, -16, 4, 16, 1.5, Color.web("#3a3f4b"));
        Rectangle soporteDer = Dibujos.rect(15.5, -16, 4, 16, 1.5, Color.web("#3a3f4b"));
        Circle bolardoIzq = new Circle(-16, 40, 4, Color.web("#f2c94c"));
        Circle bolardoDer = new Circle(16, 40, 4, Color.web("#f2c94c"));
        bolardoIzq.setStroke(Color.BLACK);
        bolardoDer.setStroke(Color.BLACK);

        nodo.getChildren().addAll(isla, borde, manguera, soporteIzq, soporteDer, cuerpo, visor, pantalla,
                led, etiqueta, bolardoIzq, bolardoDer);
        nodo.setEffect(Dibujos.sombra(6, 2, 3, 0.45));
        setOcupada(false);
    }

    Group nodo() {
        return nodo;
    }

    void setOcupada(boolean ocupada) {
        led.setFill(ocupada ? Color.web("#ff5c5c") : Color.web("#4cf08a"));
        pantalla.setText(ocupada ? "USO" : "LIBRE");
        pantalla.setFill(ocupada ? Color.web("#ff8a80") : Color.web("#4cf08a"));
        pantalla.setX(-pantalla.getLayoutBounds().getWidth() / 2);
        manguera.setVisible(ocupada);
    }
}
