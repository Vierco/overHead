# ADR-0005 - Cancelación de consultas con `flatMapLatest`

## Estado

Propuesta — 2026-12-01

## Contexto

Cada refresco del radar es una cadena asíncrona: obtener la ubicación, consultar adsb.lol y cargar las
rutas de las tarjetas. Si el usuario refresca, concede el permiso o pulsa Reintentar mientras hay otra
cadena en curso:

- La anterior **debe cancelarse** entera: ubicación, petición HTTP y rutas.
- Sus resultados **no deben mostrarse nunca**, aunque lleguen más tarde que los de la nueva.

## Decisión

`RadarViewModel` modela los refrescos como un **flujo de peticiones**. El estado es una función de ese
flujo:

```kotlin
private val refreshRequests = MutableSharedFlow<RefreshTrigger>(
    replay = 1,
    onBufferOverflow = BufferOverflow.DROP_OLDEST,
)

val uiState: StateFlow<RadarUiState> =
    refreshRequests
        .flatMapLatest { trigger -> refreshFlow(trigger) }   // ← cancela la cadena anterior
        .scan(RadarUiState(), ::reduce)                       // mantiene la lista visible durante el refresco (RN-8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RadarUiState())

private fun refreshFlow(trigger: RefreshTrigger): Flow<RadarPartial> = flow {
    emit(RadarPartial.Started)
    when (val result = getNearbyAircraft()) {                // suspend: ubicación + red
        is Result.Failure -> emit(RadarPartial.Failed(result.error))
        is Result.Success -> {
            emit(RadarPartial.Loaded(result.value))
            emitAll(routesFlow(result.value))                // rutas en paralelo, máximo 4 a la vez
        }
    }
}
```

*(Esquema orientativo: la forma exacta se ajusta en la fase de presentación y la cubren los tests.)*

**Por qué la consulta vieja no puede emitir.** Cuando llega un `RefreshTrigger` nuevo, `flatMapLatest`
**cancela la corrutina del flujo interior anterior** antes de suscribirse al nuevo:

1. La espera de ubicación (`suspendCancellableCoroutine` + `CancellationToken` de Play Services,
   ADR-0007) cancela la petición al proveedor.
2. La llamada `suspend` de Retrofit cancela el `Call` de OkHttp.
3. Las cargas de ruta en curso, hijas del mismo flujo, se cancelan con él.
4. Aunque una respuesta llegase en ese instante, el `emit` de un flujo cancelado lanza
   `CancellationException`, de modo que nunca llega al estado.
5. En `data`, `CancellationException` se relanza siempre (RULES.md §Errores).

Es **cancelación por construcción**: no hay `Job`s guardados ni comprobaciones de «¿sigue siendo la
última?».

En el **detalle** se aplica el mismo principio de forma más simple: ruta y foto son hijas de
`viewModelScope` y se cancelan al salir de la pantalla.

## Alternativas consideradas

1. **`Job` manual** (`refreshJob?.cancel(); refreshJob = launch { … }`). Funciona, pero hay que cancelar
   en cada camino y el orden de cancelar y escribir el estado es propenso a carreras.
2. **Descartar respuestas viejas por id de petición**. Oculta el resultado, pero **no cancela** la
   petición: consume red y cupo igualmente.
3. **Ignorar refrescos mientras hay uno en curso** (deshabilitar el botón). Más simple, pero si la
   ubicación ha cambiado o la consulta se ha quedado colgada, el usuario no puede forzar una nueva.
4. **`flatMapLatest` (elegida)**.

## Consecuencias

**Positivas**

- Se explica en una frase: «cada refresco cancela el anterior por construcción».
- Se puede testear con tiempo virtual: un refresco A lento y uno B rápido, comprobando que A nunca llega
  a la UI (TESTING.md §3).

**Negativas**

- `flatMapLatest` requiere `@OptIn(ExperimentalCoroutinesApi::class)`. Es una API estable en la práctica
  y de uso muy extendido.

## Referencias

- SPEC-0001 RF-8, RF-9, RNF-1 y RN-8. ADR-0007. AGENTS.md §14.
- https://developer.android.com/kotlin/flow
