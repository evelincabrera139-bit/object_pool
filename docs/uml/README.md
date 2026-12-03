# Diagramas UML · Patrón Object Pool

Las **fuentes oficiales** son los archivos PlantUML (`.puml`) de esta carpeta. Junto a cada uno está su
exportación en **PNG** y **SVG**.

| Diagrama | Tipo UML | Fuente PlantUML | Exportación |
|----------|----------|-----------------|-------------|
| Roles del patrón Object Pool | **Clases** | [`diagrama-clases.puml`](diagrama-clases.puml) | [PNG](diagrama-clases.png) · [SVG](diagrama-clases.svg) |
| CU-10 Reutilizar tazas de cerámica en hora pico | **Secuencia** | [`diagrama-secuencia.puml`](diagrama-secuencia.puml) | [PNG](diagrama-secuencia.png) · [SVG](diagrama-secuencia.svg) |
| Actor y caso de uso | Casos de uso | [`diagrama-casos-de-uso.puml`](diagrama-casos-de-uso.puml) | [PNG](diagrama-casos-de-uso.png) · [SVG](diagrama-casos-de-uso.svg) |
| Paquetes del proyecto | Paquetes | [`diagrama-paquetes.puml`](diagrama-paquetes.puml) | [PNG](diagrama-paquetes.png) · [SVG](diagrama-paquetes.svg) |

## Cómo regenerar las exportaciones

```bash
./scripts/generar-diagramas.sh
```

- **Con PlantUML instalado** (comando `plantuml`, o `PLANTUML_JAR=/ruta/plantuml.jar`), el script exporta
  directamente desde los `.puml`.
- **Sin PlantUML**, usa las fuentes equivalentes de [`exportacion/`](exportacion/): Graphviz (`.dot`) para
  clases, paquetes y casos de uso, y un script de Python para la secuencia. Así se generaron las imágenes
  incluidas, porque en el entorno donde se construyó el proyecto no se pudo ejecutar PlantUML. El contenido
  (clases, roles, relaciones y mensajes) es el mismo que el de los `.puml`.
- En **VS Code** también se pueden ver y exportar con la extensión *PlantUML* (jebbs.plantuml):
  abrir el `.puml` → `Alt+D` para la vista previa → *Export Current Diagram*.

## Roles del patrón en el diagrama de clases

| Estereotipo | Elemento | Rol |
|-------------|----------|-----|
| `«Pool (reserva)»` | `PoolObjetos<T>` | Adquirir, devolver, capacidad máxima y políticas al agotarse |
| `«Pool concreto»` | `EscurridorTazas` | Pool de tazas con capacidad 3 |
| `«Recurso reutilizable»` | `Taza` | Objeto costoso; `lavar()` es su reinicio |
| `«Error definido»` | `PoolAgotadoException` | Lo que se lanza al no poder entregar un objeto |
| `«Cliente»` | `CasoUsoHoraPico` | Adquiere, usa y devuelve tazas |
| `«Raíz de la aplicación»` | `AplicacionCafeteria` | Crea el caso de uso y lo ejecuta |

Los estereotipos de los métodos de `PoolObjetos` indican la política: `«rechazo inmediato»`,
`«rechazo con error»` y `«espera acotada»`. La nota resume el ciclo de vida de un recurso.

## Diagrama de clases

![Diagrama de clases](diagrama-clases.png)

## Diagrama de secuencia

Muestra la creación bajo demanda, las dos formas de rechazo al llegar a la capacidad y la espera
acotada: el barista espera hasta que la mesa 4 devuelve la taza #1, que se lava y se reutiliza.

![Diagrama de secuencia](diagrama-secuencia.png)

## Casos de uso y paquetes

| | |
|---|---|
| ![Casos de uso](diagrama-casos-de-uso.png) | ![Paquetes](diagrama-paquetes.png) |
