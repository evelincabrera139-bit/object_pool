package com.thebear.cafeteria.casosdeuso;

import com.thebear.cafeteria.AplicacionCafeteria;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pruebas de integración del caso de uso CU-10 (Object Pool): se ejecuta de principio a fin.
 */
public class CasosDeUsoTest {

    /**
     * Crea una instancia de {@code CasosDeUsoTest}.
     */
    public CasosDeUsoTest() {
        // Sin estado inicial que configurar.
    }

    /** El catálogo contiene el caso de uso del patrón y produce bitácora. */
    @Test
    public void elCasoDeUsoSeEjecuta() {
        List<CasoDeUso> casos = AplicacionCafeteria.catalogoCasosDeUso();
        assertEquals(1, casos.size());
        assertEquals("Object Pool", casos.get(0).obtenerPatron());
        assertFalse(casos.get(0).ejecutar().isEmpty());
    }

    /** Se sirven 5 bebidas con solo 3 tazas y se aplican las tres políticas al agotarse. */
    @Test
    public void reutilizaLasTazasYAplicaLasPoliticas() {
        String bitacora = String.join("\n", new CasoUsoHoraPico().ejecutar());
        assertTrue(bitacora.contains("sin taza, el escurridor está vacío"));
        assertTrue(bitacora.contains("Pool agotado: los 3 objetos están en uso"));
        assertTrue(bitacora.contains("Americano en Taza #1 (usos: 2)"));
        assertTrue(bitacora.contains("← taza reutilizada"));
        assertTrue(bitacora.contains("Resumen: 5 bebidas servidas con 3 tazas compradas · 2 solicitudes rechazadas"));
    }
}
