# TESTING.md

## 1. Consideraciones generales

- Los tests siguen el patrón **Given / When / Then**: comentarios `// Given`, `// When`, `// Then` y un
  nombre descriptivo entre backticks.
- Ejemplo de nombre: `` `given a valid cached callsign when searching then it does not call the network` ``.
- La preparación común va en `@BeforeTest`; la limpieza, si hace falta, en `@AfterTest`.
- Son **deterministas**: sin red real, sin ubicación real, sin `delay` ni `Thread.sleep` reales y sin
  reloj del sistema.
- La estructura de `src/test` replica la de `src/main`: cada clase tiene su test en la misma ruta de
  paquete.

---

## 2. Herramientas

| Herramienta | Uso |
|---|---|
| **JUnit 4** | Motor de ejecución de los tests JVM (`src/test`) |
| **`kotlin.test`** | Anotaciones (`@Test`, `@BeforeTest`, `@AfterTest`) y aserciones sobre JUnit 4 (`kotlin-test-junit`) |
| **MockK** | Mocks de los ports en los tests de use cases y de los use cases en los de ViewModel |
| **kotlinx-coroutines-test** | `runTest`, `StandardTestDispatcher`, `advanceTimeBy`, `advanceUntilIdle` |
| **Turbine** | Recoger y comprobar las emisiones de `Flow`/`StateFlow` |
| `kotlin.time.TestTimeSource` | Controlar el tiempo de las cachés (de la librería estándar; no es una dependencia) |

Si hace falta otra herramienta, se propone antes indicando qué problema resuelve, sus ventajas y su
impacto. Por ejemplo, MockWebServer **no se usa**: los mappers se prueban con fixtures y el mapeo de
errores, con el servicio mockeado.

La implementación de ubicación con Play Services (`data/location`) **no** tiene test unitario: es una
capa fina sobre el SDK y se verifica a mano. Todo lo que depende de la ubicación se testea con el port
`LocationRepository` mockeado.

---

## 3. Qué se testea en cada capa

| Pieza | Ubicación | Doble de prueba | Obligatorio |
|---|---|---|---|
| Reglas puras de domain (`CallsignQuery`, `NearbyArea`, `FlightPhase`, indicativo de ruta, unidades) | `test/.../domain/...` | Ninguno | Sí |
| Use cases | `test/.../domain/usecase` | Ports mockeados con MockK | **Sí** |
| `TtlCache` | `test/.../data/cache` | `TestTimeSource` | **Sí** |
| Repositorios | `test/.../data/repository` | Servicio mockeado con MockK, caché real y `TestTimeSource` | **Sí** |
| Mappers DTO → dominio | `test/.../data/mapper` | Fixtures JSON reales | Sí |
| Mapeo de excepciones → `DataError` | `test/.../data/repository` | Servicio mockeado que lanza la excepción | Sí |
| ViewModels | `test/.../presentation/...` | Use cases mockeados, `StandardTestDispatcher`, Turbine | **Sí** |
| Compose UI | `androidTest/...` | — | Opcional; solo si sobra tiempo |

### Casos que deben estar cubiertos

**Reglas puras (SPEC-0001 y SPEC-0002):**

- `CallsignQuery`: normalización (espacios, minúsculas), validación (vacía, 1 carácter, caracteres no
  permitidos, más de 8) y relleno con ceros (`IBE654` → `IBE0654`; `IBB8AQ` y `P1` no aplican).
- Redondeo y clave de `NearbyArea`.
- Conversión de km a NM y filtro por radio.
- Umbrales de fase de vuelo (±300 exactos).
- Normalización del indicativo para rutas (`IBE0621` → `IBE621`).
- kt → km/h, FL y punto cardinal en los límites de cada sector.

**Caché (ADR-0004):**

- Un acierto dentro del TTL devuelve el valor **sin llamar a la red** (`coVerify(exactly = 0)`).
- Tras el TTL (`timeSource += 2.minutes`), va a red y **se actualiza** con el nuevo valor.
- El límite exacto: a 1:59 la entrada es válida y a 2:00 ha caducado.
- Clave por query normalizada: `" ibe 654 "` y `"IBE654"` comparten entrada. Clave por zona: dos
  ubicaciones que redondean igual la comparten y una que redondea distinto va a red.
- Cada intento de la búsqueda con ceros se cachea con su propia query: repetirla dentro del TTL no hace
  ninguna petición (test del repositorio y del use case).
- Un error de red no se cachea: el refresco siguiente vuelve a llamar.
- Una lista vacía sí se cachea, y en rutas, «sin ruta» (404) también.
- Con el número máximo de entradas alcanzado, se descarta la más antigua.

**Cancelación (ADR-0005), con `StandardTestDispatcher` y tiempo virtual:**

- **Una búsqueda lenta anterior nunca llega a la UI.** La búsqueda A responde a los 2 s; a los 500 ms el
  usuario busca B, que responde a los 100 ms. La UI pasa a Loading y después a Success con B, y A no
  aparece nunca, ni siquiera avanzando el reloj más allá de los 2 s.
- El debounce: dos cambios en menos de 300 ms provocan una sola búsqueda. Search con el teclado lanza
  la búsqueda de inmediato. Repetir la misma query normalizada no la relanza; Reintentar sí.
- «Volver al radar» o vaciar la caja cancela la búsqueda en curso.
- Buscar **no** cancela el refresco del radar en curso.
- **Un refresco lento anterior nunca llega a la UI.** El refresco A responde a los 2 s; a los 500 ms
  llega el refresco B, que responde a los 100 ms. La UI muestra B, y A no aparece nunca, ni siquiera
  avanzando el reloj más allá de los 2 s.
- La consulta A queda cancelada: el mock lo verifica con `coAnswers` + `awaitCancellation` o comprobando
  que no completa.
- Un refresco cancela también las cargas de ruta pendientes del anterior.
- Al salir del detalle se cancelan la ruta y la foto en curso.

**Estados:**

- Búsqueda: idle, query inválida (sin llamada), loading, vacío, error y éxito; cambio de modo.
- Radar: permiso necesario, permiso denegado, localizando, cargando, vacío, error (de ubicación y de
  datos) y éxito. La lista sigue visible mientras se refresca.
- Detalle: cargando, cargado, no encontrado, error, y la ruta y la foto de forma independiente.

---

## 4. Corrutinas y tiempo

- Todos los tests de corrutinas usan `runTest`. Nunca `runBlocking`.
- Los ViewModels reciben un `DispatcherProvider` de test respaldado por el `StandardTestDispatcher` del
  `runTest`.
- `Dispatchers.setMain` y `resetMain` van en una regla compartida (`MainDispatcherRule`).
- Los retrasos de los mocks se simulan con `coAnswers { delay(2_000); … }`. Ese `delay` corre en tiempo
  virtual, no real.
- El TTL se controla con `TestTimeSource`, que es independiente del tiempo virtual de las corrutinas.

---

## 5. Fixtures

- Están en `app/src/test/resources/fixtures/`. Son **respuestas reales** capturadas el 2026-12-01:

```text
fixtures/
├── adsblol/
│   ├── callsign_ibe0654.json     ← /v2/callsign/IBE0654: 1 avión en vuelo (IBE654 sin el cero devolvió "ac": [])
│   ├── point_madrid.json         ← /v2/point/40.4719/-3.5626/15: 13 aviones con dst/dir, 7 en tierra (incluido un vehículo "P1")
│   ├── hex_348383.json           ← /v2/hex: telemetría completa (tas, mach, wd/ws, mag_heading)
│   ├── aircraft_edge_cases.json  ← 5 aviones reales de /v2/type/A320: "alt_baro":"ground", uno sin "flight"
│   ├── empty.json                ← respuesta sin resultados (200, "ac": [])
│   └── rate_limited_429.txt      ← cuerpo text/plain del 429
├── routes/
│   └── azu8755.json
└── planespotters/
    ├── hex_3450d8.json
    ├── reg_ec-mig.json
    └── empty.json                ← "photos": []
```

- Se cargan con `javaClass.classLoader.getResource(...)`.
- Si una API cambia de formato, se captura una respuesta nueva. Nunca se edita una fixture a mano para
  que pase un test.

---

## 6. Calidad

- Un test comprueba **un** comportamiento.
- No se escriben tests triviales que solo verifican que algo no lanza.
- Una tarea no se da por terminada sin sus tests (AGENTS.md §10).
- No se afirma que pasan sin haberlos ejecutado: se indica el comando y el resultado.

---

## 7. Comandos

```bash
./gradlew test                    # tests JVM (src/test)
./gradlew ktlintCheck             # estilo
./gradlew lint                    # Android Lint
./gradlew connectedAndroidTest    # tests de UI (solo si existen y hay dispositivo)
```

Los comandos los ejecuta el desarrollador (AGENTS.md §16).
