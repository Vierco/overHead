# SPEC-0001 - Radar de vuelos encima del usuario

## Estado

Draft

## Contexto

overHead responde a una pregunta: **¿qué avión es ese que tengo encima?** La app se abre directamente en
la pantalla de radar. No hay búsqueda por texto: la consulta es la **posición del usuario** más un
**radio**.

La maqueta de Stitch (`MainScreen`) es orientativa:

- Arriba, un radar circular con un icono de avión por cada vuelo detectado. Su posición es aproximada y
  el movimiento, decorativo.
- Debajo, una tarjeta por vuelo.

Los elementos de la maqueta que no forman parte del alcance se ignoran (ver No objetivos).

Comportamiento verificado contra las APIs reales el 2026-12-01:

| Petición | Resultado |
|---|---|
| `GET https://api.adsb.lol/v2/point/40.4719/-3.5626/15` (Barajas, 15 NM) | `200`, 13 aviones. Cada uno trae **`dst`** (distancia al punto, en NM) y **`dir`** (rumbo desde el punto, en grados) |
| La misma zona | 7 de los 13 estaban **en tierra** (`"alt_baro": "ground"`), entre ellos un vehículo de pista (`flight: "P1"`, sin tipo) |
| `GET /v2/point/...` sin aviones | `200` con `"ac": []` |
| Unas 12 peticiones seguidas | `429 text/plain` sin `Retry-After`; se recupera en menos de un minuto |
| Cupo | `x-ratelimit-limit: 500;w=86400` (unas 500 peticiones al día por IP) |
| `routes/IB/IBE0621.json` | **`404`**; `routes/IB/IBE621.json` → **`200`**. La fuente de rutas usa el número **sin ceros a la izquierda** |
| Datos de aerolíneas (nombre comercial) | **No existen** en vrs-standing-data (solo `routes/` y `airports.csv`) |

## Objetivo

Al abrir la app, el usuario ve en un radar y en una lista los aviones que vuelan en un radio de 25 km
alrededor de él. Al pulsar una tarjeta abre su detalle. Puede refrescar a mano. Si refresca mientras hay
una consulta en curso, la anterior se cancela y sus resultados nunca se muestran.

## No objetivos

- Búsqueda por texto.
- Barra de navegación inferior (Explorar, Favoritos, Alertas, Ajustes), filtros, favoritos, alertas y
  compartir. Aparecen en la maqueta, pero quedan fuera.
- **Tiempo real o refresco automático.** Si sobra tiempo, irá con su propia spec y ADR, por el límite de
  la API.
- Mapa geográfico real: el radar es esquemático.
- Nombre comercial de la aerolínea («Iberia Líneas Aéreas») y logos: no hay fuente abierta y los logos
  son marcas registradas.
- Nombre del lugar («Sector sur MAD»): requeriría geocodificación inversa.

## Usuarios / actores

- **Usuario** en exterior, mirando al cielo.
- **Sistema de ubicación de Android** (Play Services, ADR-0007).
- **adsb.lol** (aviones) y **vrs-standing-data.adsb.lol** (rutas de las tarjetas).

## Requisitos funcionales

- **RF-1**: Al abrir la pantalla, sin permiso de ubicación, se muestra el estado **Permiso necesario**:
  una explicación («Para ver qué aviones vuelan encima de ti, overHead necesita tu ubicación
  aproximada») y un botón que lanza la petición del sistema de `ACCESS_COARSE_LOCATION`.
- **RF-2**: Con el permiso concedido, la app obtiene la ubicación (**Localizando**) y consulta los
  vuelos de la zona (**Cargando**).
- **RF-3**: El **radar** dibuja un círculo de 25 km con anillos intermedios y el usuario en el centro.
  Cada avión aparece en la posición que dan `dir` (ángulo) y `dst` (distancia), con su indicativo y su
  nivel de vuelo (`IBE3412 FL340`). Los iconos tienen una **animación decorativa** de deriva leve en la
  dirección de su rumbo, que no representa la posición real.
- **RF-4**: Bajo el radar aparece el título «Vuelos overhead», el número en rango y la hora de la última
  actualización.
- **RF-5**: Una **tarjeta por vuelo**, ordenadas por distancia (el más cercano primero), con:
  - Tipo ICAO.
  - Origen → destino (RN-5); mientras carga, un marcador, y si no se conoce, el indicativo.
  - Código ICAO de la aerolínea y matrícula.
  - Indicativo.
  - Altitud, velocidad, distancia y **fase de vuelo** (RN-4).
- **RF-6**: La tarjeta del vuelo más cercano se destaca como **«En cabecera»**.
- **RF-7**: Al pulsar una tarjeta (o un avión del radar) se navega al detalle con **solo su hex**
  (SPEC-0002).
- **RF-8**: El **refresco es manual**: deslizar hacia abajo (*pull to refresh*) y un botón en la
  cabecera. Cada refresco vuelve a pedir la ubicación y consulta la zona.
- **RF-9**: Si llega un refresco mientras otro está en curso, el anterior se **cancela** (ubicación, red
  y rutas) y sus resultados **no se muestran nunca** (ADR-0005).
- **RF-10**: La consulta por zona se **cachea** (ADR-0004). Si la zona y el resultado siguen siendo
  válidos, se devuelve **sin llamada de red**; si han caducado, se va a red y se actualiza.
- **RF-11**: En el estado Error hay un botón **Reintentar**.
- **RF-12**: Se muestra la atribución «Datos: adsb.lol (ODbL)».

## Requisitos no funcionales

- **RNF-1**: La cancelación se resuelve con un flujo de peticiones de refresco + `flatMapLatest`, sin
  `Job`s manuales (ADR-0005).
- **RNF-2**: La ubicación se obtiene detrás del port `LocationRepository`, con una función `suspend`
  cancelable. Cancelar la corrutina cancela la petición al proveedor (ADR-0007).
- **RNF-3**: La red, el parseo y el filtrado corren en el dispatcher de IO inyectado.
- **RNF-4**: La lista es una `LazyColumn` con `key = hex`.
- **RNF-5**: Las rutas de las tarjetas se cargan en paralelo con un máximo de 4 simultáneas y no
  bloquean la aparición de la lista: las tarjetas se muestran enseguida y la ruta se rellena después.
- **RNF-6**: La animación del radar no provoca recomposiciones de la lista: vive en una capa de dibujo
  (`Canvas` / `graphicsLayer`) con su propia `InfiniteTransition`.
- **RNF-7**: Para proteger el cupo de adsb.lol, no hay polling, ni reintentos automáticos, y la caché
  evita repetir consultas por refrescos seguidos.

## Reglas de negocio

- **RN-1 (zona de consulta)**: `NearbyArea(center, radiusKm = 25)`. El centro es la ubicación del
  usuario **redondeada a 2 decimales** (unos 1,1 km de latitud). La clave de caché es
  `"<lat2>,<lon2>,<radio>"`, por ejemplo `"40.47,-3.56,25"`. Pequeños movimientos o la imprecisión de la
  ubicación aproximada reutilizan la misma entrada.
- **RN-2 (petición)**: la API recibe el radio en millas náuticas: `ceil(25 / 1,852) = 14 NM`. Después
  se descartan los aviones con `dst × 1,852 > 25 km`.
- **RN-3 (qué cuenta como «encima»)**: se muestran solo los aviones **en el aire**: `alt_baro` numérico y
  con `dst` y `dir` presentes. Se descartan los que están en tierra (`"ground"`), lo que también elimina
  los vehículos de pista.
- **RN-4 (fase de vuelo)**, a partir de `baro_rate` (pies/minuto):

| `baro_rate` | Fase | Etiqueta |
|---|---|---|
| `> +300` | Ascenso | «Ascenso +1.200 fpm» |
| `< −300` | Descenso | «Descenso −800 fpm» |
| entre −300 y +300 | Nivelado | «Crucero (nivel)» |
| ausente | Desconocida | «—» |

- **RN-5 (ruta de la tarjeta)**: solo se pide si hay indicativo. El indicativo se normaliza para la
  fuente de rutas (RN-6). La ruta se muestra como `IATA origen → IATA destino`, o ICAO si falta el IATA.
- **RN-6 (normalización del indicativo para rutas)**: se hace `trim()`. Si el indicativo es de
  aerolínea (3 letras seguidas de un dígito, `^[A-Z]{3}[0-9][A-Z0-9]*$`), se quitan los ceros a la
  izquierda de la parte que sigue a las 3 letras: `IBE0621` → `IBE621`, `AEA056C` → `AEA56C`. `IBB8AQ`
  no cambia. La URL es
  `routes/{dos primeros caracteres}/{indicativo normalizado}.json`. Un indicativo que no es de
  aerolínea (por ejemplo `P1` o una matrícula usada como indicativo) se consulta tal cual; si da 404, no
  hay ruta.
- **RN-7 (aerolínea)**: se muestra el código ICAO, que son las 3 primeras letras de un indicativo de
  aerolínea (`IBE`). Si el indicativo no es de aerolínea, no se muestra.
- **RN-8 (lista visible)**: la lista es siempre la del **último refresco completado**. Durante un
  refresco se mantiene visible con el indicador de *pull to refresh*; en cuanto el nuevo termina, la
  sustituye. Un refresco cancelado no puede emitir.
- **RN-9 (orden)**: por `dst` ascendente y después por hex, para que el orden sea estable.

## Estados de UI

```kotlin
data class RadarUiState(
    val content: RadarContentState = RadarContentState.PermissionRequired,
    val isRefreshing: Boolean = false,       // indicador de pull-to-refresh sobre una lista ya visible
    val lastUpdated: LocalTime? = null,
)

sealed interface RadarContentState {
    data object PermissionRequired : RadarContentState                   // RF-1
    data object PermissionDenied : RadarContentState                     // denegado para siempre → abrir Ajustes
    data object Locating : RadarContentState
    data object Loading : RadarContentState
    data object Empty : RadarContentState                                // ningún avión en el aire en 25 km
    data class Error(val error: NearbyError) : RadarContentState         // con Reintentar
    data class Success(val flights: List<FlightCardUi>) : RadarContentState
}
```

| Estado | Cuándo | UI |
|---|---|---|
| Permiso necesario | Sin permiso | Explicación + «Permitir ubicación» |
| Permiso denegado | Denegado sin volver a preguntar | Explicación + «Abrir ajustes» |
| Localizando | Esperando la ubicación | Radar vacío con barrido + «Localizando…» |
| Cargando | Consultando la zona | Radar vacío con barrido + indicador |
| Vacío | `ac: []` o ninguno en el aire | Radar vacío + «Ningún avión sobre ti ahora mismo» + Refrescar |
| Error | `NearbyError` | Mensaje según el tipo + Reintentar |
| Éxito | Al menos un vuelo | Radar con aviones + tarjetas |

## Contratos de datos

### Endpoint

```text
GET https://api.adsb.lol/v2/point/{lat}/{lon}/{radiusNm}
```

### Respuesta (campos usados; el resto se ignora)

```json
{
  "ac": [
    {
      "hex": "348383",       // obligatorio; puede empezar por "~" (direcciones no ICAO)
      "flight": "IBB8AQ  ",  // opcional; espacios al final → trim; vacío → null
      "r": "EC-ONG",         // opcional; matrícula
      "t": "E295",           // opcional; tipo ICAO ("type" es otra cosa: la fuente del mensaje)
      "alt_baro": 1600,      // opcional; Int en pies **o** "ground"
      "baro_rate": 768,      // opcional; pies/minuto
      "gs": 166.0,           // opcional; nudos respecto al suelo
      "track": 359.31,       // opcional; rumbo en grados
      "dst": 2.507,          // NM desde el punto consultado (solo en /point)
      "dir": 347.3,          // grados desde el punto consultado (solo en /point)
      "squawk": "1000"       // opcional
    }
  ],
  "now": 1796152199568,
  "total": 13
}
```

Los campos extra del detalle (`tas`, `mach`, `wd`, `ws`, `mag_heading`) se definen en SPEC-0002 y van
en el mismo DTO.

### Dominio

```kotlin
data class GeoPoint(val lat: Double, val lon: Double)

data class NearbyArea private constructor(val center: GeoPoint, val radiusKm: Int) {
    val cacheKey: String
    companion object { fun around(location: GeoPoint, radiusKm: Int = 25): NearbyArea }  // redondea (RN-1)
}

data class Aircraft(
    val hex: String,
    val callsign: String?,
    val registration: String?,
    val typeCode: String?,
    val altitude: Altitude?,
    val verticalRateFpm: Int?,
    val groundSpeedKt: Double?,
    val trackDeg: Double?,
    val squawk: String?,
    val position: GeoPoint?,
    val telemetry: Telemetry,          // tas, mach, viento, mag_heading (SPEC-0002)
)

data class NearbyAircraft(val aircraft: Aircraft, val distanceKm: Double, val bearingDeg: Double)

sealed interface Altitude {
    data object OnGround : Altitude
    data class Barometric(val feet: Int) : Altitude
}

enum class FlightPhase { CLIMB, DESCENT, LEVEL, UNKNOWN }   // RN-4

// domain/repository
interface LocationRepository { suspend fun currentLocation(): Result<GeoPoint, LocationError> }
interface AircraftRepository {
    suspend fun nearby(area: NearbyArea): Result<List<NearbyAircraft>, DataError>
    suspend fun getAircraft(hex: String): Result<Aircraft?, DataError>   // SPEC-0002
}

// domain/usecase
class GetNearbyAircraftUseCase  // () → Result<List<NearbyAircraft>, NearbyError>  (RN-1..RN-3, RN-9)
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
    data object PermissionMissing : LocationError      // red de seguridad: la UI no debería llegar aquí
    data object Disabled : LocationError               // ubicación desactivada en el sistema
    data object Unavailable : LocationError            // sin fix dentro del timeout y sin última conocida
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
| Sin red | `Data(NoConnection)` | «Sin conexión. Revisa tu red.» |
| Timeout | `Data(Timeout)` | «El servicio está tardando demasiado.» |
| `429` | `Data(RateLimited)` | «Demasiadas consultas seguidas. Espera un momento.» |
| `5xx` / otro | `Data(Server)` | «El servicio no responde ahora mismo.» |
| JSON inválido | `Data(InvalidResponse)` | «Respuesta inesperada del servicio.» |

Los errores no se cachean. Un error de ruta en una tarjeta no es un error de pantalla: la tarjeta
muestra el indicativo en lugar de la ruta.

## Casos borde

- **Refrescar varias veces seguidas** → solo cuenta el último; los anteriores se cancelan. Si la zona y
  la caché son válidas, no hay red.
- **Refresco mientras la ubicación aún no ha respondido** → se cancela también la petición de
  ubicación.
- **El usuario concede el permiso desde el diálogo** → se lanza un refresco automáticamente.
- **El usuario revoca el permiso con la app en segundo plano** → al volver, el siguiente refresco
  devuelve `PermissionMissing` y la UI vuelve al estado Permiso necesario.
- **Emulador sin ubicación simulada** → `Unavailable`. El README explica cómo fijar una ubicación en el
  emulador.
- **Ubicación aproximada** → la distancia puede variar unos 1–3 km respecto a la real. El radar es
  orientativo y la distancia se muestra redondeada a 0,1 km.
- **Avión con `dst` pero sin `dir`** → se descarta (RN-3), porque no se puede situar en el radar.
- **Muchos vuelos (más de 30, cerca de un gran aeropuerto)** → la lista los muestra todos. En el radar,
  las etiquetas se ocultan si se solapan y solo quedan los iconos.
- **Indicativo con ceros** (`IBE0621`) → ruta con `IBE621` (RN-6).
- **Sin indicativo** → la tarjeta muestra la matrícula como título y no pide ruta.
- **Rotación** → el estado sigue en el ViewModel y no se relanza la consulta.
- **Volver del detalle** → la lista se conserva y no se refresca sola.

## Seguridad y privacidad

- **La ubicación del usuario es un dato personal.** Solo se pide la aproximada (`COARSE`), solo en
  primer plano y solo al usar la app. **Nunca** se registra en logs. Sale del dispositivo únicamente
  como parámetro, **ya redondeada a unos 1 km** (RN-1), hacia adsb.lol.
- No se persiste en disco. La clave de caché (posición redondeada) solo vive en memoria.
- Atribución ODbL visible (RF-12).

## Criterios de aceptación

- **CA-1**: La primera vez, la app explica y pide la ubicación aproximada. Si se deniega, lo indica y
  ofrece una salida.
- **CA-2**: Con el permiso, se ven el radar y una tarjeta por cada avión en el aire en 25 km, ordenadas
  por distancia.
- **CA-3**: Al refrescar dentro del tiempo de vida de la caché en la misma zona, no hay llamada de red;
  pasado ese tiempo, sí.
- **CA-4**: Refrescar mientras hay una consulta en curso cancela la anterior y solo se ven los datos de
  la última.
- **CA-5**: Al pulsar una tarjeta se abre el detalle de ese avión.
- **CA-6**: Se ven los estados de permiso, localizando, cargando, vacío, error y éxito.
- **CA-7**: La atribución de adsb.lol es visible.

## Tests requeridos

- **`NearbyAreaTest`** (domain, puro): redondeo, clave de caché y conversión a NM (RN-1, RN-2).
- **`FlightPhaseTest`**: los umbrales de RN-4, incluidos ±300 exactos.
- **`RouteCallsignTest`**: RN-6 (`IBE0621` → `IBE621`, `IBB8AQ`, `P1`, con espacios).
- **`GetNearbyAircraftUseCaseTest`** (MockK): la ubicación se convierte en el área correcta; filtro en
  el aire y radio; orden; propagación de `LocationError` y `DataError`; sin ubicación, no hay llamada al
  repositorio de aviones.
- **`TtlCacheTest`** y **`AircraftRepositoryImplTest`**: ver TESTING.md §3.
- **`AdsbLolMapperTest`** (fixtures `point_madrid.json`, `aircraft_edge_cases.json`, `empty.json`).
- **`RadarViewModelTest`** (Turbine + `StandardTestDispatcher`): permiso → refresco; estados; Reintentar;
  rutas que se rellenan después; **un refresco lento anterior nunca llega a la UI**.

## Dependencias

- ADR-0004 (caché), ADR-0005 (cancelación), ADR-0006 (adsb.lol) y ADR-0007 (ubicación).
- SPEC-0002 (detalle).

## Notas abiertas

Para que las decida el desarrollador al aprobar:

1. **TTL de la caché**: se propone **60 s** en lugar de 5 minutos. Un avión en crucero recorre unos 8 km
   por minuto: con 5 minutos, el radar mostraría aviones que ya no están encima. 60 s sigue evitando
   llamadas por refrescos seguidos y el límite de ráfaga (ADR-0004).
2. **Radio de 25 km**: se toma de la maqueta («RANGO: 25 KM»).
3. **Aviones en tierra excluidos (RN-3)**: alternativa, mostrarlos aparte. Se propone excluirlos porque
   no están «encima».
4. **Idioma**: textos solo en español.
