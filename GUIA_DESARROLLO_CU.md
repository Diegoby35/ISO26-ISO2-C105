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

---

## 5. Directrices Estrictas de Testing y Calidad (JUnit 6 / JaCoCo)
*(Basadas en los documentos docentes `S.04.01-JUnitESP-v1.15.pdf` y `S.04.02 Informes de pruebas`)*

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
       assertEquals(esperado, real, "Mensaje explicativo de fallo al final");
   }
   ```
3. **Diseño Formal de Pruebas (Tema T.04.04)**:
   - Cada clase de test debe cubrir los Criterios de Aceptación (CA) del caso de uso agrupados mediante `@Nested`.
   - Aplicar sistemáticamente:
     - **Clases de Equivalencia (CE)**: Particiones válidas y no válidas de cada parámetro.
     - **Valores Límite (VL)**: Fronteras temporales (`ahora - 1h`, `ahora`, `ahora + 1d`) o rangos numéricos.
     - **Conjetura de Errores (ERR)**: Nulos, cadenas vacías/espacios, solapamientos e identificadores inexistentes.
4. **Buenas Prácticas de Aserciones**:
   - **`assertAll(...)`**: Agrupa comprobaciones de múltiples campos para que el fallo del primero no impida evaluar los restantes.
   - **`assertThrows(...)`**: Obligatorio para verificar las excepciones de negocio (`SecurityException`, `IllegalArgumentException`, `IllegalStateException`).
   - **Mensaje al final**: En JUnit 6 el mensaje explicativo va siempre al final: `assertEquals(esperado, real, "mensaje")`.
   - **Rigor en los oráculos**: *"100 % de cobertura sin asserts no evalúa nada"*. Prohibido usar `-DskipTests` para que el CI salga verde artificialmente.
5. **Umbral Obligatorio de Cobertura (Al menos 75 %)**:
   - Exigencia de la Entrega 2 de Testing: **mínimo un 75 % de cobertura de líneas** (`LINE COVEREDRATIO >= 0.75`).
   - Comprobar la cobertura en local con:
     ```bash
     mvn verify -pl servidor
     ```
   - Visualizar el informe HTML detallado por clase y línea:
     `<modulo>/target/site/jacoco/index.html`
6. **Generación del Sitio e Informes de Pruebas (Práctica S.04.02)**:
   - Para consolidar los informes de pruebas de Surefire y la cobertura de JaCoCo en el portal web del proyecto:
     ```bash
     mvn clean install site site:stage
     ```
   - **⚠️ Advertencia de clase**: Abrir siempre el portal unificado en **`target/staging/index.html`**. Nunca abrir `target/site/index.html`, ya que ahí los enlaces relativos entre los módulos salen rotos.
7. **Aislamiento**:
   - Dobles de prueba escritos a mano (fakes, lambdas) sin introducir Mockito u otras dependencias que añadan fricción con Java 21.

---

## 6. Procedimiento para Implementar un Nuevo Caso de Uso (Paso a Paso)

```mermaid
flowchart TD
    A["1. Leer Requisito y Criterios de Aceptación (CA)"] --> B["2. Diseñar Interfaces y DTOs (Contrato)"]
    B --> C["3. Registrar Decisión en decisions.md (D-XX)"]
    C --> D["4. Diseñar Casos de Prueba (CE, VL, ERR)"]
    D --> E["5. Implementar Servicio y Entidades de Dominio"]
    E --> F["6. Escribir Tests en JUnit 5 y Verificar Cobertura >= 75%"]
    F --> G["7. Commit Semántico y Pull Request a develop"]
```

### Checklist Rápido para el Desarrollador / Agente IA:
- [ ] ¿Se parte de una rama `feature/<nombre-o-CU>` creada desde `develop`?
- [ ] ¿Se reutilizan los modelos comunes de `cita/`, `solicitud/` o `catalogo/` en lugar de duplicarlos?
- [ ] ¿El servicio valida primero la autorización del usuario (`SecurityException`)?
- [ ] ¿Los tests usan la estructura `// Preparar`, `// Ejecutar`, `// Comprobar` y `@DisplayName` en español?
- [ ] ¿Compila y pasan todos los tests limpios con `mvn test -pl servidor`?
- [ ] ¿La cobertura de líneas supera el 75 % (`mvn verify -pl servidor`)?
- [ ] ¿Se genera correctamente el sitio de informes con `mvn clean install site site:stage`?
- [ ] ¿Se ha incrementado la versión MINOR de `servidor/pom.xml` (`1.X.0-SNAPSHOT`)?
- [ ] ¿Se ha actualizado `decisions.md` y `Especificacion_CU.md` con sus checkboxes RADIT marcados?
