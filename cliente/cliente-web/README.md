# cliente-web

Cliente web del Sistema Integral de Gestión de Radiodiagnóstico (SESCAM).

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

## CU35 - Auditoría de accesos a datos clínicos

MVC en el paquete `es.uclm.esi.iso2.cliente.web.administrador.auditoria` (actor administrador, funcionalidad auditoría), con la estructura de la sección 7 de `GUIA_DESARROLLO_CU.md`:

- **Vista:** `VistaAuditoriaHtml` genera el formulario de búsqueda y la tabla de accesos. Es solo de lectura: no hay botones para cambiar ni borrar trazas.
- **Controlador:** `AuditoriaControlador` llama al contrato del servidor (`IAuditoriaAccesosService`).
- **HTTP:** `AuditoriaHttp` atiende la ruta `/auditoria` (solo GET).

Los servicios del CU11, el CU14, el CU20 y el CU25 se registran envueltos en sus decoradores de auditoría (D-22), así que todo lo que se haga en esas pantallas aparece aquí.

Con `AplicacionClienteWeb` en marcha, abrir <http://localhost:8080/auditoria?idAdministrador=ADMIN-1&idPaciente=PAC-1> (también desde el menú del administrador). Datos de ejemplo (ficticios): el paciente `PAC-1` tiene cuatro accesos, uno de ellos denegado (`MED-2` intentando ver una solicitud), y `PAC-2` uno. Para ver un acceso nuevo, crear una solicitud en `/solicitudes` (por ejemplo, `MED-1` para `PAC-1`) o intentarlo con un médico que no tiene al paciente a cargo (`MED-1` para `PAC-2`) y volver a consultar. También quedan trazados los accesos del médico al registrar la realización de una prueba (`/realizacion`, por ejemplo la `CITA-EJ-5` de `PAC-3`). Cualquier usuario que no sea `ADMIN-1` se rechaza por permisos.
