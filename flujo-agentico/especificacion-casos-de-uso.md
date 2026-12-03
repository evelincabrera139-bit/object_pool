# Especificación del caso de uso — Cafetería The Bear · Object Pool

> **Entregable del agente:** Analista de dominio · **Entrada del flujo agéntico**
> Este documento es lo primero que se escribe; todos los demás agentes trabajan a partir de él.

## 1. Contexto del negocio

**Cafetería The Bear** es una cafetería de especialidad con barra de café, cocina de sándwiches
y panadería propia. Atiende clientes que comen **en mesa** o piden **para llevar**.
El sistema modela la operación diaria para poner en práctica el patrón de creación **Object Pool** (patrón extendido).

### Actores

| Actor | Descripción |
|-------|-------------|
| Barista | Sirve las bebidas en las tazas de cerámica del escurridor de la barra. |

## 2. Caso de uso

### CU-10 · Reutilizar tazas de cerámica en hora pico — **Object Pool**
- **Problema:** Las tazas de cerámica son caras y en el escurridor de la barra solo caben 3. En hora pico llegan más clientes que tazas, y una misma taza no puede estar con dos clientes a la vez.
- **Flujo principal:** 1) El barista adquiere una taza del escurridor (se crea bajo demanda si aún no hay 3). 2) Sirve la bebida. 3) El cliente devuelve la taza; el escurridor la lava y la deja disponible. 4) La siguiente bebida reutiliza la taza lavada.
- **Política al agotarse:** rechazo inmediato (`intentarAdquirir()` → vacío), rechazo con error (`adquirir()` → `PoolAgotadoException`) o espera acotada (`adquirir(plazo)` recibe la taza que se devuelva o falla al vencer el plazo). Nunca se compra una cuarta taza.
- **Flujos alternos:** devolver una taza ajena, nula o ya devuelta → `IllegalArgumentException`; servir en taza sucia → `IllegalStateException`; capacidad ≤ 0 → `IllegalArgumentException`.
- **Resultado esperado:** 5 bebidas servidas con 3 tazas; 2 solicitudes rechazadas; la taza #1 se reutiliza tras la espera.
- **Criterios de aceptación:** (CA1) adquisición y devolución con capacidad máxima definida; (CA2) nunca se entrega dos veces a la vez el mismo recurso y está definido qué pasa al alcanzar la capacidad; (CA3) pruebas de adquisición, devolución, reutilización, límite y comportamiento sin recursos; (CA4) el README explica el ciclo de vida, la política de espera o rechazo y cuándo aporta valor el patrón.

## 3. Requisitos no funcionales

1. Java 17 o superior, sin dependencias de producción (solo JUnit 4 para pruebas).
2. Todos los identificadores, textos y comentarios **en español**.
3. Cada clase, método y atributo con comentario Javadoc (verificado con `-Xdoclint:all`).
4. Compilación sin advertencias (`-Xlint:all -Werror`).
5. El pool debe ser seguro entre hilos.
