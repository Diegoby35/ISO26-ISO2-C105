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
