# DESIGN.md

DESIGN.md **mínimo**, basado en las maquetas de Stitch (`MainScreen` y `DetailScreen`). Las maquetas son
**orientativas**: sirven de referencia de estilo, no de lista de funcionalidades. Lo que queda fuera
está en las specs, en el apartado No objetivos.

## Identidad

- **Nombre:** overHead. Logotipo tipográfico: «over» en `onSurface` y «HEAD» en `primary`.
- **Estilo:** instrumento de aviación sobrio. Fondo cálido y claro, rojo como único acento, datos en
  tipografía monoespaciada y mucha jerarquía tipográfica.
- **Palabras clave:** técnica, legible, calmada, precisa.

## Plataforma

- Android, teléfono, en vertical. La horizontal funciona con scroll, sin un layout específico.

---

## Color

> **Valores provisionales**, tomados de las capturas de las maquetas. Se sustituirán por los exactos de
> los ficheros `.kt` de Stitch cuando estén en el repo. Solo se usan estos roles.

```yaml
light:
  primary: "#C8102E"            # rojo de acento: logo «HEAD», vuelo destacado, flecha de ruta, botón principal
  onPrimary: "#FFFFFF"
  primaryContainer: "#FBE9EB"   # halo del avión destacado en el radar, fondo del bloque de distancia
  onPrimaryContainer: "#8A0B1F"
  background: "#F5F3EF"         # fondo cálido
  surface: "#FFFFFF"            # tarjetas
  surfaceVariant: "#EFEBE4"     # panel del radar, distintivos de indicativo y tipo
  onSurface: "#1A1A1A"          # texto principal
  onSurfaceVariant: "#5F5B55"   # etiquetas y texto secundario
  outline: "#B9B3AA"            # anillos del radar
  outlineVariant: "#E3DED6"     # bordes de tarjeta y divisores
  climb: "#2E7D32"              # fase Ascenso (semántico)
  level: "#1E5BB8"              # fase Crucero/Nivel (semántico)
  descent: "#B26A00"            # fase Descenso (semántico)
  error: "#B3261E"
```

- **Modo oscuro:** sigue al sistema. Se deriva de la paleta clara con el mismo criterio que Material 3:
  fondos oscuros cálidos (nunca negro puro) y acentos aclarados hasta cumplir el contraste. Valores a
  fijar al implementar el tema.
- **Sin color dinámico** (Material You): la identidad es fija.
- El contraste es **WCAG AA**: 4,5:1 para texto normal y 3:1 para texto grande e iconos.
- **La fase de vuelo nunca se comunica solo con color:** siempre va con texto y flecha (↑, ↓, →).

---

## Tipografía

Las maquetas combinan dos familias:

| Uso | Familia | Estilo M3 |
|---|---|---|
| Ruta `MAD → BIO`, títulos | Sans geométrica en negrita | `headlineMedium` / `titleLarge` |
| Valores de telemetría (`34,000 ft`) | Sans en negrita | `titleLarge` |
| Etiquetas en mayúsculas (`ALTITUD`, `VUELOS OVERHEAD`), indicativos, hora | **Monoespaciada** | `labelMedium` / `labelSmall` |
| Texto secundario (aerolínea · matrícula) | Sans | `bodyMedium` |

- **Familias**: las exactas saldrán de los `.kt` de Stitch. Si son de Google Fonts, se empaquetan en
  `res/font` (sin descarga en tiempo de ejecución). Si no se pueden obtener, se usa la sans del sistema
  y `FontFamily.Monospace`.
- Todos los tamaños en `sp`. El texto debe escalar hasta el 200 % sin cortarse: no se fijan alturas.

---

## Spacing

Unidad base de 4 dp.

```yaml
spacing:
  xs: 4dp
  sm: 8dp
  md: 16dp     # margen lateral de pantalla y padding de tarjetas
  lg: 24dp
  xl: 32dp
```

## Radios

```yaml
radius:
  small: 8dp     # distintivos (indicativo, FL, fase)
  medium: 16dp   # tarjetas de vuelo, bloque de telemetría
  large: 24dp    # panel del radar, foto del detalle
```

## Elevación

Sin sombras marcadas: tarjetas `surface` con borde `outlineVariant` de 1 dp. El vuelo destacado lleva
borde `primary` de 2 dp.

---

## Componentes

### `RadarScope` (pantalla principal, parte superior)

- Panel `surfaceVariant`, radio `large` y relación cuadrada. Lleva una rejilla de puntos sutil de fondo.
- Tres anillos concéntricos (`outline`) y ejes N/S/E/O con etiquetas `N 000°`, `S 180°`, `E` y `W`. En el
  centro, el usuario («CENIT»).
- Un icono de avión por vuelo, **girado según su rumbo**, situado por `dir` y `dst`.
  - El más cercano va en `primary` con halo `primaryContainer`.
  - El resto, en `onSurfaceVariant`.
  - Cada uno lleva una etiqueta `IBE3412 FL340`.
- **Animación decorativa**: deriva lenta de los iconos en su rumbo (unos pocos dp, en bucle) y barrido
  suave. Solo visual (SPEC-0001 RF-3). Se **desactiva** si el sistema tiene las animaciones reducidas.
- En las esquinas inferiores, `RANGO: 50 KM`.
- Accesibilidad: el radar entero es **un elemento** con descripción («Radar: 3 aviones en 50 km. El más
  cercano, IBE3412 a 4,2 km»). La lista de abajo es la vía accesible.

### `CallsignSearchField` (entre el radar y las tarjetas)

- Encima, la etiqueta **«Búsqueda por ICAO»** en `labelMedium` monoespaciada y `onSurfaceVariant`.
- Debajo, un `OutlinedTextField` de una línea, ancho completo y radio `medium`:
  - Placeholder «Indicativo, p. ej. IBE3412».
  - Icono de lupa al inicio y botón de borrar al final cuando hay texto.
  - `KeyboardCapitalization.Characters` e `ImeAction.Search`.
- La ayuda de query inválida aparece como `supportingText` del campo, con color `error` e icono. No es
  una pantalla de error.

### Modo búsqueda: radar plegado y «Volver al radar»

- Al haber texto, `RadarScope` se pliega con `AnimatedVisibility` (`shrinkVertically` + `fadeOut`), con
  la duración por defecto de Material.
- En su lugar aparece un botón tonal **«‹ Volver al radar»** (icono de radar + texto), de ancho
  completo y alto mínimo de 48 dp.
- Al pulsarlo, se vacía la caja, se oculta el teclado y el radar se despliega con la animación inversa.
- Si el sistema tiene las animaciones reducidas, el cambio es instantáneo.

### `FlightCard` (lista de vuelos cercanos o de resultados)

- Tarjeta `surface`, radio `medium` y ancho completo. Toda la tarjeta es clicable, con un mínimo de
  48 dp.
- Izquierda: recuadro `surfaceVariant` con el tipo ICAO, una silueta genérica de avión y el código ICAO
  de la aerolínea. **No hay logos.**
- Derecha:
  - Línea 1: `MAD → BIO` con la flecha en `primary`, o el indicativo si no hay ruta, y el distintivo del
    indicativo.
  - Línea 2: aerolínea · matrícula.
  - Fila de datos con etiqueta monoespaciada y valor: ALTITUD, VELOCIDAD, DISTANCIA (en `primary`) y
    FASE (con color semántico, texto y flecha). En modo búsqueda no hay DISTANCIA: la fila muestra
    ALTITUD, VELOCIDAD y FASE.
- En modo radar, el vuelo más cercano lleva borde `primary` y una cinta «EN CABECERA».
- Semántica: un único elemento con descripción completa y rol de botón.

### Detalle

- **Cabecera**: «‹ Radar» en `primary` para volver y, como título, el indicativo con una etiqueta
  monoespaciada encima. Sin favorito ni compartir.
- **Foto**: radio `large`, relación 16:9 y ligera inclinación decorativa opcional. Debajo, «Foto:
  {fotógrafo}» en `labelSmall`, pulsable. Placeholder: silueta de avión sobre `surfaceVariant`.
- **Tarjeta de ruta**: distintivo de texto con el código ICAO de la aerolínea (sin logo), `MAD → BIO`,
  nombres de los aeropuertos, distintivo de fase, y casillas INDICATIVO y SQUAWK. Lleva la etiqueta
  «Ruta estimada».
- **Bloque de telemetría**: título monoespaciado y una fila por dato, con icono en círculo
  `surfaceVariant`, etiqueta en mayúsculas, valor grande y una línea secundaria:
  - Altitud con FL y tasa.
  - Velocidad con km/h, TAS, Mach y viento.
  - Distancia a ti, con el fondo destacado en `primaryContainer`.
  - Rumbo con punto cardinal.
  - Identificación.
- **Sin** horarios, aerovía, botón 3D ni campana.

### Estados de pantalla (componente común)

| Estado | Contenido |
|---|---|
| Permiso necesario | Radar vacío atenuado + explicación + botón `primary` «Permitir ubicación» |
| Permiso denegado | Igual, con «Abrir ajustes» |
| Localizando / Cargando | Radar con el barrido animado + texto «Localizando…» o «Buscando aviones…» |
| Vacío | Radar vacío + «Ningún avión sobre ti ahora mismo» + «Refrescar» |
| Error | Icono + mensaje + «Reintentar» |
| Éxito | Radar + lista |
| Búsqueda: cargando | Indicador lineal bajo la caja |
| Búsqueda: vacío | Icono + «IBE3412 no está en el aire ahora mismo» + pista «Usa el indicativo ICAO (IBE, no IB)» |
| Búsqueda: error | Icono + mensaje + «Reintentar» |

Siempre hay icono y texto: ningún estado se comunica solo con color.

---

## Reglas mobile

- **Edge-to-edge**: `enableEdgeToEdge()` con insets a través de `Scaffold`.
- **Tamaño táctil mínimo: 48 dp.**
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
2. Usar solo el spacing y los radios definidos aquí.
3. Reutilizar `RadarScope`, `CallsignSearchField`, `FlightCard` y los estados comunes antes de crear componentes nuevos.
4. No implementar los elementos de las maquetas marcados como No objetivos en las specs.
5. Si falta un token, proponerlo; no inventar valores permanentes.
