# Object Pool (Pool de objetos)

> Patrón creacional (extendido) · Caso de uso: **CU-10 Reutilizar tazas de cerámica en hora pico** · Paquete: `com.thebear.cafeteria.pooldeobjetos`

![Latte servido en taza de cerámica](../infografia/fotos/po-taza.jpg)
*Latte servido en taza de cerámica. Foto: Chevanon Photography (Pexels License), ver [créditos](../infografia/fotos/CREDITOS.md).*

📊 **Infografía (imagen):** [`../infografia_patron.png`](../infografia_patron.png)

## 1. Definición conceptual

Mantiene un conjunto **limitado de objetos reutilizables** que son costosos de crear. Los clientes los **adquieren**, los usan y los **liberan**; el pool los **reinicia** y los guarda para el siguiente cliente, en lugar de crear y destruir objetos una y otra vez.

## 2. Problema en la Cafetería The Bear

En hora pico llegan más clientes que tazas. Comprar una taza por cliente es caro y no hay espacio en la barra; además, una taza no se puede volver a usar sin lavarla, y nadie debe "devolver" una taza que no salió del escurridor.

## 3. Solución aplicada

`PoolObjetos<T>` crea objetos **bajo demanda hasta una capacidad**, los presta con `adquirir()`, `intentarAdquirir()` o `adquirir(plazo)` y al `devolver()` aplica el reinicio (lavar). Al agotarse aplica una política definida: rechazo inmediato (`Optional.empty()`), rechazo con error (`PoolAgotadoException`) o espera acotada. `EscurridorTazas` lo especializa para `Taza`. Es seguro entre hilos y rechaza devoluciones ajenas o duplicadas.

## 4. Participantes

| Rol en el patrón | Clase(s) | Responsabilidad |
|---|---|---|
| Pool | `PoolObjetos<T>` | Presta, recibe, reinicia y limita los objetos. |
| Pool concreto | `EscurridorTazas` | Configura cómo crear y reiniciar tazas. |
| Objeto reutilizable | `Taza` | Recurso costoso con estado que se reinicia (`lavar()`). |
| Cliente | `CasoUsoHoraPico` | Adquiere y libera tazas. |

## 5. Diagrama de clases UML

![Diagrama UML de Object Pool](../uml/diagrama-clases.svg)

Fuente PlantUML: [`docs/uml/diagrama-clases.puml`](../uml/diagrama-clases.puml)

## 6. Fragmento clave del código

```java
public synchronized Optional<T> intentarAdquirir() {   // rechazo inmediato
    T objeto = tomarSiHay();          // libre, o nuevo si no se llegó a la capacidad
    if (objeto == null) {
        rechazos++;
    }
    return Optional.ofNullable(objeto);
}

public synchronized void devolver(T objeto) {
    if (objeto == null || !enUso.remove(objeto)) {
        throw new IllegalArgumentException("Ese objeto no está prestado por este pool");
    }
    reiniciador.accept(objeto);       // se lava la taza
    disponibles.addLast(objeto);
    notifyAll();                      // despierta a quien espera en adquirir(plazo)
}
```

## 7. Ventajas

- Evita el costo de crear y destruir objetos caros (conexiones, hilos, búferes, tazas).
- Limita el consumo de recursos con una capacidad máxima.
- Desempeño predecible en momentos de alta demanda.

## 8. Desventajas

- Si un cliente olvida devolver, el pool se agota ("fuga").
- Un objeto mal reiniciado arrastra estado sucio al siguiente cliente.
- Requiere sincronización; para objetos baratos no vale la pena.

## 9. ¿Cuándo usarlo?

Con recursos costosos y limitados: conexiones a base de datos (HikariCP), hilos (`ExecutorService`), sockets, búferes grandes, objetos de juego.

## 10. Cómo comprobarlo

```bash
./scripts/compilar.sh && ./scripts/ejecutar.sh
```

Pruebas: [`src/test/java/com/thebear/cafeteria/pooldeobjetos/CriteriosAceptacionPoolObjetosTest.java`](../../src/test/java/com/thebear/cafeteria/pooldeobjetos/CriteriosAceptacionPoolObjetosTest.java)

## 11. Infografía

![Infografía de Object Pool](../infografia_patron.png)

---
[← Volver al README](../../README.md)
