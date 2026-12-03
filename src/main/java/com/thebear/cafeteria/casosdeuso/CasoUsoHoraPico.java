package com.thebear.cafeteria.casosdeuso;

import com.thebear.cafeteria.pooldeobjetos.EscurridorTazas;
import com.thebear.cafeteria.pooldeobjetos.PoolAgotadoException;
import com.thebear.cafeteria.pooldeobjetos.Taza;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * <b>CU-10 · Reutilizar tazas de cerámica en hora pico</b> (Object Pool).
 *
 * <p>La barra tiene un escurridor con 3 tazas. En hora pico llegan más clientes que tazas:
 * las tazas se toman del escurridor, se sirven, se devuelven, se lavan y se reutilizan.
 * Cuando no hay tazas, se aplica la política definida: rechazo inmediato, error o espera
 * acotada hasta que alguien devuelva una.</p>
 */
public class CasoUsoHoraPico implements CasoDeUso {

    /** Tiempo máximo que un barista espera una taza limpia. */
    public static final Duration ESPERA_MAXIMA = Duration.ofSeconds(2);

    /** Tiempo que tarda el cliente de la mesa 4 en devolver su taza. */
    private static final long DEMORA_DEVOLUCION_MS = 100;

    /**
     * Crea el caso de uso.
     */
    public CasoUsoHoraPico() {
        // Sin estado inicial.
    }

    /** {@inheritDoc} */
    @Override
    public String obtenerNombre() {
        return "CU-10 Reutilizar tazas de cerámica en hora pico";
    }

    /** {@inheritDoc} */
    @Override
    public String obtenerPatron() {
        return "Object Pool";
    }

    /** {@inheritDoc} */
    @Override
    public List<String> ejecutar() {
        List<String> bitacora = new ArrayList<>();
        EscurridorTazas escurridor = new EscurridorTazas(EscurridorTazas.CAPACIDAD_BARRA);
        bitacora.add("Escurridor con capacidad máxima de " + escurridor.obtenerCapacidad() + " tazas");

        // 1. Adquisición: tres clientes usan las tres tazas (se crean bajo demanda).
        List<Taza> servidas = new ArrayList<>();
        for (String bebida : List.of("Cappuccino", "Latte", "Flat white")) {
            Taza taza = escurridor.adquirir();
            taza.servir(bebida);
            servidas.add(taza);
            bitacora.add(bebida + " servido en " + taza);
        }

        // 2. Capacidad máxima alcanzada: política de rechazo inmediato y de rechazo con error.
        Optional<Taza> sinTaza = escurridor.intentarAdquirir();
        bitacora.add("Cuarto cliente (rechazo inmediato): "
                + (sinTaza.isPresent() ? "atendido" : "sin taza, el escurridor está vacío"));
        try {
            escurridor.adquirir();
        } catch (PoolAgotadoException error) {
            bitacora.add("Quinto cliente (rechazo con error): " + error.getMessage());
        }

        // 3. Política de espera acotada: la mesa 4 devuelve su taza mientras el barista espera.
        Taza tazaMesa4 = servidas.remove(0);
        Thread mesa4 = new Thread(() -> {
            dormir(DEMORA_DEVOLUCION_MS);
            escurridor.devolver(tazaMesa4);
        }, "mesa-4");
        mesa4.start();
        Taza tazaEsperada = escurridor.adquirir(ESPERA_MAXIMA);
        tazaEsperada.servir("Americano");
        bitacora.add("Sexto cliente (espera hasta " + ESPERA_MAXIMA.toSeconds() + " s): Americano en "
                + tazaEsperada + " ← la mesa 4 la devolvió y se lavó");
        esperarFin(mesa4);

        // 4. Devolución y reutilización: regresa otra taza y se vuelve a usar.
        escurridor.devolver(servidas.remove(0));
        bitacora.add("Regresa 1 taza, se lava y vuelve al escurridor (disponibles: "
                + escurridor.obtenerDisponibles() + ")");
        Taza reutilizada = escurridor.adquirir();
        reutilizada.servir("Chai latte");
        bitacora.add("Chai latte servido en " + reutilizada + " ← taza reutilizada");

        bitacora.add(String.format("Resumen: %d bebidas servidas con %d tazas compradas · %d solicitudes rechazadas",
                escurridor.obtenerPrestamos(), escurridor.obtenerCreados(), escurridor.obtenerRechazos()));
        return bitacora;
    }

    /**
     * Pausa el hilo actual (simula el tiempo que tarda el cliente en terminar su bebida).
     *
     * @param milisegundos tiempo de pausa
     */
    private static void dormir(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Espera a que termine el hilo que devuelve la taza.
     *
     * @param hilo hilo de la mesa 4
     */
    private static void esperarFin(Thread hilo) {
        try {
            hilo.join();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
