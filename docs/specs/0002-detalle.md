# SPEC-0002 - Detalle de un vuelo

## Estado

Approved — 2026-12-02

## Contexto

La app abre el detalle de un vuelo al pulsar una tarjeta de la pantalla principal (SPEC-0001), sea del
radar o de la búsqueda, o un avión del radar. La maqueta de Stitch (`DetailScreen`) es orientativa: foto
del avión, tarjeta de ruta y bloque de telemetría. Solo se muestra **lo que dan las APIs**.

La navegación transporta **solo el hex ICAO** (AGENTS.md §5). El detalle recupera el avión del
**último resultado del radar o de la búsqueda**, que está en memoria. Si ya no está, por ejemplo porque
Android mató el proceso, lo pide a `/v2/hex/{hex}`.

Comportamiento verificado contra las APIs reales el 2026-12-01:

| Petición | Resultado |
|---|---|
| `GET https://api.adsb.lol/v2/hex/348383` | `200`, mismo formato que `/point`, sin `dst` ni `dir`. Trae `tas`, `ias`, `mach`, `wd`, `ws` y `mag_heading` cuando el avión los emite |
| `GET https://vrs-standing-data.adsb.lol/routes/AZ/AZU8755.json` | `200` JSON con `airport_codes` y `_airports[]` (nombre, ICAO, IATA, ciudad) |
| Ruta inexistente o indicativo con ceros (`IBE0621`) | `404` con cuerpo HTML (ver SPEC-0001 RN-6) |
| `GET https://api.planespotters.net/pub/photos/hex/{hex}` sin User-Agent de contacto | `403`: «Server User-Agent strings must include a contact URL or email…» |
| La misma petición con `User-Agent: overHead/0.1 (+https://github.com/Vierco/overHead)` | `200` con `photos[]`, `cache-control: public, max-age=3600` |
| Avión sin foto | `200` con `"photos": []` |

## Objetivo

Mostrar con claridad quién es el avión que el usuario tiene encima, de dónde viene y adónde va, y cómo
vuela, con su foto atribuida. Cada parte se carga de forma independiente para que un fallo parcial no
deje la pantalla vacía.

## No objetivos

Aparecen en la maqueta, pero no se implementan:

- Favorito, compartir, alertas (campana) y «Seguimiento Radar 3D».
- **Horarios** (salida, llegada estimada, retrasos), **aerovía** (`UM744`) y **próximo fijo**: ninguna
  fuente abierta sin clave los ofrece.
- Número de vuelo comercial IATA (`IB3412`): la fuente solo da el indicativo ICAO.
- «Cenit alcanzado en X»: es una estimación; queda como posible mejora.
- Nombre comercial y logo de la aerolínea (SPEC-0001, No objetivos).
- Actualización en vivo de la telemetría.

## Usuarios / actores

- **Usuario**, que llega desde la pantalla principal (radar o búsqueda).
- **adsb.lol** (solo si el avión no está en memoria), **vrs-standing-data.adsb.lol** y
  **planespotters.net**.

## Requisitos funcionales

- **RF-1**: La ruta de navegación es `Detail(hex: String)`. `DetailViewModel` lee el hex de
  `SavedStateHandle`.
- **RF-2**: El avión se obtiene con `GetAircraftUseCase(hex)`:
  1. Primero del **índice en memoria** de los últimos resultados del radar y de la búsqueda. Si viene
     del radar, incluye su distancia al usuario.
  2. Si no está, de **`/v2/hex/{hex}`**. En ese caso no hay distancia: se muestra «—».
  3. Si tampoco aparece ahí, el estado es **No encontrado**.
- **RF-3**: La **cabecera** muestra el botón «Volver», que regresa a la pantalla principal en el modo
  en que estaba, y como título el indicativo, la matrícula o el hex, por ese orden de preferencia.
- **RF-4**: **Foto** (`thumbnail_large`) con la atribución **«Foto: {photographer}»** debajo. Al
  pulsarla se abre `link` en el navegador.
- **RF-5**: **Tarjeta de ruta**:
  - Código ICAO de la aerolínea (SPEC-0001 RN-7) en un distintivo de texto, sin logo.
  - `IATA origen → IATA destino`, con los nombres de los aeropuertos debajo.
  - Fase de vuelo (SPEC-0001 RN-4).
  - Indicativo y squawk.
  - Etiqueta **«Ruta estimada»**, porque la fuente es colaborativa y no un plan de vuelo.
- **RF-6**: **Telemetría**. Cada dato aparece solo si existe; si falta, se oculta la línea o se muestra
  «—»:

| Bloque | Valor principal | Detalle |
|---|---|---|
| Altitud | `34.000 ft` | Nivel de vuelo `FL340`; tasa vertical y fase (`↑ +1.200 fpm · Ascenso`) |
| Velocidad respecto al suelo | `465 kt (861 km/h)` | TAS `440 kt` · Mach `0,78` · Viento `260° / 24 kt` |
| Distancia a ti | `4,2 km` | Solo si viene del radar (no en búsqueda ni tras `/v2/hex`) |
| Rumbo | `042° (Noreste)` | Rumbo magnético si existe `mag_heading`; si no, `track` |
| Identificación | Matrícula · tipo ICAO · hex | — |

- **RF-7**: En el estado Error del avión hay un botón **Reintentar** que relanza RF-2.

## Requisitos no funcionales

- **RNF-1**: La ruta y la foto se lanzan con `async` en `viewModelScope`. El fallo de una no cancela la
  otra: ambas devuelven `Result` y nunca lanzan.
- **RNF-2**: La ruta se busca primero en la **caché de rutas de sesión** que ya llenaron las tarjetas de la pantalla principal
  (ADR-0004), así que normalmente no hay petición.
- **RNF-3**: El cliente de planespotters añade su User-Agent con un interceptor propio. Los clientes de
  adsb.lol no lo llevan.
- **RNF-4**: La imagen se carga con Coil (`AsyncImage`), con placeholder y estado de error.
- **RNF-5**: El estado sobrevive a la rotación (ViewModel) y a la muerte del proceso (hex en
  `SavedStateHandle` + RF-2.2).
- **RNF-6**: Las conversiones de unidades son funciones puras testeadas: kt → km/h (× 1,852), ft → FL
  (÷ 100, redondeado) y grados → punto cardinal (8 sectores).

## Reglas de negocio

- **RN-1 (validación del hex)**: `^~?[0-9a-f]{6}$`, sin distinguir mayúsculas. Un hex inválido en la
  ruta de navegación lleva a **No encontrado** sin hacer ninguna petición.
- **RN-2 (índice en memoria)**: `AircraftRepositoryImpl` mantiene un índice `hex → AircraftSnapshot`
  (avión + distancia opcional) con el **último** resultado del radar **y** el último de la búsqueda,
  vengan de caché o de red.
  - Cada consulta con éxito reemplaza su parte del índice.
  - Si un hex está en las dos, gana el del radar, porque lleva la distancia.
- **RN-3 (antigüedad)**: el detalle es una foto fija de la última consulta (radar o búsqueda). No se
  actualiza solo.
- **RN-4 (ruta)**: como en SPEC-0001 RN-5 y RN-6. Origen = primer elemento de `_airports`; destino =
  último. Con menos de dos aeropuertos, no disponible. Un `404` significa **no disponible**, no error.
- **RN-5 (foto)**: solo si el hex no empieza por `~`. Se usa `/pub/photos/hex/{hex}` y la primera foto
  de `photos`. Con la lista vacía, no disponible.
- **RN-6 (enlace externo)**: `link` solo se abre si es `https` y su host termina en `planespotters.net`.
- **RN-7 (rumbo cardinal)**: 8 sectores de 45° centrados en N, NE, E, SE, S, SO, O y NO.
  `337,5 ≤ x < 22,5` es Norte.

## Estados de UI

```kotlin
data class DetailUiState(
    val aircraft: AircraftState = AircraftState.Loading,
    val route: SectionState<Route> = SectionState.Loading,
    val photo: SectionState<AircraftPhoto> = SectionState.Loading,
)

sealed interface AircraftState {
    data object Loading : AircraftState
    data class Loaded(val detail: FlightDetailUi) : AircraftState
    data object NotFound : AircraftState                       // «Este avión ya no está emitiendo»
    data class Error(val error: DataError) : AircraftState      // con Reintentar
}

sealed interface SectionState<out T> {
    data object Loading : SectionState<Nothing>
    data class Available<T>(val value: T) : SectionState<T>
    data object Unavailable : SectionState<Nothing>            // sin dato, 404 o error
}
```

- Si el avión está en `Loading`, `NotFound` o `Error`, no se muestran las secciones de ruta y foto.
- Si la ruta o la foto no están disponibles, se muestra «Ruta no disponible» o un marcador sin foto,
  sin Reintentar propio.

## Contratos de datos

### adsb.lol (hex): mismo DTO que SPEC-0001, más estos campos

```json
{
  "tas": 244,            // opcional; velocidad verdadera, kt
  "mach": 0.376,         // opcional
  "wd": 355,             // opcional; dirección del viento, grados
  "ws": 12,              // opcional; velocidad del viento, kt
  "mag_heading": 274.57  // opcional; rumbo magnético
}
```

### Rutas (vrs-standing-data.adsb.lol, CC0)

```text
GET https://vrs-standing-data.adsb.lol/routes/{prefix2}/{callsignNormalizado}.json
```

```json
{
  "callsign": "AZU8755",
  "airline_code": "AZU",
  "airport_codes": "LEMD-SBKP",
  "_airports": [
    { "name": "Madrid Barajas International Airport", "icao": "LEMD", "iata": "MAD", "location": "Madrid" },
    { "name": "Viracopos International Airport", "icao": "SBKP", "iata": "VCP", "location": "Campinas" }
  ]
}
```

`_airports` se mapea con `@SerialName("_airports")` y todos sus campos son opcionales.

### Fotos (planespotters.net)

```text
GET https://api.planespotters.net/pub/photos/hex/{hex}
User-Agent: overHead/<versionName> (+https://github.com/Vierco/overHead)
```

```json
{
  "photos": [
    {
      "id": "1974717",
      "thumbnail":       { "src": "https://t.plnspttrs.net/…_t.jpg",   "size": { "width": 200, "height": 112 } },
      "thumbnail_large": { "src": "https://t.plnspttrs.net/…_280.jpg", "size": { "width": 498, "height": 280 } },
      "link": "https://www.planespotters.net/photo/1974717/…?utm_source=api",
      "photographer": "Lukas Schmid"
    }
  ]
}
```

### Dominio

```kotlin
data class Telemetry(
    val trueAirspeedKt: Int?,
    val mach: Double?,
    val wind: Wind?,             // solo si están wd y ws
    val magneticHeadingDeg: Double?,
)
data class Wind(val directionDeg: Int, val speedKt: Int)

data class Airport(val icao: String?, val iata: String?, val name: String?, val city: String?)
data class Route(val origin: Airport, val destination: Airport)
data class AircraftPhoto(val imageUrl: String, val photographer: String, val pageUrl: String)

interface RouteRepository { suspend fun getRoute(callsign: String): Result<Route?, DataError> }
interface PhotoRepository { suspend fun getPhoto(hex: String): Result<AircraftPhoto?, DataError> }

class GetAircraftUseCase  // (hex) → Result<AircraftSnapshot, DetailError>; AircraftSnapshot = Aircraft + distanceKm?
class GetRouteUseCase     // (callsign) → Result<Route?, DataError>  (normaliza según SPEC-0001 RN-6)
class GetPhotoUseCase     // (hex) → Result<AircraftPhoto?, DataError>; null sin petición si el hex empieza por "~"

sealed interface DetailError {
    data object NotFound : DetailError
    data class Data(val error: DataError) : DetailError
}
```

## Errores

| Situación | Resultado |
|---|---|
| Avión ni en memoria ni en `/v2/hex` (`ac: []`) | `NotFound` → «Este avión ya no está emitiendo» |
| Hex inválido en la ruta de navegación | `NotFound`, sin red |
| Error de red al pedir el avión | `DetailError.Data` → mensaje + Reintentar |
| Ruta `404` | `Success(null)` → «Ruta no disponible» |
| Ruta o foto con error de red, `403` o JSON inválido | `Unavailable`; se registra el tipo de error, sin payload |
| Foto con `photos: []` | `Success(null)` → sin foto |
| La imagen no carga en Coil | Placeholder de error; la atribución se mantiene |

## Casos borde

- **Muerte del proceso** en el detalle → se recupera el hex de `SavedStateHandle`, la memoria está
  vacía y se pide a `/v2/hex`, sin distancia.
- El avión aterrizó o dejó de emitir antes de restaurar → `NotFound`.
- Sin indicativo → ruta `Unavailable` sin petición; el título es la matrícula.
- Hex `~xxxxxx` → foto `Unavailable` sin petición.
- `photographer` vacío → «Foto: planespotters.net».
- Falta `thumbnail_large` → se usa `thumbnail`; si tampoco existe, no hay foto.
- Ruta con escalas → solo primer y último aeropuerto.
- Aeropuerto sin IATA → ICAO; sin ninguno, el nombre.
- `wd` sin `ws` (o al revés) → no se muestra el viento.
- Salir del detalle con ruta o foto en curso → `viewModelScope` las cancela junto con sus peticiones
  HTTP.
- Rotación → no se repiten peticiones.

## Seguridad y privacidad

- El User-Agent de planespotters lleva como contacto la URL pública del repositorio, sin datos
  personales.
- El hex se valida (RN-1) y el enlace externo también (RN-6).
- La atribución al fotógrafo se muestra siempre junto a la foto.
- Las condiciones completas de planespotters no se han podido leer de forma automática (`403`). Ver
  Notas abiertas.

## Criterios de aceptación

- **CA-1**: Al pulsar una tarjeta (del radar o de la búsqueda) se abre el detalle de ese avión.
- **CA-2**: Se muestran foto atribuida, ruta estimada, altitud con FL, velocidad, distancia y rumbo
  cuando existen.
- **CA-3**: Si falla la ruta o la foto, el resto del detalle se ve igual.
- **CA-4**: Rotar o restaurar tras la muerte del proceso muestra el mismo avión o «ya no está
  emitiendo».
- **CA-5**: La navegación solo transporta el hex.

## Tests requeridos

- **`GetAircraftUseCaseTest`** (MockK):
  - En memoria, sin llamada a `/hex`.
  - No en memoria, pero encontrado por hex.
  - No encontrado en ninguno.
  - Hex inválido, sin llamar al repositorio.
  - `DataError` propagado.
- **`GetPhotoUseCaseTest`**: un hex que empieza por `~` no llama al repositorio.
- **`GetRouteUseCaseTest`**: normaliza el indicativo antes de llamar.
- **`UnitsTest`** (puro): kt → km/h, FL y punto cardinal en los límites de cada sector.
- **Mappers con fixtures**: `hex_348383.json` (telemetría), `routes/azu8755.json`,
  `planespotters/hex_3450d8.json` y `planespotters/empty.json`.
- **`RouteRepositoryImplTest`**: `404` da `Success(null)`; 5xx da `Server`; el segundo acceso usa la
  caché de sesión.
- **`DetailViewModelTest`** (Turbine):
  - Lee el hex de `SavedStateHandle`.
  - Ruta y foto en paralelo con retrasos distintos.
  - Falla la ruta y la foto se muestra.
  - `NotFound`.
  - Reintentar.

## Dependencias

- SPEC-0001 (origen de la navegación, índice en memoria, normalización del indicativo y fase de vuelo).
- ADR-0003 (Retrofit, tres hosts), ADR-0004 (cachés) y ADR-0006 (fuentes).
- Coil 3 (`coil-compose`, `coil-network-okhttp`).

## Notas abiertas

1. **Condiciones de planespotters**: su página de la API devuelve `403` a peticiones automáticas. El
   desarrollador las revisa en el navegador y confirma que la atribución de RF-4 basta.
