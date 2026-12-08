# Guía de Desarrollo e Implementación de Casos de Uso (PUD / RADIT)
**Proyecto SESCAM — Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica**  
**Asignatura:** Ingeniería del Software II (Grado en Ingeniería Informática, UCLM)  
**Entorno:** Maven Multi-módulo (`servidor`, `cliente`), Java 21, JUnit 6 (Jupiter)

---

## 1. Filosofía del Proyecto y Metodología

1. **Marco Metodológico (PUD)**:
   - **Dirigido por casos de uso**: Cada funcionalidad responde a un Requisito Funcional (RF) y Caso de Uso (CU) concreto.
   - **Iterativo e incremental**: Cada iteración implementa y prueba un incremento funcional con Semantic Versioning.
   - **Centrado en la arquitectura**: La arquitectura define los contratos y guardarraíles para evitar desviaciones.
2. **Disciplinas RADIT**:
   - Toda funcionalidad debe pasar por las 5 fases: **R**equisitos $\to$ **A**nálisis $\to$ **D**iseño $\to$ **I**mplementación $\to$ **T**est.
3. **El Rol del Ingeniero frente a la IA**:
   - *"El Ingeniero diseña las Interfaces; la IA Implementa los Contratos"*.
   - **Prohibido el *vibe coding***: No se genera código masivo sin especificación previa, justificación de diseño y pruebas formales.

---

## 2. Convenciones de Paquetes y Naming (*Clean Packaging*)

Se adopta el enfoque **Package by Feature / Subsystem** alineado con los actores del enunciado:

### A. Paquetes de Dominio Transversal Compartido
Ubicados en `es.uclm.esi.iso2.servidor.<concepto>`:
- **Regla D-10 y D-12**: Ningún caso de uso duplica entidades comunes.
- `es.uclm.esi.iso2.servidor.cita`: `Cita`, `TipoCita`, `EstadoCita`, `ICitaRepository`, `CitaRepositoryEnMemoria`.
- `es.uclm.esi.iso2.servidor.solicitud`: `SolicitudPruebaDiagnostica`, `EstadoSolicitud`, `Prioridad`, repositorio.
- `es.uclm.esi.iso2.servidor.catalogo`: `TipoPrueba`, `Modalidad`, `RequisitosPrueba`, `ICatalogoPruebas`.
- `es.uclm.esi.iso2.servidor.paciente`: `IRegistroPacientes`, `RegistroPacientesEnMemoria`.

### B. Paquetes Específicos de Caso de Uso / Subsistema
Ubicados en `es.uclm.esi.iso2.servidor.<actor_o_modulo>.<funcionalidad>`:
- Ejemplos:
  - `es.uclm.esi.iso2.servidor.administracion.citas` (CU25 - Personal Administrativo)
  - `es.uclm.esi.iso2.servidor.medico.solicitudes` (CU11 - Médicos)
- **No se crean paquetes con el nombre de un caso de uso** (`cu11`, `cu25`...): el paquete se nombra por actor y funcionalidad, y el CU se cita en el Javadoc y en los `@DisplayName`.
- **Contenido estándar por paquete de servicio**:
  1. `I<Servicio>Service.java`: Interfaz pública con el contrato del caso de uso.
  2. `<Servicio>ServiceImpl.java`: Implementación con la lógica y validaciones.
  3. `Datos<Operacion>.java`: DTO inmutable de entrada.
  4. `Resultado<Operacion>.java`: DTO inmutable de respuesta.
  5. `IControlAcceso<Rol>.java`: Interfaz de autorización para aplicar inversión de dependencias (DIP) frente a SSO/Roles.

---

## 3. Backend Simulado y Reglas de Negocio

1. **Persistencia en Memoria**:
   - No se utiliza base de datos física pesada (el enunciado no exige consistencia externa).
   - Se utilizan repositorios en memoria hilo-seguros (`ConcurrentHashMap`), permitiendo pruebas rápidas e independientes.
2. **Preservación del Historial Clínico (Decisión D-12)**:
   - Las entidades cumplidas o realizadas (p. ej., citas en estado `REALIZADA`) **nunca se eliminan físicamente**.
   - Permanecen en el repositorio para garantizar la trazabilidad clínica y auditoría asistencial.
3. **Manejo Estándar de Excepciones**:
   - `SecurityException`: Lanzada cuando el usuario no posee el rol o credencial adecuada (debe validarse siempre en primer lugar).
   - `IllegalArgumentException`: Lanzada ante entradas nulas, vacías, formatos inválidos o fechas pasadas.
   - `IllegalStateException`: Lanzada ante conflictos de agenda (solapamientos) o transiciones inválidas del ciclo de vida (ej. reprogramar una cita ya realizada).
4. **Desacoplamiento Temporal**:
   - Toda clase que dependa de fechas debe recibir un `java.time.Clock` inyectado (o proveer un constructor por defecto con `Clock.systemDefaultZone()`), permitiendo tests unitarios deterministas con `Clock.fixed()`.

---

## 4. Comunicación Cliente-Servidor (Consenso Técnico)

- **Decisión**: Se opta por una **API HTTP/REST (JSON)** en lugar de Java RMI.
- **Justificación**:
  1. El SESCAM exige soporte para clientes **Web, Android, iOS y Escritorio**. RMI solo funciona entre JVMs Java; REST es universal para cualquier plataforma y lenguaje.
  2. Compatibilidad nativa con los estándares sanitarios del enunciado (HL7 / FHIR).
  3. Los contratos e interfaces del backend son agnósticos al transporte: exponerlos en REST solo requiere añadir controladores web en el futuro.
- **Mientras tanto (D-13 y D-17):** hasta la release 1 la comunicación es simulada: `cliente-web` depende del jar `servidor` y llama directamente a las interfaces `I*Service`. REST llega en la fase 2 de la D-17 y solo cambia la implementación del servicio que recibe el controlador del cliente, no el controlador ni la vista. Por eso el cliente **solo puede depender de la interfaz del servicio y de sus DTO**, nunca de una `*ServiceImpl` ni de un repositorio.

---

## 5. Directrices Estrictas de Testing (JUnit 6 / Jupiter)
*(Basadas en el documento docente `S.04.01-JUnitESP-v1.15.pdf`)*

1. **Tecnología e Imports**:
   - Solo JUnit Jupiter:
     ```java
     import org.junit.jupiter.api.*;
     import static org.junit.jupiter.api.Assertions.*;
     ```
   - **Prohibido** usar `org.junit.Test` o clases de JUnit 4 / Vintage.
2. **Estructura Canónica de Cada Test (AAA)**:
   ```java
   @Test
   @DisplayName("Descripción legible en español del caso")
   void nombreDelMetodoTest() {
       // Preparar
       ...
       // Ejecutar
       ...
       // Comprobar
       assertEquals(esperado, real);
   }
   ```
3. **Diseño Formal de Pruebas (Tema T.04.04)**:
   - Cada clase de test debe cubrir los Criterios de Aceptación (CA) del caso de uso agrupados mediante `@Nested`.
   - Aplicar sistemáticamente:
     - **Clases de Equivalencia (CE)**: Particiones válidas y no válidas de cada parámetro.
     - **Valores Límite (VL)**: Fronteras temporales (`ahora - 1h`, `ahora`, `ahora + 1d`) o rangos numéricos.
     - **Conjetura de Errores (ERR)**: Nulos, cadenas vacías/espacios, solapamientos e identificadores inexistentes.
4. **Aislamiento**:
   - Dobles de prueba escritos a mano (fakes, lambdas) sin introducir Mockito u otras dependencias que añadan fricción con Java 21.

---

## 6. Procedimiento para Implementar un Nuevo Caso de Uso (Paso a Paso)

```mermaid
flowchart TD
    A["1. Leer Requisito y Criterios de Aceptación (CA)"] --> B["2. Diseñar Interfaces y DTOs (Contrato)"]
    B --> C["3. Registrar Decisión en DECISIONS.md (D-XX)"]
    C --> D["4. Diseñar Casos de Prueba (CE, VL, ERR)"]
    D --> E["5. Implementar Servicio y Entidades de Dominio"]
    E --> F["6. Escribir Tests en JUnit 6 y Ejecutar Maven (mvn test)"]
    B --> H["5b. Diseñar la pantalla (sección 7)"]
    H --> I["6b. Controlador, Http y Vista del cliente web + tests"]
    F --> G["7. Commit Semántico y Pull Request a develop"]
    I --> G
```

En cuanto el contrato del paso 2 está fijado (interfaz `I*Service` y DTO), el servidor y el cliente avanzan **en paralelo**: el controlador del cliente se prueba con un doble del servicio escrito a mano, así que no hay que esperar a que la `ServiceImpl` esté terminada. Si durante la pantalla se descubre que al contrato le falta algo (un dato para mostrar, una operación), se cambia el contrato antes de seguir con cualquiera de los dos lados.

### Checklist Rápido para el Desarrollador / Agente IA:
- [ ] ¿Se parte de una rama `feature/<nombre-o-CU>` creada desde `develop`?
- [ ] ¿Se reutilizan los modelos comunes de `cita/`, `solicitud/` o `catalogo/` en lugar de duplicarlos?
- [ ] ¿El servicio valida primero la autorización del usuario (`SecurityException`)?
- [ ] ¿Los tests usan la estructura `// Preparar`, `// Ejecutar`, `// Comprobar` y `@DisplayName` en español?
- [ ] ¿El caso de uso tiene su pantalla en `cliente-web` según la sección 7 (D-17)?
- [ ] ¿Compila y pasan todos los tests con `mvn verify` desde la raíz (servidor y cliente, con el mínimo de cobertura de JaCoCo)?
- [ ] ¿Se ha incrementado la versión MINOR de `servidor/pom.xml` y de `cliente/cliente-web/pom.xml` (`1.X.0-SNAPSHOT`), y el cliente depende de la nueva versión del servidor?
- [ ] ¿Se ha actualizado `DECISIONS.md` y están marcadas las casillas RADIT de la issue del caso de uso?

---

## 7. Desarrollo del Frontend de un Caso de Uso (Cliente Web)

> Esta sección aplica la D-17: **un caso de uso no está terminado hasta que se puede usar desde `cliente-web`**. Está escrita para que un desarrollador y su IA la sigan sin más contexto. La implementación de referencia es la del **CU16** (`cliente.web.medico.agendas`): ante cualquier duda, se copia su forma.

### 7.1. Qué es (y qué no es) el cliente web

- Es una aplicación Java en `cliente/cliente-web` que arranca el `HttpServer` del JDK (`AplicacionClienteWeb`) y **genera el HTML en Java**. No hay JavaScript, ni frameworks, ni dependencias nuevas: todo se prueba con JUnit y cuenta para JaCoCo.
- El cliente **no contiene lógica de negocio ni de permisos** (D-13). Solo:
  1. recoge el texto que introduce el usuario,
  2. lo convierte a los DTO del contrato (sin validarlo: si un dato no se entiende, se envía `null` y lo rechaza el servidor),
  3. llama a la interfaz `I*Service`,
  4. muestra el resultado o traduce la excepción a un error comprensible.
- Si para pintar la pantalla hace falta calcular algo (por ejemplo, si un botón debe aparecer), ese dato **lo devuelve el servidor en el DTO de resultado** (en el CU16, `ResultadoAgenda.gestionable()`). El cliente no lo deduce.

### 7.2. Ficheros que crea cada caso de uso

En `cliente/cliente-web/src/main/java/es/uclm/esi/iso2/cliente/web/<actor>/<funcionalidad>/`, con el **mismo actor y funcionalidad que el paquete del servidor** (servidor `medico.agendas` → cliente `medico.agendas`):

| Fichero | Responsabilidad | Referencia CU16 |
|---|---|---|
| `Respuesta<Xxx>.java` | `record` con el resultado del servidor **o** un error (`TipoError` + mensaje). Métodos `correcta(...)`, `error(...)`, `esCorrecta()`. | `RespuestaAgenda` |
| `<Xxx>Controlador.java` | Recibe `I*Service` por constructor. Un método público por acción de la pantalla. Convierte texto → DTO, llama al servicio y traduce excepciones. | `AgendasControlador` |
| `<Xxx>Http.java` | Constantes de ruta (`RUTA_XXX`) y un `static void atender(HttpExchange, <Xxx>Controlador)` que decide según método y ruta qué acción llamar y qué vista pintar. | `AgendasHttp` |
| `Vista<Xxx>Html.java` | Métodos `static` que devuelven el HTML de cada pantalla (formulario, detalle, confirmación, error). Escapa todo texto que venga de fuera. | `VistaAgendasHtml` |

Y en `src/test/java/...` con el mismo paquete: `<Xxx>ControladorTest`, `<Xxx>HttpTest` y `Vista<Xxx>HtmlTest`.

Además, **un solo registro** en `AplicacionClienteWeb.registrarRutas` y **un enlace** en el menú de `VistaInicioHtml` (paquete `cliente.web.inicio`), en el apartado de su actor:

```java
// CUxx - <nombre del caso de uso>
registrar(servidor, XxxHttp.RUTA_XXX,
        new XxxControlador(FabricaXxx.crearConDatosDeEjemplo()), XxxHttp::atender);
```

No se toca nada más del arranque. Si dos casos de uso necesitan compartir datos (por ejemplo, una cita creada en uno que se ve en otro), sus servicios se montan con **los mismos repositorios**, creados una vez en `registrarRutas` y pasados a la variante de la fábrica que los recibe (así comparten las citas el CU16 y el CU25: `FabricaGestionAgendas.crearConDatosDeEjemplo(agendas, citas, reloj)`). Por eso cada `FabricaXxx` ofrece también una variante que recibe sus repositorios y el `Clock`.

**Piezas comunes** (paquete `cliente.web.comun`), que se usan en lugar de copiar código:

| Clase | Para qué |
|---|---|
| `UtilidadesHttp` | `esPost`, `leerCampos(intercambio)` (cuerpo si es POST, query si es GET), `estaVacio`, `responder(intercambio, html)` y `responder(intercambio, codigo, html)`. |
| `PaginaHtml` | `cabecera(titulo)` (con estilos y enlace al inicio), `pie()`, `campo(...)`, `campoConId(...)` (para repetir un campo en varios formularios de la misma página), `oculto(...)`, `error(titulo, mensaje)`, `aviso(mensaje)`, `escapar(...)` y `url(...)`. |
| `AtencionHttp<C>` | Forma del método `XxxHttp::atender`, para registrar cada caso de uso en una línea. |
| `IntercambioFalso` (en `src/test`) | Doble de `HttpExchange` para los `<Xxx>HttpTest`: `IntercambioFalso.get(uri)` e `IntercambioFalso.post(uri, cuerpo)`. |

Referencias completas de los cuatro casos de uso integrados: `medico.solicitudes` (CU11), `medico.agendas` (CU16), `administracion.citas` (CU25) y `administrador.roles` (CU33).

### 7.3. Reglas de cada clase

**Controlador**
- Depende **solo** de la interfaz `I*Service` (nunca de la `ServiceImpl`, de una fábrica ni de un repositorio). Así, en la fase 2, se le pasa una `XxxServiceRest` sin cambiarlo.
- Traduce las tres excepciones estándar de la sección 3 siempre igual:

  | Excepción del servidor | `TipoError` | Título en la vista |
  |---|---|---|
  | `SecurityException` | `PERMISOS` | "Sin permisos" |
  | `IllegalArgumentException` | `VALIDACION` | "Revise los datos" |
  | `IllegalStateException` | `CONFLICTO` | "No se puede realizar la operación" |

- Ninguna excepción del servidor llega a la vista ni rompe la página: se captura en un único método privado (`llamar(Supplier<...>)` en el CU16).
- Las conversiones de texto (fechas, horas, enums, números) devuelven `null` si el texto no es válido; no lanzan ni muestran errores propios.

**Http**
- `GET` muestra pantallas; `POST` ejecuta acciones que cambian datos y, después, vuelve a mostrar el estado actualizado.
- Las rutas cuelgan de una raíz propia del caso de uso (`/agendas`, `/agendas/bloquear`...). Antes de elegirla, comprobar en `AplicacionClienteWeb` que no está usada.
- Se usan `UtilidadesHttp.leerCampos` y `UtilidadesHttp.responder`; no se copia código de lectura ni de respuesta HTTP.
- Si una acción falla al crear algo, se vuelve al formulario con el error **y con lo que el usuario había escrito** (como el CU11 y el CU25), para que no tenga que rellenarlo de nuevo.

**Vista**
- Todo dato que venga del usuario o del servidor pasa por `escapar(...)` antes de ir al HTML (evita inyección de HTML/JS; se prueba con un valor como `<script>alert(1)</script>`).
- Los errores se muestran con `<p class="error" role="alert">` y siempre ofrecen un enlace para volver.
- Respetar la privacidad (D-05): la vista solo muestra lo que el DTO de resultado trae; si un dato no debe verlo este actor, no debe venir en el DTO.
- HTML sencillo y accesible: `lang="es"`, cada `input` con su `label`, formularios con `method` y `action` explícitos.
- Si otro caso de uso debe enlazar con esta pantalla, se expone un método `static String enlaceXxx(...)` (como `VistaAgendasHtml.enlaceAgenda`, que usa el CU17) en vez de que el otro construya la URL.

**Identidad del usuario (provisional)**
- Hasta que exista el inicio de sesión simulado de la D-17, el identificador del usuario (`idMedico`, `idPaciente`...) va como un campo más del formulario, rotulado "(identificador del SSO simulado)", y se reenvía en cada petición. Los usuarios de ejemplo son las constantes de la fábrica del servidor (`MEDICO_EJEMPLO`...). Cuando exista la sesión, se sustituye ese campo por la lectura de la sesión.

### 7.4. Tests del cliente (solo JUnit Jupiter, dobles a mano)

| Clase de test | Qué se prueba | Cómo |
|---|---|---|
| `<Xxx>ControladorTest` | Que cada acción pasa los datos correctos al servicio, devuelve el resultado y traduce **cada** excepción a su `TipoError`. Conversiones de texto válidas, vacías y no válidas (CE, VL, ERR). | Doble del servicio escrito a mano que implementa `I*Service`, guarda la última llamada y devuelve o lanza lo que se le indique (`ServicioFalso` en `AgendasControladorTest`). |
| `Vista<Xxx>HtmlTest` | Que cada pantalla contiene lo esperado (formulario con su `action`, valores rellenados, botones según el DTO) y que **escapa** el texto peligroso. | Llamada directa a los métodos `static` con DTO construidos en el test. |
| `<Xxx>HttpTest` | Que cada combinación método + ruta llama a la acción correcta y responde HTML con `200`. | `HttpExchange` falso común (`es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso`, en `src/test`) y el servicio real de la fábrica con un `Clock` fijo. |

Se agrupan los criterios de aceptación con `@Nested`, `@DisplayName` en español empezando por `"CUxx cliente - ..."`, y estructura `// Preparar`, `// Ejecutar`, `// Comprobar`, igual que en el servidor (sección 5).

### 7.5. Orden de trabajo recomendado (back y front a la vez)

1. **Contrato** (paso 2 de la sección 6): `I*Service` y DTO. Antes de cerrarlo, dibujar a mano la pantalla y comprobar que el DTO de resultado trae **todo** lo que hay que mostrar y lo que decide qué botones salen.
2. **Cliente con doble** (puede hacerlo la misma persona o la IA en paralelo con el servidor): `Respuesta<Xxx>`, `<Xxx>Controlador` + test con `ServicioFalso`, `Vista<Xxx>Html` + test.
3. **Servidor**: `ServiceImpl` y sus tests, y la fábrica `Fabrica<Xxx>` con `crearConDatosDeEjemplo()` (datos suficientes para probar la pantalla a mano: al menos un caso correcto y uno de cada error).
4. **Unión**: `<Xxx>Http` + test, línea de registro en `AplicacionClienteWeb` y prueba manual:
   ```bash
   mvn -pl cliente/cliente-web -am install
   ```
   y ejecutar `AplicacionClienteWeb`; abrir `http://localhost:8080/<ruta>` y recorrer el flujo principal y cada error.
5. **Cierre**: `mvn verify` desde la raíz, versiones MINOR de `servidor` y `cliente-web`, `DECISIONS.md` si hubo decisiones de pantalla (qué se muestra, a quién, por qué) y PR a `develop`.

### 7.6. Instrucción para la IA

Para que la IA genere el frontend de un caso de uso, se le da el contrato ya diseñado y esta instrucción (rellenando los `< >`):

```text
Implementa el frontend del <CUxx - nombre> en cliente/cliente-web siguiendo la sección 7 de
GUIA_DESARROLLO_CU.md y tomando como referencia el paquete cliente.web.medico.agendas (CU16).
- Paquete: es.uclm.esi.iso2.cliente.web.<actor>.<funcionalidad>
- Contrato del servidor: <I*Service> y sus DTO <Datos..., Resultado...> (no los cambies sin avisarme).
- Pantallas y acciones: <p. ej. "formulario para X (GET /ruta)", "acción Y (POST /ruta/y)">.
- Usuario de ejemplo: <constante de la fábrica>.
Crea Respuesta<Xxx>, <Xxx>Controlador, <Xxx>Http y Vista<Xxx>Html, con sus tests (solo JUnit Jupiter,
dobles a mano, sin Mockito), y añade solo la línea de registro en AplicacionClienteWeb.
Ninguna regla de negocio ni de permisos en el cliente. Escapa todo texto en la vista.
Al terminar ejecuta mvn verify desde la raíz y dime qué pantallas puedo probar a mano y con qué datos.
```

El desarrollador revisa el resultado (Human-in-the-Loop): que el controlador solo dependa de la interfaz, que no haya validaciones de negocio en el cliente y que la pantalla se pueda recorrer a mano con los datos de ejemplo.

### 7.7. Checklist del frontend

- [ ] Paquete `cliente.web.<actor>.<funcionalidad>`, igual que en el servidor.
- [ ] El controlador solo depende de `I*Service` y de sus DTO.
- [ ] Las tres excepciones estándar se traducen a `PERMISOS`, `VALIDACION` y `CONFLICTO`, y ninguna rompe la página.
- [ ] Ninguna regla de negocio, permiso ni dato calculado en el cliente: lo que la vista necesita lo trae el DTO.
- [ ] Todo texto externo se escapa en la vista, y hay un test que lo comprueba.
- [ ] Una sola línea nueva en `AplicacionClienteWeb`, con el comentario `// CUxx - ...`.
- [ ] Tests de controlador, vista y Http con dobles a mano; `mvn verify` en verde desde la raíz.
- [ ] Probado a mano en el navegador: flujo principal y cada tipo de error.
