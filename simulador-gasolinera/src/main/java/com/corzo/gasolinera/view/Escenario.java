package com.corzo.gasolinera.view;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/**
 * Dibujo del escenario (vista desde arriba de la gasolinera). {@link #fondo()} es fijo;
 * {@link #decorado(Geometria)} depende de la configuración (bombas, capacidades, personal).
 */
final class Escenario {

    private static final Color TEXTO_SUAVE = Color.rgb(255, 255, 255, 0.55);
    private static final Color LINEA = Color.rgb(255, 255, 255, 0.30);

    private Escenario() {
    }

    // =====================================================================================
    // Fondo fijo
    // =====================================================================================

    static Group fondo() {
        Group g = new Group();

        // asfalto general
        g.getChildren().add(Dibujos.rect(0, 64, 1280, 540, 0, Dibujos.vertical(Color.web("#363b47"), Color.web("#2d313b"))));

        // jardín superior con árboles
        g.getChildren().add(Dibujos.rect(0, 64, 1280, 40, 0, Dibujos.vertical(Color.web("#478a56"), Color.web("#3a7a49"))));
        g.getChildren().add(Dibujos.rect(0, 101, 1280, 4, 0, Color.web("#2c5f38")));
        double[] arboles = {470, 560, 655, 740, 830, 930, 1010, 1100, 1190, 1250};
        for (int i = 0; i < arboles.length; i++) {
            Group arbol = Dibujos.arbol(i % 2 == 0 ? 15 : 12);
            arbol.setTranslateX(arboles[i]);
            arbol.setTranslateY(84 + (i % 3) * 2);
            g.getChildren().add(arbol);
        }

        // explanada de concreto con juntas
        Rectangle explanada = Dibujos.rect(8, 108, 1264, 396, 16, Color.web("#4d5465"));
        explanada.setStroke(Color.web("#626a7c"));
        explanada.setStrokeWidth(2);
        g.getChildren().add(explanada);
        for (double x = 104; x < 1272; x += 96) {
            Line l = new Line(x, 112, x, 500);
            l.setStroke(Color.rgb(255, 255, 255, 0.06));
            g.getChildren().add(l);
        }
        for (double y = 190; y < 500; y += 88) {
            Line l = new Line(12, y, 1268, y);
            l.setStroke(Color.rgb(255, 255, 255, 0.06));
            g.getChildren().add(l);
        }

        // banqueta y carretera
        g.getChildren().add(Dibujos.rect(0, 504, 1280, 10, 0, Color.web("#aab2c0")));
        for (double x = 0; x < 1280; x += 40) {
            g.getChildren().add(Dibujos.rect(x, 504, 20, 10, 0, Color.web("#c2c9d6")));
        }
        g.getChildren().add(Dibujos.rect(0, 514, 1280, 90, 0, Color.web("#252831")));
        g.getChildren().add(Dibujos.rect(0, 518, 1280, 2, 0, Color.rgb(255, 255, 255, 0.55)));
        g.getChildren().add(Dibujos.rect(0, 598, 1280, 2, 0, Color.rgb(255, 255, 255, 0.55)));
        for (double x = 8; x < 1280; x += 64) {
            g.getChildren().add(Dibujos.rect(x, 558, 34, 3, 0, Color.web("#f2c94c")));
        }
        for (double x : new double[]{180, 560, 940}) {
            Text derecha = Dibujos.textoCentrado("→  →  →", 22, Color.rgb(255, 255, 255, 0.16), true, x, 578);
            Text izquierda = Dibujos.textoCentrado("←  ←  ←", 22, Color.rgb(255, 255, 255, 0.16), true, x + 190, 538);
            g.getChildren().addAll(derecha, izquierda);
        }
        g.getChildren().add(Dibujos.texto("AV. PRINCIPAL", 11, Color.rgb(255, 255, 255, 0.35), true));
        Text calle = (Text) g.getChildren().get(g.getChildren().size() - 1);
        calle.setX(1130);
        calle.setY(591);
        Text entrada = Dibujos.texto("ENTRADA", 10, Color.rgb(255, 255, 255, 0.45), true);
        entrada.setX(10);
        entrada.setY(527);
        g.getChildren().add(entrada);
        Text salida = Dibujos.texto("SALIDA", 10, Color.rgb(255, 255, 255, 0.45), true);
        salida.setX(1226);
        salida.setY(527);
        g.getChildren().add(salida);

        g.getChildren().add(cuartoDescanso());
        g.getChildren().add(zonaSala());
        g.getChildren().add(zonaManiobra());
        g.getChildren().add(tienda());

        Group totem = Dibujos.totem();
        totem.setTranslateX(40);
        totem.setTranslateY(258);
        g.getChildren().add(totem);
        return g;
    }

    private static Node cuartoDescanso() {
        Group g = new Group();
        Rectangle piso = Dibujos.rect(16, 116, 282, 136, 12, Dibujos.horizontal(Color.web("#7a6552"), Color.web("#6a5746")));
        piso.setStroke(Color.web("#262a35"));
        piso.setStrokeWidth(5);
        g.getChildren().add(piso);
        for (double y = 134; y < 252; y += 17) {
            Line tabla = new Line(21, y, 293, y);
            tabla.setStroke(Color.rgb(0, 0, 0, 0.10));
            g.getChildren().add(tabla);
        }
        g.getChildren().add(Dibujos.texto("DESCANSO  ·  DESPACHADORES", 10, Color.rgb(255, 255, 255, 0.75), true));
        Text titulo = (Text) g.getChildren().get(g.getChildren().size() - 1);
        titulo.setX(28);
        titulo.setY(130);
        Circle mesa = new Circle(282, 148, 11, Color.web("#4a372a"));
        mesa.setStroke(Color.web("#2c2018"));
        g.getChildren().addAll(mesa, new Circle(282, 148, 6.5, Color.web("#d7ccc8")));
        return g;
    }

    private static Node zonaSala() {
        Group g = new Group();
        Rectangle zona = Dibujos.rect(16, 376, 320, 124, 12, Color.rgb(255, 255, 255, 0.04));
        zona.setStroke(LINEA);
        zona.setStrokeWidth(1.5);
        zona.getStrokeDashArray().addAll(8.0, 6.0);
        g.getChildren().add(zona);
        g.getChildren().add(Dibujos.texto("SALA DE ESPERA  ·  fila de autos", 10, TEXTO_SUAVE, true));
        Text titulo = (Text) g.getChildren().get(g.getChildren().size() - 1);
        titulo.setX(26);
        titulo.setY(390);
        return g;
    }

    private static Node zonaManiobra() {
        Text t = Dibujos.texto("ZONA DE MANIOBRA  ·  espera de bomba", 10, Color.rgb(255, 255, 255, 0.40), true);
        t.setX(372);
        t.setY(486);
        return t;
    }

    private static Node tienda() {
        Group g = new Group();
        Rectangle piso = Dibujos.rect(920, 112, 344, 282, 8, Dibujos.vertical(Color.web("#ece7da"), Color.web("#ddd6c5")));
        piso.setStroke(Color.web("#1f232d"));
        piso.setStrokeWidth(6);
        piso.setEffect(Dibujos.sombra(10, 0, 4, 0.5));
        g.getChildren().add(piso);
        for (double x = 948; x < 1264; x += 28) {
            Line l = new Line(x, 140, x, 388);
            l.setStroke(Color.rgb(0, 0, 0, 0.06));
            g.getChildren().add(l);
        }
        for (double y = 168; y < 388; y += 28) {
            Line l = new Line(924, y, 1260, y);
            l.setStroke(Color.rgb(0, 0, 0, 0.06));
            g.getChildren().add(l);
        }

        Rectangle banner = Dibujos.rect(920, 112, 344, 28, 8, Dibujos.horizontal(Color.web("#1f6fb5"), Color.web("#2b8ad6")));
        g.getChildren().add(banner);
        g.getChildren().add(Dibujos.textoCentrado("TIENDA  ·  CAJA", 13, Color.WHITE, true, 1092, 126));

        g.getChildren().add(Dibujos.texto("BARRA DE TICKETS", 9.5, Color.web("#3d4457"), true));
        Text etiqueta = (Text) g.getChildren().get(g.getChildren().size() - 1);
        etiqueta.setX(932);
        etiqueta.setY(153);

        // anaqueles
        Color[] productos = {Color.web("#e57373"), Color.web("#64b5f6"), Color.web("#ffd54f"), Color.web("#81c784"),
                Color.web("#ba68c8"), Color.web("#ff8a65")};
        for (int fila = 0; fila < 2; fila++) {
            g.getChildren().add(Dibujos.rect(1068, 150 + fila * 36, 190, 30, 4, Color.web("#8d6e63")));
            for (int c = 0; c < 6; c++) {
                g.getChildren().add(Dibujos.rect(1074 + c * 30, 154 + fila * 36, 24, 22, 3, productos[(c + fila * 2) % productos.length]));
            }
        }
        Rectangle refri = Dibujos.rect(1214, 238, 38, 76, 5, Dibujos.vertical(Color.web("#b6dcf0"), Color.web("#8cc3de")));
        refri.setStroke(Color.web("#5d8fa8"));
        g.getChildren().addAll(refri, Dibujos.rect(1232, 244, 2, 64, 0, Color.web("#5d8fa8")));
        Circle maceta = new Circle(1004, 352, 11, Color.web("#8d5a3b"));
        g.getChildren().addAll(maceta, new Circle(1004, 352, 7, Color.web("#4f9d5d")));

        // pared sur (donde están las ventanillas de cobro)
        g.getChildren().add(Dibujos.rect(920, 388, 344, 8, 0, Color.web("#1f232d")));
        g.getChildren().add(Dibujos.texto("COBRO EN VENTANILLA", 9.5, Color.rgb(255, 255, 255, 0.40), true));
        Text cobro = (Text) g.getChildren().get(g.getChildren().size() - 1);
        cobro.setX(944);
        cobro.setY(462);
        return g;
    }

    // =====================================================================================
    // Decorado que depende de la configuración
    // =====================================================================================

    static Group decorado(Geometria geo) {
        Group g = new Group();
        g.getChildren().add(marquesina(geo));
        g.getChildren().add(salaSlots(geo));
        g.getChildren().add(cajas(geo));
        g.getChildren().add(descanso(geo));
        g.getChildren().add(ventanillaTickets(geo));
        return g;
    }

    private static Node marquesina(Geometria geo) {
        Group g = new Group();
        double ancho = geo.anchoMarquesina();
        double x0 = Geometria.CENTRO_MARQUESINA - ancho / 2;

        Rectangle losa = Dibujos.rect(x0, 138, ancho, 214, 10, Color.rgb(10, 14, 24, 0.34));
        losa.setStroke(Color.rgb(255, 255, 255, 0.22));
        losa.setStrokeWidth(2);
        losa.getStrokeDashArray().addAll(10.0, 6.0);
        g.getChildren().add(losa);

        for (int i = 0; i < geo.bombas(); i++) {
            double x = geo.xBomba(i);
            for (double dx : new double[]{-27, 27}) {
                Line l = new Line(x + dx, 258, x + dx, 336);
                l.setStroke(Color.rgb(255, 255, 255, 0.45));
                l.setStrokeWidth(2);
                g.getChildren().add(l);
            }
            g.getChildren().add(Dibujos.textoCentrado("BAHÍA " + (i + 1), 9, Color.rgb(255, 255, 255, 0.45), true, x, 340));
        }

        for (double cx : new double[]{x0 + 14, x0 + ancho - 14}) {
            for (double cy : new double[]{152, 342}) {
                Circle col = new Circle(cx, cy, 7, Dibujos.vertical(Color.web("#dfe4ee"), Color.web("#a3abbb")));
                col.setStroke(Color.web("#7c8597"));
                col.setEffect(Dibujos.sombra(4, 1, 2, 0.4));
                g.getChildren().add(col);
            }
        }

        Rectangle fascia = Dibujos.rect(x0 - 8, 112, ancho + 16, 28, 8, Dibujos.vertical(Color.web("#e8463b"), Color.web("#a8221a")));
        fascia.setEffect(Dibujos.sombra(8, 0, 4, 0.5));
        g.getChildren().add(fascia);
        g.getChildren().add(Dibujos.rect(x0 - 8, 131, ancho + 16, 3, 0, Color.rgb(255, 255, 255, 0.9)));
        Group logo = Dibujos.logoGota(0.62);
        logo.setTranslateX(x0 + 16);
        logo.setTranslateY(126);
        g.getChildren().add(logo);
        g.getChildren().add(Dibujos.textoCentrado("GASOLINERA  ·  ABIERTO 24 HORAS", 13, Color.WHITE, true,
                Geometria.CENTRO_MARQUESINA, 124));
        return g;
    }

    private static Node salaSlots(Geometria geo) {
        Group g = new Group();
        for (int k = 0; k < geo.capSala(); k++) {
            double[] p = geo.posFila(k);
            Rectangle slot = Dibujos.rect(p[0] - 21, p[1] - 13, 42, 26, 5, Color.TRANSPARENT);
            slot.setStroke(Color.rgb(255, 255, 255, 0.30));
            g.getChildren().add(slot);
        }
        return g;
    }

    private static Node cajas(Geometria geo) {
        Group g = new Group();
        for (int i = 0; i < geo.cajeros(); i++) {
            double x = geo.xCajero(i);
            // mostrador y caja registradora
            g.getChildren().add(Dibujos.rect(x - 32, 364, 64, 20, 4, Dibujos.vertical(Color.web("#8b6a54"), Color.web("#6d4f3b"))));
            g.getChildren().add(Dibujos.rect(x + 6, 366, 22, 14, 3, Color.web("#2b303b")));
            g.getChildren().add(Dibujos.rect(x + 9, 368, 16, 5, 1, Color.web("#6fe0a0")));
            // ventanilla con toldo
            g.getChildren().add(Dibujos.rect(x - 26, 389, 52, 6, 2, Color.web("#a6d8f7")));
            g.getChildren().add(Dibujos.rect(x - 30, 397, 60, 9, 2, Color.web("#d93a2f")));
            for (int b = 0; b < 4; b++) {
                g.getChildren().add(Dibujos.rect(x - 24 + b * 15, 397, 7.5, 9, 0, Color.rgb(255, 255, 255, 0.85)));
            }
            g.getChildren().add(Dibujos.textoCentrado("CAJA " + (i + 1), 9, Color.rgb(255, 255, 255, 0.45), true, x, 416));
            for (double dx : new double[]{-27, 27}) {
                Line l = new Line(x + dx, 424, x + dx, 460);
                l.setStroke(Color.rgb(255, 255, 255, 0.35));
                l.setStrokeWidth(2);
                g.getChildren().add(l);
            }
        }
        return g;
    }

    private static Node descanso(Geometria geo) {
        Group g = new Group();
        for (int i = 0; i < geo.despachadores(); i++) {
            double[] p = geo.posDescanso(i);
            Group sillon = Dibujos.sillon();
            sillon.setTranslateX(p[0]);
            sillon.setTranslateY(p[1] + 4);
            g.getChildren().add(sillon);
        }
        return g;
    }

    /** Abertura de la pared oeste de la tienda por donde los despachadores dejan los tickets. */
    private static Node ventanillaTickets(Geometria geo) {
        Group g = new Group();
        double alto = geo.capBarra() * geo.altoRanuraTicket();
        Rectangle abertura = Dibujos.rect(916, 160, 12, alto + 8, 2, Color.web("#f2c94c"));
        abertura.setStroke(Color.web("#7a5f10"));
        g.getChildren().add(abertura);
        g.getChildren().add(Dibujos.textoCentrado("VENTANILLA", 8.5, Color.rgb(255, 255, 255, 0.5), true, 872, 160 + alto + 16));
        return g;
    }
}
