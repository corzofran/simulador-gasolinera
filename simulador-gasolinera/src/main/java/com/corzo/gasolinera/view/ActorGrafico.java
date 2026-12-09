package com.corzo.gasolinera.view;

import com.corzo.gasolinera.model.ActorTipo;
import com.corzo.gasolinera.model.EstadoActor;
import com.corzo.gasolinera.viewmodel.ActorVista;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/**
 * Representación gráfica de un actor: un auto (cliente) o una persona (despachador / cajero).
 * Se mueve hacia el destino que le indica la escena y cambia de aspecto según su estado.
 * No contiene lógica de simulación: solo observa el estado que expone el ViewModel.
 */
final class ActorGrafico {

    private static final double DT_MAXIMO = 0.05;

    final ActorVista actor;
    private final Lienzo.Capa capa;
    private final boolean esAuto;
    private final Group raiz = new Group();
    private final Group cuerpo;
    private final Circle indicador = new Circle(14.5, 0, 2.5);
    private final Rectangle fondoEtiqueta = new Rectangle();
    private final Text textoEtiqueta;
    private final Group etiqueta = new Group();
    private final Text zzz;
    private final double alturaEtiqueta;

    private double x;
    private double y;
    private double angulo;
    private double opacidad;
    private double retardoSalida;
    private boolean salidaProgramada;
    private int etapa;

    ActorGrafico(ActorVista actor, Lienzo lienzo, double x0, double y0) {
        this.actor = actor;
        this.esAuto = actor.getTipo() == ActorTipo.CLIENTE;
        this.x = x0;
        this.y = y0;

        if (esAuto) {
            cuerpo = Dibujos.auto(Paleta.colorAuto(actor.getId()));
            indicador.setStroke(Color.rgb(0, 0, 0, 0.6));
            cuerpo.getChildren().add(indicador);
            Circle chapa = new Circle(0, 0, 7.3, Color.rgb(8, 10, 16, 0.72));
            Text numero = Dibujos.textoCentrado(String.valueOf(actor.getId()), 9, Color.WHITE, true, 0, 0);
            raiz.getChildren().addAll(cuerpo, chapa, numero);
            alturaEtiqueta = -27;
            zzz = null;
            opacidad = 0;
            raiz.setOpacity(0);
        } else {
            boolean despachador = actor.getTipo() == ActorTipo.DESPACHADOR;
            cuerpo = Dibujos.persona(despachador ? Color.web("#d8453b") : Color.web("#2f6fb5"),
                    despachador ? Color.web("#ffffff") : Color.web("#ffd54f"));
            raiz.getChildren().add(cuerpo);
            alturaEtiqueta = -25;
            zzz = Dibujos.texto("z Z z", 11, Color.web("#cfd6ff"), true);
            zzz.setX(9);
            zzz.setY(-10);
            zzz.setRotate(-12);
            zzz.setVisible(false);
            raiz.getChildren().add(zzz);
            opacidad = 1;
        }

        textoEtiqueta = Dibujos.texto("", 9, Color.WHITE, true);
        fondoEtiqueta.setArcWidth(10);
        fondoEtiqueta.setArcHeight(10);
        fondoEtiqueta.setFill(Color.rgb(10, 13, 20, 0.86));
        fondoEtiqueta.setStrokeWidth(1.4);
        etiqueta.getChildren().addAll(fondoEtiqueta, textoEtiqueta);
        etiqueta.setVisible(!esAuto);
        raiz.getChildren().add(etiqueta);

        capa = lienzo.agregar(raiz, x, y);
        pintar();
    }

    // ================= estado visual =================

    /** Se llama cuando cambia el estado del actor. */
    void pintar() {
        EstadoActor estado = actor.getEstado();
        if (estado == null) {
            return;
        }
        Color color = Paleta.colorEstado(actor.getTipo(), estado);
        if (esAuto) {
            indicador.setFill(color);
            if (estado == EstadoActor.FINALIZADO) {
                etapa = 0;
            }
            if (estado == EstadoActor.SE_FUE) {
                ponerEtiqueta("sala llena", color);
                etiqueta.setVisible(true);
                if (!salidaProgramada) {
                    salidaProgramada = true;
                    retardoSalida = 1.3;
                }
            } else {
                etiqueta.setVisible(false);
            }
        } else {
            String prefijo = actor.getTipo() == ActorTipo.DESPACHADOR ? "D" : "C";
            ponerEtiqueta(prefijo + actor.getId() + " " + Paleta.textoEstado(actor.getTipo(), estado), color);
            zzz.setVisible(estado == EstadoActor.DORMIDO);
        }
    }

    private void ponerEtiqueta(String contenido, Color color) {
        textoEtiqueta.setText(contenido);
        double ancho = textoEtiqueta.getLayoutBounds().getWidth() + 12;
        fondoEtiqueta.setWidth(ancho);
        fondoEtiqueta.setHeight(15);
        fondoEtiqueta.setX(-ancho / 2);
        fondoEtiqueta.setY(alturaEtiqueta - 7.5);
        fondoEtiqueta.setStroke(color);
        textoEtiqueta.setX(-ancho / 2 + 6);
        textoEtiqueta.setY(alturaEtiqueta);
    }

    // ================= movimiento =================

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    int etapa() {
        return etapa;
    }

    void siguienteEtapa() {
        etapa++;
    }

    /** Distancia al punto indicado. */
    double distancia(double destinoX, double destinoY) {
        return Math.hypot(destinoX - x, destinoY - y);
    }

    /**
     * Avanza hacia el destino. {@code anguloEstacionado} es la orientación del auto cuando ya llegó
     * (NaN = conservar la que tiene).
     */
    void avanzar(double destinoX, double destinoY, double anguloEstacionado, double tpf) {
        double dt = Math.min(tpf, DT_MAXIMO);
        if (opacidad < 1) {
            opacidad = Math.min(1, opacidad + dt * 3);
            raiz.setOpacity(opacidad);
        }
        if (retardoSalida > 0) {
            retardoSalida -= dt;
            capa.mover(x, y);
            return;
        }

        double ex = destinoX - x;
        double ey = destinoY - y;
        double dist = Math.hypot(ex, ey);
        boolean enMovimiento = dist > 4;
        if (dist > 0.3) {
            double velocidad = esAuto ? clamp(dist * 3.2, 55, 340) : clamp(dist * 4, 60, 230);
            double paso = Math.min(dist, velocidad * dt);
            x += ex / dist * paso;
            y += ey / dist * paso;
        }

        if (esAuto) {
            double objetivo = enMovimiento ? Math.toDegrees(Math.atan2(ey, ex)) : anguloEstacionado;
            if (!Double.isNaN(objetivo)) {
                double diferencia = ((objetivo - angulo + 540) % 360) - 180;
                angulo += diferencia * Math.min(1, 9 * dt);
                cuerpo.setRotate(angulo);
            }
        }
        capa.mover(x, y);
    }

    void quitar() {
        capa.quitar();
    }

    private static double clamp(double valor, double min, double max) {
        return Math.max(min, Math.min(max, valor));
    }
}
