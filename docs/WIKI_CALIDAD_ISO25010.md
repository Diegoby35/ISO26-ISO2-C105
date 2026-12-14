# Calidad del producto: ISO/IEC 25010

Página para la Wiki (resumen del apartado 3.3 de la memoria). Se usa el modelo de 2023, con nueve características. La prioridad se decidió por la naturaleza clínica de los datos y las consecuencias de un fallo para el paciente.

| Característica | Prioridad | Por qué importa en este sistema |
|---|---|---|
| Seguridad | Crítica | Datos de salud (art. 9 RGPD, LOPDGDD) y Esquema Nacional de Seguridad (RD 311/2022). Roles, permisos y auditoría de accesos (RF33–RF35). |
| Adecuación funcional | Crítica | Solo aporta valor si cubre los 38 RF y los resuelve bien: una cita mal asignada o una urgencia ignorada tiene impacto asistencial. |
| Protección (safety) | Alta | Identificación del paciente, consentimiento y contraste, peticiones urgentes sin citar. |
| Compatibilidad | Alta | Integración con SSO, HCE, admisión y RIS/PACS (DICOM, HL7, FHIR; RF36). |
| Fiabilidad | Alta | Actividad diaria y continua; sin dobles reservas de un mismo hueco. |
| Mantenibilidad | Alta | 38 iteraciones sobre un proyecto multimódulo con mucho código generado por IA. |
| Capacidad de interacción | Media | Pacientes muy heterogéneos; accesibilidad según RD 1112/2018. |
| Flexibilidad | Media | Cliente web adaptable a escritorio, móvil y tableta (RNF-03, comprobado más abajo). El cliente web llama directamente a las interfaces del servidor (D-13, D-17); la API REST y los clientes nativos quedan como evolución futura y no forman parte de la entrega. |
| Eficiencia de desempeño | Media | Consultas frecuentes ágiles; el volumen no exige optimización extrema. |

## Cómo se controla

- Requisitos no funcionales (RNF-01 a RNF-17) y funcionales derivados, con criterio de aceptación medible (memoria, 3.3.2).
- Definition of Done por CU: tests de los criterios de aceptación, `mvn verify` en verde con cobertura JaCoCo ≥ 75 % por módulo, PR revisado por otra persona y versión actualizada (memoria, 3.4).
- Cada PR indica qué ha hecho la IA y qué ha revisado el equipo (plantilla de PR).

## RNF-03 · Cliente web adaptable: cómo se comprueba

**Requisito (memoria, 3.3.2):** todas las funcionalidades de cada actor se pueden usar desde ordenador, teléfono móvil y tableta a través del cliente web adaptable, con anchos de 360 a 1920 px.

**Cómo está hecho:** todas las pantallas generan su cabecera con `PaginaHtml.cabecera`, que incluye la etiqueta `viewport` (el móvil usa el ancho real de la pantalla) y las reglas comunes:

- ninguna caja se sale de la pantalla (`box-sizing: border-box`, texto largo partido, imágenes al 100 % como máximo);
- una tabla que no cabe se desplaza en horizontal dentro de su propia caja, sin ensanchar la página. El criterio 1.4.10 (*Reflow*) de WCAG 2.1 solo exceptúa el contenido que necesita filas y columnas para entenderse; en este cliente lo cumplen todas las tablas: las 41 que salen en las páginas medidas el 14/12/2026 son de datos, con cabeceras (`th`), y ninguna se usa para maquetar. Una tabla nueva tiene que seguir siéndolo;
- hasta 48rem (768 px): márgenes más pequeños, los formularios de las filas ocupan varias líneas, los botones y campos miden al menos 44 px de alto para tocarlos con el dedo y las casillas y botones de opción pasan de 13 a 24 px, el mínimo del criterio 2.5.8 de WCAG 2.2.

**Test automático:** `PaginaHtmlTest.cabeceraAdaptable` comprueba que la cabecera lleva la etiqueta `viewport` y estas reglas. No comprueba su efecto en pantalla: eso se comprueba midiendo en el navegador, como se explica a continuación.

**Comprobación en el navegador (10/12/2026, repetida el 11/12 y el 14/12/2026):** se mide si la página es más ancha que la pantalla, la altura de botones, desplegables y campos y el tamaño de las casillas y botones de opción, con los datos de ejemplo y en seis anchos. Primero se midieron las 28 pantallas de `develop` 1.30.0 antes y después del cambio; el 11/12/2026 se repitió en la rama de la D-52, con el CU30, el CU03 y el CU06 ya integrados, sobre las 32 páginas: el inicio y los 31 enlaces de su menú, tal como se abren (sin enviar formularios). Además se abrieron las 30 páginas que reciben parámetros con identificadores que no existen y muy largos, sin espacios: 27 muestran su mensaje de error y ninguna se sale del ancho ni tiene controles pequeños a 360 y 768 px. También se midió el **ancho** de los botones: ninguno baja de 44 px. El 11/12/2026, con el CU36 ya integrado, se repitió todo sobre `develop`: 33 páginas (el inicio y los 32 enlaces del menú) y 31 páginas de error, de las que 28 muestran su mensaje, con el mismo resultado.

**Nueva medición (14/12/2026, `develop` con los 38 CU, `servidor` y `cliente-web` 1.39.0):** se repite con las pantallas de los CU integrados después del CU36 (CU22, CU08 del paciente y de Admisión, CU09, CU37 y CU38). Son **39 páginas** (el inicio y los 38 enlaces del menú), tal como se abren y con los datos de ejemplo, a los mismos seis anchos. Ninguna se sale del ancho, ningún botón, desplegable o campo baja de 44 px de alto hasta 768 px, ningún botón baja de 44 px de ancho y las 56 casillas y botones de opción (30 de ellos del CU09) miden al menos 24 px. Las 41 tablas que salen son de datos, con cabeceras (`th`). Además se abrieron las **37 páginas que reciben parámetros** con identificadores que no existen y muy largos, sin espacios: 32 muestran su mensaje de error, las otras 5 (`/estadisticas-solicitudes`, `/citas`, `/agenda-diaria`, `/informes-operativos` y `/reportes-uso`) muestran la pantalla sin datos, y ninguna se sale del ancho ni tiene controles pequeños a 360 y 768 px.

| Ancho | Dispositivo | Se salen antes del cambio (28) | Después del cambio (28) | Rama D-52 (32) | `develop` con el CU36 (33) | `develop` con los 38 CU, 14/12 (39) | Botones y campos de menos de 44 px de alto | Casillas de menos de 24 px |
|---|---|---|---|---|---|---|---|---|
| 360 px | Móvil pequeño | 19 | 0 | 0 | **0** | **0** | 0 | 0 |
| 375 px | Móvil | — | 0 | 0 | **0** | **0** | 0 | 0 |
| 768 px | Tableta | — | 0 | 0 | **0** | **0** | 0 | 0 |
| 1024 px | Tableta horizontal | — | 0 | 0 | **0** | **0** | — | — |
| 1280 px | Escritorio | 1 (`/lista-espera`) | 0 | 0 | **0** | **0** | — | — |
| 1920 px | Escritorio grande | — | 0 | 0 | **0** | **0** | — | — |

Antes del cambio, 19 de las 28 pantallas se salían a 360 px (sobre todo por las tablas) y `/lista-espera` también en escritorio. Las 23 casillas y botones de opción que había (CU02, CU11, CU12 y CU32) medían 13 px en el móvil; ahora miden 24 px, igual que la del CU36.

| Móvil (375 px) | Tabla desplazada en el móvil | Tableta (768 px) | Escritorio (1280 px) |
|---|---|---|---|
| ![CU01 en el móvil](capturas/rnf-03/movil-375-cu01-mis-citas.jpg) | ![CU04: columna Cancelar](capturas/rnf-03/movil-375-cu04-tabla-desplazada.jpg) | ![CU17 en la tableta](capturas/rnf-03/tableta-768-cu17-agendas.jpg) | ![CU01 en el escritorio](capturas/rnf-03/escritorio-1280-cu01-mis-citas.jpg) |

**Límites:**

- la comprobación se ha hecho con el modo de dispositivo del navegador (Chromium), no en teléfonos reales;
- falta repetirla en Safari de iOS y iPadOS;
- no cubre todos los estados: no se midieron los resultados que salen después de enviar cada formulario (confirmaciones, errores de validación de un `POST`), aunque usan la misma cabecera y las mismas reglas;
- las pantallas de los CU integrados después del CU36 (CU22, CU08, CU09, CU37 y CU38) ya se midieron el 14/12/2026, antes de la `v1.0.0`, con el mismo resultado;
- 24 px es el mínimo de WCAG 2.2 (nivel AA) para las casillas; el tamaño recomendado de 44 px (nivel AAA) solo se cumple en botones y campos.
