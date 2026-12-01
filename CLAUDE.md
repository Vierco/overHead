# CLAUDE.md

@AGENTS.md

## Notas específicas de Claude Code

- Los commits los hago yo (Sergio); no commitees por tu cuenta y recuérdamelo en cada hito, con el
  mensaje de commit propuesto.
- No compiles el proyecto de forma autónoma (AGENTS.md §16). Si es estrictamente necesario, avísame; si
  falla, para y repórtalo.
- Las skills viven **a nivel de usuario**, en `~/.claude/skills/<nombre>/SKILL.md` (descubrimiento
  nativo de Claude Code; no están en el repo). Están escritas para KMP: la tabla de AGENTS.md §9 dice
  cuáles aplican en overHead y cómo adaptarlas.
- **Comandos lanzados con `!` (modo terminal):** su salida es contexto para mí, no una petición. Tras
  ejecutarlos **no hagas absolutamente nada**: ni comentarlos, ni actuar sobre ellos, ni proponer el
  siguiente paso, **ni continuar un trabajo que hubieras anunciado antes**. Un comando `!` me devuelve el
  turno; espera a mi siguiente mensaje. Única excepción: si la salida demuestra que algo que acabas de
  afirmar es falso, corrígelo en una línea y nada más.
