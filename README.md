# mining-pool
AA-1: Servicios y Procesos

Pool de minado TCP en Java que coordina varios clientes mineros con validación SHA-256, negociación de dificultad, búsqueda concurrente en cada cliente y agrupación de transacciones enviadas por los clientes.

## Cómo ejecutar

1. **Servidor:** ejecutar `com.svalerojgb.miningpool.server.MainServer` (puerto `3000`).
2. **Clientes:** ejecutar `com.svalerojgb.miningpool.client.MainClient` una o varias veces (en IntelliJ, usar la configuración `MainClient` con *Allow multiple instances* activado).
3. Responder `S` en cada cliente para aceptar la dificultad propuesta y comenzar a minar (`N` para rechazar y desconectar).

## Protocolo de comunicación

### Cliente → Servidor
| Mensaje | Descripción |
|---|---|
| `connect` | Inicia la conexión y solicita la dificultad actual. |
| `S` / `N` | Acepta o rechaza la negociación de dificultad. |
| `conexión-confirmada` | Confirma la recepción de `new_request`. |
| `tx\|cantidad\|origen\|destino` | Envía una transacción al pool. Al reunir **3**, el servidor lanza un bloque con esas operaciones. |
| `next_range` | Solicita un nuevo rango de `salt` si el asignado se agotó sin solución. |
| `solución <salt>` | Envía el `salt` encontrado para que el servidor lo valide con SHA-256. |
| `disconnect` | Cierra la conexión limpiamente. |

### Servidor → Cliente
| Mensaje | Descripción |
|---|---|
| `dificultad <n>` | Indica el número de ceros requeridos (de 1 a 4) y abre la negociación `[S/N]`. |
| `conexión-confirmada - <x> Miner@/s conectad@/s` | Confirma la entrada del cliente al pool. |
| `new_request <inicio>-<fin> <trama>` | Asigna un rango de `salt` y la trama del bloque (`mv\|cantidad\|origen\|destino;...`). |
| `Bloque finalizado` | Avisa a todos los clientes de que ya se validó una solución y deben parar. |

## Arquitectura principal

- **`EchoServer` / `EchoThread`**: acepta conexiones TCP y crea un hilo por cliente. Incluye un `ScheduledExecutorService` que rota la dificultad periódicamente (`BLOCK_INTERVAL_SECONDS`).
- **`Chat`**: estado compartido del pool (`synchronized` + `CopyOnWriteArrayList`). Implementa el patrón **Observer** (`PropertyChangeSupport`) para avisar a todos los clientes cuando cambia la dificultad o se resuelve un bloque. Agrupa transacciones enviadas con `tx|...` de 3 en 3.
- **`BlockGenerator`**: genera tramas aleatorias con formato `mv|cantidad|origen|destino;`.
- **`HasCalculator`**: calcula SHA-256 (UTF-8) y valida el prefijo de ceros.
- **`MiningClient`**: mantiene la lectura del socket sin bloquearse y divide cada rango entre varios hilos (`Miner-1..N`) coordinados con `AtomicBoolean` y un contador `volatile currentRound` para frenar todos los hilos al encontrar solución o cambiar de bloque/dificultad.
