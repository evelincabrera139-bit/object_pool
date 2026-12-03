package com.thebear.cafeteria.pooldeobjetos;

/**
 * <b>Objeto reutilizable</b>: una taza de cerámica de la cafetería.
 *
 * <p>Comprar tazas es caro y la barra solo tiene espacio para unas
 * cuantas, así que no se crea una taza nueva por cada cliente: se toma una
 * del escurridor, se usa, se lava y vuelve a estar disponible.</p>
 */
public class Taza {

    /** Número grabado en la base de la taza. */
    private final int numero;

    /** Bebida que contiene ahora (vacío si está libre). */
    private String bebidaActual = "";

    /** Indica si la taza está limpia. */
    private boolean limpia = true;

    /** Veces que la taza se ha usado. */
    private int usos;

    /**
     * Crea una taza nueva (operación costosa: implica comprarla).
     *
     * @param numero número de la taza
     */
    public Taza(int numero) {
        this.numero = numero;
    }

    /**
     * Sirve una bebida en la taza.
     *
     * @param bebida nombre de la bebida
     * @throws IllegalStateException si la taza está sucia
     */
    public void servir(String bebida) {
        if (!limpia) {
            throw new IllegalStateException("No se sirve en una taza sucia");
        }
        bebidaActual = bebida;
        limpia = false;
        usos++;
    }

    /**
     * Lava la taza y la deja lista para el siguiente cliente
     * (es el <i>reinicio</i> que aplica el pool al devolverla).
     */
    public void lavar() {
        bebidaActual = "";
        limpia = true;
    }

    /**
     * Número de la taza.
     *
     * @return número grabado
     */
    public int obtenerNumero() {
        return numero;
    }

    /**
     * Bebida que contiene.
     *
     * @return bebida actual o cadena vacía
     */
    public String obtenerBebidaActual() {
        return bebidaActual;
    }

    /**
     * Indica si la taza está limpia.
     *
     * @return {@code true} si está limpia
     */
    public boolean estaLimpia() {
        return limpia;
    }

    /**
     * Veces que se ha usado.
     *
     * @return número de usos
     */
    public int obtenerUsos() {
        return usos;
    }

    /**
     * Texto legible de la taza.
     *
     * @return por ejemplo "Taza #2 (usos: 3)"
     */
    @Override
    public String toString() {
        return "Taza #" + numero + " (usos: " + usos + ")";
    }
}
