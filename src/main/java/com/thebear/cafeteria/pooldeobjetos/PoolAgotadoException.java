package com.thebear.cafeteria.pooldeobjetos;

/**
 * Error que indica que el pool alcanzó su capacidad máxima y no pudo entregar un objeto,
 * ya sea de inmediato o dentro del plazo de espera.
 */
public class PoolAgotadoException extends RuntimeException {

    /** Versión de serialización. */
    private static final long serialVersionUID = 1L;

    /**
     * Crea el error con su mensaje.
     *
     * @param mensaje explicación en español
     */
    public PoolAgotadoException(String mensaje) {
        super(mensaje);
    }
}
