# Contexto para agentes de IA

Proyecto: Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica (SESCAM). Ingeniería del Software II, UCLM. Metodología PUD (casos de uso, iterativo, centrado en la arquitectura).

**Regla base:** el ingeniero diseña interfaces y contratos; la IA implementa los contratos. Nada de *vibe coding*: no se toman decisiones de arquitectura por omisión y todo cambio lo revisa una persona.

## Documentos que mandan (léelos antes de tocar código)
- `GUIA_DESARROLLO_CU.md`: paquetes, naming, estructura de un CU, pruebas y cierre.
- `DECISIONS.md`: decisiones D-xx vigentes (modelo común D-10, versionado y ramas D-30...). Si algo no está decidido, pregunta; no lo inventes.
- Plan, actas y especificaciones: Wiki del repositorio.

## Estructura
Maven multimódulo, Java 21: `pom.xml` padre (versión del **producto**), `servidor/` y `cliente/` (`cliente-web`, adaptable a móvil y tableta; el cliente móvil se retiró con la D-52). Cada módulo tiene su propia versión. El cliente depende solo de las interfaces `I*Service` y sus DTO del servidor.

## Pruebas
- Solo unitarias, con JUnit 6 y **sin Mockito**: dobles escritos a mano.
- JaCoCo exige ≥ 75 % por módulo; `mvn -B verify` desde la raíz debe pasar.

## Ramas y versiones (D-30)
- `feature/CUxx-*` desde `develop` y PR a `develop`. A `main` solo llegan `release/x.y.z` y `hotfix/x.y.z`; nunca `develop` ni `feature/*`.
- Cada CU sube el MINOR de los módulos que modifica (sin saltar números); PATCH solo en correcciones o refactor sin cambio funcional.
- Etiquetas `vX.Y.Z` solo del producto (pom padre). `hotfix/*` solo corrige versiones ya entregadas.
- No borres tags ni reescribas historial. No hagas commits directos a `main` ni a `develop`.

## Commits y PR
- Commits con la cuenta `@alu.uclm.es` del autor.
- Todo PR rellena la plantilla: qué hizo la IA y qué revisó o validó el equipo. Un humano distinto del autor aprueba.

## Seguridad
Sin datos personales o clínicos reales, credenciales ni claves en el repo.
