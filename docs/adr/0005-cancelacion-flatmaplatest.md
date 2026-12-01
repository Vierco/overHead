# ADR-0005 - Cancelación de búsquedas y refrescos con `flatMapLatest`

## Estado

Propuesta — 2026-12-01

## Contexto

La prueba exige que, si el usuario hace una búsqueda nueva antes de que termine la anterior, la petición
en curso **se cancele** y **no se muestren** resultados de búsquedas anteriores. Es uno de los puntos que
más pesan en la evaluación.

En overHead hay dos cadenas asíncronas con el mismo problema:

- **Búsqueda por indicativo**: debounce, red y, si sale vacía, un posible segundo intento con ceros.
- **Refresco del radar**: ubicación, red y rutas de las tarjetas.

## Decisión

`MainViewModel` modela cada cadena como un **flujo de peticiones** con `flatMapLatest`. Son **dos flujos
independientes**: buscar no cancela el radar ni al revés.

```kotlin
// ── Búsqueda ───────────────────────────────────────────────────────────────
private val queryText = MutableStateFlow("")                               // lo que se escribe
private val submits = MutableSharedFlow<String>(extraBufferCapacity = 1)   // IME «Search»
private val searchRetries = MutableStateFlow(0)                            // «Reintentar»

private val searchState: Flow<SearchState> =
    merge(
        queryText.debounce { if (it.isBlank()) 0L else 300L },  // vaciar o «Volver al radar» es inmediato
        submits,                                                // el IME no espera al debounce
    )
        .map(CallsignQuery::parse)                                // normaliza y valida (domain)
        .distinctUntilChanged()                                   // misma query normalizada → nada
        .combine(searchRetries) { query, _ -> query }             // Reintentar re-emite la misma query
        .flatMapLatest { query -> searchFlow(query) }             // ← cancela la búsqueda anterior

// ── Radar ──────────────────────────────────────────────────────────────────
private val refreshRequests = MutableSharedFlow<Unit>(replay = 1, onBufferOverflow = DROP_OLDEST)

private val radarState: Flow<RadarState> =
    refreshRequests
        .flatMapLatest { refreshFlow() }                          // ← cancela el refresco anterior
        .scan(RadarState.Loading, ::reduceRadar)                  // mantiene la lista durante el refresco

val uiState: StateFlow<MainUiState> =
    combine(queryText, searchState, radarState, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())
```

*(Esquema orientativo: la forma exacta se ajusta en la fase de presentación y la cubren los tests.)*

**Por qué una búsqueda (o un refresco) vieja no puede emitir.** Cuando llega un elemento nuevo,
`flatMapLatest` **cancela la corrutina del flujo interior anterior** antes de suscribirse al nuevo:

1. La llamada `suspend` de Retrofit recibe la cancelación y **cancela la petición HTTP** de OkHttp.
2. En el radar, también se cancelan la espera de ubicación (`CancellationToken` de Play Services,
   ADR-0007) y las cargas de rutas hijas.
3. Aunque la respuesta llegase justo en ese instante, el `emit` de un flujo cancelado lanza
   `CancellationException`, de modo que el resultado viejo nunca llega al estado.
4. En `data`, `CancellationException` se relanza siempre (RULES.md §Errores).

Es **cancelación por construcción**: no hay `Job`s guardados ni comprobaciones de «¿sigue siendo la
última?».

**El debounce de 300 ms** evita una petición por tecla y protege el cupo de adsb.lol (ADR-0006), que
además solo admite coincidencia exacta.

**El texto del campo** (`queryText`) se expone sin debounce, para no perder caracteres. El debounce solo
afecta a cuándo se busca.

En el **detalle**, la ruta y la foto son hijas de `viewModelScope` y se cancelan al salir de la
pantalla.

## Alternativas consideradas

1. **`Job` manual** (`searchJob?.cancel(); searchJob = launch { … }`). Funciona, pero hay que cancelar
   en cada camino, y el orden de cancelar y escribir el estado es propenso a carreras.
2. **Descartar respuestas viejas por id de petición**. Oculta el resultado, pero **no cancela la
   petición**, que sigue consumiendo red y cupo. No cumple la prueba.
3. **`collectLatest` dentro de `init`** escribiendo un `MutableStateFlow`. Es equivalente en
   cancelación, pero mezcla recoger y escribir. `flatMapLatest` + `stateIn` deja el estado como una
   función de las entradas.
4. **`flatMapLatest` (elegida)**.

## Consecuencias

**Positivas**

- Se explica en una frase: «cada búsqueda nueva cancela la anterior por construcción».
- Se puede testear con tiempo virtual: una búsqueda lenta A y una rápida B, comprobando que A nunca
  aparece. Lo mismo con los refrescos (TESTING.md §3).

**Negativas**

- `flatMapLatest` y `debounce` requieren `@OptIn` (`ExperimentalCoroutinesApi` y `FlowPreview`). Son
  APIs estables en la práctica y de uso muy extendido.

## Referencias

- SPEC-0001 RF-3, RF-8, RF-10, RF-16, RNF-1 y RN-8. ADR-0007. AGENTS.md §14.
- https://developer.android.com/kotlin/flow
