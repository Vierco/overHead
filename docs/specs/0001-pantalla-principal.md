# SPEC-0001 - Pantalla principal: radar y búsqueda por indicativo ICAO

## Estado

Approved — 2026-12-02

## Contexto

overHead responde a dos preguntas desde una misma pantalla:

- **¿Qué avión es ese que tengo encima?** → el **radar**, con la posición del usuario y un radio.
- **¿Dónde está el vuelo X?** → la **búsqueda por indicativo ICAO**, con una caja de texto.

La prueba técnica exige una primera pantalla con un **campo de texto para buscar contra la API**, la
**cancelación** de la búsqueda en curso y una **caché por query con caducidad**. Esta pantalla lo cumple
con la búsqueda por indicativo, y aplica los mismos mecanismos al radar.

La maqueta de Stitch (`MainScreen`) es orientativa. Orden vertical acordado: **radar → etiqueta
«Búsqueda por ICAO» + caja → tarjetas**.

Comportamiento verificado contra las APIs reales el 2026-12-01:

| Petición | Resultado |
|---|---|
| `GET /v2/point/40.47/-3.56/27` (Barajas, 27 NM ≈ 50 km) | `200`, 12 aviones, 8 en vuelo. Cada uno con **`dst`** (NM) y **`dir`** (grados) desde el punto |
| `GET /v2/point/40.4719/-3.5626/15` | 13 aviones, 7 **en tierra** (`"alt_baro": "ground"`), entre ellos un vehículo de pista (`flight: "P1"`) |
| `GET /v2/callsign/IBE0654` | `200`, 1 avión |
| `GET /v2/callsign/IBE654` (mismo vuelo sin el cero) | `200` con `"ac": []`. **Solo coincidencia exacta**: Iberia emite el número con 4 cifras |
| `GET /v2/callsign/UAL13` (parcial) | `200` con `"ac": []`. No hay coincidencia parcial |
| `GET /v2/callsign/ual1372` | Igual que `UAL1372`: no distingue mayúsculas |
| Unas 12 peticiones seguidas | `429 text/plain` sin `Retry-After`; se recupera en menos de un minuto |
| Cupo | `x-ratelimit-limit: 500;w=86400` (unas 500 peticiones al día por IP) |
| `routes/IB/IBE0621.json` / `routes/IB/IBE621.json` | `404` / `200`. La fuente de rutas usa el número **sin** ceros a la izquierda |
| Nombres comerciales de aerolínea | No existen en ninguna fuente abierta usada |

## Objetivo

- Al abrir la app, el usuario ve en un radar y en tarjetas los aviones en vuelo en un radio de **50 km**.
- Al escribir un indicativo ICAO, ve en tarjetas los vuelos que coinciden, en cualquier parte del mundo.
- Una búsqueda (o un refresco) nueva **cancela** la anterior y nunca se muestran sus resultados.
- La misma query repetida durante **2 minutos** no vuelve a la red.

## No objetivos

- Buscar por número de vuelo comercial IATA (`IB3412`), por matrícula, por tipo o por texto libre.
  Convertir IATA a ICAO requeriría una tabla de aerolíneas que no está en ninguna fuente abierta usada.
- Búsqueda parcial: la API solo admite coincidencia exacta.
- Barra de navegación inferior, filtros, favoritos, alertas y compartir, aunque aparezcan en la maqueta.
- **Tiempo real o refresco automático**: si sobra tiempo, irá con su propia spec y ADR.
- Mapa geográfico real (el radar es esquemático), nombre comercial y logo de la aerolínea, y nombre del
  lugar.

## Usuarios / actores

- **Usuario**.
- **Sistema de ubicación** (Play Services, ADR-0007).
- **adsb.lol** (aviones) y **vrs-standing-data.adsb.lol** (rutas de las tarjetas).

## Requisitos funcionales

### Estructura y modos

- **RF-1**: La pantalla tiene, de arriba abajo:
  1. Cabecera: logo, centro de la zona consultada (redondeado, RN-1) con el radio, y botón de refresco.
  2. **Radar**.
  3. Etiqueta **«Búsqueda por ICAO»** y debajo la **caja de búsqueda**.
  4. Lista de **tarjetas**.
- **RF-2**: Hay dos modos:
  - **Radar** (caja vacía): radar desplegado y tarjetas de vuelos cercanos.
  - **Búsqueda** (caja con texto): el **radar se pliega con una animación** y aparece el botón **«Volver
    al radar»**; las tarjetas pasan a ser los resultados de la búsqueda.
- **RF-3**: **«Volver al radar»** vacía la caja, oculta el teclado, **cancela la búsqueda en curso** y
  vuelve al modo Radar, conservando el último resultado del radar sin refrescarlo. Vaciar la caja a mano
  tiene el mismo efecto.

### Radar

- **RF-4**: Sin permiso de ubicación, la zona del radar muestra el estado **Permiso necesario**: una
  explicación («Para ver qué aviones vuelan encima de ti, overHead necesita tu ubicación aproximada») y un
  botón que pide `ACCESS_COARSE_LOCATION`. La búsqueda por indicativo funciona **sin** permiso.
- **RF-5**: Con permiso, la app obtiene la ubicación (**Localizando**) y consulta la zona (**Cargando**).
- **RF-6**: El radar dibuja un círculo de 50 km con anillos intermedios y el usuario en el centro.
  - Cada avión aparece según `dir` y `dst`, con la etiqueta de indicativo y nivel de vuelo
    (`IBE3412 FL340`).
  - Los iconos tienen una **animación decorativa** de deriva leve en su rumbo, que no representa la
    posición real.
- **RF-7**: Encima de las tarjetas aparecen el título «Vuelos overhead», el número en rango y la hora de
  la última actualización.
- **RF-8**: El refresco es **manual**: deslizar hacia abajo y el botón de la cabecera. Cada refresco pide
  la ubicación y consulta la zona.

### Búsqueda por indicativo

- **RF-9**: La caja es de una línea, con placeholder «Indicativo, p. ej. IBE3412» y acción de teclado
  `Search`. Tiene un botón para borrar el texto cuando no está vacía.
- **RF-10**: La búsqueda se lanza tras **300 ms** sin cambios (debounce) o **de inmediato** con la acción
  `Search` del teclado.
- **RF-11**: Si el texto no es un indicativo válido (RN-11), se muestra una ayuda bajo la caja y **no hay
  petición**.
- **RF-12**: Los resultados aparecen como tarjetas. Normalmente es un vuelo, pero puede haber varios.

### Comunes

- **RF-13**: Una **tarjeta por vuelo**:
  - Tipo ICAO.
  - Origen → destino (RN-5); si no hay ruta, el indicativo.
  - Código ICAO de la aerolínea y matrícula.
  - Distintivo del indicativo.
  - Altitud, velocidad, **distancia** (solo en modo Radar) y **fase de vuelo** (RN-4).
- **RF-14**: En modo Radar, la tarjeta del vuelo más cercano se destaca como **«En cabecera»**.
- **RF-15**: Al pulsar una tarjeta (o un avión del radar) se navega al detalle con **solo su hex**
  (SPEC-0002).
- **RF-16**: **Cancelación.** Una búsqueda nueva antes de que termine la anterior la **cancela**,
  incluida su petición HTTP, y sus resultados **no se muestran nunca**. Lo mismo vale para los refrescos
  del radar: ubicación, red y rutas (ADR-0005).
- **RF-17**: **Caché por query** (ADR-0004), con TTL de **2 minutos**. Si hay un resultado válido para la
  query, se devuelve **sin llamada de red**; si ha caducado, se va a red y se actualiza.
  - Búsqueda: la query es el indicativo normalizado.
  - Radar: la query es la zona.
- **RF-18**: En los estados de error hay un botón **Reintentar**.
- **RF-19**: Se muestra la atribución «Datos: adsb.lol (ODbL)».

## Requisitos no funcionales

- **RNF-1**: La cancelación se resuelve con dos flujos independientes con `flatMapLatest` (búsqueda y
  refrescos del radar), sin `Job`s manuales (ADR-0005). Buscar no cancela el radar, ni al revés.
- **RNF-2**: La ubicación se obtiene detrás del port `LocationRepository`, con una función `suspend`
  cancelable (ADR-0007).
- **RNF-3**: La red, el parseo y el filtrado corren en el dispatcher de IO inyectado.
- **RNF-4**: La lista es una `LazyColumn` con `key = hex`.
- **RNF-5**: Las rutas de las tarjetas se cargan en paralelo con un máximo de 4 a la vez y no retrasan la
  aparición de la lista.
- **RNF-6**: La animación del radar vive en una capa de dibujo y no recompone la lista.
- **RNF-7**: Para proteger el cupo de adsb.lol: debounce, `distinctUntilChanged`, caché, ninguna query
  inválida a red, sin reintentos automáticos y sin polling.
- **RNF-8**: El estado (modo, texto y resultados) sobrevive a la rotación porque vive en el ViewModel.

## Reglas de negocio

### Radar

- **RN-1 (zona = query del radar)**: `NearbyArea(center, radiusKm = 50)`. El centro es la ubicación
  **redondeada a 2 decimales** (unos 1,1 km). La clave de caché es `"AREA:<lat2>,<lon2>,<radio>"`, por
  ejemplo `"AREA:40.47,-3.56,50"`.
- **RN-2 (petición)**: la API recibe el radio en NM: `ceil(50 / 1,852) = 27 NM`. Después se descartan los
  aviones con `dst × 1,852 > 50 km`.
- **RN-3 (solo en vuelo)**: un avión se muestra si tiene `alt_baro` numérico. Se descartan los que están
  en tierra (`"ground"`), lo que también elimina los vehículos de pista. En el radar, además, hacen falta
  `dst` y `dir`.
- **RN-9 (orden en el radar)**: por `dst` ascendente y después por hex.

### Búsqueda

- **RN-10 (normalización)**: se quitan **todos** los espacios en blanco y se pasa a mayúsculas con
  `Locale.ROOT`: `" ibe 0654 "` → `"IBE0654"`. Si el resultado está vacío, se está en modo Radar.
- **RN-11 (validación)**: el texto normalizado debe cumplir `^[A-Z0-9]{2,8}$`. Si no:
  - 1 carácter → `InvalidQuery(TOO_SHORT)`.
  - Caracteres fuera de `A-Z0-9` → `INVALID_CHARACTERS`.
  - Más de 8 → `TOO_LONG`.
  En todos los casos, ayuda bajo la caja y ninguna petición.
- **RN-12 (clave de caché)**: `"CALLSIGN:<normalizado>"`, por ejemplo `"CALLSIGN:IBE654"`. Dos textos que
  normalizan igual comparten entrada.
- **RN-13 (relleno con ceros)**: si la búsqueda devuelve `ac: []` **y** el indicativo es de aerolínea con
  menos de 4 cifras (`^([A-Z]{3})([0-9]{1,3})([A-Z]{0,2})$`), se repite **una vez** con la parte numérica
  rellenada a 4 cifras: `IBE654` → `IBE0654`, `IBE65A` → `IBE0065A`. No se aplica si el resultado
  superaría los 8 caracteres (`IBB8AQ`).
  - El relleno es una regla de negocio y vive en el use case. Cada intento se cachea con **su propia**
    query (`CALLSIGN:IBE654` y `CALLSIGN:IBE0654`), así que repetir la búsqueda dentro del TTL no hace
    ninguna petición.
  - Una búsqueda vacía cuesta como mucho 2 peticiones, y la caché evita repetirlas.
- **RN-14 (resultados)**: se aplica RN-3 (solo en vuelo), se ordena por indicativo y después por hex, y
  se descartan hex duplicados.

### Comunes

- **RN-4 (fase de vuelo)**, a partir de `baro_rate` (pies/minuto):

| `baro_rate` | Fase | Etiqueta |
|---|---|---|
| `> +300` | Ascenso | «↑ Ascenso +1.200 fpm» |
| `< −300` | Descenso | «↓ Descenso −800 fpm» |
| entre −300 y +300 | Nivelado | «→ Crucero» |
| ausente | Desconocida | «—» |

- **RN-5 (ruta de la tarjeta)**: solo se pide si hay indicativo. Se muestra `IATA origen → IATA
  destino`, o el código ICAO si falta el IATA.
- **RN-6 (indicativo para rutas)**: se hace `trim()`. Si el indicativo es de aerolínea
  (`^[A-Z]{3}[0-9][A-Z0-9]*$`), se quitan los ceros a la izquierda tras las 3 letras: `IBE0654` →
  `IBE654`, `AEA056C` → `AEA56C`. URL: `routes/{dos primeros caracteres}/{normalizado}.json`. Es la
  operación **inversa** de RN-13, porque cada fuente usa un formato.
- **RN-7 (aerolínea)**: las 3 primeras letras de un indicativo de aerolínea (`IBE`). Si el indicativo no
  es de aerolínea, no se muestra.
- **RN-8 (lista visible)**: la lista es siempre la de la **última consulta completada** del modo activo.
  Durante un refresco se mantiene visible con el indicador. Al empezar una búsqueda nueva, Loading la
  sustituye. Una consulta cancelada no puede emitir.

## Estados de UI

```kotlin
data class MainUiState(
    val query: String = "",                    // texto tal como lo escribe el usuario
    val mode: MainMode = MainMode.RADAR,       // SEARCH en cuanto la query normalizada no está vacía
    val radar: RadarState = RadarState.Loading(),
    val search: SearchState = SearchState.Idle,
)

enum class MainMode { RADAR, SEARCH }

enum class LoadingStage { INITIAL, LOCATING, RECEIVING }          // RN de carga lenta: 3 s y 6 s

sealed interface RadarState {
    data object PermissionRequired : RadarState
    data object PermissionDenied : RadarState                            // denegado para siempre → abrir Ajustes
    data class Loading(val stage: LoadingStage = LoadingStage.INITIAL) : RadarState // localizando y consultando
    data object Empty : RadarState
    data class Error(val error: NearbyError) : RadarState
    data class Success(
        val flights: List<FlightCardUi>,
        val isRefreshing: Boolean,
        val updatedAt: LocalTime,
    ) : RadarState
}

sealed interface SearchState {
    data object Idle : SearchState
    data class Invalid(val reason: InvalidReason) : SearchState         // ayuda bajo la caja (RN-11), sin red
    data class Loading(val stage: LoadingStage = LoadingStage.INITIAL) : SearchState
    data class Empty(val callsign: String) : SearchState                // «IBE3412 no está en el aire ahora mismo»
    data class Error(val error: DataError) : SearchState
    data class Success(val flights: List<FlightCardUi>) : SearchState
}
```

*«Localizando» y «Cargando» se muestran como un único estado (`Loading`, «Buscando aviones encima de
ti…») porque `GetNearbyAircraftUseCase` obtiene la ubicación y consulta la zona en la misma llamada.*

**Carga lenta (radar y búsqueda).** Si la carga sigue a los **3 s**, aparece sobre los skeletons el letrero
«Localizando vuelos activos…»; a los **6 s** cambia a «Recibiendo datos…». El temporizador vive en el
ViewModel y se cancela al llegar el resultado o al empezar otra carga, que vuelve a empezar sin letrero. Los
refrescos con lista visible no lo muestran (siguen con el indicador de deslizar).

| Modo | Estado | UI |
|---|---|---|
| Radar | Permiso necesario / denegado | Explicación + «Permitir ubicación» o «Abrir ajustes» (la caja sigue usable) |
| Radar | Cargando (incluye localizar) | Radar con barrido + skeletons; letrero de carga lenta a los 3 s y 6 s |
| Radar | Vacío | «Ningún avión en vuelo sobre ti ahora mismo» + Refrescar |
| Radar | Error | Mensaje + Reintentar |
| Radar | Éxito | Radar con aviones + tarjetas |
| Búsqueda | Idle | Solo con query inválida: ayuda bajo la caja |
| Búsqueda | Loading | Indicador bajo la caja + skeleton; letrero de carga lenta a los 3 s y 6 s |
| Búsqueda | Vacío | «IBE3412 no está en el aire ahora mismo» + pista: «Usa el indicativo ICAO (IBE, no IB)» |
| Búsqueda | Error | Mensaje + Reintentar |
| Búsqueda | Éxito | Tarjetas |

## Contratos de datos

### Endpoints

```text
GET https://api.adsb.lol/v2/point/{lat}/{lon}/{radiusNm}     ← radar
GET https://api.adsb.lol/v2/callsign/{callsign}              ← búsqueda
```

### Respuesta (mismo formato en los dos endpoints; campos usados)

```json
{
  "ac": [
    {
      "hex": "345691",       // obligatorio; puede empezar por "~" (direcciones no ICAO)
      "flight": "IBE0654 ",  // opcional; espacios al final → trim; vacío → null
      "r": "EC-NZP",         // opcional; matrícula
      "t": "A20N",           // opcional; tipo ICAO ("type" es otra cosa: la fuente del mensaje)
      "alt_baro": 4900,      // opcional; Int en pies **o** "ground"
      "baro_rate": 768,      // opcional; pies/minuto
      "gs": 166.0,           // opcional; nudos
      "track": 359.31,       // opcional; grados
      "lat": 40.51, "lon": -3.55,
      "dst": 2.507,          // solo en /point: NM desde el punto
      "dir": 347.3,          // solo en /point: grados desde el punto
      "squawk": "1000"
    }
  ],
  "now": 1796152199568,
  "total": 1
}
```

Los campos del detalle (`tas`, `mach`, `wd`, `ws`, `mag_heading`) se definen en SPEC-0002.

### Dominio

```kotlin
// domain/query
@JvmInline value class CallsignQuery private constructor(val value: String) {
    val cacheKey: String get() = "CALLSIGN:$value"
    fun zeroPadded(): CallsignQuery?                                  // RN-13; null si no aplica
    companion object { fun parse(raw: String): Result<CallsignQuery?, InvalidReason> }  // null = vacío
}
enum class InvalidReason { TOO_SHORT, INVALID_CHARACTERS, TOO_LONG }

data class GeoPoint(val lat: Double, val lon: Double)
data class NearbyArea private constructor(val center: GeoPoint, val radiusKm: Int) {
    val cacheKey: String
    companion object { fun around(location: GeoPoint, radiusKm: Int = 50): NearbyArea }
}

data class Aircraft(
    val hex: String, val callsign: String?, val registration: String?, val typeCode: String?,
    val altitude: Altitude?, val verticalRateFpm: Int?, val groundSpeedKt: Double?,
    val trackDeg: Double?, val squawk: String?, val position: GeoPoint?,
    val telemetry: Telemetry,                                   // SPEC-0002
)
data class NearbyAircraft(val aircraft: Aircraft, val distanceKm: Double, val bearingDeg: Double)
sealed interface Altitude {
    data object OnGround : Altitude
    data class Barometric(val feet: Int) : Altitude
}
enum class FlightPhase { CLIMB, DESCENT, LEVEL, UNKNOWN }

// domain/repository
interface LocationRepository { suspend fun currentLocation(): Result<GeoPoint, LocationError> }
interface AircraftRepository {
    suspend fun nearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError>
    suspend fun byCallsign(query: CallsignQuery): Result<List<Aircraft>, DataError>
    suspend fun getAircraft(hex: String): Result<AircraftSnapshot?, DataError>   // SPEC-0002
}

// domain/usecase
class GetNearbyAircraftUseCase  // () → Result<List<NearbyAircraft>, NearbyError>
class SearchFlightUseCase       // (CallsignQuery) → Result<List<Aircraft>, DataError>  (incluye RN-13 y RN-14)
```

## Errores

```kotlin
sealed interface DataError {
    data object NoConnection : DataError
    data object Timeout : DataError
    data object RateLimited : DataError
    data class Server(val code: Int) : DataError
    data object InvalidResponse : DataError
}
sealed interface LocationError {
    data object PermissionMissing : LocationError
    data object Disabled : LocationError
    data object Unavailable : LocationError
}
sealed interface NearbyError {
    data class Location(val error: LocationError) : NearbyError
    data class Data(val error: DataError) : NearbyError
}
```

| Situación | Error | Mensaje (resumen) |
|---|---|---|
| Ubicación desactivada | `Location(Disabled)` | «Activa la ubicación para ver los aviones cercanos» |
| Sin ubicación en 10 s y sin última conocida | `Location(Unavailable)` | «No se pudo obtener tu ubicación» |
| Sin red | `NoConnection` | «Sin conexión. Revisa tu red.» |
| Timeout | `Timeout` | «El servicio está tardando demasiado.» |
| `429` | `RateLimited` | «Demasiadas consultas seguidas. Espera un momento.» |
| `5xx` / otro | `Server` | «El servicio no responde ahora mismo.» |
| JSON inválido | `InvalidResponse` | «Respuesta inesperada del servicio.» |
| Query inválida | `InvalidReason` | Ayuda bajo la caja; sin red |

Los errores no se cachean. Un error de ruta en una tarjeta no es un error de pantalla: la tarjeta
muestra el indicativo.

## Casos borde

**Búsqueda:**

- Escribir rápido `I`, `IB`, `IBE`, `IBE0`, `IBE06`, `IBE065`, `IBE0654` → una sola petición, gracias
  al debounce.
- Escribir `IBE0654` y pulsar Search con el debounce aún pendiente → una sola petición, porque
  `distinctUntilChanged` descarta la query normalizada repetida.
- `ibe 0654` y luego `IBE0654` → misma query normalizada: se usa la caché.
- **Una búsqueda lenta seguida de otra rápida** → solo se ven los resultados de la segunda; la primera
  queda cancelada (RF-16).
- Pulsar «Volver al radar» con una búsqueda en curso → se cancela y no se muestra nada de ella.
- `IBE654` (sin el cero) → segundo intento con `IBE0654` (RN-13).
- `IB3412` (código IATA) → probablemente vacío; la pista del estado Vacío lo explica.
- Vuelo encontrado pero en tierra → se descarta (RN-3) → Vacío con el texto «no está en el aire ahora
  mismo».

**Radar:**

- Refrescar varias veces seguidas → solo cuenta el último. Con la zona y la caché aún válidas, no hay
  red.
- Refrescar mientras la ubicación no ha respondido → se cancela también la petición de ubicación.
- Se concede el permiso → se lanza un refresco automáticamente.
- Se revoca el permiso con la app en segundo plano → el siguiente refresco devuelve `PermissionMissing`
  y vuelve el estado Permiso necesario.
- Emulador sin ubicación simulada → `Unavailable`. El README explica cómo fijarla.
- Muchos vuelos cerca de un gran aeropuerto → la lista los muestra todos; en el radar, las etiquetas
  que se solapan se ocultan.

**Comunes:**

- Rotación → se conservan el modo, el texto y los resultados, sin relanzar consultas.
- Volver del detalle → se conservan el modo, el texto y la lista.

## Seguridad y privacidad

- **Ubicación (dato personal)**: solo `COARSE`, en primer plano y al usar la app. Nunca se registra en
  logs. Sale **redondeada a unos 1 km** (RN-1) solo hacia adsb.lol. No se persiste.
- **Texto de búsqueda**: se valida (RN-11) antes de construir la URL, así que solo llegan `A-Z0-9` al
  `@Path`. No se registra en logs.
- Atribución ODbL visible (RF-19).

## Criterios de aceptación

- **CA-1 (búsqueda)**: la primera pantalla tiene un campo de texto. Al escribir `IBE0654` (o `IBE654`)
  aparece el vuelo en una tarjeta si está en el aire.
- **CA-2 (cancelación)**: si una búsqueda lenta se solapa con una posterior, solo se ven los resultados
  de la posterior, en cualquier orden de llegada. Lo mismo para los refrescos del radar.
- **CA-3 (caché)**: la misma búsqueda (o el mismo refresco en la misma zona) repetida antes de 2 minutos
  no hace petición de red; pasados 2 minutos, sí, y actualiza la caché.
- **CA-4 (radar)**: con permiso, se ven el radar y las tarjetas de los aviones en vuelo en 50 km,
  ordenados por distancia.
- **CA-5 (modos)**: al escribir, el radar se pliega y aparece «Volver al radar»; al pulsarlo, vuelve el
  radar con su último resultado.
- **CA-6**: al pulsar una tarjeta se abre el detalle de ese avión.
- **CA-7**: se ven todos los estados de las dos tablas de Estados de UI.
- **CA-8**: la atribución de adsb.lol es visible.

## Tests requeridos

- **`CallsignQueryTest`** (domain, puro): RN-10, RN-11, RN-12 y RN-13.
- **`NearbyAreaTest`**, **`FlightPhaseTest`** y **`RouteCallsignTest`** (puros): RN-1, RN-2, RN-4 y RN-6.
- **`SearchFlightUseCaseTest`** (MockK):
  - Una query válida llama a `byCallsign`.
  - Un resultado vacío con indicativo de pocas cifras repite con ceros, **una sola vez**.
  - Si el relleno no aplica, no repite.
  - Filtro en vuelo y orden.
  - `DataError` propagado.
- **`GetNearbyAircraftUseCaseTest`** (MockK):
  - La ubicación se convierte en el área correcta.
  - Filtro en vuelo y por radio.
  - Orden por distancia.
  - Sin ubicación, no se llama al repositorio de aviones.
- **`TtlCacheTest`** y **`AircraftRepositoryImplTest`**: ver TESTING.md §3.
- **`AdsbLolMapperTest`** (fixtures): `point_madrid.json`, `callsign_ibe0654.json`,
  `aircraft_edge_cases.json` y `empty.json`.
- **`MainViewModelTest`** (Turbine + `StandardTestDispatcher`):
  - Debounce y Search inmediato.
  - Query inválida sin llamada.
  - Cambio de modo y «Volver al radar».
  - **Una búsqueda lenta anterior nunca llega a la UI**.
  - **Un refresco lento anterior nunca llega a la UI**.
  - Buscar no cancela el radar.
  - Permiso → refresco.
  - Estados.
  - Reintentar.
  - Carga lenta: letrero a los 3 s y a los 6 s en radar y búsqueda; sin letrero si tarda menos de 3 s; una
    búsqueda nueva vuelve a empezar sin letrero.

## Dependencias

- ADR-0004 (caché), ADR-0005 (cancelación), ADR-0006 (adsb.lol) y ADR-0007 (ubicación).
- SPEC-0002 (detalle).

## Notas abiertas

Decididas por el desarrollador el 2026-12-01:

- TTL de **2 minutos**.
- Radio de **50 km**.
- **Solo aviones en vuelo**.
- Ubicación **redondeada** a 2 decimales.
- Orden de la pantalla: radar → «Búsqueda por ICAO» + caja → tarjetas, con el radar plegable y «Volver
  al radar».

Pendiente:

- Idioma: textos solo en español.
