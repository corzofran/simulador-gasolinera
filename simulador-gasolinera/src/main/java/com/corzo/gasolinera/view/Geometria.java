package com.corzo.gasolinera.view;

/**
 * Posiciones de todo lo que hay en el escenario (pantalla de 1280 x 720, escena entre y=64 y y=604).
 * Es geometría pura (sin JavaFX) para poder probarla.
 *
 * <p>Recorrido de un cliente: carretera -> sala de espera (fila de autos) -> zona de maniobra ->
 * bahía de la bomba -> fila de cobro -> ventanilla del cajero -> salida a la carretera.
 */
record Geometria(int bombas, int despachadores, int cajeros, int capSala, int capBarra) {

    static final double ANCHO = 1280;
    static final double CENTRO_MARQUESINA = 600;
    static final double Y_ISLA = 200;
    static final double Y_BAHIA = 302;
    static final double Y_CAJERO = 346;
    static final double Y_PAGO = 432;
    static final double X_VENTANILLA_TICKETS = 898;
    static final double[] ENTRADA = {46, 574};
    static final double[] SALIDA_IZQUIERDA = {-130, 538};
    static final double Y_CARRIL_SALIDA = 548;

    Geometria {
        bombas = Math.max(1, bombas);
        despachadores = Math.max(1, despachadores);
        cajeros = Math.max(1, cajeros);
        capSala = Math.max(1, capSala);
        capBarra = Math.max(1, capBarra);
    }

    // ---------- bombas y marquesina ----------

    double espaciadoBomba() {
        return Math.min(120, 480.0 / bombas);
    }

    double xBomba(int indice) {
        int i = Math.max(0, Math.min(indice, bombas - 1));
        return CENTRO_MARQUESINA + (i - (bombas - 1) / 2.0) * espaciadoBomba();
    }

    double anchoMarquesina() {
        return bombas * espaciadoBomba() + 72;
    }

    // ---------- sala de espera (fila de autos) ----------

    int filasSala() {
        return (int) Math.ceil(capSala / 8.0);
    }

    int columnasSala() {
        return (int) Math.ceil(capSala / (double) filasSala());
    }

    double[] posFila(int k) {
        int cols = columnasSala();
        double esp = Math.min(52, 296.0 / cols);
        int i = Math.max(0, Math.min(k, capSala - 1));
        int fila = i / cols;
        int col = cols - 1 - (i % cols); // el primero de la fila queda junto a las bombas
        return new double[]{28 + esp * (col + 0.5), 412 + fila * 34};
    }

    // ---------- zona de maniobra, cobro ----------

    double[] posManiobra(int k) {
        return new double[]{372 + Math.min(Math.max(k, 0), 7) * 46, 452};
    }

    double[] posEsperaCobro(int k) {
        int i = Math.max(0, k);
        int pos = i % 14;
        int fila = pos / 7;
        int col = pos % 7;
        return new double[]{944 + col * 42 + (i / 14) * 5, 476 + fila * 23};
    }

    double xCajero(int indice) {
        int i = Math.max(0, Math.min(indice, cajeros - 1));
        return 970 + (i + 0.5) * (280.0 / cajeros);
    }

    // ---------- personal ----------

    double[] posDescanso(int i) {
        int n = Math.max(0, i);
        return new double[]{46 + (n % 4) * 68, 166 + ((n / 4) % 2) * 58};
    }

    double[] posDespachadorListo(int i) {
        return new double[]{390 + Math.min(Math.max(i, 0), 7) * 46, 418};
    }

    double[] posBarraLlena(int i) {
        return new double[]{X_VENTANILLA_TICKETS, 172 + (Math.max(i, 0) % 8) * 30};
    }

    double[] posAtendiendo(int bomba) {
        return new double[]{xBomba(bomba) - 38, Y_BAHIA - 4};
    }

    // ---------- barra de tickets ----------

    double altoRanuraTicket() {
        return Math.min(30, 185.0 / capBarra);
    }
}
