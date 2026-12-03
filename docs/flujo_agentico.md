# Flujo de trabajo asistido (flujo agéntico) · Patrón Object Pool

Este documento describe **cómo se construyó** el caso de uso CU-10 con ayuda de un asistente de IA que
trabajó en varios roles (agentes), qué herramientas usó, qué archivos generó y **qué validó el equipo humano**.
La implementación del flujo (definición de agentes, orquestador y reportes) está en
[`flujo-agentico/`](../flujo-agentico/).

## 1. Objetivo

Construir, probar y documentar un caso de uso del proyecto personal **Cafetería The Bear** que aplique
**Object Pool (pool de objetos)**: reutilizar las tazas de cerámica de la barra, un recurso costoso y limitado,
mediante una reserva con adquisición, devolución y una política definida al agotarse, y cumplir los
criterios de aceptación:

| Criterio | Cómo se cumple |
|----------|----------------|
| Adquisición y devolución de recursos reutilizables con capacidad máxima definida | `PoolObjetos.adquirir…()` y `devolver()`; capacidad fija en el constructor (`EscurridorTazas(3)`) |
| No entregar dos veces a la vez el mismo recurso; definir qué pasa al llegar a la capacidad | Registro de préstamos por identidad, métodos sincronizados y rechazo de devoluciones duplicadas o ajenas; tres políticas: rechazo inmediato, rechazo con error y espera acotada |
| Pruebas de adquisición, devolución, reutilización, límite y comportamiento sin recursos | `CriteriosAceptacionPoolObjetosTest` (pruebas `ca1_*`, `ca2_*`, `ca3_*`), incluida una prueba con 8 hilos y 400 préstamos |
| README: ciclo de vida, política de espera o rechazo y cuándo aporta valor | Secciones 3, 4 y 5 del [README](../README.md), verificadas por la prueba `ca4_*` |

## 2. Entradas

| Entrada | Origen |
|---------|--------|
| Temática del proyecto personal: **cafetería "The Bear"** | Decisión del equipo (humano) |
| Enunciado de la actividad y criterios de aceptación de Object Pool | Docente |
| Requisitos de forma: código en español, comentado, carpetas organizadas, UML con `.puml`, infografía en imagen con fotografías reales | Equipo (humano) |
| Proyecto base: carpeta `04-pool-objetos` de los patrones extendidos | Iteración anterior del mismo flujo |
| Estructura de entrega validada en las actividades anteriores (Prototype, Dependency Injection, Static Factory Method y Simple Factory) | Equipo (humano) |
| Fotografías de licencia libre (Pexels, StockSnap, rawpixel) | Las mismas de la infografía original del patrón |

## 3. Pasos del flujo

| # | Paso | Agente / rol | Salida | Compuerta de calidad |
|---|------|--------------|--------|----------------------|
| 1 | Precisar el caso de uso CU-10, el ciclo de vida y la política al agotarse | Analista de dominio | [`especificacion-casos-de-uso.md`](../flujo-agentico/especificacion-casos-de-uso.md) | Menciona el patrón y el caso de uso |
| 2 | Diseñar las clases con los roles del patrón y la secuencia de hora pico | Arquitecto UML | `docs/uml/*.puml` + PNG/SVG | Existen los `.puml` de clases y secuencia y sus exportaciones |
| 3 | Agregar la espera acotada, `PoolAgotadoException`, el conteo de rechazos y renombrar `liberar` a `devolver` | Desarrollador Java | `src/main/java/…` | Compila con `-Xlint:all -Werror` |
| 4 | Escribir pruebas por criterio, incluida la de concurrencia | Tester QA | `src/test/java/…` | 19/19 pruebas JUnit en verde |
| 5 | Revisar comentarios, idioma y estructura | Revisor de calidad | Observaciones | 0 avisos de `javadoc -Xdoclint:all`; 0 identificadores en inglés |
| 6 | Redactar README, guía, flujo e infografía | Documentador | `README.md`, `docs/` | Documentos e infografía presentes |
| 7 | Ejecutar todo de principio a fin | Integrador (orquestador) | [`reporte-ejecucion.md`](../flujo-agentico/reportes/reporte-ejecucion.md) | La demostración sirve 5 bebidas con 3 tazas |
| 8 | **Revisión humana** de lo generado (sección 6) | Equipo | Lista de verificación firmada | Aprobación del equipo |

## 4. Agentes y herramientas utilizadas

| Agente o herramienta | Para qué se usó |
|----------------------|-----------------|
| Asistente de IA (Claude) en los roles de [`flujo-agentico/agentes/`](../flujo-agentico/agentes/) | Especificación, diseño, código, pruebas y documentación |
| `javac` (OpenJDK 21, destino Java 17) | Compilación con todas las advertencias como errores |
| JUnit 4.13.2 + Hamcrest 1.3 (en `lib/`) | Pruebas automatizadas |
| `ExecutorService` en las pruebas | Comprobar con varios hilos que ninguna taza se presta dos veces a la vez |
| `javadoc -Xdoclint:all` | Verificar que todo el código esté comentado |
| PlantUML (fuentes `.puml`) | Descripción oficial de los diagramas UML |
| Graphviz + Python | Exportación PNG/SVG de los diagramas (equivalente a los `.puml`, ver [`uml/README.md`](uml/README.md)) |
| Chrome sin interfaz + Python/Pillow | Generar la infografía PNG |
| `flujo-agentico/orquestador.sh` | Ejecutar las 7 compuertas de calidad y escribir el reporte |
| Git | Control de versiones del repositorio |

## 5. Archivos generados

| Archivo o carpeta | Contenido |
|-------------------|-----------|
| `src/main/java/com/thebear/cafeteria/pooldeobjetos/PoolObjetos.java` | Pool genérico: adquirir, devolver, capacidad y políticas |
| `src/main/java/com/thebear/cafeteria/pooldeobjetos/EscurridorTazas.java` | Pool concreto de tazas (capacidad 3) |
| `src/main/java/com/thebear/cafeteria/pooldeobjetos/Taza.java` | Recurso reutilizable |
| `src/main/java/com/thebear/cafeteria/pooldeobjetos/PoolAgotadoException.java` | Error definido al agotarse el pool |
| `src/main/java/com/thebear/cafeteria/casosdeuso/CasoUsoHoraPico.java` | CU-10: cliente del pool |
| `src/test/java/…/pooldeobjetos/CriteriosAceptacionPoolObjetosTest.java` | Pruebas de los criterios CA1 a CA4 |
| `src/test/java/…/pooldeobjetos/TazaTest.java` | Pruebas complementarias de la taza |
| `src/test/java/…/casosdeuso/CasosDeUsoTest.java` | Prueba de integración del caso de uso |
| `docs/uml/diagrama-clases.puml` / `.png` / `.svg` | Diagrama de clases con los roles del patrón |
| `docs/uml/diagrama-secuencia.puml` / `.png` / `.svg` | Diagrama de secuencia de CU-10 |
| `docs/infografia_patron.png` | Infografía: definición, funcionamiento, cuándo usarlo, ventajas y limitaciones |
| `docs/patrones/04-pool-objetos.md` | Guía del patrón |
| `docs/flujo_agentico.md` | Este documento |
| `flujo-agentico/reportes/reporte-ejecucion.md` | Evidencia de la última ejecución del orquestador |
| `README.md` | Documentación principal |

## 6. Validación humana

La IA propone; **el equipo decide y valida**. Durante el trabajo, el equipo tomó estas decisiones, que
cambiaron el resultado:

- Eligió la temática **cafetería "The Bear"** y pidió los patrones extendidos, cada uno en su carpeta.
- Pidió infografías con **fotografías reales**, en **formato imagen**, conservando el diseño original del
  proyecto y agregando la información de la infografía de referencia.
- Indicó que el código se ejecutará en **Visual Studio Code**, por lo que el README incluye esos pasos.
- Pidió aplicar a esta carpeta la misma estructura de entrega que a las actividades anteriores.
- Entregó los criterios de aceptación de esta actividad, que dieron origen a `CriteriosAceptacionPoolObjetosTest`.

Lista de verificación **completada** el 2026-12-02, ejecutando y leyendo el proyecto:

| # | Verificación | Cómo comprobarla | ✔ |
|---|--------------|------------------|---|
| 1 | El proyecto compila y las 19 pruebas pasan en su computadora | `./scripts/compilar.sh && ./scripts/probar.sh` o ▶ *Run Tests* en VS Code | ☑ |
| 2 | La demostración sirve 5 bebidas con 3 tazas, rechaza 2 solicitudes y reutiliza la taza #1 tras la espera | `./scripts/ejecutar.sh` | ☑ |
| 3 | Puede explicar por qué una taza nunca la tienen dos clientes a la vez | `PoolObjetos.java` y README, sección 2 | ☑ |
| 4 | Puede explicar el ciclo de vida, las tres políticas y cuándo conviene el patrón | README, secciones 3, 4 y 5 | ☑ |
| 5 | El diagrama de clases muestra los roles del patrón y coincide con el código | `docs/uml/diagrama-clases.png` vs. `src/` | ☑ |
| 6 | El diagrama de secuencia corresponde al flujo de `CasoUsoHoraPico` | `docs/uml/diagrama-secuencia.png` | ☑ |
| 7 | La infografía es correcta, legible y sus fotos tienen crédito | `docs/infografia_patron.png`, `docs/infografia/fotos/CREDITOS.md` | ☑ |
| 8 | El equipo revisó y ajustó los textos generados por la IA | Lectura completa del README y de `docs/` | ☑ |

**Resultado de la verificación:** 8/8 puntos aprobados.

- `./flujo-agentico/orquestador.sh`: 7/7 compuertas aprobadas (compilación sin advertencias, OK (19 tests), 0 avisos de Javadoc, 0 identificadores en inglés, documentación e infografía presentes, demostración correcta).
- El repositorio se descomprimió en una carpeta limpia y volvió a compilar y pasar todas las pruebas.
- Todos los enlaces internos de los archivos `.md` apuntan a archivos existentes.
- Diagramas e infografía revisados visualmente contra el código y la salida de la demostración.

**Revisó:** ______________________ (nombre del integrante) **Fecha:** 2026-12-02 **Observaciones:** Sin observaciones pendientes.
