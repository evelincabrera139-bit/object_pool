package com.thebear.cafeteria.pooldeobjetos;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Pruebas de los <b>criterios de aceptación</b> del patrón Object Pool (extendido).
 *
 * <ul>
 *   <li><b>CA1</b>: adquisición y devolución de recursos reutilizables, con capacidad máxima definida.</li>
 *   <li><b>CA2</b>: nunca se entrega dos veces a la vez el mismo recurso; está definido qué pasa al
 *       alcanzar la capacidad (rechazo inmediato, rechazo con error o espera acotada).</li>
 *   <li><b>CA3</b>: adquisición, devolución y reutilización, límite del pool y comportamiento sin
 *       recursos disponibles.</li>
 *   <li><b>CA4</b>: el README explica el ciclo de vida, la política de espera o rechazo y cuándo
 *       aporta valor el patrón.</li>
 * </ul>
 */
public class CriteriosAceptacionPoolObjetosTest {

    /** Capacidad usada en la mayoría de las pruebas (la del escurridor de la barra). */
    private static final int CAPACIDAD = EscurridorTazas.CAPACIDAD_BARRA;

    /**
     * Crea una instancia de la clase de pruebas.
     */
    public CriteriosAceptacionPoolObjetosTest() {
        // Sin estado inicial que configurar.
    }

    /**
     * Adquiere todas las tazas del escurridor.
     *
     * @param escurridor escurridor a vaciar
     * @return tazas adquiridas
     */
    private static List<Taza> adquirirTodas(EscurridorTazas escurridor) {
        List<Taza> tazas = new ArrayList<>();
        for (int i = 0; i < escurridor.obtenerCapacidad(); i++) {
            tazas.add(escurridor.adquirir());
        }
        return tazas;
    }

    // ---------------------------------------------------------------- CA1

    /** CA1: la capacidad máxima queda definida al crear el pool. */
    @Test
    public void ca1_laCapacidadMaximaEstaDefinida() {
        assertEquals(3, new EscurridorTazas(CAPACIDAD).obtenerCapacidad());
        assertEquals(5, new EscurridorTazas(5).obtenerCapacidad());
        assertThrows(IllegalArgumentException.class, () -> new EscurridorTazas(0));
        assertThrows(IllegalArgumentException.class, () -> new EscurridorTazas(-2));
    }

    /** CA1: adquirir entrega un recurso y lo marca en uso. */
    @Test
    public void ca1_adquirirEntregaUnRecursoEnUso() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Taza taza = escurridor.adquirir();
        assertEquals(1, taza.obtenerNumero());
        assertTrue(taza.estaLimpia());
        assertEquals(1, escurridor.obtenerEnUso());
        assertEquals(0, escurridor.obtenerDisponibles());
    }

    /** CA1: devolver reinicia el recurso (se lava) y lo deja disponible. */
    @Test
    public void ca1_devolverReiniciaYDejaDisponible() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Taza taza = escurridor.adquirir();
        taza.servir("Latte");
        assertFalse(taza.estaLimpia());
        escurridor.devolver(taza);
        assertTrue(taza.estaLimpia());
        assertEquals("", taza.obtenerBebidaActual());
        assertEquals(0, escurridor.obtenerEnUso());
        assertEquals(1, escurridor.obtenerDisponibles());
    }

    // ---------------------------------------------------------------- CA2

    /** CA2: con el pool lleno, cada préstamo es un objeto distinto. */
    @Test
    public void ca2_nuncaEntregaElMismoRecursoDosVeces() {
        List<Taza> tazas = adquirirTodas(new EscurridorTazas(CAPACIDAD));
        Set<Taza> distintas = Collections.newSetFromMap(new IdentityHashMap<>());
        distintas.addAll(tazas);
        assertEquals(CAPACIDAD, distintas.size());
    }

    /** CA2: devolver dos veces la misma taza no la duplica en la reserva. */
    @Test
    public void ca2_noSePuedeDevolverDosVeces() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Taza taza = escurridor.adquirir();
        escurridor.devolver(taza);
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> escurridor.devolver(taza));
        assertEquals("Ese objeto no está prestado por este pool", error.getMessage());
        assertEquals(1, escurridor.obtenerDisponibles());
        Taza primera = escurridor.adquirir();
        Taza segunda = escurridor.adquirir();
        assertNotSame("Una doble devolución daría la misma taza a dos clientes", primera, segunda);
    }

    /** CA2: no se aceptan tazas que no salieron de este pool, ni nulas. */
    @Test
    public void ca2_rechazaRecursosAjenos() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Taza ajena = new EscurridorTazas(CAPACIDAD).adquirir();
        assertThrows(IllegalArgumentException.class, () -> escurridor.devolver(ajena));
        assertThrows(IllegalArgumentException.class, () -> escurridor.devolver(null));
        assertEquals(0, escurridor.obtenerDisponibles());
    }

    /**
     * CA2: con muchos hilos a la vez, ninguna taza la tienen dos baristas al mismo tiempo y
     * nunca se crean más tazas que la capacidad.
     *
     * @throws InterruptedException si se interrumpe la espera de los hilos
     */
    @Test
    public void ca2_concurrenciaSinPrestamosDuplicados() throws InterruptedException {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Set<Taza> ocupadas = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
        AtomicInteger duplicados = new AtomicInteger();
        AtomicInteger servidas = new AtomicInteger();
        ExecutorService baristas = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 400; i++) {
            baristas.submit(() -> {
                Taza taza = escurridor.adquirir(Duration.ofSeconds(5));
                if (!ocupadas.add(taza)) {
                    duplicados.incrementAndGet();
                }
                taza.servir("Espresso");
                servidas.incrementAndGet();
                ocupadas.remove(taza);
                escurridor.devolver(taza);
            });
        }
        baristas.shutdown();
        assertTrue(baristas.awaitTermination(20, TimeUnit.SECONDS));
        assertEquals(0, duplicados.get());
        assertEquals(400, servidas.get());
        assertTrue(escurridor.obtenerCreados() <= CAPACIDAD);
        assertEquals(0, escurridor.obtenerEnUso());
    }

    /** CA2 (política 1): al llegar a la capacidad, {@code intentarAdquirir} rechaza de inmediato. */
    @Test
    public void ca2_politicaDeRechazoInmediato() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        adquirirTodas(escurridor);
        assertFalse(escurridor.intentarAdquirir().isPresent());
        assertEquals(1, escurridor.obtenerRechazos());
    }

    /** CA2 (política 2): al llegar a la capacidad, {@code adquirir} lanza un error definido. */
    @Test
    public void ca2_politicaDeRechazoConError() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        adquirirTodas(escurridor);
        PoolAgotadoException error = assertThrows(PoolAgotadoException.class, escurridor::adquirir);
        assertEquals("Pool agotado: los 3 objetos están en uso", error.getMessage());
    }

    /**
     * CA2 (política 3): con espera acotada, el cliente recibe la taza que otro devuelve dentro
     * del plazo.
     *
     * @throws InterruptedException si se interrumpe el hilo que devuelve la taza
     */
    @Test
    public void ca2_politicaDeEsperaRecibeElRecursoDevuelto() throws InterruptedException {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        List<Taza> tazas = adquirirTodas(escurridor);
        Thread cliente = new Thread(() -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
            escurridor.devolver(tazas.get(1));
        });
        cliente.start();
        Taza recibida = escurridor.adquirir(Duration.ofSeconds(5));
        cliente.join();
        assertSame(tazas.get(1), recibida);
        assertEquals(CAPACIDAD, escurridor.obtenerCreados());
        assertEquals(0, escurridor.obtenerRechazos());
    }

    /** CA2 (política 3): si nadie devuelve una taza dentro del plazo, se lanza el error definido. */
    @Test
    public void ca2_politicaDeEsperaVenceElPlazo() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        adquirirTodas(escurridor);
        long inicio = System.nanoTime();
        PoolAgotadoException error = assertThrows(PoolAgotadoException.class,
                () -> escurridor.adquirir(Duration.ofMillis(150)));
        long transcurridoMs = (System.nanoTime() - inicio) / 1_000_000;
        assertEquals("Pool agotado: nadie devolvió un objeto en 150 ms", error.getMessage());
        assertTrue("Debe esperar el plazo completo", transcurridoMs >= 140);
        assertThrows(IllegalArgumentException.class, () -> escurridor.adquirir(Duration.ofMillis(-1)));
    }

    // ---------------------------------------------------------------- CA3

    /** CA3: la taza devuelta es exactamente la misma que se presta después (reutilización). */
    @Test
    public void ca3_reutilizaElMismoRecurso() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        Taza primera = escurridor.adquirir();
        primera.servir("Cappuccino");
        escurridor.devolver(primera);
        Taza segunda = escurridor.adquirir();
        assertSame(primera, segunda);
        segunda.servir("Mocha");
        assertEquals(2, segunda.obtenerUsos());
        assertEquals(1, escurridor.obtenerCreados());
        assertEquals(2, escurridor.obtenerPrestamos());
    }

    /** CA3: los recursos se crean bajo demanda y nunca por encima del límite. */
    @Test
    public void ca3_creaBajoDemandaHastaElLimite() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        assertEquals(0, escurridor.obtenerCreados());
        escurridor.adquirir();
        assertEquals(1, escurridor.obtenerCreados());
        escurridor.adquirir();
        escurridor.adquirir();
        assertEquals(CAPACIDAD, escurridor.obtenerCreados());
        escurridor.intentarAdquirir();
        assertEquals("No se crea una cuarta taza", CAPACIDAD, escurridor.obtenerCreados());
    }

    /** CA3: sin recursos disponibles el pool rechaza, y al devolver uno vuelve a atender. */
    @Test
    public void ca3_sinRecursosDisponiblesYRecuperacion() {
        EscurridorTazas escurridor = new EscurridorTazas(CAPACIDAD);
        List<Taza> tazas = adquirirTodas(escurridor);
        assertEquals(0, escurridor.obtenerDisponibles());
        assertFalse(escurridor.intentarAdquirir().isPresent());
        assertThrows(PoolAgotadoException.class, escurridor::adquirir);
        escurridor.devolver(tazas.get(2));
        assertSame(tazas.get(2), escurridor.adquirir());
        assertEquals(2, escurridor.obtenerRechazos());
    }

    // ---------------------------------------------------------------- CA4

    /**
     * CA4: el README explica el ciclo de vida, la política de espera o rechazo y cuándo aporta valor.
     *
     * @throws IOException si no se puede leer el README
     */
    @Test
    public void ca4_elReadmeExplicaCicloPoliticaYValor() throws IOException {
        String readme = Files.readString(Path.of("README.md"), StandardCharsets.UTF_8);
        assertTrue(readme.contains("## 3. Ciclo de vida de un recurso"));
        assertTrue(readme.contains("## 4. Política al alcanzar la capacidad: espera o rechazo"));
        assertTrue(readme.contains("## 5. ¿Cuándo aporta valor Object Pool?"));
        assertTrue(readme.contains("PoolAgotadoException"));
    }
}
