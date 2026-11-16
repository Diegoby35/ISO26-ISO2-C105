# DECISIONS.md

Registro de decisiones y supuestos del proyecto de Ingeniería del Software II. Este documento acompaña a la planificación y a los casos de uso; no sustituye la memoria teórica ni las decisiones que debe aprobar el equipo humano.

## Contexto y objetivo

El sistema gestionará pruebas radiológicas e imagen médica del Servicio de Salud de Castilla-La Mancha (SESCAM): solicitudes, citación, realización e informes, además de agendas, recursos y seguimiento. Debe poder evolucionar hacia clientes web, de escritorio y móviles, e integrarse progresivamente con servicios hospitalarios.

El proceso se guiará por el Proceso Unificado de Desarrollo (PUD): dirigido por casos de uso, iterativo e incremental, y centrado en una arquitectura explícita. El equipo humano conserva la responsabilidad de analizar requisitos, priorizar casos de uso, planificar, decidir la arquitectura y diseñar contratos y pruebas. La IA puede apoyar la implementación y ejecución de pruebas bajo revisión humana.

## Decisiones y supuestos iniciales

### D-01 — Trazabilidad de requisitos y casos de uso

- **Decisión inicial:** utilizar como referencia de planificación el mapeo 1:1 entre cada requisito funcional y un caso de uso, y entre cada caso de uso y una iteración.
- **Motivo:** es la simplificación recomendada por el enunciado para estimar inicialmente el proyecto.
- **Consecuencia:** el catálogo de casos de uso debe conservar enlaces a los requisitos de origen y a la iteración/release que los realiza.
- **Revisión:** el equipo debe comprobar que esta simplificación no agrupe artificialmente funcionalidades que deban tratarse juntas ni fragmente flujos coherentes.

### D-02 — Fases e iteraciones de planificación

- **Decisión inicial:** contemplar una Iteración 0 de inicio, iteraciones de realización asociadas a casos de uso y una Iteración N de transición, integración, pruebas de integración, despliegue y cierre.
- **Supuestos del enunciado:** para estimaciones iniciales, Iteración 0 cuesta 1.000 € y la Iteración N cuesta 2.000 € en recursos humanos. Una semana de consultoría humana equivale a 40 horas.
- **Pendiente del equipo:** estimar el coste y duración de las iteraciones de realización, explicitar calendario de releases, capacidad del equipo, revisión humana de entregables de IA y costes de licencias/modelos. Las estimaciones deben reflejar incertidumbre y el posible sesgo de optimismo.

### D-03 — Arquitectura por componentes y contratos

- **Decisión inicial:** organizar el sistema en componentes cohesivos con bajo acoplamiento, que se comuniquen mediante interfaces explícitas. El diseño debe separar responsabilidades de presentación, aplicación/servicios, dominio e infraestructura.
- **Motivo:** permite desarrollar e integrar incrementos de manera controlada, manteniendo contratos comprensibles entre módulos.
- **Dirección tecnológica:** Java y Maven son la opción de referencia recomendada por el enunciado. Cada componente planificado debe tener responsabilidades, versión Semantic Versioning, interfaces y criterios de aceptación documentados.
- **Estado actual:** el código inicial de este repositorio es un único módulo Maven; todavía no demuestra una arquitectura multimódulo ni contratos entre componentes. La descomposición deberá decidirse y aplicarse en las iteraciones correspondientes, evitando crear módulos sin un caso de uso y una responsabilidad justificados.

### D-04 — Integraciones hospitalarias

- **Decisión inicial:** mantener las integraciones con SSO, Historia Clínica Electrónica, admisión y RIS/PACS como límites de integración explícitos, con adaptadores detrás de contratos propios cuando se planifiquen esos casos de uso.
- **Estándares a considerar:** DICOM para imágenes y los estándares HL7/FHIR para intercambio clínico, según las necesidades acordadas.
- **Alcance inicial:** no se presupone acceso a sistemas reales, credenciales, endpoints ni datos clínicos de producción. No se afirma que exista una integración funcional hasta que se diseñe, implemente y verifique.

### D-05 — Roles y permisos

- **Actores identificados:** pacientes, médicos, personal administrativo/admisión y administradores del sistema.
- **Decisión inicial:** vincular permisos a responsabilidades y limitar el acceso a información clínica al mínimo necesario para cada tarea.
- **Pendiente del equipo:** especificar una matriz de permisos y los flujos de auditoría antes de implementar autorización. La autenticación corporativa/SSO se considera una integración, no una capacidad ya resuelta por el modelo de dominio.

### D-06 — Catálogo de pruebas y prioridades

- **Decisión inicial:** el catálogo de tipos de prueba debe poder representar modalidad, equipo/sala, duración estimada, preparación, contraste, consentimiento informado, seguridad, prioridad y posibilidad de seguimiento periódico.
- **Prioridad clínica:** conservar los niveles urgente, preferente y ordinario como valores explícitos; las reglas de ordenación y asignación de huecos deben definirse con el personal responsable.
- **Alcance inicial:** los tipos de prueba presentes en el código son datos de ejemplo, no un catálogo clínico completo ni protocolos aprobados.

### D-07 — Seguimiento y citas

- **Requisito:** una prescripción de seguimiento puede especificar periodicidad y dar lugar a nuevas necesidades de cita.
- **Decisión inicial:** distinguir la prescripción/plan de seguimiento de las citas concretas que gestione admisión. Generar citas automáticamente solo después de definir reglas, responsables, límites y aceptación del flujo.
- **Estado actual:** el código inicial almacena una indicación de seguimiento en una solicitud, pero aún no programa automáticamente solicitudes ni citas futuras.

### D-08 — Calidad y pruebas

- **Prioridades iniciales:** corrección funcional, seguridad y confidencialidad, mantenibilidad, interoperabilidad, usabilidad y testabilidad.
- **Decisión inicial:** derivar criterios de aceptación y pruebas de los casos de uso. Cada componente debe contar con pruebas adecuadas a sus contratos; la integración y el sistema completo se verificarán en las iteraciones previstas para ello.
- **Pendiente del equipo:** definir métricas y umbrales verificables de calidad, estrategia de pruebas y tratamiento de datos de prueba. No utilizar datos personales o clínicos reales en pruebas sin autorización y controles apropiados.

### D-09 — Gestión del trabajo y configuración

- **Decisión inicial:** mantener trazabilidad entre planificación, reuniones, decisiones, issues, entregas y cambios del repositorio. Utilizar ramas y pull requests para revisar e integrar trabajo; evitar commits directos a `main`, conforme al enunciado.
- **Versionado:** usar Semantic Versioning para componentes y construcciones, con ramas y releases coherentes con el plan de configuración que acuerde el equipo.
- **Documentación:** enlazar desde la wiki del repositorio la planificación, casos de uso, actas, decisiones y demás entregables requeridos.

### D-12 — Gestión de citas, restricciones de reprogramación y preservación del historial (CU25)

- **Decisión:** el modelo y repositorio de citas se sitúa en el paquete compartido `es.uclm.esi.iso2.servidor.cita` (`Cita`, `TipoCita`, `EstadoCita`, `ICitaRepository`, `CitaRepositoryEnMemoria`), mientras que la lógica de aplicación del personal administrativo se ubica en `es.uclm.esi.iso2.servidor.administracion.citas` (`IGestionCitasAdminService`, `GestionCitasAdminServiceImpl`).
- **Control de acceso:** solo los usuarios con rol o credencial de `ADMINISTRATIVO` pueden programar, reprogramar o registrar la realización de citas. Cualquier acceso no autorizado lanza una excepción de seguridad (`SecurityException`).
- **Variabilidad de campos según tipo de cita:**
  - Una cita de tipo `CONSULTA` requiere obligatoriamente un médico/doctor asignado (`idDoctor`), paciente y fecha/hora.
  - Una cita de tipo `PRUEBA_DIAGNOSTICA` no requiere doctor asignado, pero sí sala/equipo o tipo de prueba, paciente y fecha/hora.
- **Restricciones de reprogramación:** únicamente se permite modificar los campos de `fechaHora` (día y hora). El identificador del paciente, el tipo de cita y el médico/sala permanecen inmutables. No se permite reprogramar citas ya realizadas o canceladas.
- **Preservación del historial clínico:** las citas cumplidas (`REALIZADA`) nunca se eliminan físicamente del sistema, garantizando la trazabilidad y la integridad del historial clínico del paciente.
- **Persistencia en memoria:** simulación concurrente mediante repositorio en memoria (`ConcurrentHashMap`), garantizando hilo-seguridad y desacoplamiento de la base de datos física.
### D-10 — Modelo común de solicitud de prueba

- **Decisión:** la solicitud de prueba (`SolicitudPruebaDiagnostica`, `EstadoSolicitud`, `Prioridad`, `ISolicitudRepository`) vive en el paquete compartido `es.uclm.esi.iso2.servidor.solicitud`, y el catálogo de tipos de prueba en `es.uclm.esi.iso2.servidor.catalogo`. Ningún caso de uso define su propia copia.
- **Motivo:** varios casos de uso trabajan sobre la misma solicitud: la crea el CU11, la consulta el CU15 y la citan, realizan e informan otros. Si cada uno tiene su propio modelo, no se pueden integrar.
- **Ciclo de vida:** `PENDIENTE → CITADA → REALIZADA → INFORMADA`, más `CANCELADA`. Sigue el flujo del enunciado (solicitud, citación, realización e informe) y el hecho de que es Admisión quien cita las pruebas que piden los médicos.
- **Persistencia:** el enunciado no exige una capa de persistencia. Los datos se guardan en memoria (`SolicitudRepositoryEnMemoria`, `CatalogoPruebasEnMemoria`) y esa es la implementación definitiva, no una provisional. Se conservan las interfaces (`ISolicitudRepository`, `ICatalogoPruebas`) porque son el contrato que comparten los casos de uso.
- **Consecuencia:** el CU15 debe adaptarse a este modelo antes de integrarse en `develop`. Para ello el repositorio ofrece `buscarPorPaciente` y `buscarPorMedico`, y `SolicitudPruebaDiagnostica.conEstado(...)` permite a citación, realización e informe hacer avanzar la solicitud.

### D-11 — Un médico solo solicita pruebas para pacientes a su cargo

- **Decisión:** al solicitar una prueba (CU11), el servidor comprueba que exista una relación asistencial entre el médico y el paciente (`IRegistroPacientes.esPacienteDelMedico`). Si no la hay, rechaza la solicitud por permisos.
- **Motivo:** aplica la D-05 (acceso a información clínica limitado al mínimo necesario) y es coherente con el enunciado, que limita el acceso del médico a informes e imágenes "de sus pacientes".
- **Privacidad:** si el paciente no existe o no está a cargo del médico, el servidor devuelve el mismo error, para que no se pueda averiguar qué pacientes existen probando identificadores. Los mensajes de error no incluyen identificadores de pacientes, para que no acaben en los logs.
- **Pendiente del equipo:** definir qué significa "estar a cargo": el médico de cabecera, el especialista que lleva el proceso, o un médico de urgencias con el paciente en su lista. Mientras tanto, el registro simulado (`RegistroPacientesEnMemoria`) permite que un paciente esté a cargo de varios médicos.

### D-13 — Comunicación cliente-servidor simulada

> Numerada D-13 porque la D-12 la usa el CU25 (PR #170).

- **Propuesta (pendiente de aprobar por el equipo):** mientras no se implemente una comunicación real, cada cliente depende del módulo Maven `servidor` y llama directamente a sus interfaces de servicio (por ejemplo, `ISolicitudPruebasService`). El servicio se obtiene de una fábrica del servidor que lo monta con las implementaciones en memoria y datos de ejemplo (`FabricaSolicitudPruebas`).
- **Motivo:** la guía de la Iteración 0 indica que hay que diseñar la interfaz entre cliente y servidor, pero que la comunicación real se puede simular. Llamar a la interfaz mantiene el contrato explícito: si más adelante se usa REST/HTTP, solo cambia la implementación que recibe el cliente, no su controlador ni su vista.
- **Reglas:** el cliente no valida reglas de negocio ni permisos por su cuenta (lo hace el servidor); solo recoge datos, llama al contrato y presenta el resultado o el error.

## Límites de la línea base

Las decisiones anteriores son una propuesta inicial para revisión del equipo. No constituyen aprobación de requisitos clínicos ni sustituyen las decisiones humanas que se deben justificar en la memoria. Las funcionalidades existentes en el código deben evaluarse frente a los casos de uso y sus contratos antes de considerarse completas.
