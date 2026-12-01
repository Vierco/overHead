# ADR-0001 - Clean Architecture en un único módulo `:app`, separada por paquetes

## Estado

Propuesta — 2026-12-01

## Contexto

overHead necesita una separación clara en capas Data, Domain y Presentation. La app es pequeña: dos
pantallas, una fuente principal, dos secundarias y la ubicación. El plazo es de 36 a 48 horas y se
prioriza la claridad y la separación de responsabilidades.

## Decisión

Un único módulo Gradle `:app` con las capas como **paquetes**: `domain`, `data` y `presentation`, más
`di` (Hilt) y `core` (`Result`, dispatchers). Las reglas de dependencia (ARCHITECTURE.md §3) son
explícitas y se revisan en cada cambio: `domain` es Kotlin puro y `presentation` no importa `data`.

## Alternativas consideradas

1. **Multimódulo (`:domain` JVM puro, `:data`, `:app`)**. El compilador haría cumplir los límites, pero
   triplica la configuración de Gradle (o exige convention plugins) para tres paquetes pequeños. Es un
   coste desproporcionado para la prueba.
2. **Módulo por feature (`:feature:radar`, `:feature:detail`)**. Pensado para equipos y apps grandes.
   Aquí solo añadiría ruido.
3. **Paquetes en un módulo (elegida)**. Separación igual de visible al leer el código, con un solo
   `build.gradle.kts`.

## Consecuencias

**Positivas**

- La estructura se entiende de un vistazo y el build es más simple.
- Los nombres de capa (Data, Domain y Presentation) se ven directamente en los paquetes.

**Negativas / deuda**

- Los límites **no los garantiza el compilador**: un `import` de `data` en `presentation` compilaría. Se
  mitiga con la revisión de imports del checklist de RULES.md. Con más tiempo, se añadiría un test de
  arquitectura (Konsist) o se extraería `:domain` a un módulo JVM.

## Referencias

- AGENTS.md §2. ARCHITECTURE.md.
