# ADR-0004 - Caché en memoria por query con TTL de 2 minutos

## Estado

Propuesta — 2026-12-01

## Contexto

- La prueba exige cachear los resultados de búsqueda **por query** durante un tiempo limitado (por
  ejemplo, de 2 a 5 minutos). Si hay un resultado válido, se devuelve sin red; si ha caducado, se va a
  red y se actualiza. Basta con memoria.
- overHead tiene dos tipos de query: la **búsqueda por indicativo** y la **zona del radar**.
- adsb.lol limita a unas 500 peticiones al día y tiene un límite de ráfaga (ADR-0006).
- Un radar con datos viejos pierde valor: un avión en crucero recorre unos 8 km por minuto.
- Las tarjetas piden una ruta por vuelo, y la ruta de un indicativo no cambia durante una sesión.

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
- El `Mutex` **no** se mantiene durante la llamada de red, para no bloquear la cancelación ni serializar
  consultas distintas.

### 2. Cachés de consultas de aviones (`@Singleton`): **TTL de 2 minutos**, máximo 20 entradas cada una

Una única constante, `CachePolicy.QUERY_TTL = 2.minutes`, para dos instancias de `TtlCache` (radar y
búsqueda), separadas porque guardan tipos distintos.

| Query | Clave | Ejemplo |
|---|---|---|
| Búsqueda | Indicativo **normalizado** (SPEC-0001 RN-12) | `CALLSIGN:IBE654` |
| Radar | Zona: posición redondeada + radio (SPEC-0001 RN-1) | `AREA:40.47,-3.56,50` |

- Se cachean los resultados con éxito, **incluidas las listas vacías** («ese vuelo no está en el aire»).
  Los errores no se cachean.
- En la búsqueda, el segundo intento con ceros (SPEC-0001 RN-13) es una query más y se cachea con su
  propia clave. Repetir `IBE654` encuentra en caché tanto `CALLSIGN:IBE654` (vacío) como
  `CALLSIGN:IBE0654`: cero peticiones.
- **Flujo** en `AircraftRepositoryImpl`: `cache.get(key)` → si es válida, se devuelve **sin llamar al
  servicio**; si no, red → `cache.put` → se devuelve. En los dos casos se actualiza el índice
  `hex → AircraftSnapshot` que usa el detalle (SPEC-0002 RN-2).

### 3. Caché de rutas (`@Singleton`): **TTL de 6 horas** (sesión), máximo 200

- La clave es el indicativo en formato de rutas (SPEC-0001 RN-6).
- Se cachea también **«sin ruta»** (404), para no repetir la petición en cada refresco.

## Alternativas consideradas

1. **5 minutos**: también cumple la prueba y protege más el cupo, pero el radar mostraría aviones que ya
   no están encima. **2 minutos** es el extremo inferior del rango de ejemplo de la prueba y el mejor
   equilibrio.
2. **TTL distinto para búsqueda y radar**: añade complejidad sin valor claro. Una sola constante se
   explica en una frase.
3. **Caché HTTP de OkHttp**: adsb.lol no envía cabeceras de caché útiles y no daría un control explícito
   y testeable por query.
4. **`ConcurrentHashMap` sin `Mutex`**: el desalojo y la purga son operaciones compuestas. Con `Mutex`
   son atómicas y fáciles de razonar.

## Consecuencias

**Positivas**

- Cumple el requisito de la prueba literalmente: por query, con TTL, sin red si es válida y actualizando
  si caduca.
- Se puede testear sin esperas: `testTimeSource += 2.minutes`.
- Refrescar o repetir una búsqueda en ráfaga cuesta como mucho una petición cada 2 minutos.

**Negativas**

- Un refresco dentro de los 2 minutos devuelve los mismos datos. Se muestra la hora de la última
  actualización (SPEC-0001 RF-7) para que no parezca un fallo.
- Todo se pierde al morir el proceso, lo que es aceptable porque es un dato de caché.

## Referencias

- AGENTS.md §13. SPEC-0001 RF-17, RN-1, RN-12 y RN-13. SPEC-0002 RN-2. TESTING.md §3.
