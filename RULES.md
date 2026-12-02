# RULES.md

Reglas técnicas de overHead. Completan AGENTS.md; si discrepan, manda AGENTS.md (§1).

## Stack tecnológico oficial

| Categoría | Tecnología oficial |
|---|---|
| Lenguaje | Kotlin (Android nativo, sin KMP) |
| UI | Jetpack Compose + Material 3 |
| Arquitectura | Clean Architecture + MVVM, módulo único `:app` por paquetes (ADR-0001) |
| Inyección de dependencias | Hilt (ADR-0002) |
| Networking | Retrofit + OkHttp (ADR-0003) |
| Serialización | kotlinx.serialization |
| Navegación | Navigation Compose (rutas type-safe) |
| Imágenes | Coil 3 |
| Ubicación | Fused Location Provider (`play-services-location`), solo `COARSE` (ADR-0007) |
| Persistencia local | DataStore Preferences: solo «bienvenida vista» (SPEC-0003) |
| Concurrencia | Kotlin Coroutines + Flow |
| Logging | `android.util.Log` (solo en `data` y `presentation`) |
| Testing | JUnit 4 + `kotlin.test` + MockK + kotlinx-coroutines-test + Turbine (TESTING.md) |
| Estilo | ktlint (`ktlintCheck`) |

Antes de añadir cualquier otra dependencia hay que justificarla: qué resuelve, si está mantenida y cuánto
pesa en el APK (AGENTS.md §3).

---

## Inyección de dependencias — Hilt

- `@HiltAndroidApp` en `OverHeadApplication` y `@AndroidEntryPoint` en `MainActivity`.
- Los ViewModels llevan `@HiltViewModel` + `@Inject constructor` y se obtienen en Compose con
  `hiltViewModel()`.
- Los use cases y los repositorios usan `@Inject constructor` (`javax.inject.Inject`). En `domain` está
  prohibido cualquier import de `dagger.*`.
- Los módulos viven en `di/`. Se usa `@Binds` para los ports y `@Provides` para las piezas de terceros.
- Las cachés y los repositorios son `@Singleton`. Si no lo fueran, la caché no sobreviviría entre
  refrescos.
- Nada de service locators ni de `EntryPoint` manuales en la UI.

---

## Networking — Retrofit + OkHttp

- Hay un único `OkHttpClient` base con timeouts explícitos: conexión 10 s, lectura 15 s y llamada
  completa 20 s.
- Hay **una instancia de Retrofit por host**: `api.adsb.lol`, `vrs-standing-data.adsb.lol` y
  `api.planespotters.net`. Todas comparten el `OkHttpClient` base o un derivado con `newBuilder()`.
- Ningún repositorio crea clientes HTTP propios. Todo llega inyectado.
- Las funciones de los servicios son **`suspend`**, así que cancelar la corrutina cancela la petición
  HTTP.
- Las URLs base viven en `BuildConfig` y los endpoints, en las interfaces de servicio. No hay URLs
  sueltas en otro sitio.
- El User-Agent de planespotters (`overHead/<versionName> (+https://github.com/Vierco/overHead)`) lo
  añade un interceptor **exclusivo** de ese cliente (SPEC-0002).
- **Sin reintentos automáticos** por error: el límite de adsb.lol no lo permite (ADR-0006). Reintentar
  es una acción explícita del usuario. La única excepción es el segundo intento con ceros de una
  búsqueda vacía (SPEC-0001 RN-13), que no responde a un error sino a una regla de formato.
- **Sin polling.** Los datos se refrescan solo cuando el usuario lo pide (al abrir, deslizar,
  pulsar el botón o Reintentar).
- Los DTOs se quedan en `data/remote`.

---

## Serialización — kotlinx.serialization

- Hay una sola instancia de `Json`, provista por Hilt, con `ignoreUnknownKeys = true`,
  `explicitNulls = false` y `coerceInputValues = true`.
- En los DTOs, todos los campos que la API puede omitir son nullables con valor por defecto `null`.
- Los campos polimórficos (por ejemplo `alt_baro`, que puede ser un número o `"ground"`) se leen como
  `JsonElement` o con un serializer propio en `data`, y el mapper los convierte en un tipo de dominio
  (`Altitude`).
- Prohibido usar Gson, Moshi o cualquier serialización por reflexión.

---

## Manejo de errores — `Result` tipado

- Toda operación que puede fallar devuelve `core.Result<T, E>`, con `E` un error tipado de `domain/error`.
- Las excepciones se capturan **solo en el borde de `data`** (repositorios) y se traducen a `DataError`:

| Excepción / situación | `DataError` |
|---|---|
| `UnknownHostException`, `ConnectException` | `NoConnection` |
| `SocketTimeoutException` | `Timeout` |
| `HttpException` 429 | `RateLimited` |
| `HttpException` 5xx / otros | `Server(code)` |
| `SerializationException`, `IllegalArgumentException` del parseo | `InvalidResponse` |
| otra `IOException` | `NoConnection` |

- **Siempre se relanza `CancellationException`.** No se usa `runCatching` sobre código `suspend`. Se
  captura con `try/catch` por tipos concretos o con un helper `safeApiCall` que relanza la cancelación.
- Un `404` de rutas o una lista de fotos vacía **no son errores**: significan «no hay dato» y se modelan
  con `null` dentro de `Result.Success`.
- El ViewModel traduce cada error a un estado de UI. El texto del mensaje sale de recursos.

---

## Caché

- Detalles en AGENTS.md §13 y ADR-0004.
- `TtlCache` está en memoria, es `@Singleton` y protege el mapa con un `Mutex`.
- Caché **por query** con TTL de **2 minutos** (`CachePolicy.QUERY_TTL`):
  - Búsqueda: la clave es el indicativo normalizado (`CALLSIGN:IBE654`).
  - Radar: la clave es la zona (`AREA:40.47,-3.56,50`).
- Rutas: la clave es el indicativo normalizado, con TTL de sesión (6 h). Se cachea también «sin
  ruta».
- Cada TTL se define en una única constante.
- El tiempo se mide con un `TimeSource` monotónico inyectado. Nunca con `System.currentTimeMillis()`.
- Se cachean los resultados correctos, **incluidas las listas vacías**. Los errores no se cachean.

---

## Concurrencia — Coroutines & Flow

- Las operaciones puntuales son `suspend` y los datos observables, `Flow`/`StateFlow`.
- Los dispatchers llegan por `DispatcherProvider` inyectado. Prohibido escribir `Dispatchers.IO` a fuego
  en clases testeables.
- Prohibido `GlobalScope`. Los ViewModels usan `viewModelScope`.
- Los `MutableStateFlow` son privados y se expone `StateFlow` con `asStateFlow()`.
- La cancelación de las búsquedas y de los refrescos se resuelve con `flatMapLatest`, en dos flujos
  independientes (ADR-0005). La búsqueda usa además un debounce de 300 ms. No se gestionan `Job`s
  a mano.
- Las rutas de las tarjetas se cargan en paralelo con un máximo de 4 simultáneas (`Semaphore`).
- Las tareas independientes del detalle (ruta y foto) se lanzan con `async` en paralelo dentro del
  `viewModelScope`.

---

## UI — Compose + Material 3

- Cada pantalla tiene un `XxxScreen`, que obtiene el ViewModel y recoge el estado con
  `collectAsStateWithLifecycle()`, y un `XxxContent` stateless con estado y callbacks, que es el que
  llevan las previews y los tests.
- El tema es único y está en `presentation/theme`. Colores, tipografía, spacing y radios salen de
  DESIGN.md.
- Prohibido hardcodear colores, dimensiones o textos. Los textos van en `res/values/strings.xml`, en
  español.
- Las listas usan `LazyColumn` con `key = { it.hex }`.
- No se pasa el ViewModel a componentes reutilizables.
- Las imágenes remotas se cargan solo con Coil (`AsyncImage`), con placeholder y estado de error.

---

## Logging

- Se usa `android.util.Log` y solo en `data` y `presentation`; nunca en `domain`.
- No se registran payloads completos ni cabeceras.
- En `release` no se registra nada a nivel DEBUG.

---

## Convenciones Kotlin

- Se sigue la guía oficial y ktlint. El código debe pasar `ktlintCheck` a la primera; ojo al orden de
  imports, con `kotlin.**` al final.
- `val` por defecto, inmutabilidad y funciones pequeñas.
- `!!` prohibido salvo justificación en un comentario.
- Mappers explícitos DTO → dominio → UI, sin reflexión.

---

## Control de versiones

- Conventional Commits (AGENTS.md §19).
- Los commits los hace el desarrollador.
- No se incluyen datos personales ajenos, claves ni referencias a otros proyectos.

---

## Checklist previo a cada commit

- [ ] `domain` no importa nada de Android, Retrofit, OkHttp, serialization ni Hilt.
- [ ] `presentation` no importa nada de `data`.
- [ ] Ninguna `CancellationException` se captura sin relanzarla.
- [ ] No hay `Dispatchers.IO`, `System.currentTimeMillis()` ni `delay` real en código testeable.
- [ ] No hay colores, dimensiones ni textos hardcodeados en la UI.
- [ ] Hay tests nuevos o actualizados (TESTING.md).
- [ ] No hay secretos ni payloads en los logs.
