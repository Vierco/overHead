# ADR-0004 - Cachés en memoria: vuelos cercanos con TTL y rutas por sesión

## Estado

Propuesta — 2026-12-01

## Contexto

- La consulta de vuelos cercanos debe cachearse durante un tiempo limitado: si hay un resultado válido,
  se devuelve sin red; si ha caducado, se va a red y se actualiza (AGENTS.md §13).
- adsb.lol limita a unas 500 peticiones al día y tiene un límite de ráfaga (ADR-0006). Con el refresco
  manual, un usuario que desliza varias veces seguidas no debe gastar una petición cada vez.
- A la vez, un radar con datos viejos es inútil: un avión en crucero recorre unos 8 km por minuto.
- Las tarjetas piden una ruta por vuelo, y la ruta de un indicativo no cambia en una sesión.

## Decisión

### 1. `TtlCache<K, V>` genérica en `data/cache`

- Mapa en memoria protegido por un **`Mutex`** de corrutinas, con entradas `Entry(value, storedAt:
  TimeMark)`.
- Una entrada es válida mientras `storedAt.elapsedNow() < ttl`.
- **Reloj**: se inyecta un **`TimeSource.WithComparableMarks`**: `TimeSource.Monotonic` en producción y
  `TestTimeSource` en tests. Al ser monotónico, no le afecta que el usuario cambie la hora. Cumple la
  regla «reloj inyectado» de AGENTS.md §13 con un tipo de la librería estándar.
- **Tamaño máximo** configurable: al superarlo se descarta la entrada más antigua, y las caducadas se
  purgan al escribir.
- El `Mutex` **no** se mantiene durante la llamada de red, para no bloquear la cancelación.

### 2. Caché de vuelos cercanos (`@Singleton`)

- **Clave**: `NearbyArea.cacheKey`, es decir, la posición **redondeada a 2 decimales** más el radio
  (`"40.47,-3.56,25"`), definida en `domain` (SPEC-0001 RN-1).
- **TTL: 60 segundos**, en una sola constante (`NEARBY_CACHE_TTL = 60.seconds`).
- **Tamaño máximo**: 10 zonas.
- Se cachean los resultados con éxito, **incluidas las listas vacías**. Los errores no.
- **Flujo** en `AircraftRepositoryImpl.nearby`: `cache.get(key)` → si es válida, se devuelve **sin
  llamar al servicio**; si no, red → `cache.put` → se devuelve. En los dos casos se actualiza el índice
  `hex → NearbyAircraft` que usa el detalle (SPEC-0002 RN-2).

### 3. Caché de rutas por sesión (`@Singleton`)

- **Clave**: el indicativo normalizado. **TTL: 6 horas**, en la práctica la sesión. **Tamaño máximo:
  200**.
- Se cachea también **«no hay ruta»** (404), para no repetir la petición en cada refresco.

## Alternativas consideradas

1. **TTL de 5 minutos** (la cifra inicial de AGENTS.md): protege más el cupo, pero el radar mostraría
   aviones que ya no están encima. Se descarta para la caché de vuelos.
2. **Sin caché, solo red**: cada refresco gastaría cupo, y el límite de ráfaga se alcanza con unos 12
   refrescos seguidos.
3. **Caché HTTP de OkHttp**: adsb.lol no envía cabeceras de caché útiles y no daría un control explícito
   y testeable por zona.
4. **`ConcurrentHashMap` sin `Mutex`**: el desalojo y la purga son operaciones compuestas. Con `Mutex`
   son atómicas y fáciles de razonar.

## Consecuencias

**Positivas**

- Refrescar en ráfaga cuesta como mucho una petición por minuto y zona.
- La caché se puede testear sin esperas: `testTimeSource += 60.seconds`.
- El detalle normalmente abre sin ninguna petición de ruta.

**Negativas**

- Un refresco dentro de los 60 s devuelve los mismos datos. Se muestra la hora de la última
  actualización (SPEC-0001 RF-4) para que no parezca un fallo.
- Todo se pierde al morir el proceso, lo que es aceptable porque es un dato de caché.

## Referencias

- AGENTS.md §13. SPEC-0001 RF-10, RN-1 y Notas abiertas. SPEC-0002 RN-2. TESTING.md §3.
