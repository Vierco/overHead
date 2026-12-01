# ADR-0007 - Ubicación aproximada con Fused Location Provider

## Estado

Propuesta — 2026-12-01

## Contexto

El radar necesita **una** posición por refresco. No hace falta seguimiento continuo ni precisión fina: el
radio es de 25 km y la zona se redondea a unos 1 km (SPEC-0001 RN-1). Requisitos:

- Solo `ACCESS_COARSE_LOCATION`, en primer plano y pedido en el momento de uso (AGENTS.md §11).
- Una función `suspend` **cancelable**: si llega otro refresco, se cancela la petición al proveedor
  (ADR-0005).
- Que funcione en un **emulador** con ubicación simulada, que es como probablemente se revisará la app.
- Que `domain` no conozca Android: el acceso va detrás del port `LocationRepository`.

## Decisión

- **Port** en `domain/repository`: `suspend fun currentLocation(): Result<GeoPoint, LocationError>`.
- **Implementación** en `data/location` con **`FusedLocationProviderClient`**
  (`com.google.android.gms:play-services-location`):
  1. Comprueba el permiso. Si no lo hay, devuelve `PermissionMissing`.
  2. Comprueba si la ubicación está activada en el sistema. Si no, devuelve `Disabled`.
  3. Llama a `getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellationToken)`, envuelto
     en `suspendCancellableCoroutine`. Si la corrutina se cancela, se cancela el `CancellationToken`.
  4. Usa un timeout de 10 s (`withTimeoutOrNull`). Si no hay respuesta o llega `null`, prueba con
     `lastLocation`; si tampoco hay, devuelve `Unavailable`.
- La **petición del permiso** vive en la UI (`rememberLauncherForActivityResult` +
  `RequestPermission`). El ViewModel solo recibe el resultado como evento y lanza un refresco.

## Alternativas consideradas

1. **`LocationManager` del sistema** (`LocationManagerCompat.getCurrentLocation`, sin dependencias
   nuevas). Con solo `COARSE`, antes de Android 12 no puede usar el proveedor GPS y depende de
   `NETWORK_PROVIDER`. Ese proveedor no está disponible en muchos emuladores ni en dispositivos sin
   servicios de red de ubicación, así que el radar se quedaría sin posición en el entorno de revisión.
2. **Fused Location Provider (elegida)**. Combina las fuentes disponibles, respeta `COARSE` en todas las
   versiones, funciona con la ubicación simulada del emulador y su API de petición única con
   `CancellationToken` encaja directamente con la cancelación de corrutinas.

## Consecuencias

**Positivas**

- La ubicación funciona en todos los dispositivos con Google Play Services y en el emulador.
- La cancelación queda integrada con `flatMapLatest`.
- `domain` sigue siendo puro: los tests usan un `LocationRepository` mockeado.

**Negativas**

- Añade una dependencia de Google Play Services. Es ligera, pero no funciona en dispositivos sin GMS,
  como Huawei recientes o algunos AOSP: ahí el resultado sería `Unavailable`. Se documenta como
  limitación.
- `kotlinx-coroutines-play-services` (`await()`) se podría usar en vez de `suspendCancellableCoroutine`
  manual. Se decide en implementación según el tamaño.

## Referencias

- SPEC-0001 RF-1, RF-2, RNF-2 y Errores. ADR-0005. AGENTS.md §11.
- https://developer.android.com/develop/sensors-and-location/location/retrieve-current
