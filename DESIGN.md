# DESIGN.md

DESIGN.md **mínimo**, basado en las maquetas de Stitch (`overheadradarscreen.kt` y
`overheadflightdetailscreen.kt`, solo UI). Las maquetas son **orientativas**: aportan los tokens y el
estilo, no la lista de funcionalidades. Lo que se adapta o se quita está en «Adaptaciones respecto a
Stitch» y en el apartado No objetivos de las specs.

## Identidad

- **Nombre:** overHead. Logotipo tipográfico: «over» en `onSurface` y «HEAD» en `primary`, ambos en
  `FontWeight.Black`.
- **Estilo:** instrumento de aviación sobrio. Fondo cálido y claro, el rojo como único acento y datos en
  tipografía monoespaciada.
- **Palabras clave:** técnica, legible, calmada, precisa.

## Plataforma

- Android, teléfono, en vertical. La horizontal funciona con scroll, sin un layout específico.

---

## Color

### Valores exactos de Stitch (tema claro, el único)

```yaml
primary: "#D7192D"              # rojo: logo «HEAD», vuelo destacado, flecha de ruta, botón principal
onPrimary: "#FFFFFF"
primaryContainer: "#FDE8EA"     # círculo cenital del radar, distintivos FL, fondo de la fila de distancia
onPrimaryContainer: "#A8151C"   # texto sobre primaryContainer (en Stitch, «PrimaryRedPressed»)
background: "#F8F7F4"           # fondo cálido
surface: "#FFFFFF"              # tarjetas y panel del radar
surfaceVariant: "#F1EFEA"       # recuadro del tipo, distintivos, casillas, círculos de icono
onSurface: "#141518"            # texto principal
onSurfaceVariant: "#5C606A"     # etiquetas y texto secundario
outlineVariant: "#E5E2DC"       # bordes de tarjeta y divisores
outline: "#D2D6DC"              # anillos y ejes del radar (SOLO trazos decorativos, nunca texto)
error: "#B3261E"                # de Material 3 (Stitch no lo define)

# Semánticos
success: "#10B981"              # punto de estado (SOLO el punto, nunca texto: contraste 2,5:1)
successContainer: "#E6F4EA"     # fondo del distintivo de fase
onSuccessContainer: "#137333"   # texto de Ascenso / En ruta
info: "#2563EB"                 # texto de Crucero (nivel)
descent: "#B45309"              # texto de Descenso. PROPUESTO: Stitch no lo define
```

- **Solo tema claro**, decisión del desarrollador: la app se ve con esta paleta aunque el móvil esté en modo
  oscuro. **Sin color dinámico** (Material You): la identidad es fija.
- El contraste es **WCAG AA**: 4,5:1 para texto normal y 3:1 para texto grande e iconos. Por eso
  `success` y `outline` no se usan nunca para texto. En Stitch, «+1,200 fpm» iba en `#10B981` y las letras
  `W`/`E` del radar, en `#D2D6DC`: los dos se corrigen.
- **La fase de vuelo nunca se comunica solo con color:** siempre va con texto y flecha (↑, ↓, →).

---

## Tipografía

Stitch usa la **fuente del sistema** (Roboto) y **`FontFamily.Monospace`**: no hay fuentes que
empaquetar.

| Uso | Familia | Tamaño · peso (Stitch) | Token |
|---|---|---|---|
| Logo «overHEAD» | Sistema | 22sp · Black | `titleLarge` + Black |
| Ruta del detalle `MAD → BIO` | Sistema | 22sp · Black | `titleLarge` + Black |
| Ruta de la tarjeta `MAD → BIO` | Sistema | 18sp · Black | `titleMedium` (18sp) + Black |
| Título de sección «VUELOS OVERHEAD» | Sistema | 16sp · Bold | `titleSmall` (16sp) + Bold |
| Valor de telemetría del detalle | Mono | 18sp · Bold | `monoValueLarge` |
| Hora de actualización | Mono | 18sp · Bold | `monoValueLarge` |
| Valor de telemetría de la tarjeta, indicativos | Mono | 11–12sp · Bold | `monoValue` (12sp) |
| Etiquetas en mayúsculas (`ALTITUD`, `RANGO`) | Mono | 9–11sp · Bold | `monoLabel` (**11sp**) |
| Texto secundario (aerolínea · matrícula) | Sistema | 11–12sp | `bodySmall` (12sp) |

- **Mínimo 11sp**: Stitch usa 9 y 10sp en etiquetas, por debajo de lo legible. Se suben a 11sp.
- `monoLabel`, `monoValue` y `monoValueLarge` son estilos propios en `theme/`. El resto sale de la escala
  de M3, cambiando solo tamaño y peso.
- Todos los tamaños en `sp`. El texto debe escalar hasta el 200 % sin cortarse: no se fijan alturas.

---

## Spacing

Stitch usa 2, 4, 6, 8, 10, 12, 14, 16 y 20 dp. Se normaliza a múltiplos de 4:

```yaml
spacing:
  xxs: 2dp     # separación entre etiqueta y valor
  xs: 4dp
  sm: 8dp      # separación entre distintivos y casillas
  md: 12dp     # separación entre tarjetas (Stitch: 14)
  lg: 16dp     # margen lateral de pantalla y padding de tarjetas (Stitch: 14–16)
  xl: 20dp     # margen de la cabecera
  xxl: 24dp
```

## Radios

```yaml
radius:
  small: 8dp     # distintivos, casillas y recuadro del tipo (Stitch: 6–10)
  medium: 16dp   # tarjetas de vuelo, de ruta y de telemetría, y la foto (Stitch: 16–18)
  large: 20dp    # panel del radar
  full: 50%      # píldoras: rango y fase
```

## Elevación

- Sin sombras en tarjetas: `surface` con borde `outlineVariant` de 1 dp. El vuelo destacado lleva borde
  `primary` de 1,5 dp.
- Única excepción: la sombra de la foto del detalle (ver Componentes).

---

## Componentes

### Cabecera de la pantalla principal

- Logo «overHEAD» y, a su lado, una píldora **«ACTUALIZADO 16:32»** (`surfaceVariant`). Sustituye a
  «RADAR EN VIVO», que sería falso sin tiempo real.
- Debajo, en `monoLabel`: el **centro de la zona consultada** y el rango, `42.81, -1.68 · RANGO 50 KM`. Son
  las coordenadas ya redondeadas que se envían a la API (con punto decimal para no confundirlas con el
  separador). Antes de la primera consulta solo se ve `RANGO 50 KM`.
- A la derecha, dos botones circulares iguales (48 dp, borde `outlineVariant`): **«?»**, que abre «Acerca de»
  (SPEC-0003), y **refrescar**, que sustituye al de filtros.

### `RadarScope`

- Tarjeta `surface` con borde `outlineVariant`, radio `large` y **310 dp** de alto.
- Contenido:
  - Anillos al 25 %, 55 %, 85 % y 100 % del radio. El interior va relleno de `primaryContainer` (zona
    cenital) y los demás, discontinuos en `outline`.
  - Ejes N–S y E–O discontinuos.
  - El usuario en el centro.
  - Etiquetas `N 000°`, `S 180°`, `W` y `E` en `monoLabel` `onSurfaceVariant`.
- **Símbolo de radar de control aéreo (decisión del desarrollador, no sustituir por un icono de avión):** cada
  avión es una posición (punto), un vector de rumbo (línea) y una etiqueta de datos (`IBE3412 FL340`), como en
  las pantallas ATC. Se eligió frente a un icono de avión por ser más profesional.
- **Aviones**, situados por `dir` (ángulo) y `dst / 50 km` (distancia):
  - El más cercano: punto `primary` con halo `primary` al 20 %, un vector de rumbo y la etiqueta
    `IBE3412 FL340`.
  - El resto: punto `onSurfaceVariant` con etiqueta.
  - Las etiquetas que se solapan se ocultan.
- Píldoras inferiores: `● RANGO: 50 KM` y `AZM: 042°`, el rumbo desde el usuario al vuelo más cercano.
- **Animación decorativa**: los puntos derivan unos pocos dp en la dirección de su rumbo, en bucle, con
  un barrido suave. Es solo visual (SPEC-0001 RF-6) y se **desactiva** si el sistema tiene las
  animaciones reducidas.
- Accesibilidad: el radar entero es **un único elemento** con descripción («Radar: 3 aviones en 50 km.
  El más cercano, IBE3412 a 4,2 km»). La lista es la vía accesible.

### `CallsignSearchField` (entre el radar y las tarjetas)

- Encima, la etiqueta **«BÚSQUEDA POR ICAO»** en `monoLabel` `onSurfaceVariant`.
- Debajo, un `OutlinedTextField` de una línea, ancho completo y radio `medium`, con fondo `surface` y
  borde `outlineVariant`, que pasa a `primary` con el foco:
  - Placeholder «Indicativo, p. ej. IBE3412».
  - Icono de lupa al inicio y botón de borrar al final cuando hay texto.
  - `KeyboardCapitalization.Characters` e `ImeAction.Search`.
- La ayuda de query inválida aparece como `supportingText`, con color `error` e icono. No es una
  pantalla de error.

### Modo búsqueda: radar plegado y «Volver al radar»

- Al escribir, `RadarScope` se pliega con `AnimatedVisibility` (`shrinkVertically` + `fadeOut`, duración
  por defecto de Material).
- En su lugar aparece un botón tonal **«‹ Volver al radar»** (icono de radar + texto), de ancho
  completo y al menos 48 dp de alto.
- Al pulsarlo, se vacía la caja, se oculta el teclado y el radar se despliega con la animación inversa.
- Con las animaciones reducidas, el cambio es instantáneo.

### Sección «Vuelos overhead»

- Título «VUELOS OVERHEAD» con la píldora `3 EN RANGO` (`surfaceVariant`, `monoLabel`).
- A la derecha, la hora de la última actualización en `monoValueLarge`, con «ACTUALIZADO» debajo.
- En modo búsqueda, el título pasa a «RESULTADOS» y la píldora, a `1 VUELO`.

### `FlightCard`

- Tarjeta `surface`, radio `medium`, borde `outlineVariant` y ancho completo. Toda la tarjeta es
  clicable, con al menos 48 dp.
- Lleva una **cinta superior** (`primary`, texto `onPrimary`) solo en el vuelo más cercano del radar:
  «EN CABECERA» a la izquierda y `FL340` a la derecha. Ese vuelo lleva además borde `primary` de 1,5 dp.
  Se quita «· SEGUIMIENTO».
- **Izquierda**: recuadro `surfaceVariant` de 80 × 76 dp con radio `small`, que contiene:
  - El tipo ICAO (`monoValue`).
  - El icono `Flight`: `primary` si es el destacado; si no, `onSurface`.
  - El **código ICAO de la aerolínea** (`IBE`) en `monoLabel`. **Sin nombre comercial ni logo.**
- **Derecha**:
  - Línea 1: `MAD → BIO` (`titleMedium` Black, con la flecha en `primary`), o el indicativo si no hay
    ruta. A la derecha, el distintivo del indicativo.
  - Línea 2: `IBE · EC-NIF` (código de aerolínea · matrícula) en `bodySmall` `onSurfaceVariant`.
  - Fila de datos (`FlowRow`, ancho según contenido; si no cabe, pasa a la línea siguiente sin partir
    palabras): ALT., VEL., DIST. (en `primary` si es el destacado) y FASE, con color
    semántico, flecha y texto («↑ +1.200 fpm», «→ Crucero», «↓ −800 fpm»). En modo búsqueda no hay
    DISTANCIA.
- Semántica: un único elemento con descripción completa y rol de botón.

### Detalle

- **Cabecera**:
  - Izquierda: «‹ Volver» (icono + texto en `primary`), con un área táctil de 48 dp.
  - Centro: la etiqueta `DETALLE DE VUELO` en `monoLabel` y debajo el indicativo en mono ExtraBold.
  - **Sin** favorito ni compartir.
- **Foto**:
  - Tarjeta de 200 dp de alto y 92 % del ancho, con radio `medium`, **inclinada −5,5°** y con sombra
    propia.
  - Debajo, una sombra difusa en el «suelo» y un degradado inferior para dar contraste.
  - La imagen es `thumbnail_large` de planespotters (Coil 3), no una foto de stock.
  - Debajo de la tarjeta, **«Foto: {fotógrafo}»** en `bodySmall`, pulsable, que abre la página de
    planespotters.
  - Placeholder y error: silueta de avión sobre `surfaceVariant`.
- **Tarjeta de ruta**:
  - Distintivo cuadrado de 52 dp en `surfaceVariant` con el **código ICAO de la aerolínea** en texto. Sin
    imitar logos: se quita el «//» amarillo de Iberia.
  - `MAD → BIO` en `titleLarge` Black.
  - Píldora de **fase** (`successContainer` con punto `success` y texto `onSuccessContainer` en ascenso;
    sus equivalentes en crucero y descenso).
  - Debajo, «Madrid-Barajas a Bilbao» y la etiqueta «Ruta estimada».
  - Casillas **CALLSIGN**, **MATRÍCULA** y **SQUAWK**. FLIGHT (el número IATA) se sustituye por la
    matrícula, porque la API no lo da.
- **Bloque de telemetría**:
  - Cabecera «TELEMETRÍA ADS-B» (`monoLabel`) con la píldora `1090 MHz` (`primaryContainer`).
  - Una fila por dato: icono en círculo `surfaceVariant` de 36 dp, etiqueta `monoLabel`, valor
    `monoValueLarge`, detalle secundario y un distintivo opcional a la derecha:

| Fila | Valor | Detalle | Distintivo |
|---|---|---|---|
| ALTITUD | `34.000 ft` | «↑ +1.200 fpm · Ascenso» | `FL340` |
| VELOCIDAD RESPECTO AL SUELO | `465 kt (861 km/h)` | «Mach 0,78 · Viento 260° / 24 kt» | `TAS 440 kt` |
| DISTANCIA A TI | `4,2 km` (fondo `primaryContainer`) | «Distancia horizontal desde tu posición» | — |
| RUMBO | `042° (Noreste)` | «Rumbo magnético» o «Derrota» según la fuente | — |
| IDENTIFICACIÓN | `EC-NIF` | «A20N · hex 345691» | — |

  - Sin horarios, aerovía, próximo fijo ni «cenit en X».
  - La distancia es **horizontal**: Stitch decía «en vertical», lo que es incorrecto.
- **Sin barra inferior**: se quitan «Seguimiento Radar 3D» y la campana.

### Bienvenida / «Acerca de» (SPEC-0003)

- Fondo `background` y scroll vertical. Arriba, el logotipo de texto «overHEAD».
- Título `headlineSmall` en `onSurface`: «Aplicación MVP para la prueba técnica de **IBERIA**», con IBERIA en
  `primary` y peso Black. **Sin logos**: el nombre de la marca, solo en texto.
- Cuerpo en `bodyLarge` (`onSurface`), con las palabras clave («Radar.», «Búsqueda.», «Detalle.») en negrita.
  Atribuciones en `labelSmall` `onSurfaceVariant`.
- Abajo, un botón `primary` de ancho completo y al menos 48 dp: «Comenzar» (primer arranque) o «Volver» (desde
  el «?»).

### Estados de pantalla (componente común)

| Estado | Contenido |
|---|---|
| Permiso necesario | Radar vacío atenuado + explicación + botón `primary` «Permitir ubicación» |
| Permiso denegado | Igual, con «Abrir ajustes» |
| Cargando (incluye localizar) | Radar con el barrido animado + **3 tarjetas skeleton** |
| Refrescando con lista | La lista anterior sigue visible con el indicador de deslizar (sin skeleton) |
| Vacío | Radar vacío + «Ningún avión en vuelo sobre ti ahora mismo» + «Refrescar» |
| Error | Icono + mensaje + «Reintentar» |
| Éxito | Radar + lista. La ruta de cada tarjeta muestra una barra skeleton hasta que llega |
| Búsqueda: cargando | Indicador lineal bajo la caja + **1 tarjeta skeleton** |
| Búsqueda: vacío | Icono + «IBE3412 no está en el aire ahora mismo» + pista «Usa el indicativo ICAO (IBE, no IB)» |
| Búsqueda: error | Icono + mensaje + «Reintentar» |
| Detalle: cargando | **Skeleton** de foto, tarjeta de ruta y telemetría; la foto y la ruta, por separado, también |

Siempre hay icono y texto: ningún estado se comunica solo con color.

**Skeleton:** bloques `surfaceVariant` con un brillo hacia `surface` (`rememberShimmerBrush`) y la misma forma
que el contenido que sustituyen. Para TalkBack, cada grupo es un único elemento que anuncia qué se está
cargando; los bloques no se leen. Con las animaciones del sistema desactivadas, los bloques salen sin brillo.

**Letrero de carga lenta:** si la carga del radar o de una búsqueda supera los 3 s, aparece sobre los
skeletons un texto `bodyMedium` en `onSurfaceVariant` («Localizando vuelos activos…», y a los 6 s «Recibiendo
datos…»), con fundido si las animaciones están activas. TalkBack lo anuncia al cambiar.

---

## Adaptaciones respecto a Stitch

| Elemento de la maqueta | Decisión | Motivo |
|---|---|---|
| Barra inferior (Radar, Explorar, Favoritos, Alertas, Ajustes) | Se quita | Fuera de alcance |
| Botón de filtros | Se sustituye por **refrescar** | El refresco manual necesita un botón; no hay filtros |
| «RADAR EN VIVO» | Pasa a «ACTUALIZADO hh:mm» | Sin tiempo real sería engañoso |
| «3.8 NM · SECTOR SUR MAD» | Pasa a «RANGO 50 KM» | Sin geocodificación inversa |
| «HORA LOCAL» | Pasa a «ACTUALIZADO» | Lo útil es saber cuándo se refrescó |
| Nombre de aerolínea y logos (IBERIA, «//» amarillo) | Código ICAO en texto | Sin fuente abierta; los logos son marcas registradas |
| Favorito, compartir, «Seguimiento Radar 3D», campana | Se quitan | Fuera de alcance |
| FLIGHT `IB3412` | Pasa a MATRÍCULA | La API no da el número IATA |
| Horarios, aerovía, próximo fijo, «cenit en X» | Se quitan | Ninguna API gratuita los da |
| «4.2 km en vertical» | Pasa a «distancia horizontal» | Es lo que mide `dst` |
| Foto de Unsplash | Foto de planespotters con atribución | Debe ser el avión real y estar atribuida |
| Etiquetas de 9–10sp, verde `#10B981` y `W`/`E` en `#D2D6DC` como texto | 11sp y colores con contraste AA | Accesibilidad |
| Caja de búsqueda y «Volver al radar» | **Se añaden** | Requisito de la prueba (SPEC-0001) |
| `OverheadTheme` y `DetailTheme` duplicados | Un único tema en `presentation/theme` | Una sola fuente de tokens |
| Coil 2 (`coil.compose`) | Coil 3 (`coil3.compose`) | Versión oficial del proyecto |
| Wildcard imports, `Color(0x…)` sueltos, modelos de ejemplo dentro de la UI | Imports explícitos, tokens y `UiState` | ktlint y AGENTS.md §5 |

---

## Reglas mobile

- **Edge-to-edge**: `enableEdgeToEdge()` con insets a través de `Scaffold` e `imePadding()` en la
  pantalla principal.
- **Tamaño táctil mínimo: 48 dp.** Stitch usa botones de 38 y 42 dp: se suben a 48.
- **Rotación:** el estado sobrevive en el ViewModel y el hex del detalle, en `SavedStateHandle`.
- **Accesibilidad**:
  - `contentDescription` en los iconos con significado y `null` en los decorativos.
  - Unidades legibles por TalkBack («34.000 pies», «465 nudos», «4,2 kilómetros»).
  - Orden de lectura lógico.
  - Animaciones que respetan la preferencia del sistema.

---

## Instrucciones para la IA

1. Usar solo los roles de color de este documento, expuestos en `theme/`. Nunca un `Color(0x…)` fuera de
   `theme/`.
2. Usar solo el spacing, los radios y los estilos tipográficos definidos aquí.
3. Reutilizar `RadarScope`, `CallsignSearchField`, `FlightCard` y los estados comunes antes de crear
   componentes nuevos.
4. Aplicar la tabla «Adaptaciones respecto a Stitch». No reintroducir lo que se quitó.
5. Si falta un token, proponerlo; no inventar valores permanentes.
