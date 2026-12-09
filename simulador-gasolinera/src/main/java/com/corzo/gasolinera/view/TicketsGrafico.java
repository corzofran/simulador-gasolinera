package com.corzo.gasolinera.view;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

/** Bandeja vertical de la barra de tickets: una ranura por lugar; las ocupadas muestran un ticket. */
final class TicketsGrafico {

    private final Group nodo = new Group();
    private final Rectangle[] ranuras;
    private final Group[] tickets;

    TicketsGrafico(int capacidad, double alto) {
        ranuras = new Rectangle[capacidad];
        tickets = new Group[capacidad];
        Rectangle bandeja = Dibujos.rect(-4, -4, 42, capacidad * alto + 8, 8, Color.web("#c9c2b0"));
        bandeja.setStroke(Color.web("#7b5a45"));
        bandeja.setStrokeWidth(2);
        nodo.getChildren().add(bandeja);
        for (int i = 0; i < capacidad; i++) {
            double y = i * alto;
            Rectangle ranura = Dibujos.rect(0, y + 1, 34, alto - 3, 4, Color.web("#efeadb"));
            ranura.setStroke(Color.web("#b9b19b"));
            ranuras[i] = ranura;

            Rectangle papel = Dibujos.rect(3, y + 3.5, 28, alto - 8, 2, Color.web("#ffd54f"));
            papel.setStroke(Color.web("#c79a1c"));
            Polygon doblez = new Polygon(31, y + 3.5, 31, y + 10.5, 24, y + 3.5);
            doblez.setFill(Color.web("#c79a1c"));
            Rectangle l1 = Dibujos.rect(7, y + 8, 14, 1.6, 0, Color.web("#8a6a10"));
            Rectangle l2 = Dibujos.rect(7, y + 12, 18, 1.6, 0, Color.web("#8a6a10"));
            Group ticket = new Group(papel, doblez, l1, l2);
            ticket.setVisible(false);
            tickets[i] = ticket;
            nodo.getChildren().addAll(ranura, ticket);
        }
        nodo.setEffect(Dibujos.sombra(4, 1, 2, 0.3));
    }

    Group nodo() {
        return nodo;
    }

    void setCantidad(int cantidad) {
        for (int i = 0; i < tickets.length; i++) {
            tickets[i].setVisible(i < cantidad);
        }
    }
}
