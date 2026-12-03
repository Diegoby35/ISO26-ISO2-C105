# Iteraciones (PUD) y registro de desviaciones

> **Aviso (30/11/2026, D-31):** este borrador mide contra la **v2 de la memoria**, no contra el plan original de la Wiki, que es la referencia (Release 1 el 16/11 con 13 CU, Release 2 el 03/12 con el CU34 y Release 3 el 07/12). Los datos vigentes están en la Wiki: [Iteraciones (PUD)](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Iteraciones-(PUD)), [Planificación, apartado 10 (Plan v3)](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Planificaci%C3%B3n#10-plan-v3-replanificaci%C3%B3n-del-30112026) y [Acta nº 06](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Acta-de-reuniones#acta-de-reuni%C3%B3n-n%C2%BA-06--seguimiento-de-la-release-1-y-registro-de-desviaciones).

Borrador para la Wiki. Las fechas **originales del plan no se modifican**: «Inicio» y «Fin previsto» son las del plan v2 de la memoria (apartado 4.4). Se añaden las fechas reales, sacadas del historial de Git (primer commit de la rama del CU y merge del PR a `develop`). Las diferencias son en días naturales (positivo = retraso, negativo = adelanto).

## 1. Release 1 (producto `v0.1.0`)

| Iter. (plan v2) | CU | Inicio | Fin previsto | Inicio real | Fin real | Dif. inicio | Dif. fin | Versión del módulo (servidor / cliente-web) | Release |
|---|---|---|---|---|---|---|---|---|---|
| 1 | CU33 | 03/11 | 05/11 | 14/11 | 17/11 (PR #177) | +11 d | +12 d | 1.2.0 | v0.1.0 |
| 2 | CU32 | 06/11 | 09/11 | 23/11 | 23/11 (PR #188) | +17 d | +14 d | 1.10.0 | v0.1.0 |
| 3 | CU35 | 10/11 | 12/11 | 23/11 | 23/11 (PR #184) | +13 d | +11 d | 1.7.0 | v0.1.0 |
| 4 | CU34 | 13/11 | 16/11 | — | — (no entregado en la R1) | — | — | — | pasa a R2 |
| 5 | CU23 | 17/11 | 18/11 | 25/11 | 25/11 (PR #192) | +8 d | +7 d | 1.12.0 | v0.1.0 |
| 6 | CU25 | 19/11 | 23/11 | 14/11 | 16/11 (PR #170; correcciones 26/11 (#193, #195)) | -5 d | -7 d | 1.1.0 | v0.1.0 |
| 7 | CU27 | 24/11 | 25/11 | 23/11 | 24/11 (PR #189; corrección 27/11 (#196)) | -1 d | -1 d | 1.11.0 | v0.1.0 |
| 8 | CU11 | 26/11 | 27/11 | 14/11 | 16/11 (PR #168) | -12 d | -11 d | 1.1.0 | v0.1.0 |
| 9 | CU14 | 30/11 | 01/12 | 21/11 | 21/11 (PR #182) | -9 d | -10 d | 1.5.0 | v0.1.0 |
| 10 | CU15 | 02/12 | 03/12 | 14/11 | 25/11 (PR #190; corrección 27/11 (#198)) | -18 d | -8 d | 1.11.0 → 1.13.0 | v0.1.0 |
| 11 | CU16 | 03/12 | 07/12 | 16/11 | 17/11 (PR #174) | -17 d | -20 d | 1.2.0 | v0.1.0 |
| 12 | CU17 | 07/12 | 09/12 | 17/11 | 18/11 (PR #181; correcciones 24/11 (#186)) | -20 d | -21 d | 1.4.0 | v0.1.0 |
| 13 | CU20 | 10/12 | 14/12 | 21/11 | 23/11 (PR #183; correcciones 24/11 (#186)) | -19 d | -21 d | 1.6.0 | v0.1.0 |
| 14 | CU18 | 15/12 | 17/12 | 23/11 | 23/11 (PR #185) | -22 d | -24 d | 1.8.0 | v0.1.0 |

La Release 1 se entregó con **13 de los 14 CU previstos**: CU34 (auditoría de actividades), adelantado a la iteración 4 en el plan v2, no se llegó a hacer y se replanifica en la Release 2. La versión es la del `servidor` al fusionar el PR (`cliente-web` va a la par). La release se cerró el **27/11** (`develop → main`, #199, y `hotfix/1.13.0`, #202) y se rehace como `v0.1.0` (D-30).

## 2. Registro de desviaciones (iteraciones terminadas)

| Iteración | Desviación | Motivo (propuesta, pendiente de validar por el equipo) |
|---|---|---|
| 1 a 4 (CU33, CU32, CU35, CU23) | Inicio entre 8 y 17 días tarde; fin entre 7 y 14 días tarde | La estructura Maven multimódulo (servidor, cliente, pom padre y CI) no estuvo integrada en `develop` hasta el 09/11 (PR #159 a #167), y la estrategia del cliente (D-17) se cerró el 17/11. Hasta entonces no se pudo abrir ninguna rama de CU sobre una base común. |
| 1 a 4 (cont.) | — | Los CU de seguridad y auditoría (CU33, CU32, CU35) dependían de definir antes el modelo común y los controles de acceso (D-10, D-15), por lo que se hicieron después de los CU del médico que ya estaban diseñados (CU11, CU16). |
| 6 a 14 | Entregadas antes de lo previsto (−1 a −24 días) | Se reordenó el trabajo: se priorizó el flujo clínico del médico mientras se resolvían las dependencias de las primeras iteraciones. |
| 4 (CU34) | No entregada en la R1 | Se aplazó porque la auditoría de accesos (CU35) cubría lo imprescindible de la R1; pasa a la R2. |
| 5, 6, 10 (CU25, CU27, CU15) | Correcciones posteriores al merge | Se detectaron incoherencias con el modelo común (D-10) y la versión; se corrigieron el 26 y 27/11 (D-27, D-30). |

## 3. Replanificación (Plan v3): iteraciones pendientes

El plan original (memoria, 4.4 y 4.5) se mantiene visible. Fechas acordadas por el equipo para terminar cada CU pendiente:

| Responsable | CU y fecha de fin |
|---|---|
| Ángel | CU05 lun 30/11 · CU34 mié 02/12 · CU36 mié 09/12 |
| Diego | CU01 mar 01/12 · CU02 jue 03/12 · CU03 mié 09/12 · CU24 vie 11/12 |
| Pablo | CU26 lun 30/11 · CU04 mié 02/12 · CU07 vie 04/12 · CU31 mié 09/12 |
| Menchén | CU28 lun 30/11 · CU29 jue 03/12 · CU30 mié 09/12 |
| Óscar | CU12 lun 30/11 · CU13 vie 04/12 · CU10 mié 09/12 |
| Carla | CU21 lun 30/11 · CU19 vie 04/12 · CU06 jue 10/12 |

Cambios respecto al plan v2: la Release 2 pasa de 19 a **20 CU** (se incorpora CU34) y de martes 23/02/2027 a **viernes 11/12/2026** (último CU: CU24). El trabajo se hace en paralelo (6 personas) en lugar de una iteración tras otra. CU28 y CU12 ya están integrados en `develop` (30/11 y 28/11).

| Release | Plan original | Plan v3 |
|---|---|---|
| Release 1 `v0.1.0` | lun 21/12/2026 (14 CU) | 13 CU, cierre rehecho (D-30) |
| Release 2 `v0.2.0` | mar 23/02/2027 (19 CU) | **vie 11/12/2026** (20 CU) |
| Release 3 `v0.3.0` | vie 12/03/2027 (`1.0.0`, 5 CU) | **lun 14/12/2026** (5 CU: CU08, CU09, CU22, CU37, CU38; pocos CU, de ahí la fecha) |

## 4. Plan de versiones: numeración real

La tabla de la memoria (apartado 2.4) usa versiones de módulo `0.x.0`. Se sustituye por la numeración vigente: cada CU sube el MINOR de `servidor` y `cliente-web`, que van a la par (`1.x.0`); el producto (pom padre) usa `0.y.0`.

| Hito | Producto (pom padre) | servidor / cliente-web |
|---|---|---|
| Release 1 | v0.1.0 | 1.13.0 |
| Release 2 | v0.2.0 | 1.x.0 (a fijar al cerrarla) |
| Release 3 | v0.3.0 | 1.x.0 |

Hueco histórico que no se reescribe (D-30): `1.9.0` solo existió como SNAPSHOT en una rama y nunca se integró (se pasó de `1.8.0` a `1.10.0`); a partir de ahora no se saltan versiones.
