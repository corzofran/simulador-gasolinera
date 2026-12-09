package com.corzo.gasolinera.view;

import com.corzo.gasolinera.model.ParametrosSimulacion;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.Locale;

/** Fábrica de dibujos vectoriales (todo se dibuja con formas de JavaFX, sin imágenes externas). */
final class Dibujos {

    static final String FUENTE = "Segoe UI";

    private Dibujos() {
    }

    // ---------- utilidades ----------

    static Font fuente(double tamano, boolean negrita) {
        return Font.font(FUENTE, negrita ? FontWeight.BOLD : FontWeight.NORMAL, tamano);
    }

    static Text texto(String contenido, double tamano, Color color, boolean negrita) {
        Text t = new Text(contenido);
        t.setFont(fuente(tamano, negrita));
        t.setFill(color);
        t.setTextOrigin(VPos.CENTER);
        return t;
    }

    static Text textoCentrado(String contenido, double tamano, Color color, boolean negrita, double cx, double cy) {
        Text t = texto(contenido, tamano, color, negrita);
        t.setX(cx - t.getLayoutBounds().getWidth() / 2);
        t.setY(cy);
        return t;
    }

    static Rectangle rect(double x, double y, double ancho, double alto, double arco, javafx.scene.paint.Paint relleno) {
        Rectangle r = new Rectangle(x, y, ancho, alto);
        r.setArcWidth(arco);
        r.setArcHeight(arco);
        r.setFill(relleno);
        return r;
    }

    static LinearGradient vertical(Color arriba, Color abajo) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, arriba), new Stop(1, abajo));
    }

    static LinearGradient horizontal(Color izquierda, Color derecha) {
        return new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, izquierda), new Stop(1, derecha));
    }

    static DropShadow sombra(double radio, double dx, double dy, double alfa) {
        return new DropShadow(radio, dx, dy, Color.rgb(0, 0, 0, alfa));
    }

    // ---------- vehículo (visto desde arriba, mirando a la derecha, centrado en el origen) ----------

    static Group auto(Color color) {
        Group g = new Group();
        Color rueda = Color.web("#12151b");
        for (double sx : new double[]{-12, 9}) {
            for (double sy : new double[]{-14, 10.5}) {
                g.getChildren().add(rect(sx, sy, 8, 3.5, 1.5, rueda));
            }
        }
        Rectangle cuerpo = rect(-20, -11, 40, 22, 12,
                vertical(color.deriveColor(0, 1, 1.18, 1), color.deriveColor(0, 1, 0.8, 1)));
        cuerpo.setStroke(color.deriveColor(0, 1, 0.55, 1));
        Rectangle techo = rect(-11, -8, 16, 16, 6, color.deriveColor(0, 0.9, 1.22, 1));
        Polygon parabrisas = new Polygon(5, -8, 11, -6.5, 11, 6.5, 5, 8);
        parabrisas.setFill(Color.web("#a9d4f5"));
        Polygon luneta = new Polygon(-12, -7, -15.5, -5.5, -15.5, 5.5, -12, 7);
        luneta.setFill(Color.web("#7fa9cc"));
        g.getChildren().addAll(cuerpo, techo, parabrisas, luneta,
                new Circle(18.5, -7, 2.2, Color.web("#fff6c2")),
                new Circle(18.5, 7, 2.2, Color.web("#fff6c2")),
                rect(-20, -8.5, 2, 5, 1, Color.web("#e53935")),
                rect(-20, 3.5, 2, 5, 1, Color.web("#e53935")));
        g.setEffect(sombra(5, 1, 2, 0.5));
        return g;
    }

    // ---------- personal (visto desde arriba) ----------

    static Group persona(Color uniforme, Color franja) {
        Group g = new Group();
        Ellipse hombros = new Ellipse(0, 3, 13, 8.5);
        hombros.setFill(vertical(uniforme.deriveColor(0, 1, 1.2, 1), uniforme.deriveColor(0, 1, 0.75, 1)));
        hombros.setStroke(uniforme.deriveColor(0, 1, 0.5, 1));
        Rectangle reflejante = rect(-9, 3.4, 18, 2.6, 1, franja);
        Circle cabeza = new Circle(0, 0, 6.6, Color.web("#f0c08a"));
        cabeza.setStroke(Color.web("#b98a5a"));
        Circle gorra = new Circle(0, -0.6, 5.3, uniforme.deriveColor(0, 1, 1.15, 1));
        Rectangle visera = rect(-3.6, -9.4, 7.2, 3.2, 1.5, uniforme.deriveColor(0, 1, 0.65, 1));
        g.getChildren().addAll(hombros, reflejante, cabeza, gorra, visera);
        g.setEffect(sombra(4, 1, 2, 0.45));
        return g;
    }

    // ---------- paisaje ----------

    static Group arbol(double radio) {
        Group g = new Group();
        Circle sombra = new Circle(radio * 0.18, radio * 0.28, radio, Color.rgb(0, 0, 0, 0.28));
        Circle copa = new Circle(0, 0, radio, new RadialGradient(0, 0, 0.35, 0.35, 0.9, true,
                CycleMethod.NO_CYCLE, new Stop(0, Color.web("#74c283")), new Stop(1, Color.web("#2b6b3a"))));
        copa.setStroke(Color.web("#255a31"));
        g.getChildren().addAll(sombra, copa,
                new Circle(-radio * 0.35, -radio * 0.25, radio * 0.28, Color.rgb(255, 255, 255, 0.14)),
                new Circle(radio * 0.30, radio * 0.20, radio * 0.22, Color.rgb(0, 0, 0, 0.12)));
        return g;
    }

    static Group sillon() {
        Group g = new Group();
        Rectangle base = rect(-23, -15, 46, 31, 10, vertical(Color.web("#6c58a3"), Color.web("#4d3b82")));
        base.setStroke(Color.web("#2f2257"));
        Rectangle respaldo = rect(-23, -15, 46, 9, 8, Color.web("#3f2f73"));
        g.getChildren().addAll(base, respaldo, rect(-18, -3, 16, 15, 5, Color.rgb(255, 255, 255, 0.10)),
                rect(2, -3, 16, 15, 5, Color.rgb(255, 255, 255, 0.10)));
        return g;
    }

    // ---------- logotipo (gota de combustible) ----------

    static Group logoGota(double escala) {
        Circle fondo = new Circle(0, 0, 17, vertical(Color.web("#ef5a4d"), Color.web("#b52a20")));
        fondo.setStroke(Color.web("#ffd2cd"));
        fondo.setStrokeWidth(1.5);
        SVGPath gota = new SVGPath();
        gota.setContent("M0,-9 C5,-2 8,2 8,5.5 A8,8 0 0 1 -8,5.5 C-8,2 -5,-2 0,-9 Z");
        gota.setFill(Color.WHITE);
        Group g = new Group(fondo, gota);
        g.setScaleX(escala);
        g.setScaleY(escala);
        return g;
    }

    // ---------- totem de precios ----------

    static Group totem() {
        Group g = new Group();
        Rectangle poste = rect(60, 84, 12, 28, 2, Color.web("#8b93a3"));
        Rectangle base = rect(48, 108, 36, 7, 3, Color.web("#5f6778"));
        Rectangle cabeza = rect(0, 0, 132, 88, 12, Color.web("#161a22"));
        cabeza.setStroke(Paleta.ROJO_MARCA);
        cabeza.setStrokeWidth(3);
        Rectangle banda = rect(1.5, 1.5, 129, 22, 10, vertical(Color.web("#ef5a4d"), Color.web("#b52a20")));
        Group etiqueta = new Group(
                textoCentrado("GASOLINERA", 12, Color.WHITE, true, 66, 12.5),
                rect(10, 33, 10, 10, 2, Color.web("#4cd37b")),
                texto("REGULAR", 11, Color.web("#cfd8e8"), true),
                textoCentrado(String.format(Locale.US, "$%.2f", ParametrosSimulacion.PRECIO_LITRO), 25,
                        Color.web("#ffc83d"), true, 66, 58),
                texto("por litro", 9, Color.web("#8d99ad"), false));
        Text regular = (Text) etiqueta.getChildren().get(2);
        regular.setX(26);
        regular.setY(38);
        Text porLitro = (Text) etiqueta.getChildren().get(4);
        porLitro.setX(66 - porLitro.getLayoutBounds().getWidth() / 2);
        porLitro.setY(79);
        g.getChildren().addAll(poste, base, cabeza, banda, etiqueta);
        g.setEffect(sombra(6, 2, 3, 0.5));
        return g;
    }
}
