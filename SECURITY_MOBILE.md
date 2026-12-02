# SECURITY_MOBILE.md

overHead no tiene usuarios ni autenticación. Consulta datos públicos de transpondedores ADS-B, pero
maneja **un dato personal**: la ubicación del usuario. Este documento define cómo se protege.

---

## Permisos

- `INTERNET` y **`ACCESS_COARSE_LOCATION`**. Nada más.
- Nunca se pide `ACCESS_FINE_LOCATION` ni `ACCESS_BACKGROUND_LOCATION`. La ubicación solo se usa con la
  app en primer plano.
- El permiso se pide **en el momento de uso**, desde el estado «Permiso necesario», que explica antes
  para qué sirve. Si se deniega, la app lo indica y ofrece abrir los ajustes. Nunca se insiste en bucle.
- No se piden permisos de almacenamiento ni de cámara.

---

## Ubicación (dato personal)

- Se obtiene una sola vez por refresco. No hay seguimiento continuo (ADR-0007).
- **Se redondea a 2 decimales** (unos 1 km) **antes** de salir del dispositivo. adsb.lol nunca recibe
  la posición exacta (SPEC-0001 RN-1).
- **Nunca** se escribe en logs, ni completa ni redondeada.
- Solo vive en memoria, como clave de caché. No se persiste en disco.
- No se envía a planespotters ni a la fuente de rutas: esas peticiones solo llevan hex o indicativo.

---

## Secretos y configuración

- **Ninguna API usada requiere clave.** Por eso Flightradar24 queda fuera (ADR-0006).
- No hay secretos, tokens ni credenciales en el repositorio, en `BuildConfig` ni en los recursos.
- Las URLs base y el User-Agent de planespotters viven en `BuildConfig`. No son secretos.
- El User-Agent incluye como contacto **la URL pública del repositorio**, nunca un correo personal.

---

## Networking

- **Solo HTTPS.** `usesCleartextTraffic="false"` (valor por defecto desde la API 28), sin
  `network_security_config` permisiva y sin desactivar la validación TLS.
- Todas las conexiones tienen timeouts explícitos (RULES.md §Networking).
- Sin reintentos automáticos ni polling, para respetar los límites de los proveedores (ADR-0006).
- Los errores HTTP se traducen a errores de dominio. Nunca se muestran al usuario stack traces ni cuerpos
  de respuesta.

---

## Validación de entrada

- Los únicos valores que llegan a un `@Path` de Retrofit son:
  - **El texto de búsqueda**: se normaliza y se valida en `domain` (`CallsignQuery`) contra
    `^[A-Z0-9]{2,8}$` **antes** de tocar la red. Si no pasa, no hay petición (SPEC-0001 RN-11).
  - Coordenadas: `Double` formateados con `Locale.ROOT` y 2 decimales.
  - El hex que llega por navegación (`SavedStateHandle`): se valida antes de usarlo, 6 caracteres
    hexadecimales opcionalmente precedidos de `~`.
  - Indicativos que vienen de la propia API: se recortan y se validan contra `^[A-Z0-9]{1,8}$` antes
    de construir la URL de rutas.
- Así, caracteres como `../`, `?`, `#`, `%` o `/` nunca llegan a la URL.
- Los enlaces externos (la página de la foto en planespotters) se abren con un `Intent` `ACTION_VIEW`
  solo si la URL es `https` y su host pertenece a `planespotters.net`.

---

## Persistencia

- Los datos de vuelos solo viven en una **caché en memoria**.
- En disco hay **un único booleano no sensible**, «bienvenida vista» (DataStore Preferences, almacenamiento
  privado de la app, `allowBackup=false`; SPEC-0003). Nunca se guarda la ubicación ni ningún dato de vuelos.
- La caché es prescindible: perderla no causa ningún daño (AGENTS.md §13).

---

## Logging

- Solo se usa `android.util.Log` en `data` y `presentation`, y nada a nivel DEBUG en `release`.
- No se registran payloads completos, cabeceras ni URLs completas: la de `/point` contiene la
  ubicación.
- Las excepciones se registran por su tipo y su mensaje, sin cuerpo de respuesta.

---

## Dependencias

- Solo se usan librerías mantenidas (Google/AndroidX, Google Play Services Location, Square, JetBrains,
  Coil, MockK, Cash App Turbine).
- Las versiones se fijan en `gradle/libs.versions.toml`.
- Antes de añadir una dependencia se revisan sus CVE conocidas.

---

## Gestión de errores

- No se captura `Exception` genérica salvo en un único punto justificado y documentado. Si existe,
  relanza `CancellationException`.
- Ninguna excepción se ignora en silencio: o se traduce a `DataError` o se propaga.
- No se usan excepciones como flujo normal: se devuelve un `Result` tipado.

---

## Condiciones de uso y atribución de las fuentes

| Fuente | Licencia / condición | Cómo se cumple |
|---|---|---|
| adsb.lol | Datos bajo **ODbL**; unas 500 peticiones al día por IP sin clave | Atribución «Datos: adsb.lol (ODbL)» visible en la app y en el README. Refresco manual, caché y ausencia de polling y de reintentos automáticos (ADR-0006) |
| vrs-standing-data.adsb.lol | **CC0** | Atribución de cortesía en el README |
| planespotters.net | User-Agent con contacto obligatorio (si no, `403`). Atribución al fotógrafo | User-Agent propio (SPEC-0002). Se muestra «Foto: {photographer}» junto a la imagen, enlazando a su página |

---

## Revisión de seguridad

Antes de cerrar cualquier cambio que afecte a red, validación de entrada, logging o permisos, se revisa
contra:

- OWASP MASVS: https://mas.owasp.org/MASVS/
- OWASP Mobile Top 10: https://owasp.org/www-project-mobile-top-10/
