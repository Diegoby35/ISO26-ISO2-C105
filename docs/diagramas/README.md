# Diagramas de análisis y diseño

Proyecto de Visual Paradigm 18.1 con los diagramas de análisis y diseño de 10 casos de uso ya implementados: [`SESCAM-analisis-diseno.vpp`](SESCAM-analisis-diseno.vpp). Cada CU tiene su paquete con 5 diagramas:

1. **Clases de análisis**: clases *boundary*, *control* y *entity*.
2. **Secuencia de análisis**: el escenario principal entre esas clases.
3. **Clases de diseño**: las clases reales del código (cliente web y servidor), con sus atributos, sus métodos públicos y sus relaciones.
4. **Secuencia de diseño**: la operación principal del CU, desde la petición HTTP hasta los repositorios.
5. **Boceto de pantalla**: la página del cliente web.

Los diagramas de diseño se han sacado del código de `develop` del 10/12/2026. La carpeta [`img/`](img) tiene la exportación en JPG (fondo blanco) de cada diagrama (`CUxx-n-tipo.jpg`).

**Auditoría de accesos clínicos (CU35, D-22).** En los CU cuyo servicio se registra envuelto en un decorador `*ServiceAuditado` (CU04, CU05, CU18, CU19, CU25 y CU29), las secuencias de diseño dibujan ese decorador entre el controlador y el `*ServiceImpl`, con su llamada a `IAuditoriaClinica.registrar(...)` tras la operación (y el registro `DENEGADO` cuando el servicio lanza `SecurityException`), y el diagrama de clases de diseño incluye el decorador e `IAuditoriaClinica`. En el análisis aparece como la clase de control `AuditoriaAccesosClinicos`. El CU29 usa el decorador del CU28 (`GestionListaEsperaServiceAuditado`), que registra el cambio de prioridad con el código `CU29` (D-36). El CU16 y el CU31 no tienen decorador en el cableado real, y el CU35 es la propia auditoría.

**Integración con los sistemas hospitalarios (CU36).** Sus diagramas de diseño se han sacado del código de `develop` del 12/12/2026. No lleva decorador de auditoría clínica porque no toca datos de pacientes: los cambios de configuración (`CAMBIO_CONFIGURACION`) y los fallos de conexión (`FALLO_INTEGRACION`) se registran en la auditoría del sistema del CU34 a través de `IRegistroActividad`. La secuencia de diseño recorre las dos operaciones que cambian algo: guardar una conexión y comprobar las conexiones activas, donde un sistema que no responde deja una alerta en `MonitorIntegraciones`.

| CU | Nombre | Actor | Diagramas |
|---|---|---|---|
| CU04 | Solicitud de cancelación de citas | Paciente | [Clases análisis](img/CU04-1-clases-analisis.jpg) · [Secuencia análisis](img/CU04-2-secuencia-analisis.jpg) · [Clases diseño](img/CU04-3-clases-diseno.jpg) · [Secuencia diseño](img/CU04-4-secuencia-diseno.jpg) · [Boceto](img/CU04-5-boceto.jpg) |
| CU05 | Notificaciones y recordatorios de citas | Paciente / sistema | [Clases análisis](img/CU05-1-clases-analisis.jpg) · [Secuencia análisis](img/CU05-2-secuencia-analisis.jpg) · [Clases diseño](img/CU05-3-clases-diseno.jpg) · [Secuencia diseño](img/CU05-4-secuencia-diseno.jpg) · [Boceto](img/CU05-5-boceto.jpg) |
| CU16 | Gestión de agendas de realización | Médico | [Clases análisis](img/CU16-1-clases-analisis.jpg) · [Secuencia análisis](img/CU16-2-secuencia-analisis.jpg) · [Clases diseño](img/CU16-3-clases-diseno.jpg) · [Secuencia diseño](img/CU16-4-secuencia-diseno.jpg) · [Boceto](img/CU16-5-boceto.jpg) |
| CU18 | Creación de informes | Médico | [Clases análisis](img/CU18-1-clases-analisis.jpg) · [Secuencia análisis](img/CU18-2-secuencia-analisis.jpg) · [Clases diseño](img/CU18-3-clases-diseno.jpg) · [Secuencia diseño](img/CU18-4-secuencia-diseno.jpg) · [Boceto](img/CU18-5-boceto.jpg) |
| CU19 | Consulta de informes e imágenes | Médico | [Clases análisis](img/CU19-1-clases-analisis.jpg) · [Secuencia análisis](img/CU19-2-secuencia-analisis.jpg) · [Clases diseño](img/CU19-3-clases-diseno.jpg) · [Secuencia diseño](img/CU19-4-secuencia-diseno.jpg) · [Boceto](img/CU19-5-boceto.jpg) |
| CU25 | Creación y reprogramación de citas | Administrativo | [Clases análisis](img/CU25-1-clases-analisis.jpg) · [Secuencia análisis](img/CU25-2-secuencia-analisis.jpg) · [Clases diseño](img/CU25-3-clases-diseno.jpg) · [Secuencia diseño](img/CU25-4-secuencia-diseno.jpg) · [Boceto](img/CU25-5-boceto.jpg) |
| CU29 | Gestión de prioridades (lista de espera) | Administrativo | [Clases análisis](img/CU29-1-clases-analisis.jpg) · [Secuencia análisis](img/CU29-2-secuencia-analisis.jpg) · [Clases diseño](img/CU29-3-clases-diseno.jpg) · [Secuencia diseño](img/CU29-4-secuencia-diseno.jpg) · [Boceto](img/CU29-5-boceto.jpg) |
| CU31 | Informes operativos | Administrativo | [Clases análisis](img/CU31-1-clases-analisis.jpg) · [Secuencia análisis](img/CU31-2-secuencia-analisis.jpg) · [Clases diseño](img/CU31-3-clases-diseno.jpg) · [Secuencia diseño](img/CU31-4-secuencia-diseno.jpg) · [Boceto](img/CU31-5-boceto.jpg) |
| CU35 | Auditoría de accesos a datos clínicos | Administrador | [Clases análisis](img/CU35-1-clases-analisis.jpg) · [Secuencia análisis](img/CU35-2-secuencia-analisis.jpg) · [Clases diseño](img/CU35-3-clases-diseno.jpg) · [Secuencia diseño](img/CU35-4-secuencia-diseno.jpg) · [Boceto](img/CU35-5-boceto.jpg) |
| CU36 | Integración con los sistemas hospitalarios | Administrador | [Clases análisis](img/CU36-1-clases-analisis.jpg) · [Secuencia análisis](img/CU36-2-secuencia-analisis.jpg) · [Clases diseño](img/CU36-3-clases-diseno.jpg) · [Secuencia diseño](img/CU36-4-secuencia-diseno.jpg) · [Boceto](img/CU36-5-boceto.jpg) |
