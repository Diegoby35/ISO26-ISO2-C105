# cliente-web

Cliente web del Sistema Integral de Gestión de Radiodiagnóstico (SESCAM).

## CU01 - Consulta de citas programadas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.citas` (actor paciente, funcionalidad citas), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaCitasPacienteHtml` genera el acceso, los filtros (desde, hasta, tipo y estado) y las tres tablas: próximas, realizadas y otras (canceladas o pasadas sin realizar), con fecha, hora, lugar, tipo de prueba y estado.
- **Controlador:** `CitasPacienteControlador` llama al contrato del servidor (`IConsultaCitasPacienteService`).
- **HTTP:** `CitasPacienteHttp` atiende `/mis-citas`, solo por GET (no cambia datos).

El paciente se identifica con su propio identificador (D-39) y solo ve sus citas; el lugar es la sala o el médico, porque el sistema no tiene centros (D-41). Usa las mismas citas que el CU25, el CU04, el CU26 y el CU20, y cada cita mostrada queda en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/mis-citas?idPaciente=PAC-3> (también desde el menú del paciente). Para probarlo: filtrar por tipo, estado o fechas; poner *desde* después de *hasta* (no válido); cancelar una cita en `/cancelar-citas?idPaciente=PAC-3` (CU04) y ver que pasa a *Otras*. Un usuario que no sea paciente (por ejemplo `MED-1`) se rechaza por permisos.

## CU02 - Confirmación de citas programadas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.confirmaciones` (actor paciente, funcionalidad confirmaciones), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaConfirmacionCitasHtml` genera el acceso y la agenda: las citas pendientes con fecha, hora, lugar, tipo y estado («Pendiente de confirmar» o «Confirmada el …»), una casilla en cada cita sin confirmar y el botón «Confirmar las citas marcadas».
- **Controlador:** `ConfirmacionCitasControlador` llama al contrato del servidor (`IConfirmacionCitasService`).
- **HTTP:** `ConfirmacionCitasHttp` atiende `GET /confirmar-citas` y `POST /confirmar-citas/confirmar` (un GET a esta última no confirma).

La confirmación no cambia el estado de la cita: se guarda en un registro propio que comparte con el CU01, así que en *Mis citas* la cita sale como «Programada · Confirmada» (D-45). Si después se reprograma, hay que confirmarla otra vez. Si una de las citas marcadas no se puede confirmar, no se confirma ninguna. Cada cita mostrada y cada confirmación quedan en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/confirmar-citas?idPaciente=PAC-3> (también desde el menú del paciente o desde *Mis citas*). Para probarlo: marcar una o las dos citas pendientes y confirmar; pulsar sin marcar ninguna (error de selección); abrir `/mis-citas?idPaciente=PAC-3` y ver la cita confirmada. Un usuario que no sea paciente (por ejemplo `MED-1`) se rechaza por permisos.

## CU03 - Solicitud de cambio de citas programadas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.cambios` (actor paciente, funcionalidad cambios), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaCambiosCitasHtml` genera el acceso, la tabla de citas pendientes con el enlace «Pedir cambio», el formulario de la cita elegida (motivo y hasta tres opciones de día y franja) y la tabla de solicitudes con su estado.
- **Controlador:** `CambiosCitasControlador` convierte el formulario (`FormularioCambio`) en los datos del contrato del servidor (`ISolicitudCambioCitasService`).
- **HTTP:** `CambiosCitasHttp` atiende `GET /cambiar-citas` (con `idCita`, el formulario) y `POST /cambiar-citas/solicitar` (un GET a esta última no registra nada).

Pedir un cambio no cambia la cita: la petición queda pendiente para que la revise Admisión, y solo puede haber una pendiente por cita (D-48). Es distinto de cancelarla (CU04). Cada cita mostrada y cada petición quedan en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/cambiar-citas?idPaciente=PAC-3> (también desde el menú del paciente). Para probarlo: pulsar «Pedir cambio» en una cita, escribir el motivo y una o varias opciones y enviar; enviar sin opciones o con un día de hoy (error de datos); ver que la cita sigue igual en `/mis-citas?idPaciente=PAC-3` (CU01). Un usuario que no sea paciente (por ejemplo `MED-1`) se rechaza por permisos.

## CU09 - Responder encuesta de satisfacción

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.encuestas` (actor paciente, funcionalidad encuestas), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaEncuestasHtml` genera el acceso, un formulario por cada prueba realizada sin valorar (puntuación de 1 a 5 y comentario opcional) y la tabla de las pruebas ya valoradas con su respuesta.
- **Controlador:** `EncuestasControlador` llama al contrato del servidor (`IEncuestaSatisfaccionService`).
- **HTTP:** `EncuestasHttp` atiende `GET /encuestas` y `POST /encuestas/responder` (un GET a esta última no registra nada).

Solo se valoran las pruebas diagnósticas realizadas (las mismas que el historial del CU07), no las consultas, y cada prueba una sola vez (D-57). Cada prueba mostrada y cada respuesta quedan en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/encuestas?idPaciente=PAC-3> (también desde el menú del paciente). Para probarlo: puntuar una prueba con o sin comentario; enviar sin puntuación (error de datos); volver a valorar una prueba ya valorada (no se admite). Un usuario que no sea paciente (por ejemplo `MED-1`) se rechaza por permisos.

## CU10 - Pruebas de seguimiento y revisiones periódicas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.seguimiento` (D-44):

- **Vista:** `VistaPlanSeguimientoHtml` muestra cada prueba de seguimiento del paciente con su objetivo, la explicación del médico, la frecuencia, las indicaciones de preparación y la tabla de próximas revisiones con su fecha estimada.
- **Controlador:** `PlanSeguimientoControlador` llama al contrato del servidor (`IPlanSeguimientoService`).
- **HTTP:** `PlanSeguimientoHttp` atiende `/plan-seguimiento`, solo por GET: la consulta no modifica la prescripción.

Es un apartado del historial clínico: la página del CU07 enlaza con él y él con el historial. Usa las mismas prescripciones que el CU12 y el CU13, y cada seguimiento mostrado queda en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/plan-seguimiento?idPaciente=PAC-3> (también desde el menú del paciente). Para probarlo: ver la revisión oncológica (revisiones 2 a 4, la 2 hoy), el cribado sin fin (próximas 4) y el seguimiento finalizado; prescribir un seguimiento nuevo a PAC-3 en `/seguimiento` (CU12, con `MED-1`) y ver que aparece. Un usuario que no sea paciente (por ejemplo `MED-1`) se rechaza por permisos.

## CU11 - Solicitud de pruebas diagnósticas

Está organizado como MVC en el paquete `es.uclm.esi.iso2.cliente.web.medico.solicitudes` (actor médico, funcionalidad solicitudes: los paquetes no se nombran por caso de uso). El arranque, `AplicacionClienteWeb`, está en `es.uclm.esi.iso2.cliente.web`:

- **Vista:** `VistaSolicitudPruebaHtml` genera el formulario y la confirmación.
- **Controlador:** `SolicitudPruebaControlador` llama al contrato del servidor (`ISolicitudPruebasService`).
- **Modelo:** el servidor. La comunicación está simulada (D-13): este módulo depende del módulo `servidor` y llama a sus interfaces.

La validación y los permisos los hace siempre el servidor. El cliente solo recoge los datos y muestra el resultado o el error.

### Ejecutarlo

```bash
mvn -pl cliente/cliente-web -am install
mvn -pl cliente/cliente-web exec:java -Dexec.mainClass=es.uclm.esi.iso2.cliente.web.AplicacionClienteWeb
```

También se puede ejecutar `AplicacionClienteWeb` desde el IDE. Después hay que abrir <http://localhost:8080/solicitudes>.

Datos de ejemplo (ficticios):

| Médico | Pacientes a su cargo |
|---|---|
| `MED-1` | `PAC-1`, `PAC-3` |
| `MED-2` | `PAC-2`, `PAC-3` |

Cualquier otro identificador de usuario (por ejemplo `ADM-1`) se rechaza por permisos. El campo "Médico" del formulario simula la identidad que daría el SSO.

## CU15 - Consulta de solicitudes de pruebas

La pantalla del médico vive junto al CU11 y al CU14 en `es.uclm.esi.iso2.cliente.web.medico.solicitudes`:

- **Vista:** `VistaConsultaSolicitudesHtml` muestra filtros por paciente, rango de fechas y estado, y las solicitudes consultadas.
- **Controlador y HTTP:** `ConsultaSolicitudesControlador` y `ConsultaSolicitudesHttp` atienden `/consulta-solicitudes` mediante GET; la consulta es de solo lectura.
- **Modelo:** el servidor usa `ISolicitudRepository.buscarPorMedico` y el modelo compartido de D-10. El servicio valida los permisos y la lectura queda auditada como CONSULTAR (D-22).

Las solicitudes creadas en `/solicitudes` (CU11) aparecen en esta consulta. Para probarla, abrir <http://localhost:8080/consulta-solicitudes?idMedico=MED-1>; las trazas se pueden revisar en `/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1`.

## CU16 - Gestión de agendas de realización disponibles

MVC en el paquete `es.uclm.esi.iso2.cliente.web.medico.agendas` (actor médico, funcionalidad agendas):

- **Vista:** `VistaAgendasHtml` genera el formulario para abrir una agenda y su detalle con los huecos.
- **Controlador:** `AgendasControlador` llama al contrato del servidor (`IGestionAgendasService`).
- **HTTP:** `AgendasHttp` atiende la ruta `/agendas`, que `AplicacionClienteWeb` registra al arrancar.

El médico responsable de una agenda ve un botón para bloquear cada hueco libre (con un motivo) y otro para desbloquear los bloqueados. Los demás médicos solo pueden consultarla. Los huecos con cita aparecen como ocupados. El listado de agendas con filtros es del CU17 (D-16), que enlazará con esta página.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/agendas>. Datos de ejemplo (ficticios):

| Agenda | Sala / equipo | Responsable | Día |
|---|---|---|---|
| `AG-RX-1` | `SALA-RX-1` (radiografía, hueco de las 9:30 ocupado) | `MED-1` | mañana |
| `AG-TAC-1` | `TAC-1` | `MED-1` | pasado mañana |
| `AG-RM-1` | `RM-1` (resonancia) | `MED-2` | mañana |

## CU18 - Creación de informes de las pruebas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.medico.informes` (actor médico, funcionalidad informes), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaInformesHtml` genera el formulario para abrir una prueba, el formulario del informe con sus versiones firmadas y la confirmación de la firma.
- **Controlador:** `InformesControlador` llama al contrato del servidor (`ICreacionInformesService`).
- **HTTP:** `InformesHttp` atiende la ruta `/informes` (`/guardar`, `/firmar`, `/nueva-version`).

El médico escribe los hallazgos, la conclusión y las recomendaciones. Con "Guardar borrador" lo guarda aunque esté incompleto. Con "Guardar y firmar…" lo guarda y pide confirmación, porque un informe firmado queda cerrado (D-23). Para corregir un informe firmado se pulsa "Crear nueva versión", y el firmado se conserva.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/informes> (también desde el menú del médico). Datos de ejemplo (ficticios):

| Cita | Prueba | Médico que puede informarla | Informe |
|---|---|---|---|
| `CITA-EJ-6` | Ecografía abdominal de `PAC-1`, realizada hace dos días | `MED-1` | Ninguno |
| `CITA-EJ-7` | Mamografía de `PAC-2`, realizada hace dos días | `MED-2` | Firmado (versión 1) |

Las pruebas que se registran en el CU20 (`/realizacion`) se pueden informar después aquí. Por ejemplo, `CITA-EJ-4` con `MED-1`.

## CU19 - Consulta de informes e imágenes

MVC en el paquete `es.uclm.esi.iso2.cliente.web.medico.consultainformes` (actor médico, funcionalidad consulta de informes), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaConsultaInformesHtml` genera los filtros y la tabla de informes, el informe abierto y el visor del estudio de imagen.
- **Controlador:** `ConsultaInformesControlador` llama al contrato del servidor (`IConsultaInformesService`).
- **HTTP:** `ConsultaInformesHttp` atiende la ruta `/consulta-informes` (`/informe`, `/imagenes`), todo por GET y de solo lectura.

El médico solo ve los informes de sus pacientes y, de cada prueba, la última versión firmada (D-23). Puede filtrar por paciente, por un rango de fechas desde–hasta y por tipo de prueba. Los pacientes dados de baja en el CU24 salen marcados "de baja" (D-37). Desde el informe, "Ver las imágenes de la prueba" muestra el estudio y sus series. Las imágenes vienen de un RIS/PACS simulado hasta que se integre el CU36 (D-42).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/consulta-informes?idMedico=MED-1> (también desde el menú del médico). Datos de ejemplo (ficticios):

| Cita | Prueba | Médicos que la ven | Imágenes |
|---|---|---|---|
| `CITA-CU19-1` | Radiografía de tórax de `PAC-1`, hace cinco días | `MED-1` | Estudio con 2 series |
| `CITA-CU19-2` | TAC abdominal de `PAC-3`, hace 40 días, corregido (2 versiones firmadas) | `MED-1` y `MED-2` | Ninguna (aviso) |
| `CITA-EJ-7` | Mamografía de `PAC-2` firmada en el CU18 | `MED-2` | Estudio con 2 series |

Los informes que se firman en el CU18 (`/informes`) se pueden consultar aquí al momento. Si `MED-1` intenta abrir `CITA-EJ-7`, se rechaza por permisos y queda en la auditoría del CU35.

## CU23 - Dar de alta y modificar datos de los pacientes

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administracion.pacientes` (actor administrativo, funcionalidad pacientes), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaPacientesHtml` genera el acceso, el listado con su buscador, el formulario de alta y la ficha de un paciente para modificarla.
- **Controlador:** `PacientesControlador` llama al contrato del servidor (`IGestionPacientesService`).
- **HTTP:** `PacientesHttp` atiende la ruta `/pacientes` (`/alta` y `/ficha`, que solo guardan por POST).

Las fichas son también el registro de pacientes del CU11 y del CU18, y cada acceso queda en la auditoría del CU35 (D-21).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/pacientes?idAdministrativo=ADMVO-1> (también desde el menú del administrativo). Datos de ejemplo (ficticios):

| Paciente | DNI/NIE | Nombre | Médico a cargo |
|---|---|---|---|
| `PAC-1` | `00000000T` | Ana Ejemplo Uno | `MED-1` |
| `PAC-2` | `00000001R` | Luis Ejemplo Dos | `MED-2` |
| `PAC-3` | `X0000000T` | Sofía Ejemplo Tres | `MED-1` y `MED-2` |

Para probarlo: dar de alta a alguien con el DNI `12345678Z`; repetirlo (conflicto) o cambiarle la letra (no válido). Los accesos se ven en <http://localhost:8080/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1>. Cualquier usuario que no sea `ADMVO-1` se rechaza por permisos.

## CU24 - Baja de un paciente

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administracion.bajas`, con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaBajasHtml` genera el acceso, el buscador de pacientes activos, la confirmación con el motivo y el resultado.
- **Controlador:** `BajasControlador` llama al contrato del servidor (`IBajaPacientesService`).
- **HTTP:** `BajasHttp` atiende `/bajas` y `/bajas/confirmar` (un GET solo muestra la confirmación; la baja se hace por POST).

La baja es lógica (D-37): la ficha se conserva, pero el paciente deja de salir entre los activos, también en el listado del CU23, porque los dos usan las mismas fichas. Cada consulta y cada baja quedan en la auditoría del CU35.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/bajas?idAdministrativo=ADMVO-1> (también desde el menú del administrativo), con los mismos pacientes de ejemplo que el CU23. Para probarlo: dar de baja a `PAC-2` con un motivo y comprobar que ya no sale en `/pacientes`; intentarlo sin motivo o con más de 500 caracteres (no válido) o dar de baja dos veces al mismo (conflicto); volver a dar de alta su DNI `00000001R` en el CU23 (conflicto). Cualquier usuario que no sea `ADMVO-1` se rechaza por permisos.

## CU32 - Configurar parámetros del sistema

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administrador.configuracion` (actor administrador, funcionalidad configuración), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaConfiguracionHtml` genera el acceso, la tabla del catálogo de tipos de prueba con su formulario de alta o modificación, y el horario de citación con su formulario.
- **Controlador:** `ConfiguracionControlador` llama al contrato del servidor (`IConfiguracionSistemaService`).
- **HTTP:** `ConfiguracionHttp` atiende la ruta `/configuracion` (`/tipo-prueba` y `/horario`, solo por POST).

El catálogo y el horario se crean una sola vez en `AplicacionClienteWeb` y se pasan a los demás casos de uso, así que lo que guarda el administrador se aplica al momento (D-25): un tipo de prueba nuevo ya se puede solicitar en `/solicitudes` (CU11), y el horario se comprueba al programar o reprogramar en `/citas` (CU25).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/configuracion?idAdministrador=ADMIN-1> (también desde el menú del administrador). Datos de ejemplo (ficticios): los cinco tipos de prueba del catálogo y el horario de lunes a viernes, de 8:00 a 20:00. Para probarlo: dar de alta `ECO-PELV` y solicitarlo con `MED-1` para `PAC-1`, o dejar solo el sábado y programar una cita un martes. Cualquier usuario que no sea `ADMIN-1` se rechaza por permisos.

## CU35 - Auditoría de accesos a datos clínicos

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administrador.auditoria` (actor administrador, funcionalidad auditoría), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaAuditoriaHtml` genera el formulario de búsqueda y la tabla de accesos. Es solo de lectura: no hay botones para cambiar ni borrar trazas.
- **Controlador:** `AuditoriaControlador` llama al contrato del servidor (`IAuditoriaAccesosService`).
- **HTTP:** `AuditoriaHttp` atiende la ruta `/auditoria` (solo GET).

Los servicios del CU11, el CU14, el CU15, el CU18, el CU19, el CU20 y el CU25 se registran envueltos en sus decoradores de auditoría (D-22), así que todo lo que se haga en esas pantallas aparece aquí.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1> (también desde el menú del administrador). Datos de ejemplo (ficticios): el paciente `PAC-1` tiene cuatro accesos, uno de ellos denegado (`MED-2` intentando ver una solicitud), y `PAC-2` uno. Para ver un acceso nuevo, crear una solicitud en `/solicitudes` (por ejemplo, `MED-1` para `PAC-1`) o intentarlo con un médico que no tiene al paciente a cargo (`MED-1` para `PAC-2`) y volver a consultar. También quedan trazados los accesos del médico al registrar la realización de una prueba (`/realizacion`, por ejemplo la `CITA-EJ-5` de `PAC-3`). Cualquier usuario que no sea `ADMIN-1` se rechaza por permisos.

## CU13 - Citas de seguimiento pendientes de asignar

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administracion.seguimiento` (actor administrativo), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaSeguimientoCitasHtml` genera el acceso y la tabla de necesidades de cita pendientes.
- **Controlador:** `SeguimientoCitasControlador` llama al contrato del servidor (`IGeneracionCitasSeguimientoService`).
- **HTTP:** `SeguimientoCitasHttp` atiende la ruta `/citas-seguimiento` (GET) y `/citas-seguimiento/generar` (solo POST).

La generación la hace el servidor solo, con un temporizador (cada hora); el botón "Generar ahora" lanza la misma generación para probar sin esperar (D-34). Las prescripciones son las que crea el CU12 en `/seguimiento`.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/citas-seguimiento?idAdministrativo=ADMVO-1> (también desde el menú del administrativo) y pulsar "Generar ahora": la prescripción de ejemplo `PSG-EJ-VENCIDA` de `PAC-3` genera tres necesidades y `PSG-EJ-FINALIZADA` ninguna; volver a pulsar no duplica nada. Cualquier usuario que no sea el administrativo de ejemplo se rechaza por permisos.

## CU26 - Cancelación de una cita

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administracion.cancelaciones` (actor administrativo, funcionalidad cancelaciones), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaCancelacionesHtml` genera el acceso (administrativo y paciente), la tabla de citas que se pueden cancelar, con un formulario de motivo por cita, y el historial de cancelaciones del paciente.
- **Controlador:** `CancelacionesControlador` llama al contrato del servidor (`ICancelacionCitasService`).
- **HTTP:** `CancelacionesHttp` atiende la ruta `/cancelaciones` y `/cancelaciones/cancelar` (solo POST).

La cita no se borra: queda `CANCELADA` con su motivo y su hueco se libera (D-32). Como usa las mismas citas que el CU25, después de cancelar se puede programar otra cita en ese hueco en `/citas`. Cada consulta y cancelación queda en la auditoría (`/auditoria`, CU35).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/cancelaciones?idAdministrativo=ADMVO-1&idPaciente=PAC-2> (también desde el menú del administrativo). Datos de ejemplo (ficticios): `PAC-2` tiene dos citas futuras que se pueden cancelar (`CITA-CU26-1`, consulta con `MED-2`, y `CITA-CU26-2`, prueba en `SALA-RX-1`) y una realizada que no aparece (`CITA-CU26-3`). Para probarlo: cancelar `CITA-CU26-1` con un motivo, intentarlo sin motivo (no válido) o con `MED-1` como usuario (sin permisos).

## CU05 - Recepción de notificaciones y recordatorios de citas

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.notificaciones` (D-43):

- **Vista:** `VistaNotificacionesHtml` muestra el buzón de recordatorios del paciente, con un botón *Marcar como leído* en cada recordatorio nuevo, y, si se elige una cita, sus instrucciones de preparación.
- **Controlador:** `NotificacionesControlador` llama al contrato del servidor (`INotificacionRecordatoriosService`).
- **HTTP:** `NotificacionesHttp` atiende `/notificaciones-citas` (buzón, solo lee) y `/notificaciones-citas/leida` (solo POST, marca un recordatorio como leído).

Programar y remitir los recordatorios lo hace el sistema, no el paciente: el `TemporizadorRecordatoriosCitas` los procesa cada hora con 24 horas de antelación y se para con `detener()`, junto con el del CU13. El envío por app, correo o SMS va detrás de `IEnvioNotificaciones` (D-04); hoy es el simulado (`EnvioNotificacionesSimulado`). `AplicacionClienteWeb` monta el servicio con las mismas citas, fichas, solicitudes y catálogo que el resto de casos de uso, envuelto en `NotificacionRecordatoriosServiceAuditado` (los accesos se ven en `/auditoria`, CU35). Si el paciente cancela una cita (CU04), no recibe recordatorios de ella.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/notificaciones-citas?paciente=PAC-3> (también desde la sección *Paciente* del menú, con el mismo paciente que el CU01, el CU04 y el CU07). Solo el propio paciente ve sus recordatorios; una cita que no existe y una de otro paciente dan el mismo error.

## CU06 - Notificación de disponibilidad de informes

MVC en el paquete `es.uclm.esi.iso2.cliente.web.paciente.informes` (D-49):

- **Vista:** `VistaAvisosInformesHtml` muestra los avisos del paciente, el más reciente primero, con la prueba, si el informe es nuevo o se ha actualizado, el canal y el estado. Cada aviso tiene el enlace *Ver informe*, que abre el detalle de la prueba del CU07, y los nuevos tienen el botón *Marcar como leído*.
- **Controlador:** `AvisosInformesControlador` llama al contrato del servidor (`IAvisosInformesService`).
- **HTTP:** `AvisosInformesHttp` atiende `/avisos-informes` (avisos, solo lee) y `/avisos-informes/leido` (solo POST, marca un aviso como leído).

Avisar lo hace el sistema, no el paciente: el `TemporizadorAvisosInformes` revisa cada minuto los informes firmados en el CU18 y avisa de la versión vigente de cada prueba que todavía no tiene aviso (la primera pasada se hace al arrancar, para los informes ya firmados de los datos de ejemplo). Los borradores no avisan, y una corrección firmada llega como *Informe actualizado*. El envío va detrás de `IEnvioAvisosInforme` (D-04); hoy es el simulado (`EnvioAvisosInformeSimulado`) y el texto que se envía no lleva datos clínicos. `AplicacionClienteWeb` monta el servicio con los mismos informes, solicitudes, catálogo y fichas que el CU18 y el CU07, envuelto en `AvisosInformesServiceAuditado` (los accesos se ven en `/auditoria`, CU35). Abrir el informe no marca el aviso como leído, porque es un GET.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/avisos-informes?idPaciente=PAC-3> (también desde la sección *Paciente* del menú): `PAC-3` tiene el aviso de su radiografía de tórax (informe corregido, versión 2) y no el de la ecografía, cuyo informe sigue en borrador. Para ver llegar un aviso nuevo: firmar como `MED-1` el informe de `CITA-EJ-6` en `/informes` y, como mucho un minuto después, abrir los avisos de `PAC-1`. Solo el propio paciente ve sus avisos; un aviso que no existe y uno de otro paciente dan el mismo error.

## CU36 - Gestionar la integración con sistemas hospitalarios

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administrador.integraciones` (actor administrador, funcionalidad integraciones), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaIntegracionesHtml` genera el acceso, la tabla con el estado de cada sistema del hospital (SSO, HCE, Admisión y RIS/PACS), las alertas de fallo y el formulario para configurar una conexión. Si algún sistema no responde, muestra un aviso destacado (CA3).
- **Controlador:** `IntegracionesControlador` llama al contrato del servidor (`IIntegracionesService`).
- **HTTP:** `IntegracionesHttp` atiende la ruta `/integraciones` (solo lee) y, solo por POST, `/integraciones/conexion` (guardar) y `/integraciones/comprobar` (comprobar las conexiones activas).

Los sistemas del hospital son simulados (D-04). Los cambios de configuración y los fallos de conexión quedan en el mismo registro de eventos que consulta el CU34 (`/actividad`, tipo *Fallo de integración*). El CU19 pide las imágenes a través del adaptador del RIS/PACS del CU36 (`RisPacsIntegrado`, mismo contrato `IRisPacs`, D-42, D-50): si se desactiva la conexión con el RIS/PACS, el informe se sigue viendo con el aviso de que las imágenes no están disponibles.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/integraciones?idAdministrador=ADMIN-1> (también desde el menú del administrador). Datos de ejemplo (ficticios): los cuatro sistemas configurados y activos, con Admisión sin responder. Para probarlo: pulsar *Comprobar las conexiones activas* y ver el aviso y la alerta de Admisión (y el fallo en `/actividad?idAdministrador=ADMIN-1&tipo=FALLO_INTEGRACION`), o elegir un estándar que no es del sistema (DICOM para la HCE) y ver el error. Cualquier usuario que no sea `ADMIN-1` se rechaza por permisos.

## CU22 - Estadísticas de solicitudes del médico

MVC en el paquete `es.uclm.esi.iso2.cliente.web.medico.estadisticas` (D-51):

- **Vista:** `VistaEstadisticasSolicitudesHtml` genera el formulario de filtros (médico, periodo, tipo de prueba y prioridad) y, si llega el periodo, las estadísticas: el resumen de solicitudes por estado, los tiempos de espera por prioridad, el uso de recursos por tipo de prueba y modalidad y la adherencia al seguimiento.
- **Controlador:** `EstadisticasSolicitudesControlador` llama al contrato del servidor (`IEstadisticasSolicitudesService`).
- **HTTP:** `EstadisticasSolicitudesHttp` atiende `/estadisticas-solicitudes` (estadísticas) y `/estadisticas-solicitudes/exportar` (las mismas estadísticas en CSV, con `ExportadorCsvEstadisticasSolicitudes`). Las dos rutas son solo GET, porque el CU22 consulta y exporta pero no cambia datos.

El médico solo ve las solicitudes que pidió él. El periodo es obligatorio (como mucho un año) y se aplica a la fecha de la solicitud; el tipo de prueba y la prioridad son opcionales, y vacíos significan "todos". `AplicacionClienteWeb` monta el servicio sobre las mismas solicitudes, citas, realizaciones, prescripciones y catálogo que el resto de casos de uso, sin datos propios, así que una solicitud nueva del CU11 cuenta al momento. El resultado solo lleva datos agregados, sin pacientes ni contenido clínico, así que no se audita en el CU35, igual que el CU31. El CSV usa el mismo formato que el del CU31: punto y coma, coma decimal y marca UTF-8.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/estadisticas-solicitudes?idMedico=MED-1> (también desde la sección *Médico* del menú) y elegir un periodo. Para ver que se actualiza en el momento: crear una solicitud como `MED-1` en `/solicitudes` (CU11), volver a consultar el día de hoy y ver que suma una más; el enlace de exportar descarga el CSV con los mismos filtros. Un usuario que no es médico se rechaza por permisos.

## CU08 - Comunicar incidencias

MVC en dos paquetes, uno por actor (D-53):

- **Paciente**, paquete `es.uclm.esi.iso2.cliente.web.paciente.incidencias`:
  - **Vista:** `VistaIncidenciasPacienteHtml` muestra el formulario para comunicar una incidencia (desplegable con sus citas, desplegable con el tipo y la descripción), sus incidencias, la más reciente primero, con su estado y la respuesta de Admisión, y sus citas, cada una con el enlace *Comunicar una incidencia* que la deja elegida en el formulario.
  - **Controlador:** `IncidenciasPacienteControlador` llama al contrato del servidor (`IComunicacionIncidenciasService`).
  - **HTTP:** `IncidenciasPacienteHttp` atiende `/incidencias-paciente` (solo lee) y `/incidencias-paciente/comunicar` (solo POST). Si la incidencia se comunica, redirige (303) a la página del paciente con el aviso; si hay un error, vuelve al formulario con lo escrito.
- **Admisión**, paquete `es.uclm.esi.iso2.cliente.web.administracion.incidencias`:
  - **Vista:** `VistaIncidenciasAdmisionHtml` muestra las incidencias abiertas, de la más antigua a la más reciente y cada una con su formulario para cerrarla con una respuesta, y las cerradas, con la respuesta y quién las cerró.
  - **Controlador:** `IncidenciasAdmisionControlador` llama al contrato del servidor (`IGestionIncidenciasPacienteService`).
  - **HTTP:** `IncidenciasAdmisionHttp` atiende `/incidencias-admision` (solo lee) y `/incidencias-admision/cerrar` (solo POST, redirige con 303 a la bandeja).

Al comunicar una incidencia se avisa a Admisión detrás de `IAvisoAdmision` (D-04); hoy es el simulado (`AvisoAdmisionSimulado`) y el aviso no lleva la descripción ni datos del paciente. Si el aviso falla, la incidencia no se guarda y el paciente puede reintentar; si el aviso sale bien y lo que falla es guardarla, Admisión queda avisada de una incidencia que no existe (límite conocido de la D-53, muy improbable con el registro en memoria). Cada formulario lleva un identificador de envío que solo se acepta una vez, así que un doble clic no duplica la incidencia. `AplicacionClienteWeb` monta los dos servicios con el mismo registro de incidencias y las mismas citas y fichas que los demás casos de uso, envueltos en `ComunicacionIncidenciasServiceAuditado` y `GestionIncidenciasPacienteServiceAuditado` (los accesos se ven en `/auditoria`, CU35).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/incidencias-paciente?idPaciente=PAC-3> (también desde la sección *Paciente* del menú): `PAC-3` tiene una incidencia abierta y otra ya cerrada con la respuesta de Admisión. Para probarlo: elegir una cita y un tipo, describir lo que pasó y enviarla; después abrir <http://localhost:8080/incidencias-admision?idAdministrativo=ADMVO-1> (sección *Administrativo* del menú), escribir una respuesta y cerrarla, y volver a la página del paciente para ver la respuesta. Una cita de otro paciente y una que no existe dan el mismo error; una incidencia cerrada no se puede volver a cerrar, y un usuario que no sea de Admisión (por ejemplo `PAC-3`) se rechaza por permisos.

## CU38 - Reportes de uso del sistema

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administrador.reportes` (D-55):

- **Vista:** `VistaReportesUsoHtml` genera el formulario (periodo *Último mes*, *Último trimestre* o *Personalizado* con fechas, y tipo de usuario) y, si llega el periodo, el reporte: el resumen, el uso por tipo de usuario, por caso de uso y por día, y los enlaces para descargarlo en CSV o PDF.
- **Controlador:** `ReportesUsoControlador` calcula las fechas de los periodos rápidos (el mes natural anterior y los tres meses naturales anteriores) y llama al contrato del servidor (`IReportesUsoService`).
- **HTTP:** `ReportesUsoHttp` atiende `/reportes-uso` (reporte en pantalla) y `/reportes-uso/descargar` (el mismo reporte como fichero CSV o PDF, que genera el servidor). Las dos rutas son solo GET, porque el CU38 consulta y descarga pero no cambia datos.

Es un reporte histórico, separado de la auditoría en tiempo real (CU34): el periodo termina como muy tarde ayer y puede ser de hasta 366 días. `AplicacionClienteWeb` monta el servicio sobre el mismo registro de eventos que el CU34 y el CU36 y el mismo registro de accesos clínicos que el CU35, sin datos propios. El reporte solo lleva datos agregados, sin identificadores de usuarios ni de pacientes, y cada generación o descarga queda en el registro de actividad del CU34 (tipo *Generación de reporte de uso*).

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/reportes-uso?idAdministrador=ADMIN-1> (también desde la sección *Administrador* del menú), elegir *Personalizado* con un periodo que acabe ayer y pulsar *Ver reporte*: salen los inicios de sesión y las consultas de ejemplo del CU34 y el CU35 de los días anteriores. Los enlaces de descarga bajan el CSV y el PDF con los mismos filtros, y la descarga se ve después en `/actividad`. Un periodo que llega a hoy se rechaza, y un usuario que no es administrador (por ejemplo `MED-1`) también, por permisos.
