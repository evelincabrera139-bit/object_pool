# ☕ Cafetería The Bear — Patrón Object Pool (extendido)

Caso de uso del proyecto personal **Cafetería The Bear** que aplica **Object Pool** (pool de objetos) en Java:
en hora pico la barra **reutiliza** un número limitado de tazas de cerámica mediante un escurridor (la reserva),
en lugar de comprar una taza nueva por cliente.

![Infografía del patrón](docs/infografia_patron.png)

## Contenido

1. [Problema y caso de uso](#1-problema-y-caso-de-uso)
2. [Patrón aplicado](#2-patrón-aplicado)
3. [Ciclo de vida de un recurso](#3-ciclo-de-vida-de-un-recurso)
4. [Política al alcanzar la capacidad: espera o rechazo](#4-política-al-alcanzar-la-capacidad-espera-o-rechazo)
5. [¿Cuándo aporta valor Object Pool?](#5-cuándo-aporta-valor-object-pool)
6. [Estructura de carpetas](#6-estructura-de-carpetas)
7. [Requisitos](#7-requisitos)
8. [Instrucciones para ejecutar](#8-instrucciones-para-ejecutar)
9. [Pruebas: comando y resultado](#9-pruebas-comando-y-resultado)
10. [UML, infografía y flujo agéntico](#10-uml-infografía-y-flujo-agéntico)

## 1. Problema y caso de uso

**Problema.** Las tazas de cerámica de The Bear son **costosas** y en la barra solo caben **3**. En hora pico
llegan más clientes que tazas. Si se comprara (creara) una taza por cliente, se gastaría de más y no cabrían;
además, una misma taza **no puede estar con dos clientes a la vez**, y una taza devuelta debe **lavarse**
antes de volver a usarse.

**Caso de uso CU-10 · Reutilizar tazas de cerámica en hora pico.**

| | |
|---|---|
| **Actor** | Barista |
| **Precondición** | El escurridor de la barra tiene capacidad máxima de 3 tazas |
| **Flujo principal** | 1. El barista **adquiere** una taza del escurridor (si no hay libre y no se llegó al tope, se compra una). 2. Sirve la bebida. 3. Cuando el cliente termina, la taza se **devuelve**, se lava y queda disponible. 4. El siguiente cliente **reutiliza** esa misma taza. |
| **Flujos alternos** | Escurridor vacío y capacidad alcanzada → según el método: rechazo inmediato (`Optional.empty()`), rechazo con error (`PoolAgotadoException`) o espera acotada hasta 2 s |
| **Reglas** | Nunca hay más de 3 tazas; una taza solo la tiene un cliente a la vez; no se devuelve dos veces ni se devuelve una taza ajena; no se sirve en taza sucia |
| **Postcondición** | 5 bebidas servidas con solo 3 tazas compradas; 2 solicitudes rechazadas |

## 2. Patrón aplicado

**Object Pool**: una **reserva** mantiene un conjunto **limitado** de objetos costosos; los clientes los
**adquieren**, los usan y los **devuelven**, y la reserva los **reinicia** para el siguiente cliente.

| Rol | Elemento | Responsabilidad |
|-----|----------|-----------------|
| Pool (reserva) | [`PoolObjetos<T>`](src/main/java/com/thebear/cafeteria/pooldeobjetos/PoolObjetos.java) | Adquirir, devolver, capacidad máxima, registro de préstamos y políticas al agotarse |
| Pool concreto | [`EscurridorTazas`](src/main/java/com/thebear/cafeteria/pooldeobjetos/EscurridorTazas.java) | Pool de tazas: numera las tazas al crearlas y las lava al devolverlas |
| Recurso reutilizable | [`Taza`](src/main/java/com/thebear/cafeteria/pooldeobjetos/Taza.java) | Objeto costoso; `lavar()` es su reinicio |
| Error definido | [`PoolAgotadoException`](src/main/java/com/thebear/cafeteria/pooldeobjetos/PoolAgotadoException.java) | Lo que se lanza cuando no se puede entregar un recurso |
| Cliente | [`CasoUsoHoraPico`](src/main/java/com/thebear/cafeteria/casosdeuso/CasoUsoHoraPico.java) | Adquiere, usa y devuelve tazas |

**Cómo impide entregar dos veces el mismo recurso:**

- Cada recurso prestado se registra en `enUso`, un conjunto **por identidad** (`IdentityHashMap`): una taza
  libre solo puede estar en `disponibles` *o* en `enUso`, nunca en ambos.
- `devolver()` solo acepta un recurso que esté en `enUso`; devolverlo dos veces o devolver uno ajeno lanza
  `IllegalArgumentException`, así no puede aparecer duplicado en la reserva.
- Todos los métodos que cambian el estado son `synchronized`: aunque varios baristas (hilos) pidan tazas a
  la vez, ninguno recibe la misma (la prueba concurrente hace 400 préstamos con 8 hilos sin duplicados).

```java
private T tomarSiHay() {                       // se llama con el candado del pool tomado
    T objeto = disponibles.pollFirst();       // 1) reutiliza uno libre
    if (objeto == null) {
        if (creados >= capacidad) {
            return null;                      // 2) tope alcanzado: no se crea otro
        }
        objeto = creador.get();               // 3) crea bajo demanda
        creados++;
    }
    enUso.add(objeto);                         // queda prestado a un solo cliente
    prestamos++;
    return objeto;
}

public synchronized void devolver(T objeto) {
    if (objeto == null || !enUso.remove(objeto)) {
        throw new IllegalArgumentException("Ese objeto no está prestado por este pool");
    }
    reiniciador.accept(objeto);                // la taza se lava
    disponibles.addLast(objeto);
    notifyAll();                               // despierta a quien esté esperando
}
```

## 3. Ciclo de vida de un recurso

```text
 (no existe) ──adquirir() sin libres y bajo el tope──▶ EN USO ──devolver()──▶ REINICIO (lavar) ──▶ DISPONIBLE
                                                        ▲                                            │
                                                        └──────────────── adquirir() ◀───────────────┘
```

| Etapa | Qué pasa | En el código |
|-------|----------|--------------|
| **Creación bajo demanda** | Solo se crea una taza si no hay libres **y** no se llegó a la capacidad (3) | `creador.get()` dentro de `tomarSiHay()` |
| **En uso** | Prestada a un único cliente; se registra por identidad | `enUso.add(objeto)` |
| **Devolución** | Se valida que estuviera prestada; si no, error | `enUso.remove(objeto)` en `devolver()` |
| **Reinicio** | Se lava: sin bebida y limpia (no se sirve en taza sucia) | `Taza::lavar` como reiniciador |
| **Disponible** | Espera en la reserva al siguiente cliente; se avisa a quien espera | `disponibles.addLast(objeto)` + `notifyAll()` |
| **Destrucción** | No ocurre durante el turno: las tazas viven lo que vive el escurridor | — |

En la demostración, la **Taza #1** se crea para el cappuccino, la mesa 4 la devuelve, se lava y se
**reutiliza** para el americano (`usos: 2`).

## 4. Política al alcanzar la capacidad: espera o rechazo

Cuando las 3 tazas están en uso, **nunca se crea una cuarta**. El cliente elige la política según el método:

| Método | Política | Qué sucede si no hay recursos | Uso típico |
|--------|----------|-------------------------------|------------|
| `intentarAdquirir()` | **Rechazo inmediato** | Devuelve `Optional.empty()` sin esperar | El cliente prefiere hacer otra cosa (ofrecer vaso para llevar) |
| `adquirir()` | **Rechazo con error** | Lanza `PoolAgotadoException("Pool agotado: los 3 objetos están en uso")` | Quedarse sin tazas es una situación excepcional |
| `adquirir(Duration plazo)` | **Espera acotada** | Espera (`wait`) a que alguien devuelva una taza; si nadie la devuelve dentro del plazo, lanza `PoolAgotadoException` | Hora pico: vale la pena esperar unos segundos |

Cada solicitud que no se atiende se cuenta en `obtenerRechazos()`. El plazo debe ser cero o positivo; un
plazo negativo es un error (`IllegalArgumentException`). La espera **siempre es acotada**: un cliente nunca
se queda bloqueado para siempre.

## 5. ¿Cuándo aporta valor Object Pool?

**Aporta valor cuando:**

- crear el objeto es **costoso** (conexiones a base de datos, hilos, búferes grandes, equipo físico);
- hay un **límite real** de recursos que no se debe rebasar (3 tazas, 10 conexiones);
- los objetos se usan muchas veces durante poco tiempo y se pueden **reiniciar** a un estado limpio;
- se quiere un rendimiento **predecible** en picos de demanda.

**No aporta valor (o perjudica) cuando:** los objetos son baratos de crear (el recolector de basura de Java
los maneja muy bien), no tienen estado que reiniciar, o el código cliente no garantiza devolverlos.

**Limitaciones:** si un cliente olvida devolver, el pool se agota (fuga); un objeto mal reiniciado arrastra
estado sucio al siguiente cliente; requiere sincronización y elegir bien la capacidad y la política.

## 6. Estructura de carpetas

```text
op-the-bear/
├── README.md                          ← este documento
├── pom.xml                            ← compilación opcional con Maven
├── lib/                               ← JUnit 4.13.2 y Hamcrest 1.3 (sin internet)
├── scripts/
│   ├── compilar.sh                    ← compila código y pruebas
│   ├── probar.sh                      ← ejecuta las pruebas JUnit
│   ├── ejecutar.sh                    ← ejecuta la demostración
│   ├── generar-diagramas.sh           ← exporta los UML a PNG/SVG
│   └── comun.sh                       ← rutas compartidas por los scripts
├── src/
│   ├── main/java/com/thebear/cafeteria/
│   │   ├── AplicacionCafeteria.java   ← punto de entrada de la demostración
│   │   ├── casosdeuso/
│   │   │   ├── CasoDeUso.java
│   │   │   └── CasoUsoHoraPico.java            ← CU-10 (cliente)
│   │   ├── pooldeobjetos/
│   │   │   ├── PoolObjetos.java                ← pool genérico (reserva)
│   │   │   ├── EscurridorTazas.java            ← pool concreto de tazas
│   │   │   ├── Taza.java                       ← recurso reutilizable
│   │   │   └── PoolAgotadoException.java       ← error al agotarse
│   │   └── util/Moneda.java
│   └── test/java/com/thebear/cafeteria/
│       ├── casosdeuso/CasosDeUsoTest.java
│       └── pooldeobjetos/
│           ├── CriteriosAceptacionPoolObjetosTest.java   ← criterios CA1 a CA4
│           └── TazaTest.java
├── docs/
│   ├── flujo_agentico.md              ← flujo de trabajo asistido y validación humana
│   ├── infografia_patron.png          ← infografía del patrón
│   ├── infografia/                    ← fotos, créditos y generador de la infografía
│   ├── patrones/04-pool-objetos.md    ← guía del patrón
│   └── uml/                           ← fuentes .puml y exportaciones PNG/SVG
└── flujo-agentico/
    ├── agentes/                       ← los 6 agentes del flujo
    ├── especificacion-casos-de-uso.md
    ├── orquestador.sh                 ← ejecuta las 7 compuertas de calidad
    └── reportes/reporte-ejecucion.md
```

## 7. Requisitos

- **JDK 17 o superior** (probado con OpenJDK 21). Comprobar con `java -version`.
- **Visual Studio Code** con la extensión *Extension Pack for Java* (Microsoft), o cualquier IDE Java.
- Opcional: **Maven 3.8+**. JUnit y Hamcrest ya vienen en `lib/`, así que los scripts no necesitan internet.
- Opcional, para regenerar diagramas: **PlantUML**, o Graphviz + Python 3.
- Opcional, para regenerar la infografía: Python 3 con Pillow y Google Chrome o Chromium.

## 8. Instrucciones para ejecutar

### En Visual Studio Code

1. **File → Open Folder…** y elegir esta carpeta (la que contiene `pom.xml`). Esperar a que abajo diga *Java: Ready*.
2. Abrir `src/main/java/com/thebear/cafeteria/AplicacionCafeteria.java` y presionar **Run** (o **F5**).

### Con los scripts (Linux, macOS o Git Bash en Windows)

```bash
./scripts/compilar.sh
./scripts/ejecutar.sh
```

### En Windows con PowerShell

```powershell
mkdir build\clases
javac -encoding UTF-8 -d build\clases (Get-ChildItem -Recurse src\main\java\*.java).FullName
java -cp build\clases com.thebear.cafeteria.AplicacionCafeteria
```

### Con Maven

```bash
mvn -q compile exec:java
```

### Resultado esperado

```text
==============================================
   CAFETERÍA THE BEAR · Patrón Object Pool
==============================================

▶ CU-10 Reutilizar tazas de cerámica en hora pico  [Object Pool]
----------------------------------------------
  Escurridor con capacidad máxima de 3 tazas
  Cappuccino servido en Taza #1 (usos: 1)
  Latte servido en Taza #2 (usos: 1)
  Flat white servido en Taza #3 (usos: 1)
  Cuarto cliente (rechazo inmediato): sin taza, el escurridor está vacío
  Quinto cliente (rechazo con error): Pool agotado: los 3 objetos están en uso
  Sexto cliente (espera hasta 2 s): Americano en Taza #1 (usos: 2) ← la mesa 4 la devolvió y se lavó
  Regresa 1 taza, se lava y vuelve al escurridor (disponibles: 1)
  Chai latte servido en Taza #2 (usos: 2) ← taza reutilizada
  Resumen: 5 bebidas servidas con 3 tazas compradas · 2 solicitudes rechazadas
```

## 9. Pruebas: comando y resultado

```bash
./scripts/compilar.sh && ./scripts/probar.sh     # o: mvn test   ·   en VS Code: 🧪 Testing → ▶ Run Tests
```

Resultado:

```text
=== Ejecutando pruebas JUnit ===
JUnit version 4.13.2
...................
Time: 0.53

OK (19 tests)
```

(El tiempo incluye las pruebas de espera acotada y la prueba concurrente de 400 préstamos.)

**Trazabilidad de los criterios de aceptación** (todas en
[`CriteriosAceptacionPoolObjetosTest`](src/test/java/com/thebear/cafeteria/pooldeobjetos/CriteriosAceptacionPoolObjetosTest.java), 15 pruebas):

| Criterio | Pruebas |
|----------|---------|
| **CA1** · Adquisición y devolución con capacidad máxima definida | `ca1_laCapacidadMaximaEstaDefinida`, `ca1_adquirirEntregaUnRecursoEnUso`, `ca1_devolverReiniciaYDejaDisponible` |
| **CA2** · No entregar dos veces el mismo recurso; qué pasa al llegar al tope | `ca2_nuncaEntregaElMismoRecursoDosVeces`, `ca2_noSePuedeDevolverDosVeces`, `ca2_rechazaRecursosAjenos`, `ca2_concurrenciaSinPrestamosDuplicados` (8 hilos, 400 préstamos), `ca2_politicaDeRechazoInmediato`, `ca2_politicaDeRechazoConError`, `ca2_politicaDeEsperaRecibeElRecursoDevuelto`, `ca2_politicaDeEsperaVenceElPlazo` |
| **CA3** · Adquisición, devolución y reutilización, límite y sin recursos disponibles | `ca3_reutilizaElMismoRecurso`, `ca3_creaBajoDemandaHastaElLimite`, `ca3_sinRecursosDisponiblesYRecuperacion` |
| **CA4** · README con ciclo de vida, política y cuándo aporta valor | `ca4_elReadmeExplicaCicloPoliticaYValor` (comprueba las secciones 3, 4 y 5 de este documento) |

Además: [`TazaTest`](src/test/java/com/thebear/cafeteria/pooldeobjetos/TazaTest.java) (2 pruebas del recurso) y
[`CasosDeUsoTest`](src/test/java/com/thebear/cafeteria/casosdeuso/CasosDeUsoTest.java) (2 pruebas del caso de uso completo).

El flujo completo (compilación, pruebas, Javadoc sin avisos, diagramas, documentación y demostración) se
comprueba con `./flujo-agentico/orquestador.sh`; su último resultado está en
[`flujo-agentico/reportes/reporte-ejecucion.md`](flujo-agentico/reportes/reporte-ejecucion.md).

## 10. UML, infografía y flujo agéntico

- **UML** ([`docs/uml/`](docs/uml/)): fuentes PlantUML (`.puml`) y exportaciones PNG/SVG.

  | Diagrama de clases (roles del patrón) | Diagrama de secuencia (CU-10) |
  |---|---|
  | ![Clases](docs/uml/diagrama-clases.png) | ![Secuencia](docs/uml/diagrama-secuencia.png) |

- **Infografía** ([`docs/infografia_patron.png`](docs/infografia_patron.png)): definición, funcionamiento,
  ciclo de vida y política al agotarse, cuándo usarlo, ventajas y limitaciones, con fotografías reales.
- **Flujo agéntico** ([`docs/flujo_agentico.md`](docs/flujo_agentico.md)): objetivo, entradas, pasos, agentes y
  herramientas, archivos generados y validación humana.
- **Guía del patrón**: [`docs/patrones/04-pool-objetos.md`](docs/patrones/04-pool-objetos.md).

---

<sub>Proyecto académico. "The Bear" es el nombre de la cafetería del proyecto personal; las fotografías
son reales, de licencia libre y se acreditan en `docs/infografia/fotos/CREDITOS.md`.</sub>
