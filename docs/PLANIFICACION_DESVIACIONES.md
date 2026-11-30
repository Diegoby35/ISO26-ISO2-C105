# Iteraciones (PUD) y registro de desviaciones

Borrador para la Wiki. Las fechas **originales del plan no se modifican**: las columnas «Inicio» y «Fin previsto» se copian del plan publicado y solo se añaden las reales. Las celdas `⟨…⟩` las completa el equipo (plan de la Wiki y actas); las fechas reales salen del historial de Git (primer commit de la rama del CU y merge del PR a `develop`).

## 1. Release 1 (producto `v0.1.0`) — iteraciones 1 a 13

| Iteración | CU | Inicio | Fin previsto | Inicio real | Fin real | Versión del módulo (servidor / cliente-web) | Release |
|---|---|---|---|---|---|---|---|
| 1 | CU33 | 03/11 | 03/11 | 14/11 | 17/11 (PR #177) | 1.2.0 | v0.1.0 |
| 2 | CU32 | ⟨⟩ | ⟨⟩ | 23/11 | 23/11 (PR #188) | 1.10.0 | v0.1.0 |
| 3 | CU35 | ⟨⟩ | ⟨⟩ | 23/11 | 23/11 (PR #184) | 1.7.0 | v0.1.0 |
| 4 | CU23 | ⟨⟩ | ⟨⟩ | 25/11 | 25/11 (PR #192) | 1.12.0 | v0.1.0 |
| 5 | CU25 | ⟨⟩ | ⟨⟩ | 14/11 | 16/11 (PR #170); correcciones 26/11 (#193, #195) | 1.1.0 | v0.1.0 |
| 6 | CU27 | ⟨⟩ | ⟨⟩ | 23/11 | 24/11 (PR #189); corrección 27/11 (#196) | 1.11.0 | v0.1.0 |
| 7 | CU11 | ⟨⟩ | ⟨⟩ | 14/11 | 16/11 (PR #168) | 1.1.0 | v0.1.0 |
| 8 | CU14 | ⟨⟩ | ⟨⟩ | 21/11 | 21/11 (PR #182) | 1.5.0 | v0.1.0 |
| 9 | CU15 | ⟨⟩ | ⟨⟩ | 14/11 | 25/11 (PR #190); corrección 27/11 (#198) | 1.11.0 → 1.13.0 | v0.1.0 |
| 10 | CU16 | ⟨⟩ | ⟨⟩ | 16/11 | 17/11 (PR #174) | 1.2.0 | v0.1.0 |
| 11 | CU17 | ⟨⟩ | ⟨⟩ | 17/11 | 18/11 (PR #181); correcciones 24/11 (#186) | 1.4.0 | v0.1.0 |
| 12 | CU20 | ⟨⟩ | ⟨⟩ | 21/11 | 23/11 (PR #183); correcciones 24/11 (#186) | 1.6.0 | v0.1.0 |
| 13 | CU18 | 13/11 | 16/11 | 23/11 | 23/11 (PR #185) | 1.8.0 | v0.1.0 |

La numeración de iteraciones sigue el plan; el orden real de entrega fue distinto (por fecha de fin real: CU11, CU25, CU16, CU33, CU17, CU14, CU20/CU35/CU18/CU32, CU27, CU15, CU23). La versión es la del `servidor` al fusionar el PR (el `cliente-web` va a la par). La Release 1 se cerró el **27/11** (`develop → main`, #199, y `hotfix/1.13.0`, #202); se rehace como `v0.1.0` según D-30.

## 2. Registro de desviaciones (iteraciones terminadas)

| Iteración | Desviación (fin real − fin previsto) | Motivo del retraso |
|---|---|---|
| 1 a 13 | ⟨calcular con las fechas previstas de la Wiki⟩ (entre 5 y 19 días según la tutora) | ⟨motivo en el acta de la reunión de ⟨fecha⟩⟩ |

Causas comprobables en el repositorio, a citar en el acta si el equipo las confirma: la estructura Maven del proyecto no estuvo integrada en `develop` hasta el 09/11 (PR #159 a #167), y el primer CU llegó el 16/11. Los motivos definitivos los fija el equipo; no se inventan aquí.

## 3. Iteraciones pendientes y replanificación

Procedimiento acordado con la tutora: no se tocan las fechas originales; se decide en reunión si siguen siendo viables, y si no, se publica una **nueva versión del plan** (Plan v3) manteniendo visible el original y se registra la decisión en `DECISIONS.md`.

| Elemento | Plan original | Plan v3 (a decidir en reunión) |
|---|---|---|
| Iteración 14 en adelante | ⟨⟩ | ⟨⟩ |
| Release 2 (`v0.2.0`) | ⟨⟩ | ⟨⟩ |
| Release 3 (`v0.3.0`) | ⟨⟩ | ⟨⟩ |

Dato de partida: `develop` ya contiene CU12 y CU28 (servidor `1.15.0-SNAPSHOT`), que pertenecen a la Release 2. Tras fusionar `release/0.1.0` en `develop`, el pom padre pasa a `0.2.0-SNAPSHOT`.

## 4. Plan de versiones: numeración real

La tabla de la memoria (apartado 2.4) usa versiones de módulo `0.x.0`. Se sustituye por la numeración vigente: cada CU sube el MINOR de `servidor` y `cliente-web`, que van a la par (`1.x.0`); el producto (pom padre) usa `0.y.0` hasta la `1.0.0` de la Release final.

| Hito | Producto (pom padre) | servidor / cliente-web |
|---|---|---|
| Release 1 | v0.1.0 | 1.13.0 |
| Release 2 | v0.2.0 | 1.x.0 (a fijar tras cerrar la release) |
| Release 3 | v1.0.0 (o v0.3.0 si se mantiene el plan indicado por la tutora) | 1.x.0 |

Huecos históricos que no se reescriben (D-30): `1.9.0` solo existió como SNAPSHOT y `1.11.0` se usó sin haberse publicado `1.10.x` de forma continua; a partir de ahora no se saltan versiones.
