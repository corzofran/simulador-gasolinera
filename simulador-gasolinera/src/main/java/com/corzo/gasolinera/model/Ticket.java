package com.corzo.gasolinera.model;

/** Comprobante que el despachador deja en la barra y que el cajero cobra. */
public record Ticket(Cliente cliente, int despachadorId, int bomba, double litros, double importe, double creadoMs) {
}
