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

En el CU11, cualquier otro identificador de usuario se rechaza por permisos. El campo "Médico" del formulario simula la identidad que daría el SSO.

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

## CU23 - Alta y modificación de fichas de paciente

La gestión administrativa de pacientes está en el paquete
`es.uclm.esi.iso2.cliente.web.administracion.pacientes` y sigue el patrón MVC + HTTP del CU16.
Abre <http://localhost:8080/pacientes> con el usuario administrativo simulado `ADM-1`.

El formulario requiere DNI/NIE, nombre, apellidos y fecha de nacimiento; teléfono y correo son
opcionales. La validación y la autorización se realizan en el servidor. Las fichas de ejemplo y
las creadas durante la ejecución se almacenan en memoria, compartidas con el registro usado por
el CU11.
