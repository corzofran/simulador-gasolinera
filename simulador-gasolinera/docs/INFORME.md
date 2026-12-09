# Informe del producto — Simulador concurrente de gasolinera

**Autor:** Francisco Rafael Corzo Pérez · Matrícula 233296
**Asignatura:** Programación concurrente · Proyecto final, Corte 03 · UPChiapas
**Tecnología:** Java 25 · FXGL 25.0.1 · JavaFX · JUnit 5 · Maven

---

## 1. Descripción del ambiente y actores

Se simula una gasolinera. Los clientes llegan en autos, esperan en una sala de capacidad limitada, son atendidos por despachadores que usan bombas (limitadas) y finalmente pagan con cajeros que reciben los tickets por una barra de capacidad limitada. Cada actor se ejecuta en su **propio hilo de plataforma**; existen varias instancias de cada tipo.

### 1.1 Ciclo de vida y diagramas de estados

**Cliente**

```mermaid
stateDiagram-v2
    [*] --> EN_FILA: llega
    EN_FILA --> SE_FUE: sala llena
    EN_FILA --> ESPERANDO_BOMBA: lo toma un despachador
    ESPERANDO_BOMBA --> CARGANDO: obtiene bomba (semáforo)
    CARGANDO --> ESPERANDO_COBRO: termina, deja libre la bomba
    ESPERANDO_COBRO --> PAGANDO: un cajero toma su ticket
    PAGANDO --> FINALIZADO: cobro terminado
    SE_FUE --> [*]
    FINALIZADO --> [*]
```

**Despachador**

```mermaid
stateDiagram-v2
    [*] --> LIBRE
    LIBRE --> DORMIDO: sala vacía
    DORMIDO --> ESPERANDO_BOMBA: llega un cliente
    LIBRE --> ESPERANDO_BOMBA: hay cliente en la sala
    ESPERANDO_BOMBA --> ATENDIENDO: obtiene bomba
    ATENDIENDO --> BARRA_LLENA: barra de tickets llena
    ATENDIENDO --> LIBRE: deja el ticket
    BARRA_LLENA --> LIBRE: hay espacio y deja el ticket
```

**Cajero**

```mermaid
stateDiagram-v2
    [*] --> LIBRE
    LIBRE --> ESPERANDO_TICKET: barra vacía
    ESPERANDO_TICKET --> COBRANDO: llega un ticket
    LIBRE --> COBRANDO: hay ticket
    COBRANDO --> LIBRE: cobro terminado
```

---

## 2. Recursos compartidos y problemas clásicos

| Recurso | Capacidad | Actores que acceden | Problema clásico | Dónde ocurre |
|---|---|---|---|---|
| Bombas | 1–6 | Despachadores | Recurso con N unidades idénticas | Varios despachadores compiten por pocas bombas |
| Sala de espera | 1–20 | Clientes, Despachadores | **Barbero dormilón** | El despachador duerme sin clientes y despierta al llegar uno; si la sala está llena el cliente se va |
| Barra de tickets | 1–10 | Despachadores, Cajeros | **Productor-consumidor** | Los despachadores producen tickets y los cajeros los consumen |
| Pago | — | Cliente, Cajero | Espera de un evento | El cliente espera hasta que el cajero termina de cobrar |
| Estadísticas | — | Todos | Exclusión mutua | Contadores actualizados por todos los hilos |

**Criterios de verificación del productor-consumidor** (probados en `BarraDeTicketsTest`): (1) nunca hay más tickets que la capacidad; (2) ningún cajero toma un ticket inexistente; (3) ningún ticket se pierde ni se cobra dos veces.

---

## 3. Mapa de sincronización

| Recurso | Mecanismo | Clase | Actores | Problema que resuelve |
|---|---|---|---|---|
| Bombas | **Semáforo** contador (`Semaphore`, N permisos, justo) | `Bombas` | Despachadores | Limitar cuántos cargan a la vez y asignar una bomba concreta |
| Sala de espera | **Monitor** `ReentrantLock` + `Condition hayClientes` | `SalaDeEspera` | Clientes, Despachadores | Barbero dormilón (dormir/despertar, capacidad) |
| Barra de tickets | **Monitor** `ReentrantLock` + `noLlena` / `noVacia` | `BarraDeTickets` | Despachadores, Cajeros | Productor-consumidor con buffer acotado |
| Pago del cliente | **Monitor** `synchronized` + `wait/notifyAll` | `Cliente` | Cliente, Cajero | Bloquear al cliente hasta que le cobran |
| Estadísticas | **Monitor** `synchronized` + `wait/notifyAll` | `Estadisticas` | Todos, Coordinador | Contadores atómicos y espera de fin de todos los clientes |
| Pausa | **Monitor** `synchronized` + `wait/notifyAll` | `ControlSimulacion` | Todos | Pausa cooperativa en puntos seguros |

El semáforo y los monitores resuelven problemas **distintos**: el semáforo cuenta unidades idénticas (bombas); los monitores esperan a que cambie un estado (sala/barra vacía o llena, pago hecho).

### 3.1 Semáforo — `Bombas`

```java
this.permisos = new Semaphore(cantidad, true); // justo (FIFO): evita inanición

public int ocupar() throws InterruptedException {
    permisos.acquire();                       // espera si todas las bombas están en uso
    synchronized (cerrojo) {                  // elige cuál bomba concreta
        for (int i = 0; i < ocupada.length; i++) {
            if (!ocupada[i]) { ocupada[i] = true; ocupadas++; return i; }
        }
    }
    ...
}

public void liberar(int indice) {
    synchronized (cerrojo) { ocupada[indice] = false; ocupadas--; }
    permisos.release();
}
```

Uso en `Despachador` (la liberación siempre en `finally`):

```java
int bomba = bombas.ocupar();
try {
    entorno.control().dormir(cliente.tiempoServicioMs());   // cargar combustible
} finally {
    bombas.liberar(bomba);
}
```

**Justificación:** el número de permisos es igual al de bombas; permisos y arreglo `ocupada` siempre coinciden. Es el caso típico de semáforo contador (N unidades idénticas).

### 3.2 Monitor — `BarraDeTickets` (productor-consumidor)

```java
private final ReentrantLock cerrojo = new ReentrantLock(true);
private final Condition noLlena = cerrojo.newCondition();
private final Condition noVacia = cerrojo.newCondition();

public void depositar(T ticket) throws InterruptedException {
    cerrojo.lockInterruptibly();
    try {
        while (buffer.size() == capacidad) { noLlena.await(); }   // while, nunca if
        buffer.addLast(ticket);
        noVacia.signal();
    } finally { cerrojo.unlock(); }
}

public T tomar() throws InterruptedException {
    cerrojo.lockInterruptibly();
    try {
        while (buffer.isEmpty()) { noVacia.await(); }
        T ticket = buffer.removeFirst();
        noLlena.signal();
        return ticket;
    } finally { cerrojo.unlock(); }
}
```

**Justificación:** el monitor encapsula la cola (privada); las esperas están en un `while` (protege de despertares espurios y de otro hilo que gane la condición); hay dos condiciones para despertar solo al tipo de hilo correcto.

### 3.3 Monitor — `SalaDeEspera` (barbero dormilón)

```java
public boolean intentarEntrar(T cliente) {            // el cliente NO espera: si está llena, se va
    cerrojo.lock();
    try {
        if (fila.size() >= capacidad) return false;
        fila.addLast(cliente);
        hayClientes.signal();                         // despierta a un despachador dormido
        return true;
    } finally { cerrojo.unlock(); }
}

public T tomarEsperando() throws InterruptedException {   // el despachador duerme si no hay clientes
    cerrojo.lockInterruptibly();
    try {
        while (fila.isEmpty()) { hayClientes.await(); }
        return fila.pollFirst();
    } finally { cerrojo.unlock(); }
}
```

---

## 4. Arquitectura

### 4.1 Diagrama de clases por capa

```mermaid
classDiagram
    direction LR
    namespace view {
        class SimuladorApp
        class EscenaSimulador
        class PanelesUI
    }
    namespace viewmodel {
        class SimuladorViewModel
        class ActorVista
        class BombaVista
    }
    namespace model {
        class Simulacion
        class Entorno
        class ControlSimulacion
        class Cliente
        class Despachador
        class Cajero
        class Bombas
        class SalaDeEspera
        class BarraDeTickets
        class Estadisticas
        class SimulacionListener {
            <<interface>>
        }
        class EventoSimulacion
    }
    SimuladorApp --> SimuladorViewModel
    EscenaSimulador --> SimuladorViewModel
    PanelesUI --> SimuladorViewModel
    SimuladorViewModel --> Simulacion : comandos
    SimuladorViewModel ..|> SimulacionListener : Observer
    SimuladorViewModel --> ActorVista
    SimuladorViewModel --> BombaVista
    Simulacion --> Entorno
    Entorno --> ControlSimulacion
    Entorno --> Bombas
    Entorno --> SalaDeEspera
    Entorno --> BarraDeTickets
    Entorno --> Estadisticas
    Entorno --> SimulacionListener : notifica
    Entorno ..> EventoSimulacion
    Cliente ..> Entorno
    Despachador ..> Entorno
    Cajero ..> Entorno
```

Las dependencias apuntan siempre hacia el modelo: **View → ViewModel → Model**. `ArquitecturaTest` lo verifica revisando los imports.

### 4.2 Diagrama de secuencia de un evento (hilo del actor → vista)

```mermaid
sequenceDiagram
    participant D as Hilo Despachador
    participant E as Entorno (modelo)
    participant VM as SimuladorViewModel
    participant FX as Hilo JavaFX
    participant V as Vista FXGL
    D->>E: publicar(BOMBA_OCUPADA, CLIENTE 7, CARGANDO, bomba 1)
    Note over E: foto de recursos + notificación<br/>dentro del mismo synchronized
    E->>VM: onEvento(evento inmutable)
    VM->>FX: Platform.runLater(aplicar)
    FX->>VM: aplicar(evento): actualiza propiedades
    VM-->>V: binding / listener de propiedades
    V->>V: mueve la entidad del cliente a la bomba 1
```

El evento es un `record` **inmutable** con una copia del estado de los recursos; los hilos de los actores nunca tocan la interfaz.

---

## 5. Correctitud concurrente

### 5.1 Condiciones de carrera
- Todo estado compartido es **privado** y solo se accede dentro de su monitor o semáforo.
- `Bombas` protege el arreglo `ocupada` con `synchronized`; el semáforo garantiza que siempre hay una bomba libre al salir de `acquire()`.
- Los eventos son inmutables (`record` con `List.copyOf`).
- `Entorno.publicar` hace la foto de los recursos y la notificación en un mismo bloque `synchronized`: los observadores reciben los eventos en el orden en que se tomaron las fotos y la vista nunca retrocede a un estado viejo.
- El ViewModel solo modifica sus propiedades en el hilo de JavaFX (`Platform::runLater`).

### 5.2 Interbloqueos (condiciones de Coffman)
- **Sin espera circular:** el despachador libera la bomba **antes** de depositar el ticket. Una barra llena nunca mantiene bombas ocupadas, así que no existe la cadena "despachador espera barra → cajeros esperan cliente → …".
- **Sin retener y esperar con cerrojos anidados:** ningún hilo llama a `publicar` mientras tiene el cerrojo de otro recurso. El único orden posible es "notificación → recurso", que no forma ciclos.
- Los cajeros siempre pueden avanzar: cobrar no requiere ningún otro recurso. Por tanto la barra siempre se vacía.
- Verificado con 5 configuraciones extremas (1 sala de un lugar, barra de 1, 8 despachadores con 1 cajero, etc.) en `variasConfiguracionesTerminanSinInterbloqueo`.

### 5.3 Inanición
- Semáforo y `ReentrantLock` creados en modo **justo** (`true`): se atiende en orden de llegada.
- La sala de espera es una cola FIFO.
- Los clientes que no caben se van (no se acumulan indefinidamente).

### 5.4 Terminación ordenada
- **Detener**: `interrupt()` a todos los hilos + `join` con tiempo máximo; todas las esperas (`await`, `wait`, `sleep`, `acquire`) responden a la interrupción.
- **Fin natural**: un hilo coordinador espera (monitor) a que todos los clientes terminen e interrumpe a despachadores y cajeros.
- **Cerrar la ventana**: `WINDOW_HIDDEN` y un shutdown hook llaman a `cerrar()`. Los hilos son *daemon* como segunda red de seguridad.
- Pausa cooperativa en `ControlSimulacion.puntoSeguro()` (`wait()` en un `while`); no se usa `Thread.suspend()` ni `resume()`.

---

## 6. Evidencias: dos configuraciones

Ejecución sin interfaz a velocidad 50x, semilla 42 (los tiempos son simulados; pueden variar levemente entre corridas por la planificación de los hilos).

| Parámetro | Config. A (equilibrada) | Config. B (saturada) |
|---|---|---|
| Clientes | 30 | 30 |
| Despachadores / Cajeros | 3 / 2 | 2 / 1 |
| Bombas | 3 | 2 |
| Sala de espera / Barra | 6 / 4 | 3 / 2 |
| Entre llegadas / Carga / Cobro (ms) | 1200 / 4000 / 1500 | 600 / 4000 / 2500 |

| Métrica | Config. A | Config. B |
|---|---|---|
| Duración simulada | 44.4 s | 36.3 s |
| Clientes atendidos / cobrados | 30 / 30 | 13 / 13 |
| Clientes que se fueron | 0 | **17** |
| Espera promedio por bomba | 2.5 s | 4.2 s |
| Espera promedio de cobro | 0.2 s | 3.2 s |
| Litros despachados | 936 L | 420 L |
| Ingresos | $22,932.00 | $10,290.00 |
| Fila máxima / barra máxima | 5 / 2 | 3 / 2 |
| Uso de bombas | 82.2 %, 88.7 %, 79.0 % | 63.8 %, 71.3 % |

**Análisis.**
- **Config. A:** con tres bombas y llegadas cada 1.2 s la sala (6 lugares) alcanza a absorber la demanda: nadie se va y el cobro casi no espera (0.2 s). Las bombas trabajan entre 79 % y 89 %: el recurso cuello de botella es la bomba, pero con carga sana.
- **Config. B:** al llegar el doble de rápido, con menos bombas, sala de 3 y un solo cajero lento, 17 de 30 clientes se van. La espera de cobro sube de 0.2 s a 3.2 s: el cajero único es el nuevo cuello de botella. Las bombas quedan menos usadas (64–71 %) porque la sala pequeña rechaza clientes y la demanda efectiva que llega a las bombas es menor: **aumentar bombas no ayudaría; hay que aumentar sala y cajeros**.

> Sustituye esta sección con tus capturas (carpeta `docs/capturas/`) de la pantalla de simulación y del resumen final, ejecutando las dos configuraciones.

---

## 7. Pruebas realizadas

JUnit 5, sin interfaz gráfica (`mvn test`):

| Clase | Qué verifica |
|---|---|
| `BombasTest` | Máximo de usuarios ≤ bombas; sin bombas repetidas; bloqueo cuando no hay libres; liberar una bomba libre falla |
| `BarraDeTicketsTest` | FIFO; espera al estar llena/vacía; 4 productores y 3 consumidores sin pérdidas ni duplicados; interrupción |
| `SalaDeEsperaTest` | Rechazo cuando está llena; el despachador duerme y despierta; un cliente = un despachador |
| `ParametrosSimulacionTest` | Validación de rangos y lista completa de errores |
| `ControlSimulacionTest` | Pausa/reanudar, interrupción en pausa, reloj congelado, velocidad |
| `SimulacionTest` | Todos cobrados o se van; capacidades nunca excedidas; ciclo de vida coherente; sin hilos vivos; detener (también en pausa); sin eventos en pausa; 5 configuraciones extremas |
| `SimuladorViewModelTest` | Estado y comandos, validación, contadores, resumen, nueva simulación, tope de bitácora |
| `ArquitecturaTest` | Reglas de dependencia MVVM por imports |

---

## 8. Conclusiones y dificultades

- El **semáforo** modela bien N recursos idénticos y el **monitor** modela esperas por cambio de estado; mezclarlos en una misma operación (ocupar bomba → cargar → dejar ticket) exige un orden claro de adquisición y liberación para no formar ciclos.
- **Dificultad 1 – Orden de eventos:** al notificar desde varios hilos, la vista podía mostrar estados viejos. Se resolvió tomando la foto de los recursos y notificando en el mismo bloque sincronizado.
- **Dificultad 2 – Estado del cliente:** el cliente publica "llegó" antes de entrar a la fila para que ningún despachador publique un estado posterior antes de `EN_FILA`.
- **Dificultad 3 – Pausa y velocidad:** `Thread.sleep` largo ignora la pausa y los cambios de velocidad; se dividió en tramos de 20 ms que revisan el punto seguro y la velocidad actual, y el reloj simulado se congela en pausa.
- **Dificultad 4 – Detener:** los hilos bloqueados en `await`/`wait` solo responden a `interrupt()`; por eso todas las esperas son interrumpibles.
