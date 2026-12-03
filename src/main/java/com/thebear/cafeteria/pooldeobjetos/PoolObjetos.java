package com.thebear.cafeteria.pooldeobjetos;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * <h2>Patrón Object Pool — Pool genérico de objetos reutilizables</h2>
 *
 * <p>Mantiene un conjunto <b>limitado</b> de objetos costosos de crear. El cliente los
 * <i>adquiere</i>, los usa y los <i>devuelve</i>; al devolverlos el pool los <i>reinicia</i>
 * y los guarda para el siguiente cliente, en lugar de crear objetos nuevos.</p>
 *
 * <h3>Ciclo de vida de un objeto</h3>
 * <ol>
 *   <li><b>Creación bajo demanda</b>: solo si no hay uno libre y aún no se llega a la capacidad.</li>
 *   <li><b>Disponible</b>: espera en la reserva.</li>
 *   <li><b>En uso</b>: prestado a un único cliente a la vez.</li>
 *   <li><b>Devolución</b>: se valida que esté prestado, se reinicia y vuelve a estar disponible.</li>
 * </ol>
 *
 * <h3>Política al alcanzar la capacidad máxima</h3>
 * <ul>
 *   <li>{@link #intentarAdquirir()}: <b>rechazo inmediato</b>, devuelve {@code Optional.empty()}.</li>
 *   <li>{@link #adquirir()}: <b>rechazo con error</b>, lanza {@link PoolAgotadoException}.</li>
 *   <li>{@link #adquirir(Duration)}: <b>espera acotada</b>; si alguien devuelve un objeto dentro
 *       del plazo, se lo entrega; si no, lanza {@link PoolAgotadoException}.</li>
 * </ul>
 * <p>En ningún caso se crean objetos por encima de la capacidad.</p>
 *
 * <p>Los métodos están sincronizados: varios baristas (hilos) pueden usar el pool a la vez y
 * nunca reciben el mismo objeto simultáneamente.</p>
 *
 * @param <T> tipo de objeto que administra el pool
 */
public class PoolObjetos<T> {

    /** Número máximo de objetos que puede llegar a crear el pool. */
    private final int capacidad;

    /** Cómo se crea un objeto nuevo. */
    private final Supplier<T> creador;

    /** Cómo se deja un objeto listo para reutilizarse. */
    private final Consumer<T> reiniciador;

    /** Objetos libres, listos para prestarse. */
    private final Deque<T> disponibles = new ArrayDeque<>();

    /** Objetos prestados en este momento (por identidad, no por equals). */
    private final Set<T> enUso = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Total de objetos creados desde el inicio. */
    private int creados;

    /** Total de préstamos atendidos desde el inicio. */
    private int prestamos;

    /** Total de solicitudes que no se pudieron atender (rechazos o plazos vencidos). */
    private int rechazos;

    /**
     * Crea el pool.
     *
     * @param capacidad   máximo de objetos (mayor que cero)
     * @param creador     fábrica de objetos nuevos
     * @param reiniciador acción que limpia un objeto al devolverlo
     * @throws IllegalArgumentException si la capacidad no es positiva
     */
    public PoolObjetos(int capacidad, Supplier<T> creador, Consumer<T> reiniciador) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad del pool debe ser mayor que cero");
        }
        this.capacidad = capacidad;
        this.creador = Objects.requireNonNull(creador, "Falta el creador");
        this.reiniciador = Objects.requireNonNull(reiniciador, "Falta el reiniciador");
    }

    /**
     * Toma un objeto libre o crea uno nuevo si aún no se alcanza la capacidad.
     * Debe llamarse con el candado del pool tomado.
     *
     * @return el objeto prestado, o {@code null} si todos están en uso
     */
    private T tomarSiHay() {
        T objeto = disponibles.pollFirst();
        if (objeto == null) {
            if (creados >= capacidad) {
                return null;
            }
            objeto = creador.get();
            creados++;
        }
        enUso.add(objeto);
        prestamos++;
        return objeto;
    }

    /**
     * Política de <b>rechazo inmediato</b>: intenta adquirir un objeto sin esperar.
     *
     * @return el objeto, o vacío si todos están en uso
     */
    public synchronized Optional<T> intentarAdquirir() {
        T objeto = tomarSiHay();
        if (objeto == null) {
            rechazos++;
        }
        return Optional.ofNullable(objeto);
    }

    /**
     * Política de <b>rechazo con error</b>: adquiere un objeto o falla de inmediato.
     *
     * @return el objeto prestado
     * @throws PoolAgotadoException si todos los objetos están en uso
     */
    public T adquirir() {
        return intentarAdquirir().orElseThrow(() -> new PoolAgotadoException(
                "Pool agotado: los " + capacidad + " objetos están en uso"));
    }

    /**
     * Política de <b>espera acotada</b>: si no hay objetos libres, espera a que otro cliente
     * devuelva uno, como máximo el plazo indicado.
     *
     * @param plazo tiempo máximo de espera (no negativo)
     * @return el objeto prestado
     * @throws PoolAgotadoException     si vence el plazo sin que se libere ningún objeto
     * @throws IllegalArgumentException si el plazo es nulo o negativo
     * @throws IllegalStateException    si el hilo se interrumpe mientras espera
     */
    public synchronized T adquirir(Duration plazo) {
        if (plazo == null || plazo.isNegative()) {
            throw new IllegalArgumentException("El plazo de espera debe ser cero o positivo");
        }
        long limite = System.nanoTime() + plazo.toNanos();
        T objeto = tomarSiHay();
        while (objeto == null) {
            long restante = limite - System.nanoTime();
            if (restante <= 0) {
                rechazos++;
                throw new PoolAgotadoException("Pool agotado: nadie devolvió un objeto en "
                        + plazo.toMillis() + " ms");
            }
            try {
                long milisegundos = Math.max(1, restante / 1_000_000);
                wait(milisegundos);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Se interrumpió la espera de un objeto del pool", error);
            }
            objeto = tomarSiHay();
        }
        return objeto;
    }

    /**
     * Devuelve un objeto al pool: se reinicia, queda disponible y se avisa a quien esté esperando.
     *
     * @param objeto objeto que se había adquirido de este pool
     * @throws IllegalArgumentException si el objeto no pertenece al pool o ya se había devuelto
     */
    public synchronized void devolver(T objeto) {
        if (objeto == null || !enUso.remove(objeto)) {
            throw new IllegalArgumentException("Ese objeto no está prestado por este pool");
        }
        reiniciador.accept(objeto);
        disponibles.addLast(objeto);
        notifyAll();
    }

    /**
     * Capacidad máxima del pool.
     *
     * @return capacidad
     */
    public int obtenerCapacidad() {
        return capacidad;
    }

    /**
     * Objetos creados hasta ahora (nunca más que la capacidad).
     *
     * @return número de objetos creados
     */
    public synchronized int obtenerCreados() {
        return creados;
    }

    /**
     * Objetos libres en este momento.
     *
     * @return número de objetos disponibles
     */
    public synchronized int obtenerDisponibles() {
        return disponibles.size();
    }

    /**
     * Objetos prestados en este momento.
     *
     * @return número de objetos en uso
     */
    public synchronized int obtenerEnUso() {
        return enUso.size();
    }

    /**
     * Préstamos atendidos desde el inicio.
     *
     * @return número de préstamos
     */
    public synchronized int obtenerPrestamos() {
        return prestamos;
    }

    /**
     * Solicitudes que no se pudieron atender (rechazo inmediato, error o plazo vencido).
     *
     * @return número de rechazos
     */
    public synchronized int obtenerRechazos() {
        return rechazos;
    }
}
