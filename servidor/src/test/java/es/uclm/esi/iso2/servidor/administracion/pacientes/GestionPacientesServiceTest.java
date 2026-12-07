package es.uclm.esi.iso2.servidor.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.paciente.BajaPaciente;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU23 - Dar de alta y modificar datos de los pacientes (issues #8 y #122). Solo JUnit
 * Jupiter: el control de acceso es una lambda y el repositorio, el de memoria real con los pacientes de
 * ejemplo. Los casos se agrupan por criterio de aceptación (CA) y aplican clases de equivalencia (CE),
 * valores límite (VL) y conjetura de errores (ERR).
 */
@DisplayName("CU23 - Dar de alta y modificar datos de los pacientes")
class GestionPacientesServiceTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final LocalDate HOY = LocalDate.of(2026, 11, 25);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDate NACIMIENTO = LocalDate.of(2000, 2, 29);

    private IPacienteRepository pacientes;
    private IGestionPacientesService service;

    @BeforeEach
    void setUp() {
        pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        service = new GestionPacientesServiceImpl(pacientes, Set.of(ADMINISTRATIVO)::contains, RELOJ);
    }

    private static DatosPaciente datos() {
        return new DatosPaciente("12345678Z", "Eva", "Ruiz Gil", NACIMIENTO, "600 00 00 09", "eva@example.org");
    }

    private static DatosPaciente conNombre(String nombre, String apellidos) {
        return new DatosPaciente("12345678Z", nombre, apellidos, NACIMIENTO, "", "");
    }

    private static DatosPaciente conContacto(String telefono, String correo) {
        return new DatosPaciente("12345678Z", "Eva", "Ruiz", NACIMIENTO, telefono, correo);
    }

    private static DatosPaciente nacidoEl(LocalDate fecha) {
        return new DatosPaciente("12345678Z", "Eva", "Ruiz", fecha, "", "");
    }

    private void assertAltaRechazada(DatosPaciente datos, String parteDelMensaje) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.darDeAlta(ADMINISTRATIVO, datos));
        assertTrue(error.getMessage().contains(parteDelMensaje), error.getMessage());
        assertEquals(3, pacientes.buscarTodas().size());
    }

    private static List<String> ids(ResultadoListadoPacientes resultado) {
        return resultado.pacientes().stream().map(FichaPaciente::idPaciente).toList();
    }

    @Nested
    @DisplayName("CA1 - Se rellenan los campos obligatorios y se da de alta al paciente")
    class Alta {

        @Test
        @DisplayName("CE: guarda la ficha con un identificador generado y los datos normalizados")
        void altaCompleta() {
            // Ejecutar
            ResultadoPaciente resultado = service.darDeAlta(ADMINISTRATIVO, new DatosPaciente(" 12345678-z ", " Eva ",
                    " Ruiz Gil ", NACIMIENTO, " +34 600-00-00-09 ", " eva@example.org "));
            // Comprobar
            FichaPaciente ficha = resultado.ficha();
            assertAll(
                    () -> assertTrue(ficha.idPaciente().matches("PAC-[0-9A-F]{8}"), ficha.idPaciente()),
                    () -> assertEquals("12345678Z", ficha.documento().valor()),
                    () -> assertEquals("Eva", ficha.nombre()),
                    () -> assertEquals("Ruiz Gil", ficha.apellidos()),
                    () -> assertEquals(NACIMIENTO, ficha.fechaNacimiento()),
                    () -> assertEquals("+34600000009", ficha.telefono()),
                    () -> assertEquals("eva@example.org", ficha.correo()),
                    () -> assertEquals("Paciente " + ficha.idPaciente() + " dado de alta.", resultado.aviso()),
                    () -> assertEquals(ficha, pacientes.buscarPorId(ficha.idPaciente()).orElseThrow()));
        }

        @Test
        @DisplayName("CE: el teléfono y el correo son opcionales")
        void altaSinContacto() {
            // Ejecutar
            FichaPaciente ficha = service.darDeAlta(ADMINISTRATIVO, conContacto(null, "  ")).ficha();
            // Comprobar
            assertAll(
                    () -> assertEquals("", ficha.telefono()),
                    () -> assertEquals("", ficha.correo()));
        }

        @Test
        @DisplayName("CE: dos altas tienen identificadores distintos")
        void identificadoresDistintos() {
            // Ejecutar
            String uno = service.darDeAlta(ADMINISTRATIVO, datos()).ficha().idPaciente();
            String otro = service.darDeAlta(ADMINISTRATIVO,
                    new DatosPaciente("Y0000000Z", "Ian", "Roe", NACIMIENTO, "", "")).ficha().idPaciente();
            // Comprobar
            assertNotEquals(uno, otro);
        }

        @Test
        @DisplayName("ERR: rechaza un DNI/NIE que ya tiene otro paciente, aunque esté escrito de otra forma")
        void documentoRepetido() {
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> service.darDeAlta(ADMINISTRATIVO,
                    new DatosPaciente("00000000-t", "Otra", "Persona", NACIMIENTO, "", "")));
            assertEquals(3, pacientes.buscarTodas().size());
        }

        @Test
        @DisplayName("ERR: sin datos, sin documento o con un documento no válido")
        void documentoNoValido() {
            // Ejecutar y comprobar
            assertAltaRechazada(null, "Faltan los datos");
            assertAltaRechazada(new DatosPaciente(null, "Eva", "Ruiz", NACIMIENTO, "", ""), "'DNI/NIE' es obligatorio");
            assertAltaRechazada(new DatosPaciente("12345678A", "Eva", "Ruiz", NACIMIENTO, "", ""), "no es válido");
        }

        @ParameterizedTest(name = "\"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("ERR: el nombre y los apellidos son obligatorios")
        void nombreObligatorio(String vacio) {
            // Ejecutar y comprobar
            assertAltaRechazada(conNombre(vacio, "Ruiz"), "'nombre' es obligatorio");
            assertAltaRechazada(conNombre("Eva", vacio), "'apellidos' es obligatorio");
        }

        @Test
        @DisplayName("VL: el nombre admite 60 caracteres y los apellidos 100; uno más se rechaza")
        void longitudDelNombre() {
            // Ejecutar y comprobar
            assertAltaRechazada(conNombre("n".repeat(61), "Ruiz"), "60 caracteres");
            assertAltaRechazada(conNombre("Eva", "a".repeat(101)), "100 caracteres");
            FichaPaciente ficha = service.darDeAlta(ADMINISTRATIVO, conNombre("n".repeat(60), "a".repeat(100))).ficha();
            assertEquals(160, ficha.nombre().length() + ficha.apellidos().length());
        }

        @Test
        @DisplayName("VL: la fecha de nacimiento puede ser hoy, pero no mañana ni faltar")
        void fechaDeNacimiento() {
            // Ejecutar y comprobar
            assertAltaRechazada(nacidoEl(null), "'fecha de nacimiento' es obligatorio");
            assertAltaRechazada(nacidoEl(HOY.plusDays(1)), "no puede ser futura");
            assertEquals(HOY, service.darDeAlta(ADMINISTRATIVO, nacidoEl(HOY)).ficha().fechaNacimiento());
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"12345678", "1234567890123456", "60000000A", "++34600000000", "600+000000"})
        @DisplayName("VL y ERR: rechaza teléfonos de 8 o 16 cifras y con caracteres no válidos")
        void telefonoNoValido(String telefono) {
            // Ejecutar y comprobar
            assertAltaRechazada(conContacto(telefono, ""), "teléfono");
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"123456789", "+123456789012345"})
        @DisplayName("VL: acepta teléfonos de 9 y de 15 cifras")
        void telefonoEnLosLimites(String telefono) {
            // Ejecutar y comprobar
            assertEquals(telefono, service.darDeAlta(ADMINISTRATIVO, conContacto(telefono, "")).ficha().telefono());
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"eva", "eva@", "@example.org", "eva@example", "e va@example.org", "eva@@example.org",
                "eva@example..org", "eva@.org"})
        @DisplayName("ERR: rechaza correos con un formato no válido")
        void correoNoValido(String correo) {
            // Ejecutar y comprobar
            assertAltaRechazada(conContacto("", correo), "correo");
        }

        @Test
        @DisplayName("VL: el correo admite 254 caracteres y rechaza 255")
        void longitudDelCorreo() {
            // Preparar
            String dominio = "@example.org";
            String limite = "c".repeat(254 - dominio.length()) + dominio;
            // Ejecutar y comprobar
            assertAltaRechazada(conContacto("", "c" + limite), "254 caracteres");
            assertEquals(limite, service.darDeAlta(ADMINISTRATIVO, conContacto("", limite)).ficha().correo());
        }
    }

    @Nested
    @DisplayName("CA2 - Se modifica algún campo y el cambio se refleja en todo el sistema")
    class Modificacion {

        @Test
        @DisplayName("CE: la ficha modificada conserva su identificador y es la que ven la consulta y el listado")
        void modificaLaFicha() {
            // Ejecutar
            ResultadoPaciente resultado = service.modificar(ADMINISTRATIVO, " PAC-2 ", datos());
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-2", resultado.ficha().idPaciente()),
                    () -> assertEquals("Datos del paciente PAC-2 modificados.", resultado.aviso()),
                    () -> assertEquals("Eva", service.consultarPaciente(ADMINISTRATIVO, "PAC-2").ficha().nombre()),
                    () -> assertEquals(List.of("PAC-2"), ids(service.consultarPacientes(ADMINISTRATIVO, "ruiz gil"))),
                    () -> assertEquals(List.of(), ids(service.consultarPacientes(ADMINISTRATIVO, "Luis"))));
        }

        @Test
        @DisplayName("CE: al cambiar el DNI/NIE, el antiguo queda libre para otro paciente")
        void documentoLiberado() {
            // Ejecutar
            service.modificar(ADMINISTRATIVO, "PAC-2", datos());
            ResultadoPaciente alta = service.darDeAlta(ADMINISTRATIVO,
                    new DatosPaciente("00000001R", "Ian", "Roe", NACIMIENTO, "", ""));
            // Comprobar
            assertEquals("00000001R", alta.ficha().documento().valor());
        }

        @Test
        @DisplayName("CE: el CU11 usa las mismas fichas: reconoce a un paciente modificado y sus médicos no cambian")
        void elCu11UsaLasMismasFichas() {
            // Preparar: el CU11 monta su servicio con el mismo repositorio
            ISolicitudPruebasService cu11 = FabricaSolicitudPruebas.crearConDatosDeEjemplo(
                    new SolicitudRepositoryEnMemoria(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), pacientes);
            // Ejecutar
            service.modificar(ADMINISTRATIVO, "PAC-2", datos());
            // Comprobar
            DatosSolicitud solicitud = new DatosSolicitud("PAC-2", "MAMO", "Cribado", "Control", Prioridad.ORDINARIA);
            assertAll(
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, cu11.solicitarPrueba("MED-2", solicitud).estado()),
                    () -> assertThrows(SecurityException.class, () -> cu11.solicitarPrueba("MED-1", solicitud)));
        }

        @Test
        @DisplayName("CE: un paciente recién dado de alta existe en el sistema, pero todavía sin médico a cargo (D-11)")
        void pacienteNuevoSinMedico() {
            // Ejecutar
            String id = service.darDeAlta(ADMINISTRATIVO, datos()).ficha().idPaciente();
            // Comprobar
            assertAll(
                    () -> assertTrue(pacientes.existePaciente(id)),
                    () -> assertFalse(pacientes.esPacienteDelMedico(id, "MED-1")));
        }

        @Test
        @DisplayName("ERR: rechaza el DNI/NIE de otro paciente y no cambia la ficha")
        void documentoDeOtro() {
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> service.modificar(ADMINISTRATIVO, "PAC-2",
                    new DatosPaciente("00000000T", "Luis", "Cambiado", NACIMIENTO, "", "")));
            assertEquals("Ejemplo Dos", pacientes.buscarPorId("PAC-2").orElseThrow().apellidos());
        }

        @Test
        @DisplayName("ERR: rechaza datos no válidos y no cambia la ficha")
        void datosNoValidos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> service.modificar(ADMINISTRATIVO, "PAC-2", null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.modificar(ADMINISTRATIVO, "PAC-2", conNombre("", "Ruiz"))));
            assertEquals("Luis", pacientes.buscarPorId("PAC-2").orElseThrow().nombre());
        }

        @ParameterizedTest(name = "\"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "  ", "PAC-9", "pac-2"})
        @DisplayName("ERR: rechaza un paciente sin indicar o que no existe, al consultar y al modificar")
        void pacienteInexistente(String idPaciente) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.consultarPaciente(ADMINISTRATIVO, idPaciente)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> service.modificar(ADMINISTRATIVO, idPaciente, datos())));
        }
    }

    @Nested
    @DisplayName("Consulta de pacientes")
    class Consulta {

        @ParameterizedTest(name = "filtro \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("CE: sin filtro devuelve todos, por apellidos")
        void sinFiltro(String filtro) {
            // Ejecutar y comprobar
            assertEquals(List.of("PAC-2", "PAC-3", "PAC-1"), ids(service.consultarPacientes(ADMINISTRATIVO, filtro)));
        }

        @ParameterizedTest(name = "\"{0}\" encuentra a {1}")
        @CsvSource({"pac-3,PAC-3", "SOFÍA,PAC-3", "ana ejemplo uno,PAC-1", "x-0000000-t,PAC-3", "00000001r,PAC-2"})
        @DisplayName("CE: busca por identificador, nombre y apellidos o documento, sin distinguir mayúsculas")
        void conFiltro(String filtro, String esperado) {
            // Ejecutar y comprobar
            assertEquals(List.of(esperado), ids(service.consultarPacientes(ADMINISTRATIVO, filtro)));
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"nadie", "--"})
        @DisplayName("CE: si no hay ninguno devuelve una lista vacía, no un error")
        void sinResultados(String filtro) {
            // Ejecutar y comprobar
            assertEquals(List.of(), ids(service.consultarPacientes(ADMINISTRATIVO, filtro)));
        }

        @Test
        @DisplayName("CU24: un paciente dado de baja no sale en el listado, ni buscándolo, pero su ficha se conserva")
        void sinPacientesDeBaja() {
            // Preparar
            pacientes.darDeBaja(new BajaPaciente("PAC-3", HOY, "Traslado"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("PAC-2", "PAC-1"), ids(service.consultarPacientes(ADMINISTRATIVO, null))),
                    () -> assertEquals(List.of(), ids(service.consultarPacientes(ADMINISTRATIVO, "Sofía"))),
                    () -> assertEquals("Sofía", service.consultarPaciente(ADMINISTRATIVO, "PAC-3").ficha().nombre()));
        }

        @Test
        @DisplayName("CU24: la ficha de un paciente dado de baja no se modifica")
        void noModificaUnPacienteDeBaja() {
            // Preparar
            pacientes.darDeBaja(new BajaPaciente("PAC-3", HOY, "Traslado"));
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> service.modificar(ADMINISTRATIVO, "PAC-3", datos()));
            assertEquals("X0000000T", pacientes.buscarPorId("PAC-3").orElseThrow().documento().valor());
        }

        @Test
        @DisplayName("CE: la ficha se consulta sin aviso")
        void ficha() {
            // Ejecutar
            ResultadoPaciente resultado = service.consultarPaciente(ADMINISTRATIVO, "PAC-1");
            // Comprobar
            assertAll(
                    () -> assertEquals("Ana", resultado.ficha().nombre()),
                    () -> assertNull(resultado.aviso()));
        }
    }

    @Nested
    @DisplayName("CA3 - Solo un usuario con credencial administrativa accede")
    class Permisos {

        @ParameterizedTest(name = "usuario \"{0}\"")
        @NullSource
        @ValueSource(strings = {"MED-1", "ADMIN-1", "PAC-1", "admvo-1", "", "   "})
        @DisplayName("ERR: rechaza a los demás en todas las operaciones, antes de mirar los datos, y no cambia nada")
        void rechazaANoAdministrativos(String usuario) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarPacientes(usuario, "")),
                    () -> assertThrows(SecurityException.class, () -> service.consultarPaciente(usuario, "PAC-9")),
                    () -> assertThrows(SecurityException.class, () -> service.darDeAlta(usuario, null)),
                    () -> assertThrows(SecurityException.class, () -> service.modificar(usuario, null, null)),
                    () -> assertThrows(SecurityException.class, () -> service.modificar(usuario, "PAC-1", datos())));
            assertAll(
                    () -> assertEquals(3, pacientes.buscarTodas().size()),
                    () -> assertEquals("Ana", pacientes.buscarPorId("PAC-1").orElseThrow().nombre()));
        }

        @Test
        @DisplayName("CE: el identificador del administrativo se acepta con espacios alrededor")
        void administrativoConEspacios() {
            // Ejecutar y comprobar
            assertEquals("PAC-1", service.consultarPaciente(" ADMVO-1 ", "PAC-1").ficha().idPaciente());
        }
    }

    @Nested
    @DisplayName("Fábrica")
    class Fabrica {

        @Test
        @DisplayName("CE: el administrativo de ejemplo ve los tres pacientes de ejemplo; un médico, no")
        void datosDeEjemplo() {
            // Preparar
            IGestionPacientesService deEjemplo = FabricaGestionPacientes.crearConDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(3, deEjemplo.consultarPacientes(
                            FabricaGestionPacientes.ADMINISTRATIVO_EJEMPLO, null).pacientes().size()),
                    () -> assertThrows(SecurityException.class, () -> deEjemplo.consultarPacientes("MED-1", null)));
        }

        @Test
        @DisplayName("ERR: el servicio necesita repositorio, control de acceso y reloj")
        void dependenciasObligatorias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new GestionPacientesServiceImpl(null, id -> true, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionPacientesServiceImpl(pacientes, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new GestionPacientesServiceImpl(pacientes, id -> true, null)));
        }
    }
}
