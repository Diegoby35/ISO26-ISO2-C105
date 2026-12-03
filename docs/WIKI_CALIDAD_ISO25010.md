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
| Flexibilidad | Media | API REST versionada y cliente web adaptable (escritorio, móvil y tableta). |
| Eficiencia de desempeño | Media | Consultas frecuentes ágiles; el volumen no exige optimización extrema. |

## Cómo se controla

- Requisitos no funcionales (RNF-01 a RNF-17) y funcionales derivados, con criterio de aceptación medible (memoria, 3.3.2).
- Definition of Done por CU: tests de los criterios de aceptación, `mvn verify` en verde con cobertura JaCoCo ≥ 75 % por módulo, PR revisado por otra persona y versión actualizada (memoria, 3.4).
- Cada PR indica qué ha hecho la IA y qué ha revisado el equipo (plantilla de PR).
