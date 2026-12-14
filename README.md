# Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica (SESCAM) · Grupo C105

Proyecto de **Ingeniería del Software II** (curso 2026/27, ESI - UCLM). Sistema para gestionar el radiodiagnóstico y la imagen médica del SESCAM: citas, solicitud y prescripción de pruebas, informes e imágenes, seguimiento del paciente, estadísticas y auditoría. Está desarrollado con el **Proceso Unificado de Desarrollo (PUD)**: dirigido por casos de uso, iterativo e incremental y centrado en la arquitectura, con un caso de uso (CU) por iteración. Los 38 requisitos funcionales (RF01-RF38) se corresponden con los 38 CU.

Toda la documentación (planificación, iteraciones, actas, decisiones, calidad, casos de prueba y diagramas) está en la **[wiki del proyecto](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki)**.

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `servidor/` | Módulo Maven del servidor: dominio, servicios de cada CU y su auditoría. |
| `cliente/cliente-web/` | Módulo Maven del cliente web: una pantalla por CU, con vista, controlador y HTTP. Su [README](cliente/cliente-web/README.md) explica cada CU y cómo probarlo a mano. |
| `docs/` | Diagramas de análisis y diseño de los 38 CU (Visual Paradigm), planificación y calidad. |
| `INSTRUCTIONS_AI/` | Guías y contexto para el agente de IA que implementa el código (`CLAUDE.md`, `AGENTS.md`, `GUIA_DESARROLLO_CU.md`, `REPO_MAP.md`). |
| `scripts/` | Utilidades, como el generador del mapa del repositorio. |
| `DECISIONS.md` | Registro de decisiones de diseño y de proceso (D-01, D-02…). |

El `pom.xml` de la raíz es el pom padre (`radiodiagnostico`) con los módulos `servidor` y `cliente`.

## Cómo compilar y probar

Requisitos: **Java 21** y **Maven**.

```bash
# Compila y ejecuta todos los tests de servidor y cliente.
# JaCoCo exige una cobertura mínima del 75 %.
mvn -B verify
```

Para arrancar el cliente web:

```bash
mvn -pl cliente/cliente-web -am install
mvn -pl cliente/cliente-web exec:java -Dexec.mainClass=es.uclm.esi.iso2.cliente.web.AplicacionClienteWeb
```

Después se abre <http://localhost:8080>. Las pantallas de cada CU y los datos de ejemplo para probarlas están en el [README del cliente web](cliente/cliente-web/README.md).

## Flujo de trabajo (Git Flow)

- Cada tarea es una *issue* y se desarrolla en una rama `feature/*`; nunca se trabaja directamente en `develop` ni en `main`.
- Los *pull requests* se integran en `develop` y los revisa otra persona.
- A `main` solo llegan las ramas `release/x.y.z` y `hotfix/x.y.z`; un workflow lo comprueba en cada PR. Cada release se etiqueta como `vX.Y.Z` y vuelve a `develop` (D-30).
- La integración continua ejecuta `mvn -B verify` en cada push y PR a `develop` y `main`.
- Commits con prefijos `feat:`, `fix:`, `docs:`, `style:` y `refactor:`.

## Versiones

| Release | Versión |
|---|---|
| Release 1 | `v0.1.0` |
| Release 2 | `v0.2.0` |
| Release 3 | `v0.3.0` |
| Entrega final | `v1.0.0` (15/12/2026) |

La lista completa está en las [releases](https://github.com/Diegoby35/ISO26-ISO2-C105/releases) del repositorio.

## Equipo

| Miembro | Rol |
|---|---|
| Diego Pérez Camacho | Coordinador |
| Pablo Santillana Fernández | Secretario |
| Óscar Puebla López | Experto en Git |
| Carla Rodríguez Romero | Experta en Maven |
| Pablo Menchén Sánchez | Experto en Programación |
| Ángel Sánchez-Mateos Camacho | Experto en Inteligencia Artificial |
