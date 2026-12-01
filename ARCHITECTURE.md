# ARCHITECTURE.md

Arquitectura de overHead: **Clean Architecture + MVVM en un único módulo Gradle `:app`**, con las capas
Data, Domain y Presentation separadas por **paquetes** (ADR-0001).

La app tiene dos pantallas:

- **Principal**: un radar orientativo, la caja «Búsqueda por ICAO» y una tarjeta por vuelo (cercano o
  encontrado). Al buscar, el radar se pliega.
- **Detalle**: los datos de un vuelo, su ruta y su foto.

---

## 1. Estructura del proyecto

```text
/overHead
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── kotlin/<paquete>/
│   │   │   │   ├── OverHeadApplication.kt     ← @HiltAndroidApp
│   │   │   │   ├── MainActivity.kt            ← @AndroidEntryPoint, edge-to-edge, NavHost
│   │   │   │   │
│   │   │   │   ├── domain/                    ← Kotlin puro
│   │   │   │   │   ├── query/                 ← CallsignQuery (normalización y validación del indicativo)
│   │   │   │   │   ├── model/                 ← Aircraft, Altitude, GeoPoint, NearbyArea, Route, Airport, AircraftPhoto
│   │   │   │   │   ├── repository/            ← Ports: AircraftRepository, RouteRepository, PhotoRepository, LocationRepository
│   │   │   │   │   ├── usecase/               ← GetNearbyAircraftUseCase, SearchFlightUseCase, GetAircraftUseCase, GetRouteUseCase, GetPhotoUseCase
│   │   │   │   │   └── error/                 ← DataError, LocationError, NearbyError, DetailError
│   │   │   │   │
│   │   │   │   ├── data/
│   │   │   │   │   ├── remote/                ← Servicios Retrofit + DTOs @Serializable
│   │   │   │   │   ├── mapper/                ← DTO → dominio (funciones explícitas)
│   │   │   │   │   ├── cache/                 ← TtlCache (memoria, TTL, Mutex) + índice por hex
│   │   │   │   │   ├── location/              ← FusedLocationRepository (Play Services)
│   │   │   │   │   └── repository/            ← Implementaciones de los ports
│   │   │   │   │
│   │   │   │   ├── presentation/
│   │   │   │   │   ├── main/                  ← MainScreen, MainContent, MainViewModel, MainUiState (radar + búsqueda)
│   │   │   │   │   ├── detail/                ← DetailScreen, DetailContent, DetailViewModel, DetailUiState
│   │   │   │   │   ├── navigation/            ← Rutas type-safe + NavHost
│   │   │   │   │   ├── components/            ← RadarScope, FlightCard, estados de pantalla, formateadores
│   │   │   │   │   └── theme/                 ← Tema Material 3 y tokens de DESIGN.md
│   │   │   │   │
│   │   │   │   ├── di/                        ← Módulos Hilt
│   │   │   │   └── core/                      ← Result, DispatcherProvider (Kotlin puro)
│   │   │   │
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml            ← INTERNET + ACCESS_COARSE_LOCATION
│   │   │
│   │   ├── test/                              ← Tests JVM (replican la estructura de main)
│   │   │   ├── kotlin/<paquete>/...
│   │   │   └── resources/fixtures/            ← Respuestas reales de las APIs
│   │   └── androidTest/                       ← Tests de UI Compose (opcionales)
│   └── build.gradle.kts
│
├── docs/
│   ├── specs/                                 ← Especificaciones funcionales
│   ├── adr/                                   ← Decisiones aprobadas
│   └── rfc/                                   ← Propuestas
├── gradle/libs.versions.toml                  ← Catálogo de versiones
└── settings.gradle.kts
```

---

## 2. Capas

### Domain

Contiene el núcleo de la app:

- Modelos.
- La **zona de consulta** (`NearbyArea`: posición redondeada + radio), que es la clave de caché.
- Reglas de negocio puras: qué avión cuenta como «encima», en qué fase de vuelo está y cómo se normaliza
  un indicativo para la ruta.
- Interfaces de repositorio (ports), **también la de ubicación**.
- Casos de uso y errores tipados.

Domain:

- Es **Kotlin puro**. Prohibido importar `android.*`, `androidx.*`, Play Services, Retrofit, OkHttp,
  `kotlinx.serialization` o Hilt.
- Puede usar `kotlinx.coroutines`, la librería estándar (`kotlin.time`) y `javax.inject.Inject`, que es
  JSR-330 (AGENTS.md §4).
- Solo depende de `core`, que también es Kotlin puro.

### Data

Contiene:

- Servicios Retrofit y DTOs con campos opcionales.
- Mappers explícitos de DTO a dominio.
- `TtlCache`: caché en memoria con TTL (ADR-0004).
- Implementación de ubicación con Play Services (ADR-0007).
- Implementaciones de los ports.
- Traducción de excepciones a `DataError` y `LocationError`.

Data no expone DTOs ni tipos de Play Services hacia fuera.

### Presentation

Contiene:

- Pantallas Compose. Cada una tiene un *Screen*, que conoce el ViewModel, y un *Content* stateless con
  estado y callbacks.
- ViewModels (`@HiltViewModel`) con `UiState` inmutable expuesto como `StateFlow`.
- El flujo de **petición del permiso** de ubicación: es de Android y vive en la UI. El ViewModel solo
  recibe el resultado como evento.
- La animación decorativa del radar, que es solo visual y no tiene datos ni lógica.
- Los formateadores de unidades para mostrar en pantalla (pies, FL, nudos, km/h, km, puntos cardinales).

No contiene lógica de negocio ni acceso a red, caché o ubicación.

### DI (`di/`)

- Es el único paquete que conoce todas las capas.
- Usa `@Binds` para ligar cada port con su implementación y `@Provides` para `Json`, OkHttp, Retrofit,
  los servicios, `FusedLocationProviderClient`, `TimeSource` y `DispatcherProvider`.

### Core (`core/`)

- Contiene `Result<T, E>` y `DispatcherProvider`.
- Es Kotlin puro y no contiene lógica de negocio.

---

## 3. Dependencias permitidas

```text
presentation ──→ domain ←── data
      │             │          │
      └──────→    core   ←─────┘

di ──→ todas (construye el grafo)
```

| Desde | Puede importar | Nunca |
|---|---|---|
| `domain` | `core`, `kotlinx.coroutines`, `kotlin.*`, `javax.inject` | `data`, `presentation`, `di`, Android, Play Services, Retrofit, OkHttp, serialization, Hilt |
| `data` | `domain`, `core`, Retrofit, OkHttp, serialization, Play Services Location | `presentation` |
| `presentation` | `domain`, `core`, Compose, AndroidX, Hilt (ViewModel), Coil | `data` |
| `di` | todo | — |
| `core` | `kotlin.*`, `kotlinx.coroutines` | todo lo demás |

> **Nota sobre `core`:** AGENTS.md §2 dice que «`domain` no depende de nadie» y a la vez sitúa `Result`
> en `core`. Este documento lo interpreta así: `core` es un núcleo transversal de Kotlin puro y `domain`
> puede depender de él. Ninguna otra dependencia de `domain` está permitida.

---

## 4. Flujos principales

### Búsqueda por indicativo (SPEC-0001)

```text
MainContent ──onQueryChange / onSearch / onRetry / onBackToRadar──▶ MainViewModel
                                                              │  queryText + debounce(300 ms) + submits
                                                              │  + distinctUntilChanged + flatMapLatest  (ADR-0005)
                                                              ▼
                                                  CallsignQuery.parse  → inválida: ayuda, sin red
                                                  SearchFlightUseCase
                                                    1. AircraftRepository.byCallsign(query)
                                                          ├─ TtlCache válida ──▶ resultado (sin red)
                                                          └─ si no ──▶ /v2/callsign ──▶ mapper ──▶ caché
                                                    2. vacío y pocas cifras → un reintento con ceros (IBE654 → IBE0654)
                                                    3. filtro «en vuelo» + orden
```

### Radar (SPEC-0001)

```text
MainContent ──onRefresh / onRetry / onPermissionResult──▶ MainViewModel
                                                              │  refreshRequests (SharedFlow)
                                                              │  + flatMapLatest            (ADR-0005)
                                                              ▼
                                                  GetNearbyAircraftUseCase
                                                    1. LocationRepository.currentLocation()   (ADR-0007)
                                                    2. NearbyArea.around(location, 50 km)     → clave de caché
                                                    3. AircraftRepository.nearby(area)
                                                          ├─ TtlCache válida ──▶ resultado (sin red)
                                                          └─ si no ──▶ /v2/point ──▶ mapper ──▶ caché
                                                    4. filtro «en el aire» + orden por distancia
                                                              │
                              para cada vuelo con indicativo, en paralelo y con concurrencia limitada:
                                                  GetRouteUseCase ──▶ RouteRepository (caché de sesión)
```

Cada búsqueda nueva cancela la anterior y cada refresco nuevo cancela el anterior, **por
construcción**. Son dos flujos independientes:

- En la búsqueda, `flatMapLatest` cancela la llamada HTTP en curso.
- En el radar, cancela además la petición de ubicación y las cargas de ruta pendientes.

Ningún resultado viejo puede llegar al `UiState` (ADR-0005).

### Detalle (SPEC-0002)

```text
NavHost ──Detail(hex)──▶ DetailViewModel (SavedStateHandle["hex"])
                              ├─ GetAircraftUseCase(hex)   → índice en memoria; si no está, /v2/hex/{hex}
                              │        └─ con el avión cargado, en paralelo (async):
                              ├─ GetRouteUseCase(callsign) → caché de rutas (ya cargada por las tarjetas) o red
                              └─ GetPhotoUseCase(hex)      → planespotters
```

La ruta y la foto son **opcionales e independientes**: si una falla, el resto del detalle se muestra
igual.

---

## 5. Concurrencia

- Se usa `viewModelScope`. Nada de `GlobalScope`.
- La red y el parseo van en `dispatchers.io`, inyectado mediante `DispatcherProvider`.
- Las cachés protegen su estado con un `Mutex` (ADR-0004).
- Las rutas de las tarjetas se cargan en paralelo con un **límite de 4 peticiones simultáneas**
  (`Semaphore`), para no saturar la fuente cuando hay muchos vuelos.
- `CancellationException` se relanza siempre. En `data` está prohibido `runCatching` sobre código
  `suspend`.

---

## 6. Referencias

- ADR-0001 (módulo único), ADR-0002 (Hilt), ADR-0003 (Retrofit), ADR-0004 (caché), ADR-0005
  (cancelación), ADR-0006 (adsb.lol) y ADR-0007 (ubicación).
- SPEC-0001 (pantalla principal: radar y búsqueda) y SPEC-0002 (detalle).
- AGENTS.md §2, §4 y §5.
