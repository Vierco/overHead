# SPEC-0003 - Bienvenida y «Acerca de»

## Estado

Approved — 2026-12-02

## Contexto

overHead es un MVP para la prueba técnica de IBERIA. Quien la abre por primera vez (normalmente, el
evaluador) no sabe qué hace ni por qué pide la ubicación. Una pantalla de bienvenida lo explica en pocas
líneas antes de llegar al radar, y la misma explicación queda accesible después con un botón «?» en la
cabecera de la pantalla principal.

## Objetivo

- La **primera vez** que se abre la app aparece una pantalla con una cabecera, un texto explicativo y el
  botón **«Comenzar»**, que lleva a la pantalla principal y no vuelve a salir.
- Desde la pantalla principal, el botón **«?»** abre la misma pantalla con el botón **«Volver»**.

## No objetivos

- Carrusel de varias pantallas, ilustraciones o animaciones propias.
- **Logos de marcas:** el nombre de IBERIA va solo en texto, resaltado. El logo es una marca registrada y el
  repositorio es público.
- Preferencias del usuario (idioma, tema…). Lo único que se guarda es «bienvenida vista».

## Usuarios / actores

- **Usuario** de la app, sin cuenta. Normalmente, el evaluador de la prueba.

## Requisitos funcionales

- **RF-1**: En el primer arranque, la pantalla inicial es la bienvenida en modo **primera vez**.
- **RF-2**: La pantalla muestra, de arriba abajo: el logotipo de texto `overHEAD`, el título con «IBERIA»
  resaltada, el texto explicativo (§Texto) y un botón de ancho completo.
- **RF-3**: En modo **primera vez**, el botón dice **«Comenzar»**. Al pulsarlo se guarda «bienvenida vista» y,
  **después de guardarlo**, se navega a la pantalla principal y la bienvenida se quita de la pila.
- **RF-4**: En los arranques siguientes, la pantalla inicial es directamente la principal.
- **RF-5**: La cabecera de la pantalla principal tiene un botón **«?»** junto al de refrescar, con el mismo
  estilo. Abre la pantalla en modo **consulta**, con el botón **«Volver»**, que regresa a la principal con su
  estado intacto.
- **RF-6**: El texto tiene scroll: con letra grande del sistema, nada se corta.

## Requisitos no funcionales

- **RNF-1**: Persistencia con **DataStore Preferences** de AndroidX detrás del port `OnboardingRepository` de
  `domain`. `domain` no conoce DataStore.
- **RNF-2**: El destino inicial se decide **sin leer disco en el hilo principal** y sin parpadeo. Mientras se lee
  DataStore se ve el fondo de la ventana, que tiene el mismo color que la app.
- **RNF-3**: Estilo del mood board de la app (DESIGN.md): fondo cálido, rojo `primary` como único acento,
  tipografía y spacing de los tokens.

## Reglas de negocio

- **RN-1**: «Bienvenida vista» solo se guarda al pulsar **«Comenzar»**. Abrir la bienvenida sin pulsarlo (por
  ejemplo, si se cierra la app) hace que vuelva a salir en el siguiente arranque.
- **RN-2**: El modo **consulta** no escribe nada.
- **RN-3**: Si DataStore no se puede leer, se trata como «no vista»: se muestra la bienvenida, sin errores.
- **RN-4**: El botón «atrás» del sistema en la bienvenida de primera vez sale de la app, porque no hay nada
  debajo. En modo consulta, vuelve a la principal.

## Texto

**Título:** «Aplicación MVP para la prueba técnica de **IBERIA**» (IBERIA en `primary`, peso Black).

**Cuerpo:**

1. «overHead te muestra los aviones que están volando ahora mismo encima de ti, en un radio de 50 km
   alrededor de tu posición.»
2. «**Radar.** Cada avión aparece según su distancia y rumbo respecto a ti, con su indicativo y nivel de vuelo.
   Debajo, una tarjeta por vuelo, ordenadas por distancia.»
3. «**Búsqueda.** Escribe el indicativo ICAO de un vuelo (por ejemplo, IBE3412) y lo encontrarás esté donde
   esté.»
4. «**Detalle.** Pulsa un avión del radar o una tarjeta para ver su foto, la ruta estimada, la altitud, la
   velocidad, el rumbo y la distancia.»
5. «Para el radar te pediremos tu ubicación aproximada.»
6. «Es un producto mínimo viable desarrollado para cumplir los requisitos de la prueba técnica: búsqueda
   contra una API pública, cancelación de búsquedas en curso, caché con caducidad, pantalla de detalle y
   tests.»

**Atribución:** «Datos: adsb.lol (ODbL) · Rutas: vrs-standing-data · Fotos: planespotters.net».

## Estados de UI

```kotlin
data class AboutUiState(
    val firstLaunch: Boolean,     // «Comenzar» si true; «Volver» si false
    val started: Boolean = false, // «bienvenida vista» ya guardada: la UI navega a la principal
)
```

## Contratos de datos

```kotlin
// domain/repository
interface OnboardingRepository {
    suspend fun isWelcomeSeen(): Boolean
    suspend fun markWelcomeSeen()
}

// navegación
@Serializable data class AboutRoute(val firstLaunch: Boolean)
```

DataStore: fichero `overhead_prefs.preferences_pb`, clave booleana `welcome_seen`.

## Errores

| Situación | Resultado |
|---|---|
| Error al leer DataStore (`IOException`) | Se trata como «no vista» (RN-3) |
| Error al guardar | Se navega igualmente; la bienvenida volverá a salir la próxima vez |

## Casos borde

- Se cierra la app en la bienvenida sin pulsar «Comenzar» → vuelve a salir (RN-1).
- Rotación en la bienvenida → se conserva el modo.
- Doble pulsación en «Comenzar» → una sola navegación.
- Se borran los datos de la app → vuelve a salir la bienvenida.

## Seguridad y privacidad

- Se guarda un único booleano **no sensible** en el almacenamiento privado de la app (`allowBackup=false`).
  Ver SECURITY_MOBILE.md §Persistencia.

## Criterios de aceptación

- **CA-1**: Con una instalación limpia sale la bienvenida con «Comenzar»; al pulsarlo se llega al radar.
- **CA-2**: Al cerrar y abrir la app se va directo al radar.
- **CA-3**: El «?» abre la misma pantalla con «Volver», que regresa al radar sin perder la lista ni la búsqueda.
- **CA-4**: IBERIA aparece resaltada en texto y no hay ningún logo.

## Tests requeridos

- `IsWelcomeSeenUseCaseTest` y `MarkWelcomeSeenUseCaseTest` (MockK).
- `DataStoreOnboardingRepositoryTest`: DataStore real sobre un fichero temporal. Por defecto «no vista», tras
  marcar «vista», y persiste al crear otra instancia sobre el mismo fichero.
- `AboutViewModelTest`: en modo primera vez guarda y después `started = true`; en modo consulta no escribe.
- `RootViewModelTest`: «no vista» → `AboutRoute(true)`; «vista» → `MainRoute`.

## Dependencias

- `androidx.datastore:datastore-preferences` 1.3.0.
- SPEC-0001 (cabecera de la pantalla principal).

## Notas abiertas

- Decidido por el desarrollador (2026-12-02): solo texto con IBERIA resaltada, DataStore, una sola pantalla con
  «Comenzar» o «Volver», y el estilo del mood board de la app.
