# Simulador concurrente de gasolinera

Proyecto final · Corte 03 · Programación concurrente (UPChiapas).
Simulador en **Java 25 + FXGL 25.0.1** con hilos, **semáforos** y **monitores**, arquitectura **MVVM** y patrón **Observer**.

## Ambiente simulado

Una gasolinera donde cada actor es un hilo propio:

| Actor | Hilos | Qué hace |
|---|---|---|
| **Cliente** | N | Llega, busca lugar en la sala de espera (si está llena, se va), espera a ser atendido y no sale hasta pagar. |
| **Despachador** | 1–8 | Duerme si no hay clientes, toma uno, ocupa una bomba, carga el combustible y deja el ticket en la barra. |
| **Cajero** | 1–4 | Toma tickets de la barra, cobra y avisa al cliente que ya puede irse. |

| Recurso compartido | Capacidad | Mecanismo | Problema clásico |
|---|---|---|---|
| Bombas de gasolina | 1–6 | `Semaphore` contador (justo) | N unidades idénticas de un recurso |
| Sala de espera | 1–20 | Monitor (`ReentrantLock` + `Condition`) | Barbero dormilón |
| Barra de tickets | 1–10 | Monitor (`ReentrantLock` + `noLlena` / `noVacia`) | Productor-consumidor |
| Pago del cliente | — | Monitor intrínseco (`synchronized` + `wait/notifyAll`) | Espera de un evento |
| Estadísticas | — | `synchronized` | Exclusión mutua de contadores |

Más detalle (diagramas de estados, mapa de sincronización, cómo se evitan carreras, interbloqueos e inanición): [`docs/INFORME.md`](docs/INFORME.md).

## Requisitos

- **JDK 25** (funciona desde JDK 21; en `pom.xml` se cambia `maven.compiler.release`).
- **Maven 3.9+** (IntelliJ ya lo trae integrado).
- Conexión a internet la primera vez (descarga FXGL y JavaFX).

## Compilar, probar y ejecutar

```bash
mvn test            # compila y corre las pruebas JUnit 5 (no abre ventana)
mvn javafx:run      # ejecuta el simulador
```

### En IntelliJ IDEA

1. `File > Open` y elegir la carpeta del proyecto (detecta el `pom.xml` solo).
2. `File > Project Structure > Project`: SDK = **25** (Language level 25).
3. Esperar a que Maven descargue las dependencias.
4. Ejecutar la clase `com.corzo.gasolinera.app.Main` (botón verde) — o `mvn javafx:run`.
5. Para las pruebas: clic derecho en `src/test/java` > *Run 'All Tests'*.

> `Main` no extiende `Application` a propósito: así se ejecuta desde IntelliJ sin configurar el module-path de JavaFX.

## Parámetros configurables (pantalla inicial)

| Parámetro | Rango |
|---|---|
| Clientes | 1 – 200 |
| Despachadores | 1 – 8 |
| Cajeros | 1 – 4 |
| Bombas | 1 – 6 |
| Capacidad de la sala de espera | 1 – 20 |
| Capacidad de la barra de tickets | 1 – 10 |
| Tiempo entre llegadas (ms) | 10 – 60 000 |
| Tiempo de carga (ms) | 10 – 60 000 |
| Tiempo de cobro (ms) | 10 – 60 000 |
| Semilla (0 = aleatoria) | misma semilla = mismas llegadas y litros |

Los valores se validan antes de iniciar; si alguno es inválido se muestran todos los errores y no arranca.

## Controles

- **Iniciar**: crea y arranca un hilo por actor.
- **Pausar / Reanudar**: cooperativa (`wait()` en un punto seguro); no usa `Thread.suspend()`. El reloj simulado también se congela.
- **Velocidad** 0.5x · 1x · 2x · 4x, cambiable en vivo.
- **Detener**: interrumpe y espera (`join`) a todos los hilos; al cerrar la ventana también se detienen.
- Al terminar se muestra el resumen: atendidos, cobrados, abandonos, espera promedio por bomba y por cobro, litros, ingresos, fila/barra máximas y % de uso de cada bomba.

## Interfaz

Vista aérea de una gasolinera dibujada con formas vectoriales de JavaFX (sin imágenes externas):

- **Autos** (clientes) con color propio y número; un punto indica su estado. Entran por la carretera, esperan en la sala (fila de autos), pasan a la zona de maniobra, cargan en la bahía de su bomba, esperan y pagan en las ventanillas de la tienda y salen. Si la sala está llena, el auto se va con el aviso "sala llena".
- **Bombas** bajo una marquesina: pantalla LIBRE/USO, luz verde/roja y manguera conectada al auto mientras carga.
- **Despachadores** (uniforme rojo) con etiqueta de estado; duermen en el cuarto de descanso y despiertan cuando llega un cliente.
- **Barra de tickets**: bandeja con una ranura por lugar; se llena de tickets en tiempo real.
- **Cajeros** (uniforme azul) en sus ventanillas de cobro.
- Encabezado con indicadores (sala, bombas, tickets, atendidos, cobrados, se fueron, tiempo), controles con iconos, bitácora a color y resumen final con tarjetas y barras de uso por bomba.

Capturas de referencia en `docs/capturas/`.

## Estructura

```
src/main/java/com/corzo/gasolinera/
├── app/        Main (arranque)
├── model/      Actores (hilos), recursos, monitores, semáforo, eventos. Sin JavaFX ni FXGL.
├── viewmodel/  SimuladorViewModel: observador del modelo + propiedades y comandos. Sin FXGL.
└── view/       FXGL: SimuladorApp, EscenaSimulador (entidades animadas), Escenario y Dibujos
                (dibujos), ActorGrafico, BombaGrafica, TicketsGrafico, Geometria (posiciones),
                ConstructorUI y PanelesUI (paneles). Sin lógica de simulación.
src/main/resources/.../view/estilo.css   Hoja de estilos de los paneles.
src/test/java/  JUnit 5: recursos, sincronización, simulación completa, ViewModel, geometría y reglas de arquitectura.
docs/INFORME.md Informe del producto.
```

Dependencias: `View → ViewModel → Model`. El modelo notifica con `SimulacionListener` (Observer); el ViewModel reenvía cada evento a `Platform::runLater` antes de tocar cualquier propiedad.

## Pruebas

`mvn test` ejecuta, sin interfaz gráfica:

- `BombasTest`: nunca hay más usuarios que bombas ni dos clientes con la misma bomba; liberar correcto.
- `BarraDeTicketsTest`: FIFO, espera cuando está llena/vacía, sin pérdidas ni duplicados con varios productores y consumidores, interrupción.
- `SalaDeEsperaTest`: rechazo si está llena, el despachador duerme y despierta, un cliente = un despachador.
- `ControlSimulacionTest`: pausa, reanudación, reloj y velocidad.
- `SimulacionTest`: simulación completa, capacidades nunca excedidas, pausa/reanudar/detener, sin hilos vivos y 5 configuraciones extremas sin interbloqueo.
- `SimuladorViewModelTest`: comandos, validación, contadores y resumen con ejecutor inyectado (sin JavaFX en marcha).
- `GeometriaTest`: todo el escenario queda dentro de la pantalla, sin lugares repetidos, con 1 a 6 bombas y capacidades de 1 a 20.
- `ArquitecturaTest`: el modelo no importa JavaFX/FXGL y el ViewModel no importa FXGL ni `javafx.scene`.
