# Aplicación MVP para la prueba técnica de **IBERIA**

![Logo de overHead: un pin de ubicación con un avión](docs/assets/overhead-logo.svg)

## overHead

**Identifica en tiempo real los vuelos que cruzan el cielo sobre tu posición.**\
Radar de los vuelos que pasan sobre ti, búsqueda por indicativo ICAO y detalle de cada vuelo.

`Android nativo` · `Kotlin` · `Jetpack Compose` · `Clean Architecture + MVVM` · `Hilt` · `Retrofit` ·
`Coroutines/Flow` · `149 tests`

| Radar y vuelos cercanos | Detalle de un vuelo |
|---|---|
| ![Radar sobre Madrid-Barajas con 15 vuelos en rango y la tarjeta del vuelo en cabecera](docs/assets/screenshot-radar.png) | ![Detalle del vuelo IBE09FF: foto con su autor, matrícula, squawk y telemetría ADS-B](docs/assets/screenshot-detail.png) |

---

## Índice

1. [Qué hace la app](#qué-hace-la-app)
2. [Por qué existe](#por-qué-existe)
3. [Tecnologías](#tecnologías)
4. [Arquitectura](#arquitectura)
5. [Patrones y decisiones de diseño](#patrones-y-decisiones-de-diseño)
6. [Concurrencia y cancelación](#concurrencia-y-cancelación)
7. [Caché](#caché)
8. [API pública y atribuciones](#api-pública-y-atribuciones)
9. [Cómo ejecutar](#cómo-ejecutar)
10. [Tests](#tests)
11. [Requisitos de la prueba](#requisitos-de-la-prueba)
12. [Calidad, seguridad y accesibilidad](#calidad-seguridad-y-accesibilidad)
13. [Limitaciones conocidas](#limitaciones-conocidas)
14. [Qué haría con más tiempo](#qué-haría-con-más-tiempo)
15. [Documentación del proyecto](#documentación-del-proyecto)

---

## Qué hace la app

**overHead** muestra los aviones que están volando **ahora mismo encima de ti** y te deja buscar cualquier vuelo
del mundo por su indicativo.

| Pantalla | Qué ofrece |
|---|---|
| **Bienvenida** (solo la primera vez) | Explica qué es la app y para qué pide la ubicación. Después, accesible desde el botón «?» |
| **Radar** (pantalla principal) | Radar de **50 km** alrededor de tu posición, al estilo de una pantalla de control aéreo: cada avión es una posición con su vector de rumbo y una etiqueta (`IBE3412 FL340`). Debajo, una tarjeta por vuelo, ordenadas por distancia, y destacado el que tienes «en cabecera» |
| **Búsqueda por ICAO** (en la misma pantalla) | Escribe un indicativo (`IBE0654`) y aparece el vuelo esté donde esté. El radar se pliega mientras buscas y vuelve con «Volver al radar» |
| **Detalle** | Foto del avión con el nombre del fotógrafo, ruta estimada (`MAD → BIO`) y telemetría ADS-B: altitud y nivel de vuelo, tasa de ascenso o descenso, velocidad (kt y km/h), velocidad verdadera, Mach, viento, distancia a ti, rumbo y punto cardinal, matrícula, tipo y squawk |

El refresco es **manual** (deslizar o botón): sin polling, para respetar el cupo de la API.

## Por qué existe

Es la solución a una **prueba técnica para un puesto de Senior Android Developer en IBERIA**. El enunciado pide
una app sencilla que consuma una API pública y demuestre **buenas prácticas de arquitectura, concurrencia, caché
y testing**:

- una primera pantalla con un campo de texto que busque contra la API y muestre los resultados en una lista;
- que una búsqueda nueva **cancele la petición en curso** sin mostrar resultados antiguos;
- una pantalla de detalle;
- una **caché por query con caducidad**;
- capas **Data, Domain y Presentation**;
- **Jetpack Compose**;
- tests de Domain (con repositorios mockeados) y de Data (caché), y opcionalmente de Presentation.

Elegí la aeronáutica porque encaja con la empresa y porque plantea problemas reales de concurrencia: datos en vivo
que cambian cada segundo, una API con límite de uso y varias fuentes que se cargan a la vez. Es un **MVP**:
hace pocas cosas, pero con el rigor de una app de producción. La tabla
[Requisitos de la prueba](#requisitos-de-la-prueba) indica dónde se cumple cada punto.

## Tecnologías

| Área | Tecnología | Versión | Por qué |
|---|---|---|---|
| Lenguaje | Kotlin | 2.4.21 | Estándar en Android. Se usa 2.4 y no 2.5 porque Hilt 2.60 aún no lee los metadatos de Kotlin 2.5 |
| UI | Jetpack Compose + Material 3 | BOM 2026.11.01 | UI declarativa; el enunciado exige Compose |
| Navegación | Navigation Compose (rutas type-safe) | 2.10.2 | Rutas `@Serializable` comprobadas por el compilador |
| Ciclo de vida | Lifecycle ViewModel / runtime-compose | 2.11.1 | `viewModelScope` y `collectAsStateWithLifecycle()` |
| Inyección de dependencias | Hilt (Dagger) | 2.60.1 | Estándar de Android, grafo validado al compilar |
| Red | Retrofit + OkHttp | 3.0.0 / 5.5.1 | Funciones `suspend`: cancelar la corrutina cancela la petición |
| Serialización | kotlinx.serialization | 1.13.0 | Sin reflexión, DTOs nulables fieles a la API |
| Concurrencia | Kotlin Coroutines + Flow | 1.11.0 | `flatMapLatest`, `debounce`, `StateFlow`, `channelFlow` |
| Imágenes | Coil 3 | 3.6.3 | Carga de la foto del avión con placeholder y caché |
| Ubicación | Play Services Location (Fused) | 21.4.0 | Ubicación aproximada, cancelable y fiable en el emulador |
| Persistencia | DataStore Preferences | 1.3.0 | Solo guarda «bienvenida vista» |
| Tests | JUnit 4, `kotlin.test`, MockK, kotlinx-coroutines-test, Turbine | 4.13.2 / 1.14.13 / 1.11.0 / 1.2.1 | Tiempo virtual, sin `delay` ni red reales |
| Estilo | ktlint (plugin de Gradle) | 1.8.0 | `ktlintCheck` en cada entrega |
| Build | AGP (Kotlin integrado) + Gradle | 9.5.3 / 9.6.0 | Catálogo de versiones único en `gradle/libs.versions.toml` |

**SDK:** `minSdk` 26 (Android 8.0), `targetSdk` 37 y `compileSdk` 37.2 (Android 17). Esta última la exige
Compose 1.13.

## Arquitectura

**Clean Architecture + MVVM en un único módulo `:app`, con las capas separadas por paquetes**
([ADR-0001](docs/adr/0001-modulo-unico-por-paquetes.md)):

```text
com.alvarez.overhead
├── domain/          Kotlin puro: el núcleo de la app
│   ├── model/       Aircraft, Altitude, NearbyArea, Route, AircraftPhoto, FlightPhase, unidades…
│   ├── query/       CallsignQuery (normalización y validación), Callsigns, AircraftHex
│   ├── repository/  Ports: AircraftRepository, RouteRepository, PhotoRepository, LocationRepository, OnboardingRepository
│   ├── usecase/     GetNearbyAircraft, SearchFlight, GetAircraft, GetRoute, GetPhoto, IsWelcomeSeen, MarkWelcomeSeen
│   └── error/       DataError, LocationError, NearbyError, DetailError (sealed)
├── data/
│   ├── remote/      Servicios Retrofit, DTOs, safeApiCall (excepción → DataError), User-Agent
│   ├── mapper/      DTO → dominio, explícitos y probados con respuestas reales
│   ├── cache/       TtlCache (TTL + Mutex), CachePolicy, AircraftIndex (memoria del detalle)
│   ├── location/    FusedLocationRepository
│   ├── local/       DataStoreOnboardingRepository
│   └── repository/  Implementaciones de los ports (red + caché)
├── presentation/
│   ├── main/        Radar + búsqueda: MainScreen, MainContent, MainViewModel, MainUiState, reductores
│   ├── detail/      DetailScreen, DetailContent, DetailViewModel
│   ├── about/       Bienvenida / «Acerca de»
│   ├── navigation/  Rutas type-safe, NavHost, RootViewModel (destino inicial)
│   ├── components/  RadarScope, FlightCard, CallsignSearchField, skeletons, formateo
│   └── theme/       Tema Material 3 con los tokens de DESIGN.md
├── di/              Módulos Hilt: el único sitio que conoce todas las capas
└── core/            Result<T, E> y DispatcherProvider
```

**Reglas de dependencia:**

```text
presentation ──→ domain ←── data          di ──→ todas (construye el grafo)
       └────────→ core ←────────┘
```

- `domain` es **Kotlin puro**: no importa nada de Android, Retrofit, OkHttp, serialization ni Hilt. Solo usa
  `javax.inject.Inject` (JSR-330).
- `presentation` **no conoce `data`**: ni DTOs, ni servicios, ni cachés.
- `data` implementa los ports de `domain` y no deja salir sus DTOs.

**Flujo de una búsqueda:**

```text
CallsignSearchField ─▶ MainViewModel ─(debounce + flatMapLatest)─▶ SearchFlightUseCase
                                                                     │  CallsignQuery: normaliza y valida
                                                                     ▼
                                                     AircraftRepository (port)
                                                                     │
                                         AircraftRepositoryImpl ─┬─ TtlCache válida ──▶ resultado sin red
                                                                 └─ si no ──▶ Retrofit ──▶ mapper ──▶ caché
```

## Patrones y decisiones de diseño

| Patrón | Cómo se aplica |
|---|---|
| **Clean Architecture / Ports & Adapters** | `domain` define las interfaces (ports) y `data` las implementa (adapters): Retrofit, DataStore, Play Services. Cambiar de proveedor de vuelos solo toca `data` |
| **Use cases** | Una clase por acción (`SearchFlightUseCase`…), con las reglas de negocio: filtrar los aviones en vuelo, ordenar, reintentar con ceros (`IBE654` → `IBE0654`), validar el hex… |
| **Repository** | Combina red y caché en memoria y oculta de dónde viene el dato |
| **MVVM + flujo unidireccional** | Evento → ViewModel → use case → `UiState` inmutable (`StateFlow`) → Compose |
| **Reductores (máquina de estados)** | Cada flujo emite actualizaciones parciales (`Started`, `Loaded`, `RouteResolved`…) que una función pura `reduce` convierte en estado. Es fácil de leer y de probar |
| **Result tipado** | `Result<T, E>` con errores `sealed` en lugar de excepciones para el flujo normal. `CancellationException` se relanza siempre |
| **Value objects** | `CallsignQuery` (solo se construye ya normalizado y validado, así que es seguro usarlo en una URL) y `NearbyArea` (posición redondeada, que hace de clave de caché) |
| **Cache-aside con TTL** | Se consulta la caché; si no es válida, se va a red y se guarda. Los errores no se cachean |
| **Inyección de dependencias** | Hilt. Dispatchers, reloj (`TimeSource`, `Clock`) y DataStore se inyectan para poder sustituirlos en tests |
| **State hoisting** | Cada pantalla tiene un `Screen`, conectado al ViewModel, y un `Content` sin estado (estado + callbacks), que es el que usan las previews |
| **Navegación type-safe con solo el identificador** | El detalle recibe únicamente el hex ICAO y lo lee de `SavedStateHandle`, así que sobrevive a la muerte del proceso |
| **Spec-Driven Development** | Cada funcionalidad parte de una spec y cada decisión técnica, de un ADR ([docs](#documentación-del-proyecto)) |

## Concurrencia y cancelación

- **Cada búsqueda nueva cancela la anterior por construcción**, con `flatMapLatest`
  ([ADR-0005](docs/adr/0005-cancelacion-flatmaplatest.md)). Al llegar una query nueva se cancela la corrutina de
  la anterior, y con ella su **petición HTTP** (Retrofit `suspend` → OkHttp). Una corrutina cancelada no puede
  emitir, así que **sus resultados nunca llegan a la UI**. No hay `Job`s guardados a mano ni comprobaciones de
  «¿sigue siendo la última?».
- **Debounce de 300 ms**, búsqueda inmediata con la acción del teclado y `distinctUntilChanged` para no repetir
  la misma query normalizada. Vaciar la caja o pulsar «Volver al radar» cancela al instante.
- **El radar tiene su propio flujo**, independiente: un refresco cancela el anterior, incluida la **petición
  de ubicación** (`CancellationToken` de Play Services) y las rutas pendientes. Buscar no cancela el radar.
- **En el detalle**, la ruta y la foto se piden **en paralelo** (`channelFlow` + `launch`). Si una falla, la
  otra se muestra igual, y se cancelan al salir o al reintentar.
- Las rutas de las tarjetas se cargan en paralelo con un máximo de **4 a la vez** (`Semaphore`).
- **Dispatchers inyectados** (`DispatcherProvider`): nada de `Dispatchers.IO` fijo en el código.
- Lo cubren tests con tiempo virtual: una búsqueda lenta anterior y un refresco lento anterior **nunca** llegan
  a la UI, y el mock comprueba que su petición recibió la cancelación.

## Caché

- **En memoria, por query, con un TTL de 2 minutos** ([ADR-0004](docs/adr/0004-cache-memoria-ttl.md)). Si hay
  un resultado válido, se devuelve **sin llamada de red**; si ha caducado, se va a red y **se actualiza**.
- **Claves por query:**
  - **Búsqueda:** el indicativo normalizado, `CALLSIGN:IBE0654`. `" ibe 0654 "` comparte entrada.
  - **Radar:** la zona, con la posición redondeada a 2 decimales (unos 1 km) y el radio:
    `AREA:40.47,-3.56,50`. Los pequeños movimientos reutilizan la entrada y **la posición exacta nunca sale del
    dispositivo**.
- `TtlCache` protegida con **`Mutex`** (que nunca se retiene durante la llamada de red), con un **reloj
  monotónico inyectado** (`TimeSource`), un tamaño máximo con desalojo de la entrada más antigua y **sin
  cachear errores**. Las listas vacías sí se cachean.
- **Rutas:** caché de sesión de 6 h que también recuerda «sin ruta» (404).
- **Por qué 2 minutos:** es el extremo inferior del rango que propone la prueba. Protege el cupo de la API sin
  que el radar muestre aviones que ya se han alejado, porque en crucero avanzan unos 8 km por minuto.

## API pública y atribuciones

| Fuente | Para qué | Endpoints | Condiciones |
|---|---|---|---|
| **[adsb.lol](https://www.adsb.lol/)** (API v2, compatible con readsb) | Aviones en vuelo | `/v2/point/{lat}/{lon}/{radio}`, `/v2/callsign/{indicativo}`, `/v2/hex/{hex}` | Datos **ODbL**. Sin clave. Unas 500 peticiones al día por IP |
| **vrs-standing-data.adsb.lol** | Ruta estimada | `routes/{2 letras}/{indicativo}.json` | CC0 |
| **[planespotters.net](https://www.planespotters.net/photo/api)** | Foto del avión | `/pub/photos/hex/{hex}` | Nombre del fotógrafo junto a la foto. User-Agent con contacto (la URL de este repo) |

**Ninguna API necesita clave**, así que no hay secretos en el repositorio.

Datos de vuelos © colaboradores de adsb.lol, bajo [ODbL](https://opendatacommons.org/licenses/odbl/). Rutas de
vrs-standing-data (CC0). Fotos de planespotters.net, con el nombre de su autor en cada foto.

## Cómo ejecutar

**Requisitos:** Android Studio con soporte de AGP 9.5, JDK 17 o superior y la plataforma **Android 17 (API 37.2)**,
que el IDE ofrece instalar.

```bash
git clone https://github.com/Vierco/overHead.git
# Abrir en Android Studio y ejecutar la configuración «app», o desde la terminal:
./gradlew :app:installDebug
```

- La primera vez aparece la bienvenida. Después, el radar explica para qué necesita la **ubicación aproximada**
  y la pide con el botón «Permitir ubicación». La búsqueda funciona sin ese permiso.
- **En el emulador**, fija una ubicación con tráfico. Por ejemplo, Madrid-Barajas (longitud primero):
  ```bash
  adb emu geo fix -3.5626 40.4719
  ```
- Prueba la búsqueda con un indicativo que veas en el radar. Basta con escribir `IBE654`: la app reintenta
  rellenando con ceros (`IBE0654`).

## Tests

**149 tests JVM** (Domain 62, Data 53 y Presentation 34), todos deterministas: sin red, sin `delay` real y sin
reloj del sistema.

| Capa | Qué se prueba | Herramientas |
|---|---|---|
| Domain | Reglas puras (`CallsignQuery`, `NearbyArea`, fase de vuelo, unidades, hex) y use cases con repositorios mockeados | `kotlin.test`, MockK |
| Data | `TtlCache` (acierto sin red, caducidad exacta en 1:59 y 2:00, desalojo), repositorios (caché por query, errores no cacheados, índice del detalle), traducción de errores (429, timeout, sin red, JSON inválido, cancelación relanzada), mappers con **respuestas reales** de las APIs y DataStore sobre un fichero temporal | MockK, `TestTimeSource`, fixtures |
| Presentation | ViewModels: estados, debounce, cancelación de búsquedas y refrescos, carga en paralelo, reintentos y destino inicial | `StandardTestDispatcher`, Turbine |

```bash
./gradlew test           # tests
./gradlew ktlintCheck    # estilo
./gradlew lint           # Android Lint
```

## Requisitos de la prueba

| Requisito | Dónde se cumple |
|---|---|
| Primera pantalla con campo de texto para buscar contra la API, resultados en lista | Pantalla principal: caja «Búsqueda por ICAO» (`/v2/callsign`) con tarjetas de resultados ([SPEC-0001](docs/specs/0001-pantalla-principal.md)) |
| Una búsqueda nueva cancela la petición en curso y no muestra resultados viejos | `flatMapLatest` en `MainViewModel` ([ADR-0005](docs/adr/0005-cancelacion-flatmaplatest.md)), con tests |
| Detalle con al menos 3 campos | Foto, ruta, altitud con FL, velocidad, TAS, Mach, viento, distancia, rumbo, matrícula, tipo y squawk ([SPEC-0002](docs/specs/0002-detalle.md)) |
| Capas Data, Domain y Presentation | Paquetes `data`, `domain` y `presentation` ([ARCHITECTURE.md](ARCHITECTURE.md)) |
| Todas las pantallas en Jetpack Compose | Bienvenida, principal y detalle |
| Lógica de búsqueda con cancelación de tareas | Coroutines + Flow; cancelar la corrutina cancela la llamada HTTP |
| Caché por query con tiempo limitado; válida sin red, caducada a red y actualizar | `TtlCache` (2 min) en `AircraftRepositoryImpl` ([ADR-0004](docs/adr/0004-cache-memoria-ttl.md)) |
| Tests de Domain con repositorios mockeados | `domain/usecase/*Test` (MockK) |
| Tests de Data que validen la caché | `TtlCacheTest` y `AircraftRepositoryImplTest` |
| Tests de Presentation (opcionales) | `MainViewModelTest`, `DetailViewModelTest`, `AboutViewModelTest` y `RootViewModelTest` |
| README con la API, cómo ejecutar y las decisiones | Este documento |

## Calidad, seguridad y accesibilidad

- **Seguridad:** solo `INTERNET` y `ACCESS_COARSE_LOCATION`, pedida en el momento de uso. Solo HTTPS. La
  ubicación se redondea antes de salir del dispositivo y nunca se registra. El texto de búsqueda se valida
  antes de construir una URL. El enlace de la foto solo se abre si es `https` en planespotters.net.
  `allowBackup=false`. Sin secretos ([SECURITY_MOBILE.md](SECURITY_MOBILE.md)).
- **Persistencia mínima:** en disco solo hay un booleano, «bienvenida vista». Los datos de vuelos solo viven
  en memoria.
- **Accesibilidad:** descripciones para TalkBack en el radar y en cada tarjeta, en unidades habladas («34.000
  pies»); botones de al menos 48 dp; texto escalable; contraste AA; la fase de vuelo nunca se comunica solo con
  color; las animaciones decorativas se desactivan si el sistema las tiene quitadas.
- **Estilo:** ktlint en todo el código, imports ordenados y sin colores ni medidas sueltos fuera del tema.

## Limitaciones conocidas

- **Cupo de adsb.lol:** unas 500 peticiones al día por IP y un límite de ráfaga (unas 12 seguidas). Si se
  alcanza, la app muestra «Demasiadas consultas seguidas» con «Reintentar». Suele bastar con esperar un minuto.
- **El repositorio de la API de adsb.lol se archivó en noviembre de 2026.** El servicio sigue funcionando y la
  fuente está aislada tras los ports de `domain`: cambiar a otro agregador compatible con readsb solo cambia la
  URL base.
- **La búsqueda es por indicativo ICAO exacto** (`IBE3412`, no el número comercial `IB3412`). La API no admite
  búsqueda parcial.
- **La ruta es estimada:** viene de una base colaborativa por indicativo, no de un plan de vuelo.
- La ubicación necesita Google Play Services. La cobertura depende de receptores voluntarios.

## Qué haría con más tiempo

- **Tiempo real** con refresco adaptativo, solo en primer plano y respetando el cupo.
- **Tests de arquitectura** (Konsist) para que el compilador vigile los límites entre capas, o extraer `domain`
  a un módulo JVM.
- **Tests de UI** de Compose para los estados principales y la navegación.
- **CI** con GitHub Actions (`test`, `ktlintCheck`, `lint`).
- Tabla de aerolíneas IATA → ICAO para buscar por número de vuelo comercial.
- Caché de fotos y caché en disco opcional de la última zona.

## Documentación del proyecto

El proyecto se desarrolló con **especificaciones antes del código** y **decisiones registradas**:

- **Guías:** [ARCHITECTURE.md](ARCHITECTURE.md), [RULES.md](RULES.md), [TESTING.md](TESTING.md),
  [SECURITY_MOBILE.md](SECURITY_MOBILE.md) y [DESIGN.md](DESIGN.md).
- **Specs:** [0001 Pantalla principal](docs/specs/0001-pantalla-principal.md),
  [0002 Detalle](docs/specs/0002-detalle.md) y [0003 Bienvenida](docs/specs/0003-bienvenida.md).
- **ADRs:** [módulo único](docs/adr/0001-modulo-unico-por-paquetes.md), [Hilt](docs/adr/0002-hilt.md),
  [Retrofit](docs/adr/0003-retrofit-okhttp.md), [caché](docs/adr/0004-cache-memoria-ttl.md),
  [cancelación](docs/adr/0005-cancelacion-flatmaplatest.md), [adsb.lol](docs/adr/0006-adsblol-fuente-de-datos.md) y
  [ubicación](docs/adr/0007-ubicacion-fused-coarse.md).
