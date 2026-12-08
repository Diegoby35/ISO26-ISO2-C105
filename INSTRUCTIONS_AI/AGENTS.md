# AGENTS.md — Arquitectura y Reglas de Navegación

## 1. Protocolo de Ahorro de Tokens (OBLIGATORIO)
- **Antes de explorar carpetas o buscar archivos:** Lee `REPO_MAP.md` para localizar el archivo y el número de línea exacto (`Lxx`).
- **Lectura quirúrgica:** Nunca leas archivos completos si superan las 150 líneas; lee únicamente el rango de líneas de la función o clase indicada.
- **Archivos ignorados:** No leas ni analices `target/`, `.git/`, `node_modules/`, `dist/`, `build/`, `.venv/`, archivos `.lock`, logs ni datos de prueba.
- **Reconstrucción de rutas:** `REPO_MAP.md` agrupa los archivos bajo prefijos de módulo (`servidor [main]`, `cliente-web [main]`, etc.); antepón el prefijo indicado en la cabecera del mapa al abrir un archivo.

## 2. Resumen del Sistema
- **Propósito:** Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica para el SESCAM (solicitudes de pruebas diagnósticas, gestión de agendas y citas, registro de realización, informes médicos, gestión de pacientes, roles, auditoría clínica y configuración del sistema).
- **Stack:**
  - **Build:** Maven multi-módulo (`pom.xml` raíz, `servidor`, `cliente` → `cliente-web`, `cliente-movil`).
  - **Backend (`servidor`):** Java 21 puro sin frameworks externos; persistencia en memoria hilo-segura (`ConcurrentHashMap`); desacoplamiento temporal mediante `java.time.Clock`.
  - **Frontend (`cliente/cliente-web`):** Java 21 con `com.sun.net.httpserver.HttpServer` del JDK y generación de HTML en servidor (sin JavaScript ni frameworks). Comunicación simulada llamando directamente a las interfaces `I*Service` del módulo `servidor`.
  - **Testing y Calidad:** JUnit 6 (Jupiter `6.1.3`), Maven Surefire y JaCoCo (`0.8.16`, cobertura mínima de líneas del 75%, si es posible elevar esta cifra se hace).
- **Punto de entrada:**
  - **Cliente Web:** `cliente/cliente-web/src/main/java/es/uclm/esi/iso2/cliente/web/AplicacionClienteWeb.java`
  - **Backend (ensamblado por caso de uso):** Clases `Fabrica<Servicio>` en cada paquete `<actor>/<funcionalidad>` de `servidor/src/main/java/es/uclm/esi/iso2/servidor/`.

## 3. Mapa de Directorios Clave
- `pom.xml` → POM padre multi-módulo (Java 21, JUnit 6, Surefire, JaCoCo, Site).
- `servidor/src/main/java/es/uclm/esi/iso2/servidor/` → Lógica de negocio y dominio del backend:
  - `cita/`, `solicitud/`, `catalogo/`, `paciente/`, `agenda/`, `realizacion/`, `informe/`, `configuracion/`, `auditoria/` → Entidades de dominio transversal compartido, enums, interfaces de repositorio (`I*Repository`) e implementaciones en memoria (`*EnMemoria`).
  - `auditoria/integracion/` → Decoradores `*ServiceAuditado` que registran accesos clínicos al invocar los servicios.
  - `administracion/{agendas,citas,pacientes}/`, `administrador/{auditoria,configuracion}/`, `medico/{agendas,informes,realizacion,solicitudes}/` → Contratos (`I*Service`), implementaciones (`*ServiceImpl`), DTOs inmutables (`Datos*`, `Resultado*`), control de acceso (`IControlAcceso*`) y fábricas (`Fabrica*`).
- `cliente/cliente-web/src/main/java/es/uclm/esi/iso2/cliente/web/` → Aplicación web HTTP + HTML:
  - `AplicacionClienteWeb.java` → Arranque del `HttpServer` y registro de rutas y repositorios compartidos.
  - `comun/` → Utilidades HTTP (`UtilidadesHttp`), plantilla y escaping HTML (`PaginaHtml`) y contrato de manejador (`AtencionHttp`).
  - `inicio/` → Página de inicio y menú de navegación por actor (`InicioHttp`, `VistaInicioHtml`).
  - `<actor>/<funcionalidad>/` → Capa web por caso de uso (`*Http`, `*Controlador`, `Vista*Html`, `Respuesta*`, `Formulario*`).
- `cliente/cliente-movil/` → Submódulo cliente móvil (actualmente esqueleto inicial).
- `servidor/src/test/java/` y `cliente/cliente-web/src/test/java/` → Tests en JUnit Jupiter con dobles escritos a mano (sin Mockito).

## 4. Flujo de Datos Típico
`Request HTTP (GET/POST)` → `AplicacionClienteWeb` (enrutado) → `<Xxx>Http.atender()` (`UtilidadesHttp.leerCampos`) → `<Xxx>Controlador` (conversión texto → DTO `Datos*` y traducción de excepciones) → `I<Servicio>Service` (opcionalmente decorado por `*ServiceAuditado`) → `<Servicio>ServiceImpl` (autorización `IControlAcceso*` + lógica de negocio) → `I<Entidad>Repository` (`*RepositoryEnMemoria`) → `Resultado*` → `Respuesta<Xxx>` → `Vista<Xxx>Html` (HTML escapado) → `Response HTTP`

## 5. Convenciones al Añadir Código Nuevo
Leer el archivo Markdown llamado `GUIA_DESARROLLO_CU.md` (y consultar `DECISIONS.md`, en la raíz, para las decisiones de diseño; la especificación de cada caso de uso está en la página de la wiki «Requisitos y Casos de uso» y en la issue del CU, con sus casillas RADIT). El archivo `REPO_MAP.md` es para ayudarte a conocer todo el sistema de una pasada y sin tener que leer archivo por archivo.
