# AGENTS.md — Proyecto Android nativo

## Nombre del proyecto

### overHead

App Android que muestra los aviones que vuelan **encima del usuario** y permite **buscar un vuelo por su
indicativo ICAO**. Dos pantallas:

- **Principal**: radar, caja de búsqueda y una tarjeta por vuelo (cercano o encontrado).
- **Detalle**: los datos de un vuelo.

Incluye refresco manual, cancelación de búsquedas y consultas en curso, caché en memoria por query con
caducidad, y tests. Es una prueba técnica: `docs/specs` recoge cómo se cumple cada requisito.

## 0. Regla principal

Antes de tocar código, el agente debe:

1. Leer este fichero completo.
2. Leer documentación derivada o relacionada según la tarea:
   - `DESIGN.md`: cambios visuales, UI, theming, componentes, UX.
   - `RULES.md`: funcionalidad nueva o modificación de comportamiento.
   - `ARCHITECTURE.md`: decisiones arquitectónicas aprobadas o decisiones que afecten directa o
     indirectamente a la arquitectura del proyecto.
   - `SECURITY_MOBILE.md`: decisiones que añadan, afecten o modifiquen partes del proyecto relacionadas
     con la seguridad.
   - `TESTING.md`: implementación, modificación o adición de tests.
   - `docs/specs/*.md`: especificaciones funcionales de cada feature.
   - `docs/adr/*.md`: decisiones técnicas aprobadas e implementadas.
   - `docs/rfc/*.md`: propuestas de decisiones técnicas, estructurales o de arquitectura.
   - `~/.claude/skills/<nombre_del_skill>/SKILL.md` (skills a nivel de usuario, fuera del repositorio):
     procedimientos operativos específicos. Ver §9.
3. No inventar reglas de negocio.
4. No modificar specs, ADRs, RFCs ni ficheros de reglas (`DESIGN.md`, `RULES.md`, `AGENTS.md`, etc.) sin
   confirmación humana.
5. Si código y documentación discrepan, detenerse y reportar el conflicto.
6. Si las instrucciones de `AGENTS.md` discrepan con las de otros ficheros referidos en él, detenerse y
   reportar el conflicto.

> **Arranque del proyecto:** `DESIGN.md`, `RULES.md`, `ARCHITECTURE.md`, `SECURITY_MOBILE.md`,
> `TESTING.md`, las specs y los ADRs iniciales **se crean en la primera fase del proyecto** y se aprueban
> antes de escribir código de producción. Mientras no existan, este fichero es la única referencia.

## 1. Jerarquía de instrucciones

Prioridad de mayor a menor:

1. Instrucción explícita del usuario en la tarea actual.
2. `AGENTS.md`.
3. Specs aprobadas.
4. ADRs aprobados.
5. `DESIGN.md`.
6. Convenciones existentes en el código.
7. Buenas prácticas generales.

Notas:

- Un RFC no aprobado no autoriza implementación definitiva.
- Una spec en borrador solo permite propuesta, prototipo o aclaración.
- Si una instrucción contradice seguridad o privacidad, pedir confirmación y explicar el riesgo.

## 2. Arquitectura del proyecto

### Clean Architecture con MVVM, en un único módulo `:app`

**Obligatorio:** para cualquier cambio relacionado o que afecte directa o indirectamente a la
arquitectura, estructura u organización, leer `ARCHITECTURE.md` antes de implementar.

La separación se hace por **paquetes**, con las capas Data / Domain / Presentation:

```text
app/src/main/kotlin/<paquete>/
├── domain/                 ← Kotlin puro: el núcleo de la app
│   ├── model/              ← Aircraft, AircraftDetail, Route…
│   ├── repository/         ← Interfaces (ports) que implementa `data`, incluida la ubicación
│   ├── query/              ← CallsignQuery (value object) y su normalización
│   ├── usecase/            ← GetNearbyAircraftUseCase, SearchFlightUseCase, GetAircraftUseCase…
│   └── error/              ← Errores tipados de dominio
│
├── data/
│   ├── remote/             ← Servicios Retrofit y DTOs
│   ├── mapper/             ← DTO → dominio (explícitos)
│   ├── cache/              ← Caché en memoria con TTL
│   ├── local/              ← DataStore: «bienvenida vista» (SPEC-0003)
│   └── repository/         ← Implementaciones de los ports de `domain`
│
├── presentation/
│   ├── main/               ← Pantalla principal (radar + búsqueda): Screen, ViewModel, UiState
│   ├── detail/             ← Pantalla, ViewModel, UiState de detalle
│   ├── about/              ← Bienvenida (primer arranque) y «Acerca de» (SPEC-0003)
│   ├── navigation/
│   ├── components/         ← Componentes Compose reutilizables
│   └── theme/
│
├── di/                     ← Módulos Hilt (único sitio que conoce todas las capas)
└── core/                   ← Utilidades transversales: Clock, dispatchers, Result
```

### Reglas de dependencia

- `presentation` → `domain` ← `data`. **`domain` no depende de nadie.**
- `presentation` nunca importa nada de `data` (ni DTOs, ni servicios Retrofit, ni la caché).
- `data` implementa las interfaces de `domain/repository`; no expone DTOs hacia fuera.
- `di` es el único paquete que conoce todas las capas.
- **`domain` es Kotlin puro: prohibido importar `android.*`, `androidx.*`, Retrofit, OkHttp,
  kotlinx.serialization o Hilt.** Si un use case necesita algo de plataforma, se define un port en
  `domain` y se implementa en `data`.

## 3. Reglas Android

- Proyecto Android nativo en Kotlin, sin Kotlin Multiplatform: ni `expect/actual` ni source sets.
- Fijar `minSdk`, `targetSdk` y `compileSdk` en el catálogo de versiones o en el `build.gradle.kts` de
  `:app`, y documentar el `minSdk` elegido.
- Preferir `kotlinx.coroutines`. Nada de `GlobalScope`; los ViewModels usan `viewModelScope`.
- **Dispatchers inyectados**, nunca `Dispatchers.IO` escrito a fuego en una clase testeable.
- Exponer `StateFlow`/`Flow` inmutables; el `MutableStateFlow` es privado.
- En Compose, recoger el estado con `collectAsStateWithLifecycle()`.
- Antes de añadir una dependencia: justificarla, verificar su mantenimiento y su impacto en el tamaño
  del APK.

## 4. Inyección de dependencias — Hilt

- `@HiltAndroidApp` en la `Application`, `@AndroidEntryPoint` en la `Activity`.
- ViewModels con `@HiltViewModel` + `@Inject constructor`, obtenidos en Compose con `hiltViewModel()`.
- Módulos Hilt en `di/`: `@Binds` para ligar interfaces de `domain` a implementaciones de `data`;
  `@Provides` para Retrofit, OkHttp, el JSON, el `Clock` y los dispatchers.
- Los use cases y repositorios usan `@Inject constructor`; las clases de `domain` **no** llevan
  anotaciones de Hilt si eso obliga a importar Hilt en `domain` (usar `javax.inject.Inject`, que es
  JSR-330 y no Android, o proveerlas desde `di/`).
- Scopes: la caché y el repositorio son `@Singleton` (si no, la caché no sobrevive entre consultas).
- No existe skill propia de Hilt: seguir la documentación oficial de Android.

## 5. Presentation / MVVM / Compose

- MVVM vive en `presentation`.
- Composables preferentemente stateless: la pantalla «con ViewModel» delega en una función de
  contenido que solo recibe estado y callbacks (es la que llevan las previews y los tests de UI).
- Estado en `UiState`; acciones como `UiEvent` o callbacks.
- El ViewModel procesa eventos, llama a use cases y traduce errores de dominio a estado de UI.
- No llamadas de red ni lógica de negocio dentro de composables.
- No pasar el ViewModel a componentes reutilizables.
- No hardcodear colores, spacing, radius, tipografía o motion si existen tokens en `DESIGN.md`.
- Añadir previews para los componentes relevantes.
- La navegación queda fuera de los use cases.
- **No pasar objetos complejos por rutas: el detalle recibe solo el identificador** (hex ICAO) y lo
  lee con `SavedStateHandle`.
- Skill relacionada: `mvvm-compose-kmp` (ver §9).

## 6. DESIGN.md

**Obligatorio:** para cualquier cambio visual, leer `DESIGN.md` antes de implementar.

El `DESIGN.md` de overHead es **mínimo** y parte de las maquetas de Stitch (orientativas):

- Material 3 con una paleta corta. **Solo tema claro** (sin modo oscuro).
- Tokens básicos: color, tipografía, spacing y radius.
- Componentes base: fila de resultado, tarjeta de detalle, estados de pantalla.
- Estados: idle, loading, empty, error, success, sin conexión.
- Reglas mobile: insets / edge-to-edge, tamaños táctiles mínimos, rotación, accesibilidad.

Si falta un token, proponerlo; no inventar valores permanentes.

## 7. Spec-Driven Development

Toda feature nueva debe partir de una spec aprobada o crear primero una spec.

Ubicación:

```text
docs/specs/<feature-id>.md
```

La IA puede proponer mejoras, inconsistencias y casos borde, pero no modifica specs aprobadas sin
confirmación humana.

Plantilla mínima:

```markdown
# SPEC-0000 - <Nombre>

## Estado
Draft | Approved | Deprecated

## Contexto
## Objetivo
## No objetivos
## Usuarios / actores
## Requisitos funcionales
## Requisitos no funcionales
## Reglas de negocio
## Estados de UI
## Contratos de datos
## Errores
## Casos borde
## Seguridad y privacidad
## Criterios de aceptación
## Tests requeridos
## Dependencias
## Notas abiertas
```

## 8. ADRs y RFCs

### ADR

Registra una decisión ya tomada. Usar para arquitectura, DI, navegación, red, caché, concurrencia,
seguridad y librerías críticas. La IA no modificará en ningún caso este tipo de ficheros salvo petición
expresa del desarrollador.

```text
docs/adr/0001-short-title.md
```

### RFC

Propone una decisión antes de implementarla. Usar cuando hay alternativas, impacto transversal, coste de
migración o riesgos. La IA no modificará en ningún caso este tipo de ficheros salvo petición expresa del
desarrollador.

```text
docs/rfc/0001-short-title.md
```

## 9. Índice de skills

> **Instrucción para la IA:** los skills **no se cargan por defecto**. Cada skill se carga únicamente
> cuando la tarea en curso lo requiere de forma directa, según la columna «Cuándo cargarlo». Si una
> tarea requiere varios a la vez, carga todos los que apliquen, pero ninguno que no aporte valor
> directo. Ante la duda, prioriza no cargar un skill innecesario.

Los skills viven **a nivel de usuario**, en `~/.claude/skills/<nombre_del_skill>/SKILL.md`, fuera del
repositorio. **Están escritos para Kotlin Multiplatform**: en overHead se aplican sus principios y se
ignora todo lo específico de KMP (`commonMain`, `expect/actual`, targets iOS/Desktop). Si un skill
contradice este fichero, manda este fichero.

### Skills que aplican

| Skill | Cuándo cargarlo | Adaptación en overHead |
|---|---|---|
| `clean-architecture-kmp` | Decidir en qué capa vive una clase o revisar límites entre capas. | Capas = paquetes `domain`/`data`/`presentation` de §2; los use cases y ports viven en `domain`. |
| `mvvm-compose-kmp` | Crear o revisar un ViewModel, su `UiState`/`UiEvent`, o conectar un Composable con un use case. | ViewModels con `@HiltViewModel`; `collectAsStateWithLifecycle()`. |
| `result-pattern` | Definir la firma de un método que puede fallar o tipar un error. | Sin cambios. |
| `repository-pattern` | Crear o revisar un repositorio, o decidir cómo combina red y caché. | La fuente local es la caché en memoria, no Room. |
| `ktlint-kmp-code-style` | **Siempre al escribir Kotlin**, para pasar `ktlintCheck` a la primera. | Sin cambios. |
| `testing-kmp` | Escribir o revisar tests de cualquier capa. | **MockK en lugar de Mokkery**; tests en `src/test` (JVM). Sin verificación de grafo Koin. |
| `navigation-compose-kmp` | Definir la navegación entre la pantalla principal y el detalle. | Navigation Compose de AndroidX; argumento = id. |
| `theming-compose-kmp` | Crear el tema o un componente reutilizable de UI. | Material 3 de Android; tokens de `DESIGN.md`. |
| `build-config-kmp` | Definir la URL base de la API o un flag de compilación. | `BuildConfig` de Android (`buildFeatures { buildConfig = true }`). |
| `datastore-multiplatform` | Leer o escribir el único dato persistido («bienvenida vista», SPEC-0003). | DataStore Preferences de AndroidX, sin `expect/actual`; detrás del port `OnboardingRepository`. |
| `gradle-conventions-kmp` | Añadir una dependencia o un plugin al catálogo de versiones. | Solo la parte del catálogo; sin convention plugins para un único módulo. |

### Skills que NO aplican

| Skill | Por qué | Qué usar en su lugar |
|---|---|---|
| `dependency-injection-koin` | overHead usa Hilt. | §4 y documentación oficial de Hilt. |
| `ktor-client` | overHead usa Retrofit + OkHttp. | §14 y documentación oficial de Retrofit. |
| `compose-resources-kmp` | Recursos multiplataforma. | `res/values/strings.xml` y `res/drawable`. |
| `napier-logging-kmp` | Logging multiplataforma. | `android.util.Log` en `data`/`presentation`, nunca en `domain`. |
| `room-multiplatform` | La caché es en memoria. | Solo si se implementa la persistencia en disco opcional; entonces Room de AndroidX. |
| `apple-design` | Solo iOS nativo. | — |

## 10. Testing

**Obligatorio:** antes de añadir o modificar tests, leer `TESTING.md`.

Regla: un cambio no está completo si no incluye tests proporcionales al riesgo.

Herramientas: **JUnit + MockK + kotlinx-coroutines-test + Turbine.**

Mapa:

```text
funciones puras de domain  → src/test   (CallsignQuery, zona, fase de vuelo, unidades; sin mocks)
use cases                   → src/test   (repositorio mockeado con MockK) — OBLIGATORIO
caché y repositorio         → src/test   (reloj fake, sin delay real)     — OBLIGATORIO
mappers DTO → dominio       → src/test   (con fixtures JSON reales de la API)
ViewModels                  → src/test   (Turbine, StandardTestDispatcher) — OBLIGATORIO
Compose UI                  → src/androidTest (opcional)
```

Casos que deben estar cubiertos:

- Caché: acierto sin llamada de red, expiración que fuerza red y actualiza, claves por query normalizada
  (indicativo) y por zona (posición redondeada + radio).
- Cancelación: una búsqueda nueva cancela la anterior (y un refresco nuevo, el anterior), y **nunca** se
  muestran resultados de la vieja.
- Estados de la búsqueda (idle, loading, empty, error, success) y del radar (sin permiso, localizando,
  loading, empty, error, success).

Corrutinas/Flow:

- Dispatchers controlados (`StandardTestDispatcher`, `runTest`, `advanceTimeBy`).
- Nada de `delay` ni `Thread.sleep` reales.
- El tiempo de la caché se controla con un `Clock` inyectado.
- Testear emisiones y cancelación.

Antes de cerrar:

- Tests relevantes añadidos/actualizados.
- Tests existentes pasan.
- No se han eliminado tests sin justificar.
- Casos borde de la spec cubiertos.

## 11. Seguridad mobile

**Obligatorio:** cuando un cambio incida o pueda incidir sobre la seguridad, leer `SECURITY_MOBILE.md`.

Aparte, tener siempre presente:

- No hardcodear secrets, API keys privadas, tokens ni credenciales. Ninguna de las APIs usadas requiere
  clave; **Flightradar24 queda fuera** precisamente porque la exigiría.
- No loggear payloads completos ni datos sensibles.
- HTTPS obligatorio. No desactivar la validación TLS.
- Solicitar únicamente los permisos estrictamente necesarios: **`INTERNET` y `ACCESS_COARSE_LOCATION`**
  (nunca la ubicación precisa ni en segundo plano). La ubicación se pide en tiempo de uso, explicando
  para qué, y con un estado claro si se deniega.
- Respetar las condiciones de uso de las fuentes: atribución del fotógrafo en las fotos de
  planespotters.net y atribución de adsb.lol (ODbL) en la app y el README.

## 12. Calidad Kotlin

- Kotlin idiomático.
- Preferir inmutabilidad.
- Evitar `!!` salvo justificación.
- Nombres claros y tipos explícitos cuando mejoren la legibilidad.
- Nullability controlada: los DTOs reflejan que la API devuelve campos opcionales.
- No usar excepciones para el flujo normal: `Result` tipado.
- Funciones pequeñas y cohesionadas.
- Mappers explícitos entre DTO remoto, dominio y UI.
- No filtrar DTOs hacia `domain`.

## 13. Caché y persistencia

- La caché de consultas (búsquedas por indicativo y vuelos cercanos) es **en memoria**, clasificada como
  dato de caché: se puede perder sin daño.
- Clave **por query**:
  - Búsqueda: el indicativo **normalizado** (`CALLSIGN:IBE0654`).
  - Radar: la **zona** (posición redondeada + radio), para que pequeños movimientos del GPS reutilicen la
    misma entrada.
- TTL definido en un solo sitio (**2 minutos**) y documentado en un ADR.
- Si existe un resultado válido, se devuelve **sin llamada de red**; si ha caducado, se va a red y se
  actualiza la caché.
- Acceso concurrente protegido (`Mutex`).
- El tiempo se obtiene de un `Clock` inyectado, nunca de `System.currentTimeMillis()` directo.
- La persistencia en disco es opcional; si se hace, leer `room-multiplatform` y añadir tests.

## 14. Networking y APIs

- **Retrofit + OkHttp + kotlinx.serialization** (con `ignoreUnknownKeys`).
- Contratos externos documentados en las specs (endpoints, campos usados, límites).
- DTOs separados del dominio.
- Manejar timeout, sin conexión, HTTP de error, payload inválido y respuesta vacía, mapeados a errores
  de dominio.
- **adsb.lol limita a unas 500 peticiones al día por IP sin clave**: el debounce de la búsqueda, el
  refresco manual y la caché lo protegen. Sin polling (el tiempo real, si se hace, irá con su propia spec y ADR).
- Reintentos solo para operaciones idempotentes y con estrategia explícita.
- La cancelación de la corrutina debe cancelar la llamada HTTP (Retrofit con funciones `suspend` lo
  hace); nunca capturar `CancellationException` sin relanzarla.

## 15. Accesibilidad

Todo cambio de UI debe revisar:

- Labels accesibles (`contentDescription`, semántica de las filas).
- Tamaño táctil mínimo (48 dp).
- Contraste.
- Escalado de fuente.
- Estados focus/selected/disabled.
- TalkBack.
- No depender solo del color.
- Orden lógico de lectura.

## 16. Performance mobile

Revisar según aplique:

- Recomposición innecesaria (estado estable, `key` en las listas).
- Carga de imágenes (Coil, tamaño acotado, placeholder).
- Memoria (la caché tiene un tamaño razonable).
- Main thread (la red y el parseo fuera del hilo principal).
- Tamaño del APK.
- Red y batería.

**Nunca compiles tú el proyecto. Si es estrictamente necesario, dímelo, y si falla, paras y me lo
dices.**

No añadir polling si se puede resolver con eventos o con una acción del usuario.

## 17. CI/CD y comandos

```bash
./gradlew clean
./gradlew test
./gradlew lint
./gradlew ktlintCheck
./gradlew :app:assembleDebug
./gradlew connectedAndroidTest
```

Regla: no afirmar que compila o que pasan los tests si no se han ejecutado. Indicar comandos y
resultado.

## 18. Flujo de trabajo del agente

Antes:

- Objetivo exacto.
- Archivos afectados.
- Spec relacionada.
- Riesgos.
- Tests necesarios.
- Documentación afectada.

Durante:

- Cambios pequeños.
- Coherencia con la estructura existente.
- No mezclar refactor no pedido con feature.
- No cambiar APIs públicas sin justificar.
- No añadir dependencias sin explicar.
- **Ceñirse al alcance**: radar + búsqueda por indicativo + detalle, nada más. Favoritos, alertas, compartir, navegación inferior
  o tiempo real no se implementan aunque aparezcan en las maquetas, salvo petición expresa.

Después:

- Resumir cambios.
- Indicar tests ejecutados.
- Documentar riesgos restantes.
- Indicar documentación actualizada.

## 19. Git y PRs

Los commits los hace el desarrollador. Formato recomendado:

```text
feat(search): add callsign query normalization
feat(cache): add in-memory nearby cache with ttl
test(cache): cover expiration and refresh
docs(adr): record cancellation strategy
refactor(detail): simplify ui state mapping
```

**El repositorio se entregará al evaluador:** sin datos personales, sin claves, sin referencias a otros
proyectos privados y con un historial de commits limpio y legible.

Checklist PR:

- [ ] Spec leída o creada.
- [ ] `DESIGN.md` leído si afecta a UI.
- [ ] ADR/RFC revisado si afecta a arquitectura.
- [ ] Tests añadidos/actualizados.
- [ ] Seguridad revisada si hay datos, red o permisos.
- [ ] Accesibilidad revisada si hay UI.
- [ ] CI pasa o se documenta por qué no.
- [ ] Sin secrets en código/logs.
- [ ] Sin cambios fuera de alcance.

## 20. Qué no debe hacer el agente

- No inventar requisitos.
- No modificar specs aprobadas sin permiso.
- No introducir dependencias por comodidad.
- No mover archivos masivamente sin motivo.
- No ocultar errores de compilación.
- No borrar tests para hacer pasar CI.
- No usar secretos reales en ejemplos.
- No enviar datos privados a servicios externos.
- No implementar lógica de negocio en la UI.
- No importar Android, Retrofit ni Hilt desde `domain`.
- No tocar signing, keystores o certificados sin instrucción explícita.

## 21. Fuentes y estándares de referencia

- AGENTS.md open format: https://agents.md/
- Claude Code / CLAUDE.md: https://docs.anthropic.com/
- Android app architecture: https://developer.android.com/topic/architecture
- Hilt: https://developer.android.com/training/dependency-injection/hilt-android
- Kotlin coroutines on Android: https://developer.android.com/kotlin/coroutines
- Jetpack Compose testing: https://developer.android.com/develop/ui/compose/testing
- adsb.lol: https://www.adsb.lol/
- Planespotters.net API: https://www.planespotters.net/photo/api

## 22. Estado

```yaml
template_version: "0.1.0"
status: "draft"
intended_for: [Android, Jetpack Compose, AI-assisted development]
owner: "Sergio"
last_reviewed: "2026-12-01"
```
