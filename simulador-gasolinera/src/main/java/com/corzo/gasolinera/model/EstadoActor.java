package com.corzo.gasolinera.model;

/** Estados posibles de los actores (se agrupan por tipo de actor en los comentarios). */
public enum EstadoActor {
    // Cliente
    EN_FILA,
    ESPERANDO_BOMBA,
    CARGANDO,
    ESPERANDO_COBRO,
    PAGANDO,
    SE_FUE,
    FINALIZADO,

    // Despachador (también usa ESPERANDO_BOMBA)
    LIBRE,
    DORMIDO,
    ATENDIENDO,
    BARRA_LLENA,

    // Cajero (también usa LIBRE)
    ESPERANDO_TICKET,
    COBRANDO
}
