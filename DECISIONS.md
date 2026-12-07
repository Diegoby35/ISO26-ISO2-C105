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
- **Cobertura mínima obligatoria (27/11):** cada módulo debe cubrir al menos el 75 % de las líneas según JaCoCo. La regla está en el `pom.xml` raíz con `haltOnFailure` a `true`, así que `mvn verify` (y la CI) falla si un módulo baja del mínimo; antes solo avisaba. Un módulo sin código propio, como el cliente móvil todavía, no tiene nada que medir y no falla.

### D-09 — Gestión del trabajo y configuración

- **Decisión inicial:** mantener trazabilidad entre planificación, reuniones, decisiones, issues, entregas y cambios del repositorio. Utilizar ramas y pull requests para revisar e integrar trabajo; evitar commits directos a `main`, conforme al enunciado.
- **Versionado:** usar Semantic Versioning para componentes y construcciones, con ramas y releases coherentes con el plan de configuración que acuerde el equipo.
- **Documentación:** enlazar desde la wiki del repositorio la planificación, casos de uso, actas, decisiones y demás entregables requeridos.

### D-12 — Gestión de citas, restricciones de reprogramación y preservación del historial (CU25)

- **Decisión:** el modelo y repositorio de citas se sitúa en el paquete compartido `es.uclm.esi.iso2.servidor.cita` (`Cita`, `TipoCita`, `EstadoCita`, `ICitaRepository`, `CitaRepositoryEnMemoria`), mientras que la lógica de aplicación del personal administrativo se ubica en `es.uclm.esi.iso2.servidor.administracion.citas` (`IGestionCitasAdminService`, `GestionCitasAdminServiceImpl`).
- **Control de acceso:** solo los usuarios con rol o credencial de `ADMINISTRATIVO` pueden programar, reprogramar o cancelar citas. La realización de la prueba no la registra el administrativo, sino el médico en el CU20 (ver D-20). Cualquier acceso no autorizado lanza una excepción de seguridad (`SecurityException`).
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

### D-14 — Agendas de realización y su gestión por el médico (CU16)

- **Decisión:** la agenda de realización (`AgendaRealizacion`, `EstadoAgenda`, `EstadoHueco`, `IAgendaRepository`, `AgendaRepositoryEnMemoria`) vive en el paquete compartido `es.uclm.esi.iso2.servidor.agenda`, porque la usan también el CU17 y los casos de uso de admisión que citan en ella. La lógica del CU16 está en `es.uclm.esi.iso2.servidor.medico.agendas` (`IGestionAgendasService`, `GestionAgendasServiceImpl`, `DatosHueco`, `ResultadoAgenda`, `HuecoAgenda`, `FabricaGestionAgendas`), siguiendo la organización por actor y funcionalidad de `GUIA_DESARROLLO_CU.md`.
- **Modelo:** una agenda es la jornada de una sala o equipo (con su modalidad) en una fecha, con un médico responsable. Se divide en huecos de duración fija entre la hora de inicio y la de fin; un hueco incompleto al final de la jornada no se ofrece.
- **Operaciones del médico:** ver el detalle de una agenda con el estado de cada hueco y **bloquear** (con motivo obligatorio) o **desbloquear** huecos. Bloquear sirve para reservar huecos para urgencias o cerrarlos por mantenimiento o avería. Crear agendas, listarlas con filtros (CU17, D-16) y citar pacientes quedan fuera de este caso de uso.
- **Permisos:** cualquier médico autorizado puede ver una agenda no realizada, pero solo su **médico responsable** puede cambiar su disponibilidad. Cualquier otro intento lanza `SecurityException`. Los permisos se comprueban antes que los datos, para no revelar qué agendas existen.
- **Estado:** solo se modifican agendas `DISPONIBLE` de hoy en adelante. Modificar una agenda `REALIZADA` es una transición no válida (`IllegalStateException`) y una agenda de un día pasado es una fecha no válida (`IllegalArgumentException`), como indica la guía de desarrollo.
- **Conflictos de planificación:** el estado `OCUPADO` de un hueco no se guarda en la agenda, sino que se calcula con el repositorio de citas del CU25 (`ICitaRepository.existeConflictoSala`): hay una cita activa (`PROGRAMADA` o `REPROGRAMADA`) en esa sala y a esa hora. No se puede bloquear un hueco ocupado. Así no hay dos fuentes de verdad sobre las citas.
- **Privacidad (D-05):** la vista de la agenda que recibe el cliente no incluye datos de pacientes: para gestionar la disponibilidad basta con saber que un hueco está ocupado, no por quién.
- **Control de acceso:** se reutiliza `IControlAccesoMedico` (`medico.solicitudes`) en lugar de crear otra interfaz igual.
- **Cliente web:** el CU16 se registra en `AplicacionClienteWeb` con la ruta `/agendas`; su código HTTP está en `AgendasHttp`, para que el arranque común solo cambie en esa línea.
- **Versión:** el módulo `servidor` pasa a `1.2.0-SNAPSHOT` (nueva funcionalidad, MINOR) y `cliente-web` a `1.2.0-SNAPSHOT`, que depende de esa versión.
- **Pendiente del equipo:** decidir quién crea las agendas (administrador o admisión), si admisión debe ver el motivo de los bloqueos y si los bloqueos deben quedar en la auditoría del CU35.

### D-15 — Casos de uso que dependen de otros

- **Regla general:** cuando dos casos de uso trabajan sobre los mismos datos, el modelo compartido vive en un paquete común del servidor (como `solicitud`, `cita` o `agenda`). Ningún caso de uso define su propia copia.
- **Quién lo crea:** el primer caso de uso que lo necesita crea el modelo y su interfaz de repositorio y lo documenta en este fichero. Los demás lo usan a través de la interfaz.
- **Cambios en lo compartido:** cualquier cambio en un modelo o interfaz compartida se hace en un PR propio y lo revisan los responsables de los casos de uso que lo usan.
- **Trazabilidad:** en GitHub, la issue dependiente se marca como "blocked by" la issue de la que depende, y se integra en `develop` después de ella.

### D-16 — Reparto entre el CU16 (gestión) y el CU17 (consulta) de agendas

- **Modelo común:** el CU16 crea el paquete `es.uclm.esi.iso2.servidor.agenda` (D-14). El CU17 lo usa (por ejemplo, `IAgendaRepository.buscarNoRealizadas()`) y no crea otro.
- **CU17 (consulta):** lista las agendas no realizadas con sus filtros (fecha, modalidad, tipo de prueba, recurso) y muestra su disponibilidad. Es solo de lectura: nunca modifica la agenda. Para abrir una agenda enlaza con el CU16 (`VistaAgendasHtml.enlaceAgenda`, ruta `/agendas?idMedico=…&idAgenda=…`).
- **CU16 (gestión):** a partir de una agenda concreta, su médico responsable bloquea o desbloquea huecos. No incluye listado ni filtros.
- **Dependencia con el CU25:** un hueco está OCUPADO si hay una cita activa en esa sala a esa hora (`ICitaRepository`, D-12). Ni el CU16 ni el CU17 guardan citas. El modelo de citas ya está en `develop`.
- **Orden de integración:** CU16 antes que CU17, porque crea el modelo de agenda.

### D-17 — Estrategia de desarrollo del cliente (frontend)

- **Propuesta (pendiente de aprobar por el equipo):** el cliente se desarrolla **a la vez que el servidor, dentro de cada caso de uso**, y no en una fase aparte al final. Un caso de uso solo está terminado cuando su funcionalidad se puede usar desde `cliente-web`.
- **Motivo:** con el PUD (D-01, D-02) cada iteración debe dar un incremento usable y demostrable. Si el cliente se deja para después de las iteraciones P0, la release 1 tendría lógica que nadie puede usar ni validar. Además, hacer la pantalla en la misma iteración saca a la luz enseguida los fallos del contrato `I*Service`.
- **Situación de partida:** `cliente-web` ya arranca con el `HttpServer` del JDK y tiene las pantallas del CU11 (`/solicitudes`) y del CU16 (`/agendas`). La comunicación es simulada (D-13): el cliente llama a las interfaces del servidor dentro del mismo proceso. Cada fábrica del servidor (`FabricaSolicitudPruebas`, `FabricaGestionAgendas`) crea sus propios repositorios en memoria, así que los casos de uso no comparten datos. El CU25 todavía no tiene pantalla. El servidor no expone ninguna API HTTP, aunque el apartado 4 de `GUIA_DESARROLLO_CU.md` elige REST/JSON.

#### Fase 1 — Hasta la release 1 (iteraciones P0): cliente web con comunicación simulada

1. **Se mantiene la D-13** (llamada directa a las interfaces) hasta la release 1. Así se resuelve la aparente contradicción con la guía: REST es el destino y la simulación es el paso intermedio que la guía de la Iteración 0 permite.
2. **Una fábrica de aplicación única en el servidor** crea cada repositorio en memoria una sola vez y monta con ellos todos los servicios. Las fábricas de cada caso de uso se siguen usando en sus tests, pero el cliente arranca desde la fábrica común, para que los datos de un caso de uso se vean en los demás (por ejemplo, una solicitud del CU11 que luego se cita).
3. **Un esqueleto común en `cliente-web`**, hecho en un PR propio (D-15):
   - Una página de inicio con un menú por actor (paciente, médico, administrativo, administrador).
   - Un inicio de sesión simulado que elige usuario y rol y lo guarda en la sesión, para no escribir el identificador en cada formulario. Los permisos los sigue comprobando el servidor mediante las interfaces `IControlAcceso<Rol>` (D-05, D-13).
   - Las utilidades HTTP comunes (leer campos, responder con HTML) se sacan a una clase compartida, porque ahora están duplicadas entre `AplicacionClienteWeb` y `AgendasHttp`.
4. **Un patrón fijo por caso de uso**, en el paquete `cliente.web.<actor>.<funcionalidad>`, igual que en el servidor:
   - `XxxControlador`: depende solo de la interfaz `I*Service`, recoge los datos y devuelve el resultado o el error. No valida reglas de negocio (D-13).
   - `XxxHttp`: rutas y lectura de la petición.
   - `VistaXxxHtml`: generación del HTML.
   - Una sola línea de registro en `AplicacionClienteWeb`.
   - Tests unitarios del controlador y de la vista con dobles hechos a mano, como el resto del proyecto.
   - El procedimiento detallado, con la instrucción para la IA y el checklist, está en la sección 7 de `GUIA_DESARROLLO_CU.md`.
5. **Los casos de uso ya integrados sin pantalla** (como el CU25) la reciben en una issue propia, enlazada a su caso de uso.

#### Fase 2 — Antes de la release 1 (tras la iteración 13): comunicación REST real

- El servidor expone los `I*Service` como una API HTTP/JSON en un paquete o módulo `api`. La tecnología (Spring Boot Web, o el `HttpServer` del JDK con una librería JSON) la decide el equipo.
- El cliente recibe una implementación `XxxServiceRest implements IXxxService` por servicio, que hace las peticiones HTTP. **Los controladores y las vistas no cambian**: solo cambia la implementación que monta el arranque. Esto demuestra el valor de los contratos de la D-03.
- `cliente-web` deja de depender del jar `servidor` y pasa a depender solo de los contratos (interfaces y objetos de datos), que se pueden separar en un módulo `contratos` si hace falta.

#### Fase 3 — Iteraciones P1/P2: otros clientes

- `cliente-movil` (y un posible cliente de escritorio) no se empieza hasta tener la API REST. Consume la misma API y se centra en los casos de uso del paciente (RF01-RF10), que son los que tienen sentido en el móvil.

#### Tecnología del cliente web

- **Decisión:** HTML generado en Java, en el servidor, sin framework de JavaScript ni SPA.
- **Motivo:** el código del cliente queda dentro de Maven, se prueba con JUnit y cuenta para la cobertura mínima de JaCoCo (D-08). No añade otra cadena de herramientas que tenga que aprender todo el equipo. El objetivo de la asignatura es la arquitectura, los contratos y la trazabilidad, no el diseño visual.
- **Revisión:** si las vistas crecen mucho, se puede adoptar un motor de plantillas sin cambiar los controladores.

- **Estado de la fase 1 (rama `feature/actualizacion_front`):**
  - Hecho: todos los casos de uso integrados tienen pantalla (CU11, CU16, CU25 y CU33) con la estructura del CU16; página de inicio con un menú por actor; utilidades HTTP y piezas de HTML comunes en `cliente.web.comun`; registro de cada caso de uso en una línea; fábricas del servidor para el CU25 (`FabricaGestionCitasAdmin`, con `ControlAccesoAdministrativoEnMemoria`) y el CU33 (`FabricaGestionRoles`).
  - Datos compartidos: en lugar de una fábrica de aplicación en el servidor (punto 2), el arranque del cliente (`AplicacionClienteWeb.registrarRutas`) crea una vez el repositorio de citas y se lo pasa a las fábricas del CU16 y del CU25, que ya aceptaban recibirlo. Así una cita programada por el administrativo ocupa el hueco de la agenda del médico. Si más casos de uso comparten datos, se valorará mover este montaje a una fábrica común del servidor.
  - Pendiente: el inicio de sesión simulado (el usuario sigue indicándose en cada formulario).
- **Pendiente del equipo:** aprobar esta propuesta y la D-13; decidir la tecnología de la API REST (fase 2).

### D-18 — Consulta de agendas de realización por el médico (CU17)

- **Decisión:** la lógica del CU17 está en `es.uclm.esi.iso2.servidor.medico.agendas`, junto a la del CU16, porque es la misma funcionalidad del mismo actor (D-16): `IConsultaAgendasService`, `ConsultaAgendasServiceImpl`, `DatosConsultaAgendas`, `ResultadoConsultaAgendas` y `FabricaConsultaAgendas`. Usa el modelo compartido `agenda` (D-14) y no crea otro.
- **Reutilización:** el estado de cada hueco (libre, bloqueado u ocupado) y la vista de una agenda (`ResultadoAgenda`, `HuecoAgenda`) ya los calcula el CU16 en `IGestionAgendasService.consultarAgenda`. El CU17 llama a esa operación para cada agenda que pasa los filtros, en lugar de repetir el cálculo, para que no haya dos versiones de la misma regla.
- **Filtros (todos opcionales):** fecha desde, fecha hasta, modalidad, tipo de prueba y sala o equipo. Como la agenda no guarda el tipo de prueba, el filtro por tipo se traduce a su modalidad con el catálogo (`ICatalogoPruebas`). Un tipo que no está en el catálogo es un dato no válido.
- **Fechas:** sin fecha desde, se consulta a partir de hoy. Una fecha desde anterior a hoy, o posterior a la fecha hasta, es un dato no válido (`IllegalArgumentException`). Sin fecha hasta, no hay límite.
- **Solo lectura:** el CU17 nunca guarda ni modifica agendas ni citas. Las agendas realizadas no aparecen (`IAgendaRepository.buscarNoRealizadas()`).
- **Permisos:** solo un médico autorizado puede consultar (`SecurityException`), y se comprueba antes que los filtros. Como en la D-14, cualquier médico autorizado ve todas las agendas no realizadas.
- **"Recursos accesibles según el perfil del médico" (issue #54):** hoy el perfil es el rol de médico autorizado (D-05, CU33), y con ese rol se ven todas las agendas. No hay todavía un modelo de servicio o centro con el que limitar más. **Cerrada (24/11) con el enunciado:** entre las funciones de los médicos está la *"gestión y consulta del estado de **sus** solicitudes y de las **agendas de realización disponibles**"*. El "sus" se refiere solo a las solicitudes, no a las agendas. Por eso cualquier médico autorizado ve todas las agendas disponibles, y el "perfil" de la issue es el rol de médico.
- **Disponibilidad vigente (revisión del 23/11):**
  - De la agenda de hoy solo se devuelven los huecos que **todavía no han empezado**. Antes, un hueco libre de esta mañana ya pasado aparecía como `LIBRE`.
  - La frontera es `inicio >= ahora`: el hueco que empieza justo ahora sí cuenta. "Ahora" es la hora exacta del reloj del servidor (el `Clock` que recibe el servicio; en los tests, un reloj fijo), sin redondear al minuto: a las 10:00:30, el hueco de las 10:00 ya ha empezado y no se ofrece.
  - Una agenda de hoy cuyos huecos ya han pasado todos no aparece.
  - Una agenda sin ningún hueco libre, pero con huecos futuros (ocupados o bloqueados), **sí se muestra**, con 0 libres. Así el médico ve que está completa en lugar de pensar que no existe.
  - Se hace en el CU17, sin tocar el detalle de agenda del CU16.
- **Resultado:** la lista de agendas ordenada por fecha y hora, cada una con sus huecos vigentes y su número de huecos libres. Si no hay ninguna, se devuelve una lista vacía, no un error. Sin datos de pacientes (D-05).
- **Cliente web:** la consulta se registra en `AplicacionClienteWeb` con su propia ruta. Cada agenda enlaza con su detalle del CU16 (`VistaAgendasHtml.enlaceAgenda`), que es donde el médico responsable puede bloquear huecos.
- **Dependencia y versión:** se integra en `develop` después del CU16 (D-15, D-16). El módulo `servidor` y `cliente-web` pasan a `1.4.0-SNAPSHOT`.

### D-19 — Gestión de solicitudes de pruebas por el médico (CU14)

- **Decisión:** la lógica del CU14 está en `es.uclm.esi.iso2.servidor.medico.solicitudes`, junto a la del CU11, porque es la misma funcionalidad del mismo actor (como el CU17 con el CU16, D-18): `IGestionSolicitudesService`, `GestionSolicitudesServiceImpl`, `DatosModificacionSolicitud`, `ResultadoGestionSolicitud` y `FabricaGestionSolicitudes`. Usa el modelo compartido `solicitud` (D-10) y el catálogo (`ICatalogoPruebas`) sin cambiarlos, así que no hace falta un PR aparte por la D-15.
- **Operaciones:** consultar las solicitudes propias (de la más reciente a la más antigua, en cualquier estado), ver una, modificarla y eliminarla. El médico confirma cada acción: la modificación con el botón "Guardar cambios" del formulario y la eliminación en una pantalla de confirmación.
- **Qué se puede modificar:** tipo de prueba, indicación clínica, justificación y prioridad, con las mismas validaciones que el CU11. El paciente, el médico prescriptor, la fecha de solicitud y el identificador no cambian: otro paciente sería otra solicitud.
- **Eliminar es un borrado lógico:** la solicitud pasa a `CANCELADA` y se conserva, igual que las citas realizadas (D-12), para la trazabilidad clínica y la auditoría del CU34/35 (sin DELETE).
- **Según el estado:** solo se gestionan las solicitudes `PENDIENTE`. Aunque una `CITADA` todavía no se ha realizado, ya tiene una cita en una sala o equipo y la `Cita` (D-12) no guarda la solicitud de la que viene; modificarla o cancelarla dejaría la cita sin coherencia. Una operación sobre otro estado lanza `IllegalStateException` y no cambia nada. Qué solicitudes se pueden gestionar lo decide el servidor (`ResultadoGestionSolicitud.gestionable()`), no el cliente.
- **Permisos:** primero se comprueba que el usuario es un médico autorizado (`IControlAccesoMedico`, reutilizado del CU11) y después que la solicitud la prescribió él. Una solicitud que no existe y una de otro médico dan el mismo `SecurityException`, sin identificadores en el mensaje, para no revelar qué solicitudes existen (como el paciente en la D-11). El orden de las comprobaciones es permisos, datos y estado, y solo se guarda al final.
- **Cliente web:** paquete `cliente.web.medico.solicitudes` con la estructura del CU16 (`GestionSolicitudesControlador`, `GestionSolicitudesHttp`, `VistaGestionSolicitudesHtml`, `RespuestaGestionSolicitudes`, `FormularioModificacion`). Raíz propia `/mis-solicitudes` (`/modificar`, `/eliminar`) para no colgar de `/solicitudes` del CU11. La conversión de la prioridad se reutiliza del controlador del CU11.
- **Datos compartidos:** `AplicacionClienteWeb.registrarRutas` crea una vez el repositorio de solicitudes y lo pasa a las fábricas del CU11 y del CU14, para que una solicitud recién creada se pueda gestionar (como las citas del CU16 y el CU25, D-17).
- **Versión:** `servidor` y `cliente-web` pasan a `1.5.0-SNAPSHOT`.
- **Pendiente del equipo:** confirmar con el personal clínico si una solicitud `CITADA` debe poder cancelarse (lo que exigiría enlazar la cita con su solicitud y anular la cita, CU26) y si las modificaciones deben quedar en la auditoría del CU35.

### D-20 — Registro de la realización de la prueba por el médico (CU20)

- **Actor:** registra la realización el **médico**, como dice el enunciado ("Registro de realización de la prueba e incidencias" está entre las funcionalidades de los médicos) y la issue #32, aunque en la práctica pueda hacerlo un técnico. El administrativo solo programa, reprograma y cancela citas, así que se retira `marcarCitaRealizada` del CU25 y se corrige la D-12 (acordado con su responsable). La regla de que una cita no se realiza dos veces ni estando cancelada sigue en `Cita.marcarRealizada()`, que el CU20 reutiliza.
- **Vínculo cita-solicitud:** `Cita` guarda ahora el `idSolicitud` de la solicitud de prueba de la que procede (opcional: las consultas no tienen). `DatosCrearCita` lo admite al programar. Con él, el CU20 obtiene el tipo de prueba (y sus requisitos del catálogo) y hace avanzar la solicitud a `REALIZADA` (D-10), que es lo que necesita el CU18 para informarla. Esto matiza la D-19: la `Cita` ya puede guardar su solicitud, aunque el CU14 sigue sin modificar ni cancelar solicitudes `CITADA` hasta que el equipo lo decida.
- **Paquetes:** la lógica está en `es.uclm.esi.iso2.servidor.medico.realizacion` (`IRegistroRealizacionService`, `RegistroRealizacionServiceImpl`, `DatosRealizacion`, `ResultadoRealizacion`, `FabricaRegistroRealizacion`). Los datos de la realización (`RegistroRealizacion`, `IRealizacionRepository`, `RealizacionRepositoryEnMemoria`) van en el paquete compartido `es.uclm.esi.iso2.servidor.realizacion`, porque el CU18 los leerá para el informe.
- **Operaciones:** `consultarCita` abre la cita y devuelve lo que el médico necesita ver (tipo de prueba, preparación, si exige consentimiento, estados y, si ya se realizó, su registro). `registrarRealizacion` guarda la realización y devuelve el nuevo estado.
- **Reglas (orden de comprobación):**
  1. Solo un médico autorizado (`SecurityException`). Como en la D-14, cualquier médico autorizado puede abrir la cita y registrar la prueba, **aunque no tenga al paciente a su cargo** (a diferencia de la D-11 y el CU18). El motivo es que quien realiza la prueba en radiodiagnóstico suele ser un médico del servicio que no es el que la pidió ni lleva al paciente. **Cerrada (24/11) con el enunciado:** la función del médico es el *"registro de realización de la prueba e incidencias"*, sin limitarla a "sus pacientes", al contrario que los informes (*"informes e imágenes de sus pacientes"*, D-23).
  2. Datos (`IllegalArgumentException`): faltan los datos o la cita; la fecha y hora es obligatoria y no puede ser futura; las observaciones son opcionales, de hasta 1.000 caracteres.
  3. La cita debe existir y ser de una prueba diagnóstica (`IllegalArgumentException`): "solo se puede registrar una prueba que tenga cita asignada".
  4. La cita y su solicitud deben ser coherentes y realizables (`IllegalStateException`):
     - la cita está vinculada a una solicitud existente, **del mismo paciente**, con un tipo de prueba del catálogo;
     - la cita no está ya realizada ni cancelada ("no se puede registrar dos veces la realización");
     - la solicitud está `PENDIENTE` o `CITADA`. Una solicitud `REALIZADA`, `INFORMADA` o `CANCELADA` con la cita todavía programada es incoherente y se rechaza (revisión del 23/11; antes solo se rechazaba `CANCELADA`).
  5. La fecha de realización no puede ser anterior al día de la cita, y si el tipo de prueba exige preparación previa o consentimiento informado, el médico debe confirmarlos (`IllegalArgumentException`). La prueba puede registrarse el mismo día de la cita aunque sea antes de su hora (por ejemplo, si el paciente llega antes y la sala está libre). **Pendiente del equipo:** confirmar esa interpretación clínica.
- **Sin registros dobles con peticiones simultáneas (revisión del 23/11):** comprobar el estado y guardar la cita, la solicitud y la realización se hace como una unidad, bloqueando el repositorio de citas compartido. Así, dos peticiones a la vez sobre la misma cita no la registran dos veces, aunque lleguen por instancias distintas del servicio. Lo comprueba un test con 8 peticiones simultáneas. Las tres escrituras (cita, solicitud y realización) van dentro del mismo bloqueo, así que entre registros del CU20 no se pueden quedar a medias.

  **Alcance:** el bloqueo protege al CU20 frente a sí mismo, que es lo que pide la issue. No sincroniza los repositorios con otros casos de uso que escriben en ellos (por ejemplo, el CU25 al cancelar una cita). Hoy no hace falta, porque la aplicación web atiende las peticiones de una en una. Con base de datos se resolvería con transacciones (RNF-08).
- **Incidencias:** el campo `observaciones` recoge también las incidencias de la prueba ("Registro de realización de la prueba e incidencias" del enunciado). El registro detallado de incidencias es el CU21.
- **Revisión del 23/11 (CU17 y CU20):** se corrige con una rama normal desde `develop` y no con un *hotfix* de Git Flow, porque `main` todavía no tiene ninguna versión publicada. Al ser una corrección sin funcionalidad nueva, `servidor` y `cliente-web` suben solo el **parche** sobre la versión que tenga `develop` al fusionar: `1.10.1-SNAPSHOT`, porque `develop` está en la `1.10.0` del CU32 (SemVer).
- **Efectos:** la cita pasa a `REALIZADA` (nunca se borra, D-12), la solicitud pasa a `REALIZADA` y se guarda el registro con la fecha y hora, las observaciones (incluidas las incidencias), las confirmaciones y el médico que lo registra. Se acepta una solicitud `PENDIENTE` o `CITADA`, porque la citación todavía no la pasa a `CITADA`.
- **Cliente web:** pantalla propia en `cliente.web.medico.realizacion` (ruta `/realizacion`). Las casillas de preparación y consentimiento solo aparecen si el resultado del servidor dice que el tipo de prueba las exige (D-17).
- **Datos compartidos:** en `AplicacionClienteWeb.registrarRutas` el CU20 recibe las mismas citas que el CU16 y el CU25 y el mismo repositorio de solicitudes que el CU11 y el CU14 (D-19). Así, una prueba que registra el médico aparece `REALIZADA` en las citas del administrativo y en las solicitudes del médico. Sus datos de ejemplo usan identificadores propios (`SOL-EJ-5`, `SOL-EJ-6`) para no pisar los del CU14.
- **Dependencia y versión:** depende del CU25 (citas) y del CU11 (solicitudes), ya en `develop`; el CU18 depende de él. El módulo `servidor` y `cliente-web` pasan a `1.6.0-SNAPSHOT`.

### D-21 — Alta y modificación de los datos de los pacientes (CU23)

- **Numeración y rama:** usa el número reservado para el CU23 (ver D-22). Sustituye al PR #180, que se cerró por conflictos con `develop`; se rehace en `feature/CU23` desde `develop` actualizado, aprovechando su validación del DNI/NIE.
- **Campos de la ficha:** el issue #8 los dejaba para el análisis.
  - Obligatorios: DNI/NIE, nombre (hasta 60 caracteres), apellidos (hasta 100) y fecha de nacimiento (no futura; puede ser hoy, por los recién nacidos).
  - Opcionales: teléfono (de 9 a 15 cifras, con `+` si lleva prefijo) y correo electrónico (hasta 254 caracteres).
  - El identificador (`PAC-…`) lo genera el servidor y no cambia nunca, porque lo guardan las solicitudes, las citas y los informes.
- **Reglas de identidad:** `DocumentoIdentidad` comprueba el formato y la letra de control, y guarda siempre el documento sin espacios ni guiones y en mayúsculas. Dos pacientes no pueden tener el mismo DNI/NIE (`IllegalStateException`). Se puede corregir el DNI/NIE de un paciente; el anterior queda libre.
- **Paquetes:**
  - El modelo compartido está en `es.uclm.esi.iso2.servidor.paciente` (`FichaPaciente`, `DocumentoIdentidad`, `IPacienteRepository`, `PacienteRepositoryEnMemoria`), junto al `IRegistroPacientes` que ya existía.
  - La lógica está en `es.uclm.esi.iso2.servidor.administracion.pacientes` (`IGestionPacientesService`, `GestionPacientesServiceImpl`, `DatosPaciente`, `ResultadoPaciente`, `ResultadoListadoPacientes`, `FabricaGestionPacientes`).
- **Permisos:** solo el personal administrativo (`ADMVO-1`), con el mismo `IControlAccesoAdministrativo` del CU25. Se comprueban antes que los datos (`SecurityException`). El administrador del sistema (`ADMIN-1`) no es administrativo y no accede.
- **"El cambio se ve reflejado en todo el sistema" (CA2):** `IPacienteRepository` es también el `IRegistroPacientes` del sistema. `AplicacionClienteWeb` crea **un solo repositorio de fichas** y se lo pasa al CU11 y al CU18, los dos casos de uso que comprueban pacientes. No cambia ni la interfaz `IRegistroPacientes` ni la lógica de esos casos de uso: la fábrica del CU11 tiene una variante más y la del CU18 ya la tenía (D-23). Hoy ninguna otra pantalla muestra el nombre del paciente; las que lo necesiten deben leerlo de este repositorio y no guardar una copia.
- **Médicos a cargo:** el CU23 no los asigna ni los cambia. Un paciente recién dado de alta existe en el sistema, pero ningún médico puede pedirle pruebas todavía (D-11).
- **Concurrencia:** comprobar que el documento no se repite y guardar la ficha es una sola operación sincronizada del repositorio. Hay un test con 8 altas a la vez del mismo documento: entra una.
- **Auditoría (D-22):** se monta con el decorador `GestionPacientesServiceAuditado`, con `TipoRecursoClinico.FICHA_PACIENTE`.
  - Dar de alta es `CREAR`, modificar es `MODIFICAR` y ver una ficha es `CONSULTAR`. El listado deja una traza por ficha mostrada.
  - Lo rechazado por permisos queda `DENEGADO`, sin leer ninguna ficha. Los errores de datos o de estado no se registran. La traza no copia los datos de la ficha.
- **Cliente web:** paquete `cliente.web.administracion.pacientes` (`PacientesControlador`, `PacientesHttp`, `VistaPacientesHtml`, `RespuestaPacientes`, `FormularioPaciente`), ruta `/pacientes` y enlace en el menú del administrativo. `/alta` y `/ficha` solo guardan por `POST`; si el servidor lo rechaza, se vuelve al formulario con el error y lo escrito. El listado no muestra los datos de contacto (D-05).
- **Datos de ejemplo:** los pacientes ficticios `PAC-1`, `PAC-2` y `PAC-3` que ya usaban los demás casos de uso, ahora con ficha (D-08).
- **Fuera de alcance:** dar de baja a un paciente es el CU24.
- **Versión:** `servidor` y `cliente-web` pasan a `1.12.0-SNAPSHOT`.
- **Pendiente del equipo:**
  - Quién asigna el médico a cargo de un paciente nuevo, y en qué caso de uso (ligado al pendiente de la D-11).
  - Si programar una cita (CU25) debe exigir que el paciente tenga ficha. Hoy no lo comprueba.
  - Cómo identificar a un paciente sin DNI ni NIE (recién nacidos, extranjeros con pasaporte).

### D-22 — Auditoría de accesos a datos clínicos (CU35)

- **Numeración:** se acordó en el equipo reservar la D-21 para el CU23 (Diego), la D-22 para el CU35 y la D-23 para el CU18 (Carla), para que las ramas abiertas no vuelvan a coincidir de número.

- **Decisión:** el registro de accesos es un modelo compartido en `es.uclm.esi.iso2.servidor.auditoria` (`AccesoClinico`, `OperacionClinica`, `TipoRecursoClinico`, `ResultadoAcceso`, `IAccesoClinicoRepository`, `AccesoClinicoRepositoryEnMemoria`) con un punto único de registro, `IAuditoriaClinica` (`AuditoriaClinica`). La consulta del administrador está en `es.uclm.esi.iso2.servidor.administrador.auditoria` (`IAuditoriaAccesosService`, `AuditoriaAccesosServiceImpl`, `DatosConsultaAuditoria`, `ResultadoAuditoria`, `IControlAccesoAdministrador`, `FabricaAuditoriaAccesos`).
- **Qué se traza:** toda visualización, descarga, creación o modificación de una solicitud de prueba, una cita o un informe de un paciente: quién, cuándo, desde qué caso de uso, de qué paciente, qué dato, qué operación y si se permitió. Un borrado lógico (cancelar una cita, eliminar una solicitud pendiente) se traza como `MODIFICAR`, porque el dato no desaparece (D-12, D-19).
- **También los accesos denegados:** si el servicio rechaza la operación por permisos (`SecurityException`), se registra como `DENEGADO`. Son los que más sirven para resolver una reclamación de privacidad. Los errores de datos o de estado (`IllegalArgumentException`, `IllegalStateException`) no se registran, porque no llegan a tocar datos clínicos.
- **Trazabilidad estricta:** la traza es un `record` inmutable y el repositorio solo permite añadir y consultar; el contrato no tiene ninguna operación para modificar ni borrar trazas, y las listas que devuelve no se pueden modificar. En producción iría a un almacén de logs protegido (D-04).
- **Integración sin tocar otros casos de uso (patrón Decorador):** el CU11, el CU14, el CU15, el CU18, el CU20, el CU23 y el CU25 se auditan con decoradores en `es.uclm.esi.iso2.servidor.auditoria.integracion` (`SolicitudPruebasServiceAuditado`, `GestionSolicitudesServiceAuditado`, `ConsultaSolicitudesServiceAuditado`, `CreacionInformesServiceAuditado`, `RegistroRealizacionServiceAuditado`, `GestionPacientesServiceAuditado`, `GestionCitasAdminServiceAuditado`). Cada uno implementa el mismo contrato `I*Service`, registra la traza y delega en el servicio real. El código de esos casos de uso no cambia: `AplicacionClienteWeb.registrarRutas` monta el servicio envuelto en su decorador y comparte con el CU35 un único registro de accesos. Es una aplicación directa de los contratos de la D-03 (principio abierto/cerrado).
- **Paciente en los accesos denegados:** cuando se rechaza una operación sobre una solicitud o una cita, el decorador consulta (solo lectura) el repositorio compartido para saber de qué paciente era. Si no existe, la traza queda sin paciente. En el CU20 se hace siempre, también en los accesos permitidos, porque su resultado no lleva el paciente (D-05).
- **CU20 (D-20):** abrir la cita de una prueba es `CONSULTAR` y registrar su realización es `MODIFICAR` (la cita pasa a `REALIZADA`). Como la D-20 retira `marcarCitaRealizada` del CU25, también se quita de su decorador: el CU25 solo traza programar (`CREAR`), reprogramar y cancelar (`MODIFICAR`) y consultar (`CONSULTAR`).
- **Regla para los casos de uso nuevos (D-15):** todo caso de uso que toque datos clínicos de un paciente debe quedar auditado: o se monta con un decorador como los anteriores, o llama directamente a `IAuditoriaClinica.registrar(...)`. El CU20 ya queda auditado; los informes (CU18) deberán hacerlo igual, con `TipoRecursoClinico.INFORME`. Responde al pendiente de la D-19: las modificaciones del CU14 quedan auditadas.
- **Ficha de paciente (CU23):** se añade `TipoRecursoClinico.FICHA_PACIENTE`. La ficha es administrativa, no clínica, pero contiene datos que identifican al paciente, y en una reclamación de privacidad hay que poder saber quién la ha visto o cambiado. Al ser un cambio en un modelo compartido va en su propio PR (D-15); el decorador que lo usa llega con el CU23.
- **Consulta del administrador:** por paciente (obligatorio) y, opcionalmente, por rango de fechas (ambos días incluidos), del acceso más reciente al más antiguo, con el número de accesos denegados. Mientras el CU23 no defina la ficha del paciente, la historia clínica se identifica con el mismo `idPaciente` (`PAC-1`…). Solo el administrador del sistema (`ADMIN-1`, el mismo que en el CU33) puede consultar; los permisos se comprueban antes que los datos.
- **Auditoría del sistema (CU34):** se mantiene separada, como dice su issue. Puede reutilizar el patrón (decoradores y registro de solo añadir) con su propio modelo de eventos.
- **Cliente web:** paquete `cliente.web.administrador.auditoria` (`AuditoriaControlador`, `AuditoriaHttp`, `VistaAuditoriaHtml`, `RespuestaAuditoria`), ruta `/auditoria`, solo de lectura (solo GET) y enlace en el menú del administrador.
- **Versión:** `servidor` y `cliente-web` pasan a `1.7.0-SNAPSHOT` (la `1.6.0` es la del CU20).
- **Pendiente del equipo:** decidir si consultar la propia auditoría debe quedar registrado (auditoría de la auditoría, encaja mejor en el CU34); si el paciente debe poder ver quién ha accedido a sus datos; y que hoy la auditoría depende de montar los decoradores en `AplicacionClienteWeb.registrarRutas`: si aparece otra entrada al servidor (el cliente móvil, por ejemplo, o la API REST de la fase 2), también tendrá que montar los servicios clínicos con sus decoradores, o se perderán esas trazas.

### D-23 — Creación de informes de las pruebas por el médico (CU18)

- **Actor y "sus pacientes":** redacta y firma el informe un **médico** autorizado que tiene al paciente de la prueba a su cargo, con la misma relación asistencial que el CU11 (`IRegistroPacientes.esPacienteDelMedico`, D-11). El enunciado limita el acceso del médico a los informes "de sus pacientes" (RF18, RNF-02). Una prueba que no existe y una de un paciente ajeno dan el mismo `SecurityException`, sin identificadores en el mensaje.
- **Solo pruebas realizadas, con datos coherentes:** la cita, su registro de realización y su solicitud deben cuadrar entre sí (D-10, D-20). En concreto:
  - la cita es de una prueba diagnóstica y está `REALIZADA`;
  - tiene su registro de realización del CU20, de la misma solicitud que la cita;
  - la solicitud está `REALIZADA`, o `INFORMADA` si ya tiene un informe firmado;
  - el tipo de prueba está en el catálogo.

  Cualquier otro estado (por ejemplo, una solicitud `CITADA` o `CANCELADA` con la cita realizada) es incoherente y se rechaza con `IllegalStateException`.
- **Paquetes:** la lógica está en `es.uclm.esi.iso2.servidor.medico.informes` (`ICreacionInformesService`, `CreacionInformesServiceImpl`, `DatosInforme`, `ResultadoInforme`, `FabricaCreacionInformes`). El modelo va en el paquete compartido `es.uclm.esi.iso2.servidor.informe` (`Informe`, `EstadoInforme`, `IInformeRepository`, `InformeRepositoryEnMemoria`), porque lo leerán el CU19 y el CU06.
- **Contenido:** hallazgos, conclusión y recomendaciones, de hasta 4.000 caracteres cada uno.
- **Borrador y firma:**
  - El borrador se puede guardar incompleto, y guardarlo otra vez actualiza el mismo borrador.
  - Para firmar hacen falta los tres apartados (`IllegalArgumentException`). La firma guarda la fecha y el médico.
  - La primera firma pasa la solicitud de `REALIZADA` a `INFORMADA` (D-10). Firmar una versión de corrección la deja en `INFORMADA`: no repite la transición ni la hace retroceder.
  - Firmar no se puede deshacer, así que el cliente pide confirmación mostrando lo que se va a firmar (RFD-06). Esa confirmación no sustituye las comprobaciones del servidor, que es el único que decide si el informe está completo.
- **Versiones (informe firmado cerrado):** un informe firmado no se modifica ni se vuelve a firmar (`IllegalStateException`). Para corregirlo se crea una nueva versión: un borrador con número de versión + 1, el contenido del firmado y un enlace a él (`idInformeAnterior`). El firmado se conserva sin cambios. Las reglas de cada transición están en el propio `Informe`, que es inmutable, para que ningún caso de uso pueda saltárselas. El **informe vigente** de una prueba es su última versión firmada (`ResultadoInforme.vigente()`), y lo sigue siendo mientras la nueva versión está en borrador.
- **Borradores del autor:** el contenido de un borrador solo lo ve, lo modifica y lo firma el médico que lo redacta. Lo comprueba el servidor, no la pantalla.
  - Otro médico con el paciente a su cargo ve la prueba, el informe vigente y quién está redactando (`ResultadoInforme.autorBorradorAjeno()`), pero no el contenido del borrador.
  - Si ese otro médico intenta guardar o firmar el borrador, recibe `SecurityException` y no cambia nada.
  - Crear una nueva versión de un informe firmado lo puede hacer cualquier médico con el paciente a su cargo, siempre que no haya ya un borrador. El borrador nuevo queda a su nombre.
- **Nunca dos borradores a la vez:** el modelo no basta para garantizarlo, porque depende de comprobar la versión actual y guardar la nueva sin que otra petición se cuele en medio. Por eso las operaciones que escriben (guardar, firmar y nueva versión) se hacen como una unidad dentro del servicio, después de comprobar el médico y la prueba, **bloqueando el repositorio de informes compartido**, no el servicio. Así el bloqueo sirve aunque haya varias instancias del servicio sobre el mismo repositorio. `AplicacionClienteWeb` crea un solo repositorio de informes y un solo servicio del CU18 para todas las peticiones. Hay tests con varias peticiones a la vez: varios primeros borradores repartidos entre dos instancias del servicio, dos firmas y dos nuevas versiones. Basta mientras los repositorios estén en memoria en un solo proceso. Con una base de datos haría falta una transacción o un bloqueo optimista, como pide el RNF-08 para las citas.
- **Orden de las comprobaciones:** médico autorizado, prueba de un paciente a su cargo, datos, prueba realizada y estado del informe. Solo se guarda al final.
- **Auditoría (D-22):** se monta con el decorador `CreacionInformesServiceAuditado`, sin crear otro mecanismo de auditoría:
  - abrir una prueba que ya tiene informe es `CONSULTAR` del `INFORME` (su versión más reciente);
  - abrir una prueba sin informe es `CONSULTAR` de la `CITA`, porque solo se leen la cita y su realización;
  - guardar el primer borrador o crear una nueva versión es `CREAR` del `INFORME`;
  - actualizar un borrador o firmarlo es `MODIFICAR` del `INFORME`;
  - los accesos rechazados por permisos quedan como `DENEGADO`, con el paciente de la cita.

  Para distinguir `CREAR` de `MODIFICAR` se usa el **resultado de la operación**: `ResultadoInforme.versionCreada()` dice si se acaba de crear una versión (el primer borrador o una nueva versión). El servicio lo decide dentro de su bloqueo y después de autorizar. El cliente lo usa también para su aviso ("Borrador creado" o "Borrador guardado").

  El decorador **nunca lee el informe antes de que el servicio autorice la operación**, para respetar el orden de comprobaciones (primero el médico autorizado). Solo cuando una operación ya se ha denegado consulta (solo lectura) la cita y la versión actual, para que la traza diga de qué paciente e informe era, como los decoradores de la D-22.

  Hay tests que lo comprueban:
  - el decorador no hace ninguna lectura en las operaciones permitidas, y solo una tras una denegación;
  - con 8 primeros borradores a la vez queda exactamente 1 `CREAR` y 7 `MODIFICAR`.

  La traza no copia el contenido clínico del informe.
- **Cliente web:** paquete `cliente.web.medico.informes`. Tiene su propia ruta `/informes` y un enlace en el menú del médico. Las acciones `/guardar`, `/firmar` y `/nueva-version` solo cambian datos por `POST`; un `GET` a esas rutas solo muestra la prueba. Si hay que escribir o crear una nueva versión lo decide el resultado del servidor (`editable()`, `versionable()`), no la vista.
- **Datos compartidos:** en `AplicacionClienteWeb.registrarRutas` el CU18 recibe las mismas citas, solicitudes y realizaciones que el CU20, así que una prueba que registra el médico se puede informar enseguida. El repositorio de informes se crea una sola vez, para pasarlo al CU19 y al CU06. La fábrica tiene una variante que recibe `IRegistroPacientes`, para compartir el registro de pacientes del CU23 cuando se integre.
- **Para el CU19 y el CU06 (todavía no hechos):** solo deben mostrar o notificar el informe **vigente**, es decir, la última versión firmada. Los borradores solo los ve el médico que informa.
- **Solo el médico que tiene al paciente a su cargo informa (cerrada el 24/11 con el enunciado):** la función del médico es la *"creación y consulta de informes e imágenes de **sus pacientes**"*. Por eso un médico que no tiene al paciente a su cargo (por ejemplo, el radiólogo que hizo la prueba) no puede informarla, aunque sí puede registrar su realización (D-20).
- **Versión:** `servidor` y `cliente-web` pasan a `1.8.0-SNAPSHOT`.
- **Pendiente del equipo:**
  - Qué hacer si falla el registro de auditoría. Hoy la traza se escribe después de la operación y, en memoria, no puede fallar. Con un almacén externo habrá que decidir si la operación se rechaza (más seguro) o se permite y se avisa. Afecta a todos los decoradores de la D-22.
  - Si un borrador abandonado (por ejemplo, de un médico que ya no trabaja en el servicio) debe poder reasignarse a otro médico.

### D-24 — Gestión de agenda diaria de los médicos por el administrativo (CU27)

- **Contexto y actor:** el personal **administrativo** gestiona las agendas de los médicos para cada día (RF027 / CU27), registrando y modificando eventos (consultas, guardias, reuniones, descansos, etc.). Solo un usuario con credencial de administrativo (`ADMINISTRATIVO`) puede acceder a esta funcionalidad (`SecurityException`).
- **Paquetes:**
  - El modelo de dominio de eventos y agenda diaria del médico se ubica en el paquete común `es.uclm.esi.iso2.servidor.agenda.medico` (`EventoAgendaMedico`, `TipoEvento`, `IEventoAgendaMedicoRepository`, `EventoAgendaMedicoRepositoryEnMemoria`).
  - La lógica de servicio del administrativo se ubica en `es.uclm.esi.iso2.servidor.administracion.agendas` (`IGestionAgendaDiariaService`, `GestionAgendaDiariaServiceImpl`, `DatosCrearEvento`, `DatosModificarEvento`, `ResultadoEventoAgenda`, `FabricaGestionAgendaDiaria`).
- **Modelo de evento y agenda:**
  - Un evento representa una ocupación temporal de un médico en una fecha determinada: `id`, `idDoctor`, `fecha`, `horaInicio`, `horaFin`, `tipo` (`TipoEvento`: `CONSULTA`, `GUARDIA`, `REUNION`, `DOCENCIA`, `OTRO`), y `descripcion` (opcional o explicativa).
  - La jornada/evento requiere `horaFin > horaInicio`.
- **Detección de solapamientos (CA2):**
  - Dos eventos del mismo médico en la misma fecha solapan si y solo si: `evento1.horaInicio < evento2.horaFin && evento1.horaFin > evento2.horaInicio`.
  - Si se intenta crear un evento o modificar uno existente de modo que solape con otro evento ya existente del mismo médico en el mismo día (excluyendo el propio evento en caso de modificación), el servidor rechaza la operación lanzando `IllegalStateException` con un mensaje de advertencia explícito ("Conflicto: ya existe un evento programado para el doctor en esa franja horaria").
- **Modificación:**
  - Se permite modificar la franja horaria (`horaInicio`, `horaFin`), el `tipo` y la `descripcion`.
  - El `id` y el `idDoctor` son inmutables para el evento.
- **Cliente web:**
  - Paquete `es.uclm.esi.iso2.cliente.web.administracion.agendas` (`AgendaDiariaControlador`, `AgendaDiariaHttp`, `VistaAgendaDiariaHtml`, `FormularioEvento`, `RespuestaAgendaDiaria`).
  - Ruta `/agenda-diaria`, integrada en `AplicacionClienteWeb` y enlazada en el menú del administrativo en `VistaInicioHtml`.
- **Integración con citación (CU25) y diferencia con agendas de realización (CU16/CU17):** a diferencia de `AgendaRealizacion` (D-14), que modela huecos de salas y equipos radiológicos, `EventoAgendaMedico` modela la jornada del facultativo. Ambos repositorios se comparten en `AplicacionClienteWeb` (D-17): al programar o reprogramar una cita con médico (CU25), se rechaza cualquier franja que solape con eventos incompatibles de su agenda diaria (`GUARDIA`, `REUNION`, `DOCENCIA`, `OTRO`), permitiendo citas dentro de bloques `CONSULTA` o sin evento previo; inversamente, el CU27 impide registrar eventos incompatibles en franjas donde el médico ya tenga citas activas.
- **Versión preliminar:** `servidor` y `cliente-web` pasan a `1.9.0-SNAPSHOT`.
- **Version definitiva:** Despues de añadir posteriormente la integración citada mas arriba entre el CU27 y el CU16 y 17 se decide actualizar el patch de la version de `servidor` y `cliente-web` que antes de la modificación eran `1.12.1-SNAPSHOT` ambas y ahora pasan a ser `1.12.2-SNAPSHOT` ambas también. 

### D-25 — Configuración de parámetros del sistema por el administrador (CU32)

- **Numeración:** cuando se abrió el CU32, la D-24 y la versión `1.9.0` estaban reservadas para el CU27, que seguía en su rama. Por eso el CU32 tomó la D-25 y la `1.10.0`. El CU27 se fusionó después con la D-24 y la `1.11.0`, y la `1.9.0` no llegó a usarse.
- **Alcance:** de lo que lista el issue #28, el CU32 configura el **catálogo de tipos de prueba** (alta y modificación, con sus requisitos) y el **horario de citación** (días de la semana y franja horaria). Son los dos parámetros que ya usan otros casos de uso. Los protocolos, las políticas de citación y la ordenación por prioridades no tienen todavía ningún caso de uso que los aplique, así que se dejan para cuando lo haya (pendiente del equipo).
- **Paquetes:**
  - La lógica del administrador está en `es.uclm.esi.iso2.servidor.administrador.configuracion` (`IConfiguracionSistemaService`, `ConfiguracionSistemaServiceImpl`, `DatosTipoPrueba`, `DatosHorarioCitacion`, `ResultadoConfiguracion`, `FabricaConfiguracionSistema`).
  - El horario es un modelo compartido en `es.uclm.esi.iso2.servidor.configuracion` (`HorarioCitacion`, `IParametrosCitacion`, `IParametrosCitacionEditables`, `ParametrosCitacionEnMemoria`), porque lo lee el CU25.
  - El catálogo sigue en `servidor.catalogo` (D-10). Se añade `ICatalogoPruebasEditable`, que extiende `ICatalogoPruebas` con `guardar`. Solo lo usa el CU32: el resto de casos de uso siguen dependiendo de la interfaz de solo lectura.
- **Permisos (CA4):** solo el administrador del sistema (`ADMIN-1`, el mismo que en el CU33 y el CU35). Se reutiliza `IControlAccesoAdministrador` del CU35 en lugar de crear otra interfaz igual. Los permisos se comprueban antes que los datos (`SecurityException`).
- **Validación antes de guardar (CA2, `IllegalArgumentException`):**
  - El código del tipo de prueba es obligatorio, de hasta 20 caracteres, con letras mayúsculas, números y guiones entre ellos (`RX-TORAX`). Se guarda sin espacios y en mayúsculas.
  - El nombre es obligatorio, de hasta 100 caracteres, y la modalidad es obligatoria. La preparación y los requisitos de seguridad son opcionales, de hasta 500 caracteres.
  - El horario necesita al menos un día, las dos horas, y la apertura anterior al cierre. La apertura está incluida y el cierre excluido. Lo comprueba el propio `HorarioCitacion`, para que no pueda existir un horario incoherente.
- **Alta o modificación, sin baja:** si el código ya existe, se modifica ese tipo y conserva su posición; si no, se da de alta. El código no se puede cambiar y los tipos no se borran, porque las solicitudes ya creadas guardan el código (D-10) y la realización y el informe lo buscan en el catálogo (D-20, D-23).
- **Persistencia y aplicación inmediata (CA3):** como el resto del proyecto, los datos están en memoria y es la implementación definitiva (D-10). `AplicacionClienteWeb.registrarRutas` crea **un solo catálogo y un solo horario** y los pasa a todos los casos de uso que los usan: el catálogo al CU11, CU14, CU17, CU18 y CU20, y el horario al CU25. Para ello, cada fábrica tiene una variante que los recibe. Las variantes anteriores siguen igual, así que el código y los tests de esos casos de uso no cambian. Un tipo de prueba nuevo se puede solicitar en cuanto se guarda, y un horario nuevo se aplica a la siguiente cita.
- **Cambio en el CU25:** `GestionCitasAdminServiceImpl` recibe opcionalmente `IParametrosCitacion` y, al programar o reprogramar, rechaza una fecha fuera del horario con `IllegalArgumentException`. La comprobación va después de los permisos y de que la fecha no sea pasada. Sin parámetros, el horario es `HorarioCitacion.sinRestricciones()` y el CU25 se comporta como antes. Las citas ya dadas no se tocan al cambiar el horario. Los tests de esta parte están aparte (`GestionCitasHorarioCitacionTest`), para no modificar los del CU25.
- **Concurrencia:** el catálogo en memoria pasa a ser un mapa sincronizado, porque el administrador puede escribir mientras otros casos de uso leen. El horario es inmutable y se sustituye de una vez (`AtomicReference`).
- **Auditoría:** la configuración no contiene datos clínicos de pacientes, así que no se monta con un decorador de la D-22. Si el equipo lo decide, encaja en la auditoría del sistema (CU34).
- **Cliente web:** paquete `cliente.web.administrador.configuracion` (`ConfiguracionControlador`, `ConfiguracionHttp`, `VistaConfiguracionHtml`, `RespuestaConfiguracion`, `FormularioTipoPrueba`, `FormularioHorario`), ruta `/configuracion` y enlace en el menú del administrador. Guardar un tipo (`/tipo-prueba`) o el horario (`/horario`) solo se hace por `POST`. Si el servidor lo rechaza, se vuelve con el error y con lo que había escrito el administrador.
- **Datos de ejemplo:** los cinco tipos del catálogo de ejemplo (D-06) y un horario ficticio de lunes a viernes, de 8:00 a 20:00 (`HorarioCitacion.deEjemplo()`).
- **Versión:** `servidor` y `cliente-web` pasan a `1.10.0-SNAPSHOT`.
- **Pendiente del equipo:**
  - Si hacen falta protocolos, políticas de citación o reglas de prioridad configurables, y qué caso de uso las aplicaría.
  - Si un tipo de prueba debe poder darse de baja (por ejemplo, marcándolo como inactivo para que no se pueda solicitar, sin borrarlo).
  - Si el horario debe ser distinto por sala o equipo, o tener festivos.

### D-26 — Duración estándar de franja para detección de solapamientos en citas (CU25)

- **Contexto:** en la implementación inicial del CU25 (D-12), la comprobación de conflictos en `ICitaRepository` comparaba únicamente el instante exacto de inicio (`isEqual`), permitiendo programar dos citas solapadas dentro de la misma franja horaria en una misma sala o recurso (por ejemplo, a las 10:00 y a las 10:05).
- **Decisión:** ante la ausencia de una duración explícita en el modelo de `Cita` (D-12), se establece una duración estándar de franja de **15 minutos** en `IParametrosCitacion` (`duracionCitaMinutos()`, D-25), alineada con la granularidad de los huecos de `AgendaRealizacion` en el CU16/CU17 (D-14, D-16). Dos citas activas (`PROGRAMADA` o `REPROGRAMADA`) sobre el mismo recurso (sala/equipo, doctor o paciente) solapan si `inicioExistente < finNueva && finExistente > inicioNueva`.
- **Compatibilidad y contratos:** `CitaRepositoryEnMemoria` recibe `IParametrosCitacion` como única fuente de verdad (manteniendo un constructor por defecto sin argumentos para no romper fábricas ni pruebas existentes) y normaliza los identificadores con `.trim()`. Se conservan las firmas de 3 parámetros de `ICitaRepository` mediante sobrecargas `default` para mantener intacta la integración con el CU16 (D-14).
- **Pendiente del equipo:** vincular la duración de las citas de tipo `PRUEBA_DIAGNOSTICA` con la duración estimada definida en el catálogo de tipos de prueba (D-06) y permitir que el administrador configure este parámetro desde el CU32 (D-25).

### D-27 — Consulta de solicitudes de pruebas por el médico (CU15)

- **Modelo compartido:** el CU15 consulta `SolicitudPruebaDiagnostica` y `EstadoSolicitud` del paquete `es.uclm.esi.iso2.servidor.solicitud` (D-10); no define copias propias. El servicio recibe `ISolicitudRepository` y obtiene únicamente las solicitudes del médico mediante `buscarPorMedico`, por lo que también muestra las solicitudes creadas por el CU11.
- **Permisos y filtros:** el servidor comprueba `IControlAccesoMedico` antes de leer el repositorio y rechaza al usuario no autorizado con `SecurityException`. La consulta permite filtrar opcionalmente por identificador de paciente, rango inclusivo de fechas y estado; es de solo lectura.
- **Auditoría:** el servicio se monta con `ConsultaSolicitudesServiceAuditado` (D-22). Registra una lectura permitida por cada solicitud mostrada y un único intento denegado sin identificar paciente ni solicitud si falla la autorización.
- **Cliente web:** la pantalla del médico se organiza en `cliente.web.medico.solicitudes`, separada de las pantallas del CU11 y CU14, y se publica en `/consulta-solicitudes`.
- **Decisión sustituida:** se eliminan del paquete raíz del servidor `SolicitudPrueba` y `EstadoSolicitud`, que duplicaban el modelo común de la D-10.
- **Versión:** el CU15 entró en `develop` y en `main` (#198, #199) sin cambiar la versión. Se corrige con la rama `hotfix/1.13.0` desde `main`, que cierra la entrega de los casos de uso de prioridad 0: `servidor` y `cliente-web` pasan a `1.13.0` (sin `-SNAPSHOT`, por ser una versión entregada, con la etiqueta `v1.13.0`). Sube el MINOR y no el PATCH porque es la versión que le correspondía al CU15 como caso de uso nuevo.

### D-28 — Prescripción de pruebas de seguimiento por el médico (CU12)

- **Modelo compartido:** la prescripción es el *plan* de seguimiento y no una cita (D-07), así que vive en su propio paquete común `es.uclm.esi.iso2.servidor.seguimiento` (`PrescripcionSeguimiento`, `Periodicidad`, `UnidadPeriodicidad`, `MotivoSeguimiento`, `EstadoPrescripcion`, `IPrescripcionSeguimientoRepository`, `PrescripcionSeguimientoRepositoryEnMemoria`). Lo crea el CU12 y lo leerán la citación y otras consultas para generar las futuras necesidades de cita (D-15). No se toca la `SolicitudPruebaDiagnostica` (D-10).
- **Lógica:** `es.uclm.esi.iso2.servidor.medico.seguimiento` (`IPrescripcionSeguimientoService`, `PrescripcionSeguimientoServiceImpl`, `DatosPrescripcion`, `ResultadoPrescripcion`, `FabricaPrescripcionSeguimiento`). Reutiliza `IControlAccesoMedico`, `IRegistroPacientes` e `ICatalogoPruebas` sin crear interfaces nuevas.
- **Periodicidad explícita (issue #49):** un intervalo de 1 a 60 **semanas o meses** y, opcionalmente, el número total de revisiones (de 1 a 20; sin indicar, el seguimiento no tiene fin fijado). No se usa una lista cerrada (mensual, semestral…) porque la issue deja los tipos concretos para el análisis clínico; el intervalo libre los cubre todos. La comprueba el propio `Periodicidad` al construirse, para que no pueda existir una incoherente.
- **Motivo:** control de nódulos, revisión oncológica, cribado (los ejemplos de la issue) u otro. Con `OTRO` las observaciones son obligatorias. Observaciones de hasta 1.000 caracteres.
- **Reglas (orden de comprobación):**
  1. Médico autorizado (`SecurityException`, CA4).
  2. Datos (`IllegalArgumentException`): paciente, tipo de prueba, motivo, periodicidad válida y fecha de la primera revisión, que puede ser hoy pero no pasada.
  3. Paciente a cargo del médico (D-11): uno inexistente y uno ajeno dan el mismo `SecurityException`, sin identificadores.
  4. Tipo de prueba del catálogo (`IllegalArgumentException`).
  Solo se guarda al final, con estado `ACTIVA`, vinculada al paciente y al médico responsable (CA2).
- **Futuras citas sin generarlas (CA3, D-07):** el servidor calcula y devuelve las **próximas fechas previstas** (como mucho tres, de hoy en adelante): la revisión k cae en `inicio + k · intervalo`. No crea citas: las sigue programando admisión (CU25) hasta que el equipo defina las reglas de generación automática. `IPrescripcionSeguimientoRepository.buscarActivas()` es el punto de entrada para ese caso de uso.
- **Consulta (CA3):** el médico consulta las prescripciones de un paciente a su cargo, de la más reciente a la más antigua, incluidas las de otros médicos que también lo tienen a cargo.
- **Auditoría (D-22):** se añade `TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO` en un commit propio (cambio en un modelo compartido, D-15) y el decorador `PrescripcionSeguimientoServiceAuditado`: prescribir es `CREAR`, consultar deja un `CONSULTAR` por prescripción mostrada y lo rechazado por permisos queda `DENEGADO` con el paciente pedido. Los errores de datos no se registran.
- **Cliente web:** paquete `cliente.web.medico.seguimiento` (`SeguimientoControlador`, `SeguimientoHttp`, `VistaSeguimientoHtml`, `RespuestaSeguimiento`, `FormularioPrescripcion`), ruta `/seguimiento` y enlace en el menú del médico. `GET` consulta (con `idPaciente`) y `POST` prescribe; si el servidor lo rechaza, se vuelve al formulario con el error y lo escrito.
- **Datos compartidos:** en `AplicacionClienteWeb.registrarRutas` el CU12 recibe el mismo catálogo (CU32, D-25) y el mismo registro de pacientes (CU23, D-21) que el CU11. Dato de ejemplo ficticio: `PSG-EJ-1`, de `PAC-1` y `MED-1`.
- **Versión:** `servidor` y `cliente-web` pasan a `1.13.0-SNAPSHOT`.
- **Pendiente del equipo:**
  - Validar clínicamente los motivos y los límites de la periodicidad.
  - Quién y cómo finaliza o modifica una prescripción (`FINALIZADA`), y si se puede cancelar.
  - Reglas para generar automáticamente las citas o solicitudes de cada revisión (D-07).

### D-29 — Gestión de la lista de espera por el administrativo (CU28)

- **Contexto y actor:** el personal **administrativo** gestiona la lista de espera de pruebas diagnósticas (RF028 / CU28): consulta con filtros, da de alta solicitudes elegibles y retira entradas activas. Solo un usuario con credencial de administrativo (`IControlAccesoAdministrativo`, `SecurityException`) puede acceder a estas operaciones (CA5).
- **Desacoplamiento (D-15):** el CU28 gestiona la lista de espera de forma independiente; no consulta ni modifica `IGestionAgendaDiariaService` ni `EventoAgendaMedico` ni crea/altera citas en `ICitaRepository`. La asignación de huecos y el adelantamiento en la cola quedan para el futuro caso de uso de cobertura de huecos.
- **Paquetes:**
  - Modelo compartido en `es.uclm.esi.iso2.servidor.listaespera`: `EntradaListaEspera`, `EstadoEntradaListaEspera` (`ACTIVA`, `RETIRADA`), `IListaEsperaRepository`, `ListaEsperaRepositoryEnMemoria`.
  - Servicio en `es.uclm.esi.iso2.servidor.administracion.listaespera`: `IGestionListaEsperaService`, `GestionListaEsperaServiceImpl`, `DatosAltaListaEspera`, `DatosFiltroListaEspera`, `ResultadoEntradaListaEspera`, `ResultadoListaEspera`, `FabricaGestionListaEspera`.
- **Modelo y ciclo de vida (CA1, CA4):**
  - Cada entrada vincula `idEntrada`, `idPaciente`, `idSolicitud`, `codigoTipoPrueba` (tomado de la solicitud), `prioridad` (`URGENTE`, `PREFERENTE`, `ORDINARIA`), `observaciones` (opcionales, hasta 500 caracteres), `fechaInclusion` (`LocalDateTime` fijada mediante `Clock`) y `estado` (`ACTIVA` al crearse).
  - La retirada es un **borrado lógico** (`ACTIVA → RETIRADA`) para preservar trazabilidad (D-12, D-19). Retirar una entrada inexistente lanza `IllegalArgumentException`, y retirar una ya retirada lanza `IllegalStateException`.
- **Validaciones al añadir (CA2):** en este orden tras la autorización: datos obligatorios (`idPaciente`, `idSolicitud`, `prioridad` → `IllegalArgumentException`), existencia del paciente en `IPacienteRepository`, existencia de la solicitud en `ISolicitudRepository`, correspondencia paciente-solicitud, estado elegible de la solicitud (`EstadoSolicitud.PENDIENTE` → `IllegalStateException` si es `CITADA`, `REALIZADA`, `INFORMADA` o `CANCELADA`) y ausencia de entrada `ACTIVA` duplicada para la misma solicitud (`IllegalStateException`).
- **Ordenación y filtros (CA3):** la consulta devuelve entradas `ACTIVA` ordenadas de mayor a menor urgencia (`URGENTE`, `PREFERENTE`, `ORDINARIA`) y, a igualdad de prioridad, por `fechaInclusion` ascendente (orden estricto de llegada). Admite filtros opcionales por `idPaciente`, `codigoTipoPrueba` y `prioridad`.
- **Auditoría clínica (D-22):** se añade `TipoRecursoClinico.LISTA_ESPERA` y el decorador `GestionListaEsperaServiceAuditado` en `auditoria.integracion`: consulta (`CONSULTAR` por cada entrada mostrada), alta (`CREAR`) y retirada (`MODIFICAR`), además de `DENEGADO` en fallos de autorización.
- **Cliente web y datos compartidos (D-17):** paquete `cliente.web.administracion.listaespera` (`ListaEsperaControlador`, `ListaEsperaHttp`, `VistaListaEsperaHtml`, `FormularioListaEspera`, `RespuestaListaEspera`), ruta `/lista-espera` (`/alta`, `/retirar`) y enlace en el menú del administrativo en `VistaInicioHtml`. En `AplicacionClienteWeb.registrarRutas` comparte `ISolicitudRepository` e `IPacienteRepository`.
- **Versión:** `servidor` y `cliente-web` pasan a `1.15.0-SNAPSHOT`.

### D-30 — Entrega de la Release 1 y criterio de versionado y ramas

- **Qué ocurrió:** el 27/11 la Release 1 se cerró integrando `develop` directamente en `main` (#199) y corrigiendo después la versión con `hotfix/1.13.0` (#202), que se etiquetó `v1.13.0`. Eso incumplió el plan de configuración en cuatro puntos: (1) no se usó una rama `release/*`; (2) `develop` no puede integrarse directamente en `main`; (3) el hotfix se usó para introducir una versión pendiente, cuando solo debe corregir versiones ya entregadas; (4) `v1.13.0` es la versión del `servidor` y del `cliente-web`, no la del producto, que según el plan era `v0.1.0`. Además, el pom padre y los `<parent>` de los módulos seguían en `0.1.0-SNAPSHOT`.
- **Decisión:** `main` ya contiene exactamente el código de la Release 1 (los 13 CU de P0), así que se rehace la entrega sin tocar su contenido: `release/0.1.0` desde `main` con el pom padre y los `<parent>` en `0.1.0`, PR a `main` aprobado por otra persona, etiqueta `v0.1.0`, publicación de la Release en GitHub con los CU y la versión de cada módulo, y vuelta a `develop`, que sube a `0.2.0-SNAPSHOT`. La etiqueta `v1.13.0` **no se borra**: queda como registro de lo ocurrido.
- **Criterio a partir de ahora:**
  - A `main` solo llegan ramas `release/x.y.z` y `hotfix/x.y.z`; nunca `develop` ni una `feature/*`.
  - Las etiquetas `vX.Y.Z` son **solo del producto** (versión del pom padre). La versión de cada módulo vive en su `pom.xml` y se lista en las notas de la Release.
  - `hotfix/*` solo corrige incidencias de versiones ya entregadas y sube el PATCH del producto; no introduce versiones pendientes.
  - Cada CU sube el MINOR de los módulos que modifica, sin saltarse números. Los huecos que ya existen (`1.9.0` solo existió como SNAPSHOT en una rama y nunca se integró: se pasó de `1.8.0` a `1.10.0`) se dejan como están, porque el historial no se reescribe.
  - Todo PR indica qué tareas ha hecho la IA y qué ha revisado o validado el equipo (plantilla de PR).
  - Los commits se hacen con la cuenta de la universidad. El historial anterior incluye commits con otras cuentas; no se reescribe y cada miembro configura `user.email` con su cuenta `@alu.uclm.es`.
- **Pendiente del equipo:** aprobar el PR de `release/0.1.0`, decidir en reunión las nuevas fechas de las iteraciones pendientes y de las versiones `0.2.0` y `0.3.0` (se registrará en una decisión nueva), y activar en GitHub la protección de `main` (PR obligatorio con una aprobación).

### D-31 — Registro de desviaciones y replanificación (Plan v3)

- **Plan de referencia:** el plan original es el de la Wiki ([Planificación](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Planificaci%C3%B3n), apartados 5 y 6): Release 1 `v0.1.0` el 16/11/2026 con 13 CU, Release 2 `v0.2.0` el 03/12/2026 (incluye el CU34, iteración 32) y Release 3 `v0.3.0` el 07/12/2026. `docs/PLANIFICACION_DESVIACIONES.md` mide contra la v2 de la memoria y no es la referencia.
- **Desviaciones:** las fechas originales del plan no se modifican. Cada iteración terminada recoge su inicio y fin reales y la versión de módulo asociada en la página [Iteraciones (PUD)](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Iteraciones-(PUD)); el motivo de cada retraso se recoge en el acta correspondiente. La Release 1 se entregó con sus 13 CU, tarde (27/11, rehecha el 30/11, D-30).
- **Replanificación:** las iteraciones pendientes se reparten entre los seis miembros con fechas de fin entre el 30/11 y el 11/12/2026. La Release 2 (`v0.2.0`), con el mismo contenido, se cierra el 11/12/2026 (plan original: 03/12/2026) y la Release 3 (`v0.3.0`, 5 CU) el 14/12/2026 (plan original: 07/12/2026). El plan original se mantiene visible y el Plan v3 está publicado en la Wiki ([Planificación, apartado 10](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Planificaci%C3%B3n#10-plan-v3-replanificaci%C3%B3n-del-30112026)), con la columna «Fin replanificado» en Iteraciones (PUD).
- **Hecho (30/11/2026):** acta de la reunión del 24/11 ([Acta nº 06](https://github.com/Diegoby35/ISO26-ISO2-C105/wiki/Acta-de-reuniones#acta-de-reuni%C3%B3n-n%C2%BA-06--seguimiento-de-la-release-1-y-registro-de-desviaciones)) con el registro de desviaciones y una propuesta de motivo para cada iteración.
- **Pendiente del equipo:** que el responsable de cada CU confirme o corrija su motivo en el Acta nº 06.

### D-32 — Cancelación de una cita por el administrativo (CU26)

- **Contexto y actor:** el personal **administrativo** cancela una cita programada (RF026 / CU26). Solo un usuario con credencial de administrativo puede hacerlo (CA1); se reutiliza `IControlAccesoAdministrativo` del CU25 y el permiso se comprueba antes que los datos (`SecurityException`).
- **Relación con el CU25 (D-15):** el CU25 ya ofrece `cancelarCita` en `IGestionCitasAdminService`, sin motivo ni más reglas. El CU26 **no cambia ese contrato** para no romper el CU25 ni su decorador: crea su propia funcionalidad y reutiliza el modelo compartido `cita` (`Cita.cancelar()`), avisando a su responsable. **Pendiente del equipo:** decidir si la pantalla de citas del CU25 deja de ofrecer cancelar y enlaza a esta.
- **No se borra la cita (D-12):** la issue dice que la cita "desaparece del sistema", pero eso choca con la D-12 (historial) y con la auditoría (D-22). Se interpreta así: la cita pasa a `CANCELADA`, deja de contar como cita activa y desaparece de las vistas de citas pendientes, pero sigue en el sistema para la trazabilidad.
- **Reglas:** datos, cita y **motivo obligatorios** (motivo de hasta 500 caracteres, como en el CU28) → `IllegalArgumentException`; cita inexistente → `IllegalArgumentException`; cita ya `CANCELADA`, `REALIZADA` o que **ya ha pasado** (fecha no posterior a la del `Clock`) → `IllegalStateException`.
- **Hueco libre:** las comprobaciones de solapamiento de `ICitaRepository` solo cuentan las citas `PROGRAMADA` y `REPROGRAMADA`, así que al cancelar, el hueco del médico, del paciente y de la sala queda libre para el CU25 y para las agendas (CU16, CU17) sin tocar su código.
- **Modelo compartido nuevo** `es.uclm.esi.iso2.servidor.cancelacion`: `CancelacionCita` (cita, paciente, fecha de la cita, fecha de la cancelación, usuario, `OrigenCancelacion` y motivo), `OrigenCancelacion` (`ADMINISTRATIVO`, `PACIENTE`), `ICancelacionRepository` y `CancelacionRepositoryEnMemoria`, de **solo añadir** (una cita solo tiene una cancelación). Está pensado para que el **CU04** (el paciente pide cancelar) guarde sus cancelaciones con origen `PACIENTE` en el mismo registro.
- **Servicio** `es.uclm.esi.iso2.servidor.administracion.cancelaciones`: `ICancelacionCitasService` (`consultarCitasPaciente`, `cancelarCita`), `CancelacionCitasServiceImpl`, `DatosCancelacion`, `ResultadoCitaCancelable`, `ResultadoCancelacion`, `ResultadoCitasPaciente` y `FabricaCancelacionCitas` (citas de ejemplo `CITA-CU26-1..3` de `PAC-2`). La consulta devuelve las citas activas y futuras del paciente, de la más próxima a la más lejana, y su historial de cancelaciones, de la más reciente a la más antigua. Los DTO solo llevan datos de planificación, sin información clínica (D-05).
- **Auditoría (D-22):** decorador `CancelacionCitasServiceAuditado` en `auditoria.integracion`: `CONSULTAR` por cada cita cancelable mostrada y `MODIFICAR` al cancelar, sobre `TipoRecursoClinico.CITA`, con `DENEGADO` si falla el permiso.
- **Cliente web (D-17):** paquete `cliente.web.administracion.cancelaciones` (`CancelacionesControlador`, `CancelacionesHttp`, `VistaCancelacionesHtml`, `RespuestaCancelaciones`), ruta `/cancelaciones` (y `/cancelaciones/cancelar`, solo POST) y enlace en el menú del administrativo. En `registrarRutas` usa el mismo `ICitaRepository` que el resto de casos de uso.
- **Pendiente del equipo:** que las vistas del paciente (CU01, CU03, CU04) no muestren las citas `CANCELADA` como pendientes (CA2: "al paciente ya no le aparece"), y si un hueco liberado debe ofrecerse a la lista de espera (CU28, D-29).
- **Versión:** `servidor` y `cliente-web` pasan a `1.16.0-SNAPSHOT`.

### D-33 — Cuentas de autor de los commits (Diego, Carla y Pablo Menchén)

- **Contexto:** la D-30 pide hacer los commits con la cuenta de la universidad. Parte del historial se hizo con cuentas personales, y la profesora indicó que se documentara a quién corresponden.
- **Decisión:** estos correos corresponden a estos miembros (los recuentos son de todas las ramas, con los de `develop` entre paréntesis):

  | Correo usado en el commit | Nombre de autor | Commits | Fechas | Corresponde a | Cuenta de la universidad | Cuenta de GitHub |
  |---|---|---|---|---|---|---|
  | `dieguitopeca@gmail.com` | `Diegoby35`, `Diegoby_35` | 30 (28) | 03/10 – 30/11/2026 | **Diego Pérez Camacho** | `Diego.Perez22@alu.uclm.es` | @Diegoby35, la misma que con la cuenta de la universidad |
  | `207023007+carlarr19@users.noreply.github.com` | Carla Rodríguez Romero | 16 (15) | 17/11 – 27/11/2026 | **Carla Rodríguez Romero** | `carla.rodriguez8@alu.uclm.es` | @carlarr19, la misma que con la cuenta de la universidad |
  | `pmenchen521@gmail.com` | `pabMs-005` | 12 (7) | 09/11 – 17/11/2026 | **Pablo Menchén Sánchez** | `Pablo.Menchen1@alu.uclm.es` | @pabMs-005, una segunda cuenta suya; su cuenta principal es **@pabloMenchen06** |

- **Historial:** no se reescribe (D-30). El fichero `.mailmap` de la raíz asocia cada correo a la cuenta de la universidad, así que `git shortlog -sne` y `git log --use-mailmap` muestran a cada persona con un solo nombre y correo. GitHub no usa `.mailmap`: une los commits de Diego y de Carla porque son de la misma cuenta, pero muestra los de `pmenchen521@gmail.com` a nombre de @pabMs-005, la segunda cuenta de Pablo.
- **A partir del 30/11/2026:** cada miembro configura `user.email` con su cuenta `@alu.uclm.es` en el repositorio. Diego lo usa desde el commit `aeb3741`.
- **Pendiente del equipo:** que Carla configure `carla.rodriguez8@alu.uclm.es` como correo de sus commits. La correspondencia de Pablo Menchén está confirmada por el equipo (30/11/2026): su cuenta buena es @pabloMenchen06.

### D-34 — Generación automática de citas de seguimiento (CU13)

- **Contexto:** al vencer una revisión de una prescripción de seguimiento (CU12, D-28), el sistema debe crear una necesidad de cita pendiente de asignación, sin que nadie la pida (RF13 / CU13, issues #50, #101 y #102). Responde al pendiente de la D-28 sobre las reglas de generación.
- **Modelo compartido nuevo (D-10, D-15):** la necesidad **no es una `Cita`** (no tiene hora, sala ni médico hasta que se asigne; D-07), así que vive en `es.uclm.esi.iso2.servidor.necesidadcita`: `NecesidadCita`, `EstadoNecesidadCita` (`PENDIENTE`, `ASIGNADA`), `INecesidadCitaRepository` y `NecesidadCitaRepositoryEnMemoria`. No se toca `Cita` ni su ciclo de vida (D-12), lo que evita regresiones en el CU16, el CU20 y el CU25. Conserva la prescripción de origen, el paciente, el tipo de prueba y el número de revisión (CA2).
- **Regla de generación:** la revisión k (desde 0) vence en `inicio + k · intervalo`, la misma que usa el CU12 para sus fechas previstas. En cada ejecución se crea una necesidad por cada revisión vencida (fecha igual o anterior a hoy, según el `Clock`) hasta el número de revisiones de la periodicidad; si no hay número, hasta hoy. Solo se evalúan las prescripciones `ACTIVA` (`buscarActivas`) y **válidas**: el paciente debe existir (`IRegistroPacientes`) y el tipo de prueba seguir en el catálogo; las que no, se cuentan como omitidas y no bloquean a las demás (CA4).
- **Sin duplicados por periodo:** el identificador de la necesidad es determinista (`idPrescripcion-Rn`) y `guardarSiNueva` es atómico (`putIfAbsent`), así que ejecutar dos veces el mismo día, o dos hilos a la vez, no repite nada.
- **Iniciador de sistema:** `TemporizadorGeneracionSeguimiento` llama periódicamente a `generarNecesidadesVencidas()`, que no lleva usuario porque no lo inicia una persona. Un fallo en una ejecución no detiene las siguientes. En `AplicacionClienteWeb` se arranca con un periodo de una hora, la primera vez pasado un periodo, para no añadir trazas al arrancar. Para probar a mano, un administrativo puede lanzar la misma generación con `generarAhora(idAdministrativo)`.
- **Servicio** `es.uclm.esi.iso2.servidor.administracion.seguimiento`: `IGeneracionCitasSeguimientoService` (`generarNecesidadesVencidas`, `generarAhora`, `consultarPendientes`), `GeneracionCitasSeguimientoServiceImpl`, `ResultadoGeneracionSeguimiento`, `ResultadoNecesidadCita`, `ResultadoNecesidadesCita` y `FabricaGeneracionCitasSeguimiento`. Reutiliza `IControlAccesoAdministrativo`. Los DTO no llevan el motivo ni las observaciones clínicas de la prescripción: admisión solo necesita saber qué prueba y de quién (D-05).
- **Permisos:** consultar y lanzar a mano exigen administrativo (`SecurityException`, comprobado antes que nada). La generación del temporizador no los exige: es del propio sistema.
- **Auditoría (D-22):** `TipoRecursoClinico.NECESIDAD_CITA` se añade en un commit propio (modelo compartido, D-15) y el decorador `GeneracionCitasSeguimientoServiceAuditado` registra `CREAR` por cada necesidad generada (con el usuario `SISTEMA` si la lanza el temporizador) y `CONSULTAR` por cada una mostrada; lo rechazado queda `DENEGADO`.
- **Cliente web (D-17):** paquete `cliente.web.administracion.seguimiento` (`SeguimientoCitasControlador`, `SeguimientoCitasHttp`, `VistaSeguimientoCitasHtml`, `RespuestaSeguimientoCitas`), ruta `/citas-seguimiento` (GET lista las pendientes; `POST /citas-seguimiento/generar` lanza la generación a mano) y enlace en el menú del administrativo. El CU no tiene acción humana de inicio: la pantalla es para que admisión consulte lo generado.
- **Datos compartidos:** `registrarRutas` crea una sola vez el repositorio de prescripciones y lo pasa al CU12 y al CU13, así que una prescripción recién creada genera sus revisiones. Datos de ejemplo ficticios: `PSG-EJ-VENCIDA` (`PAC-3`, mensual, 3 revisiones que empezaron hace dos meses: genera 3 necesidades) y `PSG-EJ-FINALIZADA` (no genera nada).
- **Pendiente del equipo:** que el CU25 (o la lista de espera, CU28) asigne las necesidades y las pase a `ASIGNADA`, y quién finaliza una prescripción cuando se cumplen todas sus revisiones (hoy la prescripción sigue `ACTIVA` y no genera más, porque se corta por el número de revisiones).
- **Versión:** `servidor` y `cliente-web` pasan a `1.17.0-SNAPSHOT`.

### D-35 — Registro de incidencias de la prueba por el médico (CU21)

- **Qué pide:** el enunciado incluye, entre las funciones del médico, el *"registro de realización de la prueba e incidencias"*. La memoria (RF21) añade que la incidencia se asocia a una prueba concreta, *"con tipo (técnica, clínica o del paciente), gravedad y descripción, y es visible para admisión"*, y la issue #33 que se guarda *"con tipo, descripción, gravedad, fecha y autor"* y siempre asociada a una cita o prueba. La D-20 ya dejó el registro detallado de incidencias para este CU: las observaciones libres del CU20 no cambian.
- **Modelo compartido nuevo** `es.uclm.esi.iso2.servidor.incidencia`: `IncidenciaPrueba` (identificador, cita, médico autor, fecha de registro, tipo, gravedad y descripción), `TipoIncidencia` (`TECNICA`, `CLINICA`, `PACIENTE`, los de la RF21), `GravedadIncidencia`, `IIncidenciaRepository` e `IncidenciaRepositoryEnMemoria`. Es compartido porque admisión (RF21) y los informes operativos (CU31) lo leerán. La incidencia solo guarda el identificador de la cita: el paciente, la solicitud y el tipo de prueba se leen de la `Cita` y de la solicitud (D-10), para no tener copias que puedan contradecirse.
- **Solo se añaden (D-12):** el repositorio no permite modificar ni borrar incidencias. Una equivocación se corrige registrando otra incidencia que lo explique. Una cita puede tener varias incidencias, también iguales entre sí (dos incidencias iguales pueden ser legítimas), así que no se impone unicidad por texto ni por tipo.
- **Fecha y autor:** los pone el servidor, no el formulario. La fecha es la **de registro** (`fechaRegistro`, del `Clock`); el CU21 no pide cuándo ocurrió la incidencia, y la fecha y hora de realización de la prueba ya la guarda el CU20, que es otro dato. El autor es el médico que registra.
- **Decisiones cerradas por la responsable del CU (Carla, 30/11 y 01/12/2026, tras hablarlo con el equipo):** el enunciado solo dice *"registro de realización de la prueba e incidencias"*; la RF21 de la memoria añade que la incidencia tiene tipo, gravedad y descripción, y es visible para admisión, y la issue #33, fecha y autor. Ninguno fija los niveles de gravedad, el límite de la descripción, cómo evitar envíos repetidos, el detalle de la auditoría ni dónde la consulta admisión. Son las de los apartados siguientes (gravedad, regla 2, regla 4, envíos repetidos, auditoría y consulta de admisión).
- **Gravedad (decidida):** el enunciado no habla de gravedad; solo da niveles para la prioridad de las solicitudes (*"urgente, preferente, ordinario"*), que es otro concepto (D-10). La gravedad mide cuánto afecta la incidencia al paciente o a la prueba, con cuatro niveles: **`LEVE`** (no afecta al paciente ni al resultado, por ejemplo un pequeño retraso), **`MODERADA`** (obliga a modificar o retrasar la prueba, sin daño para el paciente), **`GRAVE`** (impide hacer la prueba o el paciente necesita atención) y **`CRITICA`** (pone en riesgo al paciente, por ejemplo una reacción grave al contraste; admisión debe verla enseguida).
- **Contrato** `es.uclm.esi.iso2.servidor.medico.incidencias`: `IRegistroIncidenciasService` con `consultarPrueba(idMedico, idCita)` y `registrarIncidencia(idMedico, DatosIncidencia)`, que devuelven un `ResultadoIncidencias`: la cita, su solicitud, el tipo de prueba, la fecha y el estado de la cita, si se puede añadir una incidencia (y, si no, el motivo), y sus incidencias de la más reciente a la más antigua (a igual fecha de registro, la última registrada primero: el repositorio las devuelve en orden de registro y la ordenación por fecha es estable). Al registrar, también devuelve el identificador de la incidencia creada, para que quien llama (por ejemplo, la auditoría) la identifique sin depender del orden de la lista. No lleva datos personales del paciente (D-05). Lo que decide si se muestra el formulario lo calcula el servidor; el cliente solo lo muestra (D-17).
- **Reglas (orden de comprobación):**
  1. Solo un médico autorizado (`SecurityException`). Cualquier médico autorizado, aunque no tenga al paciente a su cargo: la función del enunciado es el *"registro de realización de la prueba e incidencias"*, sin limitarla a "sus pacientes", la misma que cerró la regla 1 de la D-20.
  2. Datos (`IllegalArgumentException`): cita, tipo y gravedad obligatorios; descripción obligatoria de hasta **1.000 caracteres** (decidido, igual que las observaciones del CU20), sin espacios al principio ni al final; e identificador de envío obligatorio (ver «Envíos repetidos»).
  3. La cita existe y es de una prueba diagnóstica (`IllegalArgumentException`); su solicitud existe, es del mismo paciente y su tipo de prueba está en el catálogo (`IllegalStateException`, como en el CU20).
  4. Solo se registran incidencias *"ocurridas durante la prueba"* (RF21), así que la cita tiene que estar `REALIZADA`, o `PROGRAMADA`/`REPROGRAMADA` con su hora ya alcanzada según el `Clock` del servidor (incluida la hora exacta de la cita: la prueba ya ha empezado), por ejemplo si el paciente no se presenta (decidido: es lo que mejor corresponde a *"ocurridas durante la prueba"*, porque una incidencia del paciente puede impedir que la prueba llegue a realizarse). Una cita cancelada o cuya hora no ha llegado se rechaza (`IllegalStateException`). Además, como en la regla 4 de la D-20, la cita y su solicitud tienen que ser coherentes: una cita programada o reprogramada, con la solicitud `PENDIENTE` o `CITADA`, y una realizada, con la solicitud `REALIZADA` o `INFORMADA`. Una cita realizada cuyo día todavía no ha llegado también se rechaza por incoherente: el CU20 no permite realizar una prueba antes del día de su cita (D-20, regla 5), aunque sí antes de su hora ese mismo día.
  - **Unidad de la operación:** comprobar si la cita admite incidencias y guardarla se hace bloqueando el repositorio de citas compartido, como el CU20 (D-20), para que el CU20 no cambie el estado de la cita entre la comprobación y el alta.
  - **Consulta:** se pueden consultar las incidencias de cualquier cita de prueba válida, también futura o cancelada; en ese caso el resultado dice que no se pueden añadir y por qué.
- **Envíos repetidos (decidido):** dos mecanismos complementarios.
  - **Recargar la página:** al registrar, el cliente redirige a la consulta de la prueba (POST-redirect-GET, código 303), así que recargar no vuelve a enviar la incidencia.
  - **Doble clic:** cada vez que el servidor muestra la prueba devuelve un **identificador de envío** nuevo (`ResultadoIncidencias.claveEnvio`) que el formulario lleva en un campo oculto y vuelve a enviar (`DatosIncidencia.claveEnvio`). El servidor lo reserva justo antes de guardar (`IIncidenciaRepository.reservarClaveEnvio`, atómico) y solo lo acepta una vez: un segundo envío del mismo formulario se rechaza (`IllegalStateException`, *"el formulario se envió dos veces"*) y no duplica la incidencia. Si la cita no admite la incidencia, el identificador no se gasta y sirve para reintentar. Así se distinguen las incidencias iguales legítimas (cada una con su formulario) de un mismo envío repetido.
  - **Si falla el guardado (decidido, revisión del PR):** si `anadir` lanza una excepción después de reservar el identificador, el servicio lo libera (`IIncidenciaRepository.liberarClaveEnvio`) y vuelve a lanzar el error: no se ha guardado nada, así que el médico puede reintentar con el mismo formulario. Si lo que falla es la auditoría (después de guardar), el identificador sigue usado, que es lo correcto porque la incidencia ya existe; qué hacer cuando falla la auditoría es el punto general pendiente de la D-23.
  - **Alcance del identificador (aceptado y justificado, revisión del PR):** el identificador no queda ligado a la cita ni al médico que lo pidió; solo se comprueba que no se haya usado antes. Se acepta así porque su único fin es **no duplicar** un mismo envío, no es un control de seguridad: cualquier médico autorizado ya puede registrar incidencias en cualquier prueba y pedir identificadores nuevos (regla 1), y los permisos y la elegibilidad de la cita se comprueban en cada registro. Ligarlo a la cita y al médico obligaría a guardar los identificadores emitidos y su caducidad sin añadir protección real en un prototipo con datos en memoria (D-12).
- **Auditoría (D-22):** se añade `TipoRecursoClinico.INCIDENCIA_PRUEBA` en un commit propio (cambio en un modelo compartido, D-15) y el decorador `RegistroIncidenciasServiceAuditado`. Consultar deja un `CONSULTAR` sobre la `CITA` y otro por cada incidencia mostrada (como el CU15 con cada solicitud); registrar deja un `CREAR` sobre la incidencia que devuelve el servicio; lo rechazado por permisos queda `DENEGADO`, con el paciente de la cita si existe (si la petición no indica cita, la traza queda sin paciente). Los errores de datos o de estado no se registran.
- **Cliente web:** paquete `cliente.web.medico.incidencias` (`IncidenciasControlador`, `IncidenciasHttp`, `VistaIncidenciasHtml`, `RespuestaIncidencias`, `FormularioIncidencia`), ruta `/incidencias` (y `/incidencias/registrar`, solo POST) y enlace en el menú del médico. No se modifica la pantalla del CU20: en cada iteración se trabaja solo en su caso de uso (enunciado).
- **Datos compartidos:** en `AplicacionClienteWeb.registrarRutas` el CU21 usa las mismas citas, solicitudes y catálogo que el CU20, así que se pueden registrar incidencias de una prueba que el médico acaba de realizar. Datos de ejemplo ficticios: `CITA-EJ-21A` (prueba de ayer, admite incidencias), `CITA-EJ-21B` (de mañana) y `CITA-EJ-21C` (cancelada).
- **Versión:** `servidor` y `cliente-web` pasan a `1.18.0-SNAPSHOT` (la `1.17.0` y la D-34 las reservó antes el CU13 de Óscar).
- **Consulta por admisión (decidido):** la RF21 dice que las incidencias son *"visibles para admisión"*. Se harán visibles en el **CU31** (informes operativos de admisión), cuando le toque según el Plan v3: el CU21 deja el modelo compartido (`IIncidenciaRepository.buscarPorCita`) para que lo lea, y en cada iteración se trabaja solo en su caso de uso (enunciado). Qué campos ve admisión y cómo se audita esa lectura (D-22) se decidirán en la D del CU31.

### D-36 — Sistema de prioridades en lista de espera (CU29)

- **Contexto y actor:** el personal **administrativo** modifica la prioridad de una entrada activa de la lista de espera (RF029 / CU29), reutilizando `IControlAccesoAdministrativo` (`SecurityException` antes que los datos).
- **Reutilización del dominio (D-10):** se reutiliza el enum `Prioridad` (`URGENTE`, `PREFERENTE`, `ORDINARIA`) de `es.uclm.esi.iso2.servidor.solicitud` y el paquete `es.uclm.esi.iso2.servidor.administracion.listaespera` (D-29) sin duplicar entidades ni alterar `SolicitudPruebaDiagnostica` ni citas/agendas.
- **Operación y reglas:** `IGestionListaEsperaService.modificarPrioridad` y `EntradaListaEspera.conPrioridad` actualizan la prioridad y opcionalmente las observaciones/motivo (hasta 500 caracteres; si viene vacío o nulo, se conservan las existentes) preservando intacta la `fechaInclusion` original para mantener el orden FIFO dentro de la nueva prioridad. Rechaza id/prioridad nulos o entrada inexistente (`IllegalArgumentException`) y entradas `RETIRADA` o con la misma prioridad actual (`IllegalStateException`).
- **Auditoría (D-22):** `GestionListaEsperaServiceAuditado` registra la operación como `CU29` con `OperacionClinica.MODIFICAR` sobre `TipoRecursoClinico.LISTA_ESPERA` (`PERMITIDO` o `DENEGADO`).
- **Cliente web (D-17):** se amplía `cliente.web.administracion.listaespera` (`ListaEsperaControlador`, `ListaEsperaHttp`, `VistaListaEsperaHtml`) con el formulario de cambio de prioridad por fila activa en `/lista-espera` (`POST /lista-espera/prioridad`), devolviendo al instante el listado reordenado.
- **Versión:** `servidor` y `cliente-web` pasan a `1.19.0-SNAPSHOT`.

### D-37 — Baja de un paciente por el administrativo (CU24)

- **Contexto:** el CU24 (issues #47, #125 y #123) pide que el administrativo busque a un paciente, solicite su baja y la confirme, y que después el paciente *"ya no vuelva a aparecer en los listados de pacientes ingresados"*. La ficha del issue decide que *"el borrado nunca se hace efectivo"*: la ficha se oculta para conservar el historial (D-12, D-21).
- **Baja lógica en el modelo compartido (D-15, PR propio):** `es.uclm.esi.iso2.servidor.paciente` añade `BajaPaciente` (paciente, fecha y motivo) e `IPacienteRepository` añade `buscarActivas()`, `buscarBaja(id)` y `darDeBaja(baja)`. La ficha **no se borra**: sigue existiendo para `existePaciente`, `buscarPorId` y `buscarTodas`. Comprobar que no estaba de baja y guardar la baja se hace como una unidad (repositorio sincronizado, test de 8 hilos). El filtro de búsqueda de los listados pasa a `FichaPaciente.coincideCon`, compartido por el CU23 y el CU24.
- **Efecto en el CU23 (del mismo responsable):** su listado solo muestra pacientes activos; la ficha de un paciente de baja se puede consultar pero **no modificar** (`IllegalStateException`); y su DNI/NIE **no se puede volver a dar de alta** (`IllegalStateException`: *"Ya existe un paciente dado de baja con ese DNI/NIE."*). Reactivar una ficha queda fuera del CU24.
- **Datos de la baja:** motivo obligatorio de hasta **500 caracteres** (como en el CU26 y el CU28), sin espacios al principio ni al final; la fecha la pone el servidor (`Clock`). Un paciente ya dado de baja no se puede dar de baja otra vez (`IllegalStateException`) y la primera baja no cambia.
- **Contrato** `es.uclm.esi.iso2.servidor.administracion.bajas`: `IBajaPacientesService` con `consultarPacientesActivos(idAdministrativo, filtro)`, `consultarPaciente(idAdministrativo, idPaciente)` (para la confirmación) y `darDeBaja(idAdministrativo, DatosBaja)`; `ResumenPaciente` solo lleva identificador, DNI/NIE, nombre y apellidos (D-05); `ResultadoBajaPaciente` añade fecha, motivo y aviso. Implementación `BajaPacientesServiceImpl` y `FabricaBajaPacientes`, con el mismo administrativo de ejemplo que el CU23.
- **Permisos (CA1):** solo el personal administrativo (`IControlAccesoAdministrativo`), comprobado antes que los datos en las tres operaciones (`SecurityException`).
- **Auditoría (D-22):** decorador `BajaPacientesServiceAuditado` sobre `TipoRecursoClinico.FICHA_PACIENTE` con caso de uso `CU24`: la baja es `MODIFICAR` (la ficha no desaparece, D-12), la confirmación es `CONSULTAR` y el listado deja un `CONSULTAR` por paciente mostrado. Sin permisos queda `DENEGADO`; los errores de datos o de estado no se registran; la traza no copia el motivo.
- **Cliente web (D-17):** paquete `cliente.web.administracion.bajas` (`BajasControlador`, `BajasHttp`, `VistaBajasHtml`, `RespuestaBajas`). Ruta `/bajas` (buscador de pacientes activos con un enlace *Dar de baja* en cada fila) y `/bajas/confirmar` (GET muestra al paciente y pide el motivo; **solo el POST da de baja**). Si la baja se rechaza, se vuelve a la confirmación con el error y con el motivo escrito. Enlace en el menú del administrativo. En `AplicacionClienteWeb` usa el mismo repositorio de pacientes que el CU23, el CU11, el CU12, el CU13, el CU18 y el CU28.
- **Pendiente del equipo:** decidir si los demás CU que comparten las fichas deben **rechazar a un paciente dado de baja** (por ejemplo, nuevas solicitudes en el CU11, citas en el CU25, prescripciones en el CU12 o entradas en la lista de espera del CU28). Hoy siguen viéndolo como existente, porque su ficha se conserva; cambiarlo toca código de otros responsables (D-15).
- **Numeración:** el CU29 se integró con la D-36 y la `1.19.0`, y la rama abierta del CU34 usa la `1.20.0` (y también la D-36, así que tendrá que renumerarse). Para no coincidir, el CU24 reserva la **D-37** y la **`1.21.0`**; si se integra antes que el CU34, se renumera al siguiente número libre (wiki, Decisiones).
- **Versión:** `servidor` y `cliente-web` pasan a `1.21.0-SNAPSHOT`.

### D-38 — Auditoría de actividades del sistema (CU34)

- **Qué pide:** la issue #21 dice que el sistema registra automáticamente las acciones administrativas y de sesión de todos los usuarios, que el administrador puede monitorizar el uso general de la plataforma para detectar anomalías o errores, y que los registros son inmutables (solo lectura). La sub-issue #144 (cliente) añade que el administrador consulta los registros y filtra por usuario, fecha o tipo de evento.
- **Separada del CU35 (D-22):** la auditoría de accesos a datos clínicos sigue en el CU35. El CU34 tiene su propio modelo de eventos, como ya preveía la D-22, y no guarda datos clínicos.
- **Modelo compartido nuevo** `es.uclm.esi.iso2.servidor.actividad`: `EventoSistema` (`record` inmutable: identificador, fecha y hora, usuario, tipo, caso de uso, detalle y resultado), `TipoEventoSistema` (`INICIO_SESION`, `CIERRE_SESION`, `CAMBIO_ROL`, `CAMBIO_PERMISOS`, `CAMBIO_CONFIGURACION`, `CONSULTA_AUDITORIA`, cada uno con su `CategoriaEvento`: `SESION` o `ADMINISTRACION`), `ResultadoEvento` (`CORRECTO`, `DENEGADO` por permisos o credenciales, `FALLIDO` por datos o estado), `IEventoSistemaRepository` y `EventoSistemaRepositoryEnMemoria`. Hay un punto único para registrar eventos: `IRegistroActividad` (`RegistroActividad`), que pone la fecha con el `Clock` y el identificador.
- **Inmutabilidad:** igual que en la D-22, el repositorio solo permite añadir y consultar; el contrato no tiene ninguna operación para modificar ni borrar eventos, y las listas que devuelve no se pueden modificar.
- **Contrato** `es.uclm.esi.iso2.servidor.administrador.actividad`: `IAuditoriaSistemaService.consultarEventos(idAdministrador, DatosConsultaActividad)`, que devuelve un `ResultadoActividad` con los eventos del más reciente al más antiguo y el número de eventos denegados y fallidos (las posibles anomalías). Todos los filtros son opcionales: usuario (sin distinguir mayúsculas ni espacios), desde y hasta (ambos días incluidos) y tipo de evento.
- **Reglas (orden de comprobación):** 1) solo el administrador del sistema (`ADMIN-1`, el mismo que en el CU33 y el CU35; se reutiliza `IControlAccesoAdministrador` del CU35, como hizo la D-25), si no `SecurityException`; 2) una fecha inicial posterior a la final se rechaza con `IllegalArgumentException`.
- **Auditoría de la auditoría:** cada consulta queda registrada como `CONSULTA_AUDITORIA` (también las denegadas y las fallidas), lo que responde a ese pendiente de la D-22 para el CU34. La consulta no aparece en su propio resultado: se registra después de buscar.
- **Alcance de esta iteración:** solo se trabaja en el CU34 (enunciado: en cada iteración se trabaja solo en su caso de uso). Hoy el CU34 registra automáticamente sus propias consultas, y los datos de ejemplo (`FabricaAuditoriaSistema`, ficticios, D-08) incluyen sesiones, cambios de configuración y de rol y dos anomalías. No se modifican el CU32, el CU33 ni el CU35, y no existe aún el inicio de sesión simulado (D-17).
- **Pendiente del equipo:** que el inicio de sesión simulado (D-17), al crearse, y los casos de uso administrativos (CU32, CU33 y la consulta del CU35) registren sus eventos con `IRegistroActividad`, por ejemplo con decoradores como los de la D-22, compartiendo un único `IEventoSistemaRepository` en `AplicacionClienteWeb.registrarRutas`. Cada responsable decide cuándo integrarlo en su caso de uso.
- **Cliente web:** paquete `cliente.web.administrador.actividad` (`ActividadControlador`, `ActividadHttp`, `VistaActividadHtml`, `RespuestaActividad`), ruta `/actividad`, solo de lectura (solo GET, sin botones que cambien ni borren eventos), con los eventos denegados y fallidos destacados, y enlace en el menú del administrador.
- **Versión:** `servidor` y `cliente-web` pasan a `1.22.0-SNAPSHOT` (la `1.19.0` es del CU29 y la `1.21.0` del CU24).

### D-39 — Consulta del historial de pruebas realizadas por el paciente (CU07)

- **Contexto:** el CU07 (issues #64, #89 y #90) pide que el paciente consulte en su perfil las pruebas que se le han realizado, ordenadas por fecha, y que pueda ver la información de cada una y su resultado, *"sin exponer información no autorizada"*. Es el **primer caso de uso del paciente** que se integra.
- **Control de acceso del paciente (D-15, modelo compartido):** como el CU01 todavía no está hecho, el CU07 crea en el paquete compartido `es.uclm.esi.iso2.servidor.paciente` la interfaz `IControlAccesoPaciente` (`esPaciente(idUsuario)`), igual que `IControlAccesoMedico` o `IControlAccesoAdministrativo`, y su implementación simulada `ControlAccesoPacienteRegistrado`: un usuario es paciente si tiene ficha en el registro de pacientes (CU23). Los demás casos de uso del paciente (CU01 a CU06, CU08) deberían reutilizarla en vez de crear otra.
- **Un paciente solo ve lo suyo:** el usuario paciente se identifica con su propio identificador de paciente (SSO simulado), así que el servicio no recibe "de qué paciente" por separado. Una prueba que no existe y una de otro paciente dan el mismo `SecurityException`, sin identificadores en el mensaje (como la D-23).
- **Paciente dado de baja (CU24):** conserva su ficha (D-37), así que **puede seguir consultando su historial**. La baja administrativa no le quita el derecho de acceso a sus propios datos clínicos. **Pendiente del equipo:** confirmarlo.
- **Qué es una prueba realizada:** una cita de prueba diagnóstica en estado `REALIZADA` (D-20). Las citas programadas, reprogramadas o canceladas y las consultas médicas no salen. Su fecha es la que registró el médico al realizarla (CU20); si no hay registro, la de la cita. El tipo y la modalidad salen de la solicitud de la cita y del catálogo; si no se pueden saber (cita sin solicitud o tipo fuera del catálogo), se muestra "Prueba diagnóstica" en lugar de fallar.
- **Orden (CA2):** de la más reciente a la más antigua, y a igual fecha por identificador, para que el orden sea siempre el mismo.
- **Resultado (CA3):** el resultado de una prueba es su **informe vigente**, es decir, la última versión firmada (D-23). Los borradores no se muestran nunca, ni siquiera cuando se está corrigiendo un informe ya firmado: mientras tanto el paciente sigue viendo la versión firmada anterior. Si no hay ninguna versión firmada, la prueba sale como "pendiente de informe".
- **Qué no se muestra al paciente (D-05):** sala o equipo, médicos, observaciones e incidencias de la realización (son notas internas del CU20 y del CU21), indicación clínica y justificación de la solicitud, y el contenido de los borradores. Los DTO no llevan esos datos, así que la vista no los puede enseñar.
- **Contrato** `es.uclm.esi.iso2.servidor.paciente.historial`: `IHistorialPruebasService` con `consultarHistorial(idPaciente)` y `consultarPrueba(idPaciente, idCita)`; DTO `ResultadoHistorialPruebas`, `ResultadoPruebaRealizada` y `ResultadoDetallePrueba`; implementación `HistorialPruebasServiceImpl`, que **solo lee**; y `FabricaHistorialPruebas` con datos de ejemplo de `PAC-3` (una radiografía con el informe corregido, una ecografía con el informe en borrador, un TAC sin informe y una resonancia programada) y una mamografía de `PAC-1` para probar el acceso a una prueba ajena.
- **Orden de las comprobaciones:** paciente autorizado (`SecurityException`), prueba indicada (`IllegalArgumentException`), prueba del paciente (`SecurityException`), cita de prueba diagnóstica (`IllegalArgumentException`) y prueba realizada (`IllegalStateException`).
- **Auditoría (D-22):** decorador `HistorialPruebasServiceAuditado` con caso de uso `CU07`. Que el paciente lea sus propios datos clínicos también es un acceso: el historial deja un `CONSULTAR` de la `CITA` por cada prueba mostrada, y abrir una prueba deja un `CONSULTAR` del `INFORME` vigente o, si no tiene, de la `CITA`. Los accesos rechazados quedan como `DENEGADO`; al abrir la prueba de otro paciente, la traza va a nombre del dueño de la cita para que el CU35 muestre a quién se intentó acceder. Los errores de datos o de estado no se trazan.
- **Cliente web (D-17):** paquete `cliente.web.paciente.historial` (`HistorialPruebasControlador`, `HistorialPruebasHttp`, `VistaHistorialPruebasHtml`, `RespuestaHistorialPruebas`). Rutas `/historial-pruebas` (acceso e historial) y `/historial-pruebas/prueba` (detalle), las dos solo `GET` porque no cambian datos. El menú de inicio estrena la sección del paciente con el enlace del CU07. En `AplicacionClienteWeb` usa las mismas citas, solicitudes, realizaciones, informes, fichas de pacientes y catálogo que el CU18, el CU20 y el CU23, así que una prueba que registra y firma el médico aparece enseguida en el historial del paciente.
- **Para el CU06 (notificación de informes):** puede enlazar a la prueba con `VistaHistorialPruebasHtml.enlacePrueba(idPaciente, idCita)`.
- **Versión:** `servidor` y `cliente-web` pasan a `1.23.0-SNAPSHOT`. Esta decisión se escribió como D-38 con la `1.22.0`, pero el CU34 se integró antes con esos números, así que pasa a la siguiente libre (D-39 y `1.23.0`).

### D-40 — Solicitud de cancelación de citas por el paciente (CU04)

- **Contexto:** el CU04 (issues #61, #83 y #84) pide que el paciente seleccione una de sus citas programadas, indique el motivo y solicite cancelarla; que el sistema registre la cancelación y actualice el estado de la cita; y que la cita cancelada quede fuera de su agenda y de las notificaciones futuras. Su ficha decide que *"la cancelación se gestionará como una solicitud con estado finalizado en la agenda del paciente"*.
- **La solicitud se resuelve en el momento:** el enunciado no pide que nadie apruebe la cancelación, así que la cita pasa a `CANCELADA` al solicitarla y la solicitud queda **finalizada** en la agenda del paciente, en la lista de citas canceladas. No se añade un estado "pendiente de aprobar". **Pendiente del equipo:** si se quiere un plazo mínimo de antelación (por ejemplo, no cancelar con menos de 24 horas), es una regla nueva que habría que añadir aquí y en el CU26.
- **Reutiliza lo que ya existe (D-15):**
  - el modelo compartido de citas (`Cita.cancelar()`). La cita no se borra (D-12);
  - el registro de cancelaciones del CU26 (`es.uclm.esi.iso2.servidor.cancelacion`, D-32), que ya estaba preparado para el origen `PACIENTE`: la cancelación guarda la cita, el paciente, la fecha de la cita, la fecha de la cancelación, el propio paciente como usuario, `OrigenCancelacion.PACIENTE` y el motivo;
  - el control de acceso del paciente del CU07 (`IControlAccesoPaciente`, D-39). Por eso la rama sale de la del CU07 y se integra después de ella.
- **Titularidad (CA1):** el paciente se identifica con su propio identificador (SSO simulado), así que solo ve y cancela sus citas. Una cita que no existe y una de otro paciente dan el mismo `SecurityException`, sin identificadores en el mensaje (como la D-39).
- **Reglas (orden de comprobación):**
  1. Paciente autorizado (`SecurityException`).
  2. Cita y motivo obligatorios; motivo de hasta 500 caracteres, como en el CU26 y el CU28 (`IllegalArgumentException`).
  3. La cita es del paciente (`SecurityException`).
  4. Se puede cancelar (`IllegalStateException`): no está ya cancelada ni realizada, y no ha empezado (fecha posterior a la del `Clock`).
- **Sin cancelaciones dobles con peticiones simultáneas:** comprobar el estado, cancelar y registrar la cancelación se hace como una unidad, bloqueando el repositorio de citas compartido como el CU20 y el CU21. Lo comprueba un test con 8 peticiones a la vez. Además, el registro de cancelaciones rechaza una segunda cancelación de la misma cita.
- **Hueco libre y agenda (CA2 y CA3):** como las comprobaciones de solapamiento solo cuentan las citas `PROGRAMADA` y `REPROGRAMADA`, el hueco del médico, del paciente y de la sala queda libre para el CU25 sin tocar su código. La agenda del CU04 solo muestra las citas activas y futuras, así que la cancelada sale de las pendientes. Esto resuelve para el CU04 el pendiente de la D-32 (que el paciente no vea como pendientes sus citas canceladas); el CU01 y el CU03 deberán hacer lo mismo.
- **Notificaciones futuras (CA3):** el CU04 no toca las notificaciones, porque el CU05 todavía no está en `develop`. Su rama (`feature/CU-05`) ya no programa ni envía recordatorios de citas `CANCELADA`, así que basta con cancelar la cita. Cuando se integre el CU05, hay que comprobar que ese filtro sigue y añadir un test que cancele por el CU04 y verifique que no llega ningún recordatorio.
- **Qué ve el paciente (D-05):** de sus citas pendientes, el tipo, la fecha, el médico o la sala y el estado. De las canceladas, la fecha de la cita, la de la cancelación, quién la canceló ("usted" o "el centro") y el motivo **solo si la canceló él**: el motivo que escribe el administrativo en el CU26 es una nota interna y no se envía al paciente.
- **Contrato** `es.uclm.esi.iso2.servidor.paciente.cancelaciones`: `ICancelacionCitasPacienteService` con `consultarAgenda(idPaciente)` y `solicitarCancelacion(idPaciente, DatosSolicitudCancelacion)`; DTO `DatosSolicitudCancelacion`, `ResultadoAgendaPaciente`, `ResultadoCitaPaciente` y `ResultadoSolicitudCancelacion`; implementación `CancelacionCitasPacienteServiceImpl`; y `FabricaCancelacionCitasPaciente` con datos de ejemplo de `PAC-3` (una consulta y una prueba que puede cancelar, una consulta de ayer que ya no y una cita cancelada por el administrativo) y una cita de `PAC-1` para probar la titularidad.
- **Auditoría (D-22):** decorador `CancelacionCitasPacienteServiceAuditado` con caso de uso `CU04`, igual que el del CU26: consultar la agenda deja un `CONSULTAR` por cada cita pendiente mostrada y cancelar deja un `MODIFICAR` sobre la `CITA`. Los accesos rechazados quedan como `DENEGADO` a nombre del dueño de la cita. Los errores de datos o de estado no se trazan.
- **Cliente web (D-17):** paquete `cliente.web.paciente.cancelaciones` (`CancelacionesPacienteControlador`, `CancelacionesPacienteHttp`, `VistaCancelacionesPacienteHtml`, `RespuestaCancelacionesPaciente`). Ruta `/cancelar-citas` (agenda con un formulario de motivo por cita) y `/cancelar-citas/solicitar` (**solo el POST cancela**; si falla, vuelve a la agenda con el error y con el motivo escrito). Enlace en la sección «Paciente» del menú.
- **Datos compartidos:** en `AplicacionClienteWeb` el CU04 usa las mismas citas que el resto y **el mismo registro de cancelaciones que el CU26**, que antes se creaba solo para el CU26. Así, el administrativo ve en el CU26 las cancelaciones que hace el paciente (con su motivo) y el paciente ve las que hace el administrativo.
- **Versión:** `servidor` y `cliente-web` pasan a `1.24.0-SNAPSHOT`, después de la `1.23.0` del CU07. Esta decisión se escribió como D-39 con la `1.23.0`, pero el CU34 se integró antes con la D-38 y la `1.22.0` y el CU07 pasó a la D-39 y la `1.23.0`, así que el CU04 pasa a la siguiente libre.

### D-41 — Consulta de citas programadas por el paciente (CU01)

- **Contexto:** el CU01 (issues #58, #78 y #77) pide que el paciente consulte desde su perfil *"el listado completo de sus citas programadas"*, con *"la fecha, hora, centro, tipo de prueba y estado de cada cita"*, que pueda *"identificar fácilmente las citas futuras y las ya realizadas"* y que la interfaz tenga *"filtros de fecha, tipo y estado"*.
- **Acceso:** reutiliza el control de acceso del paciente que creó el CU07 en el paquete compartido `paciente` (`IControlAccesoPaciente` y `ControlAccesoPacienteRegistrado`, D-39). El paciente se identifica con su propio identificador (SSO simulado), así que solo ve sus citas; cualquier otro usuario se rechaza con `SecurityException`.
- **Qué citas y cómo se separan (CA1, CA3):** todas las del paciente, en tres bloques: **próximas** (programadas o reprogramadas cuya hora no ha llegado, de la más cercana a la más lejana), **realizadas** (de la más reciente a la más antigua) y **otras** (canceladas o pasadas sin realizar, de la más reciente a la más antigua). "Ahora" es el `Clock` del servidor: una cita a la hora exacta todavía es próxima.
- **Datos de cada cita (CA2):** fecha y hora, tipo de prueba (el nombre del catálogo, a partir de la solicitud de la cita como en el CU07; *"Consulta médica"* en una consulta; *"Prueba diagnóstica"* si no se conoce), estado y lugar. Nada clínico (D-05).
- **Centro (suposición, pendiente del equipo):** el modelo no tiene centros; la cita solo guarda la sala o el equipo (pruebas) o el médico (consultas). Se muestra como **lugar** (*"Sala o equipo SALA-RX-1"*, *"Consulta del médico MED-1"*, o *"Por asignar"* si la prueba aún no tiene sala) y se supone un único centro. Si el equipo decide añadir centros, el cambio va en el modelo compartido `Cita` (CU25, D-12, D-15).
- **Filtros:** opcionales y en el servidor (`FiltroCitas`: desde, hasta, tipo y estado). Las fechas incluyen los días indicados; *desde* posterior a *hasta* es `IllegalArgumentException`. El cliente no valida: un filtro vacío o que no entiende se envía como null (sin ese filtro).
- **Contrato** `es.uclm.esi.iso2.servidor.paciente.citas`: `IConsultaCitasPacienteService.consultarCitas(idPaciente, FiltroCitas)` → `ResultadoCitasProgramadas` (próximas, realizadas, otras) con `ResultadoCita`. Implementación `ConsultaCitasPacienteServiceImpl` (solo lee) y `FabricaConsultaCitasPaciente` (PAC-3, el mismo paciente de ejemplo que el CU07).
- **Auditoría (D-22):** decorador `ConsultaCitasPacienteServiceAuditado`, como el del CU07: un `CONSULTAR` de la `CITA` por cada cita mostrada; sin permisos queda `DENEGADO`; un filtro no válido no es un acceso y no se traza.
- **Cliente web (D-17):** paquete `cliente.web.paciente.citas` (`CitasPacienteControlador`, `CitasPacienteHttp`, `VistaCitasPacienteHtml`, `RespuestaCitasPaciente`, `FiltrosCitas`). Ruta `/mis-citas`, solo `GET` (no cambia datos), con los filtros y las tres tablas. Enlace en la sección *Paciente* del menú. En `AplicacionClienteWeb` usa las mismas citas, solicitudes, fichas y catálogo que el resto, así que el paciente ve al momento las citas que programa el CU25, cancelan el CU04 y el CU26 y realiza el CU20.
- **`cliente-movil`:** sigue siendo un esqueleto; el CU01 se hace en el cliente web, como los demás CU del paciente (CU04, CU07).
- **Numeración:** `develop` está en la D-40 y la `1.24.0`; la rama abierta del CU05 usa la D-39 y la `1.23.0`, que ya están ocupadas, y tendrá que renumerarse. El CU01 reserva la **D-41** y la **`1.25.0`** (wiki, Decisiones).
- **Versión:** `servidor` y `cliente-web` pasan a `1.25.0-SNAPSHOT`.

## Límites de la línea base

Las decisiones anteriores son una propuesta inicial para revisión del equipo. No constituyen aprobación de requisitos clínicos ni sustituyen las decisiones humanas que se deben justificar en la memoria. Las funcionalidades existentes en el código deben evaluarse frente a los casos de uso y sus contratos antes de considerarse completas.
