package com.thebear.cafeteria.pooldeobjetos;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/**
 * Pruebas complementarias del objeto reutilizable {@link Taza}.
 */
public class TazaTest {

    /**
     * Crea una instancia de {@code TazaTest}.
     */
    public TazaTest() {
        // Sin estado inicial que configurar.
    }

    /** No se puede servir en una taza que no se ha lavado. */
    @Test
    public void noSeSirveEnTazaSucia() {
        Taza taza = new Taza(1);
        taza.servir("Cortado");
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> taza.servir("Latte"));
        assertEquals("No se sirve en una taza sucia", error.getMessage());
    }

    /** El texto de la taza muestra su número y sus usos. */
    @Test
    public void elTextoMuestraNumeroYUsos() {
        Taza taza = new Taza(2);
        taza.servir("Cortado");
        taza.lavar();
        taza.servir("Latte");
        assertEquals("Taza #2 (usos: 2)", taza.toString());
        assertEquals("Latte", taza.obtenerBebidaActual());
    }
}
