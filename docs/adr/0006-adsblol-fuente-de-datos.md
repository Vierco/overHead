# ADR-0006 - adsb.lol como fuente de datos de vuelo

## Estado

Propuesta — 2026-12-01

## Contexto

overHead necesita dos consultas **sin clave** (para no meter secretos en el repo): los aviones que vuelan
cerca de una posición y la **búsqueda de un vuelo por texto**, con altitud, velocidad, rumbo e
identificación.

## Decisión

**adsb.lol API v2** (compatible con readsb), base `https://api.adsb.lol/v2/`, datos bajo **ODbL**:

- Radar: `/point/{lat}/{lon}/{radioNm}` (SPEC-0001). Ya devuelve `dst` (distancia) y `dir` (rumbo desde
  el punto), así que no hay que calcularlos.
- Búsqueda: `/callsign/{indicativo}` (SPEC-0001).
  - Solo admite **coincidencia exacta** y no distingue mayúsculas.
  - Los indicativos se emiten con el número tal cual lo transmite el avión (`IBE0654`), así que la app
    reintenta una vez rellenando con ceros (SPEC-0001 RN-13).
- Detalle tras la muerte del proceso: `/hex/{hex}` (SPEC-0002).
- Complementos:
  - **vrs-standing-data.adsb.lol**: rutas, CC0. Indicativos sin ceros a la izquierda (SPEC-0001 RN-6).
  - **planespotters.net**: fotos, con User-Agent de contacto y atribución.

Verificado el 2026-12-01, con fixtures reales en `app/src/test/resources/fixtures/`.

## Límites y riesgos conocidos

- **Unas 500 peticiones al día por IP** (`x-ratelimit-limit: 500;w=86400`) y un **límite de ráfaga**:
  unas 12 peticiones seguidas devolvieron `429 text/plain` sin `Retry-After`, y se recuperó en menos de
  un minuto.
  - Mitigaciones: debounce de 300 ms en la búsqueda, refresco manual, caché de 2 minutos por query
    (ADR-0004), ninguna query inválida a red, sin reintentos automáticos y sin polling.
  - El `429` se muestra como `RateLimited`.
- **El repositorio `adsblol/api` se archivó el 19-11-2026.** La API sigue en servicio, pero sin
  mantenimiento garantizado.
  - Mitigación: la fuente está aislada tras los ports de `domain`.
  - Otro agregador compatible con readsb (formato v2) solo cambia la URL base en `BuildConfig`.
  - Otro formato distinto solo afecta a `data/remote` y `data/mapper`.
- **Cobertura**: depende de receptores voluntarios, así que puede haber zonas sin datos (estado Vacío).
- **Tiempo real**: con este cupo, refrescar cada 30 s agota el día en unas 4 horas de uso. Si se aborda,
  irá en su propio ADR (por ejemplo, intervalo adaptativo solo con la app en primer plano).

## Alternativas consideradas

1. **Flightradar24**: exige clave de pago. Descartada.
2. **OpenSky Network**: gratuita, pero su API REST requiere OAuth2 para un uso razonable.
3. **Otros agregadores readsb** (por ejemplo adsb.fi o airplanes.live): mismo formato v2. Quedan como
   reserva sin tocar el dominio.
4. **adsb.lol (elegida)**: sin clave, con licencia abierta y con `/point` devolviendo ya distancia y
   rumbo.

## Consecuencias

**Positivas**

- Ningún secreto en el repositorio.
- Datos reales en vivo.
- La geometría del radar viene resuelta por la API.

**Negativas**

- Cupo diario bajo, que se documenta en el README.
- Dependencia de un servicio comunitario sin SLA.

## Referencias

- https://www.adsb.lol/
- SPEC-0001, SPEC-0002. AGENTS.md §11 y §14. SECURITY_MOBILE.md §Condiciones de uso.
