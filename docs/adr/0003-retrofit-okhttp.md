# ADR-0003 - Red con Retrofit + OkHttp + kotlinx.serialization

## Estado

Propuesta — 2026-12-01

## Contexto

La app consume tres hosts HTTPS con JSON: `api.adsb.lol`, `vrs-standing-data.adsb.lol` y
`api.planespotters.net`. La cancelación de un refresco debe cancelar la petición HTTP en curso
(ADR-0005). planespotters exige un User-Agent con contacto. adsb.lol devuelve campos opcionales y
polimórficos (`alt_baro`), y su `429` trae un cuerpo `text/plain`.

## Decisión

- **Retrofit** con funciones **`suspend`** y el conversor oficial `converter-kotlinx-serialization`.
- Un **`OkHttpClient`** base con timeouts explícitos (10/15/20 s), compartido. planespotters usa un
  derivado (`newBuilder()`) con un interceptor que añade el User-Agent.
- **Una instancia de Retrofit por host**, cada una con su servicio (`AdsbLolService`, `RouteService`,
  `PhotoService`).
- Una única instancia de `Json`: `ignoreUnknownKeys`, `explicitNulls = false`, `coerceInputValues`.
- Las excepciones se traducen a `DataError` en el borde de `data` y `CancellationException` siempre se
  relanza (RULES.md §Errores).

## Alternativas consideradas

1. **Ktor Client**: también cancela con corrutinas, pero Retrofit es el estándar de facto en Android y el
   que AGENTS.md fija para el proyecto.
2. **Moshi o Gson**: Gson usa reflexión y no respeta la nulabilidad de Kotlin. kotlinx.serialization es
   código generado, sin reflexión, y ya se usa para las rutas type-safe de Navigation.
3. **Retrofit + kotlinx.serialization (elegida)**.

## Consecuencias

**Positivas**

- La cancelación viene de serie: al cancelar la corrutina se cancela el `Call` de OkHttp.
- Los DTOs son explícitos y nulables, fieles a la API.

**Negativas**

- Tres instancias de Retrofit (son ligeras y comparten el pool de conexiones de OkHttp).
- `alt_baro` necesita un serializer propio o leerse como `JsonElement`.

## Referencias

- AGENTS.md §14. RULES.md §Networking. SPEC-0001 y SPEC-0002 §Contratos de datos.
