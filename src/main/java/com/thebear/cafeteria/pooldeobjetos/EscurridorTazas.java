package com.thebear.cafeteria.pooldeobjetos;

/**
 * <b>Pool concreto</b> de la cafetería: el escurridor de tazas de la barra.
 *
 * <p>Especializa {@link PoolObjetos} para {@link Taza}: las tazas se numeran
 * al comprarse (crearse) y se lavan al devolverse (reiniciarse).</p>
 */
public class EscurridorTazas extends PoolObjetos<Taza> {

    /** Capacidad del escurridor de la barra de The Bear. */
    public static final int CAPACIDAD_BARRA = 3;

    /**
     * Crea un escurridor con la capacidad indicada.
     *
     * @param capacidad número máximo de tazas
     */
    public EscurridorTazas(int capacidad) {
        super(capacidad, new ContadorTazas()::nuevaTaza, Taza::lavar);
    }

    /**
     * Fabrica tazas numeradas de forma consecutiva.
     */
    private static final class ContadorTazas {

        /** Último número asignado. */
        private int ultimoNumero;

        /** Crea el contador en cero. */
        private ContadorTazas() {
        }

        /**
         * Crea la siguiente taza numerada.
         *
         * @return taza nueva
         */
        private Taza nuevaTaza() {
            return new Taza(++ultimoNumero);
        }
    }
}
