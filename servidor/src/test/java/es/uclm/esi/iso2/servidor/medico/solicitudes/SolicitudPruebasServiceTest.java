package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU11 - Solicitud de pruebas diagnósticas (issue #48).
 * Solo JUnit 5: las dependencias se sustituyen por dobles escritos a mano, sin SSO, HCE ni base de datos.
 * Los casos salen de la tabla de clases de equivalencia y se agrupan por criterio de aceptación.
 */
@DisplayName("CU11 - Solicitud de pruebas diagnósticas")
class SolicitudPruebasServiceTest {

    // ---------- Datos de prueba (ficticios, D-08) ----------
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String PACIENTE = "PAC-1";
    private static final String PACIENTE_DE_OTRO = "PAC-2";
    private static final String PACIENTE_INEXISTENTE = "PAC-99";

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 14, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final TipoPrueba RX_TORAX = new TipoPrueba(
            "RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno());
    private static final TipoPrueba TAC_ABDOMINAL = new TipoPrueba(
            "TAC-ABD", "TAC abdominal con contraste", Modalidad.TAC,
            new RequisitosPrueba("Ayuno de 6 horas", true, true, "Comprobar alergia al contraste yodado"));

    // ---------- Dobles de prueba escritos a mano ----------

    /** Fake: pacientes existentes y médico que tiene a cargo a cada uno. */
    private static final class RegistroPacientesFalso implements IRegistroPacientes {
        private final Map<String, String> medicoDePaciente =
                Map.of(PACIENTE, MEDICO, PACIENTE_DE_OTRO, OTRO_MEDICO);

        @Override
        public boolean existePaciente(String idPaciente) {
            return medicoDePaciente.containsKey(idPaciente);
        }

        @Override
        public boolean esPacienteDelMedico(String idPaciente, String idMedico) {
            return idMedico.equals(medicoDePaciente.get(idPaciente));
        }
    }

    /** Espía: repositorio en memoria real que además cuenta las llamadas a guardar(). */
    private static final class RepositorioEspia extends SolicitudRepositoryEnMemoria {
        int vecesGuardado = 0;

        @Override
        public void guardar(SolicitudPruebaDiagnostica solicitud) {
            vecesGuardado++;
            super.guardar(solicitud);
        }
    }

    private final ICatalogoPruebas catalogo = new CatalogoPruebasEnMemoria(List.of(RX_TORAX, TAC_ABDOMINAL));
    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;

    private RepositorioEspia repositorio;
    private ISolicitudPruebasService service;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioEspia();
        service = new SolicitudPruebasServiceImpl(
                controlAcceso, new RegistroPacientesFalso(), catalogo, repositorio, RELOJ);
    }

    private static DatosSolicitud datosValidos() {
        return new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), "Tos persistente de 3 semanas",
                "Descartar neumonía", Prioridad.PREFERENTE);
    }

    private static DatosSolicitud conIndicacion(String indicacion) {
        return new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), indicacion, "Justificación", Prioridad.URGENTE);
    }

    private static DatosSolicitud conJustificacion(String justificacion) {
        return new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), "Indicación", justificacion, Prioridad.URGENTE);
    }

    private static DatosSolicitud conPaciente(String idPaciente) {
        return new DatosSolicitud(idPaciente, RX_TORAX.codigo(), "Indicación", "Justificación", Prioridad.URGENTE);
    }

    private static DatosSolicitud conTipo(String codigoTipo) {
        return new DatosSolicitud(PACIENTE, codigoTipo, "Indicación", "Justificación", Prioridad.URGENTE);
    }

    // =====================================================================
    @Nested
    @DisplayName("CA1 - Un médico registra una solicitud con indicación, justificación y prioridad válida")
    class CA1RegistroCorrecto {

        @Test
        @DisplayName("devuelve un identificador y el estado inicial PENDIENTE")
        void devuelveIdYEstadoInicial() {
            ResultadoSolicitud resultado = service.solicitarPrueba(MEDICO, datosValidos());

            assertNotNull(resultado.idSolicitud());
            assertTrue(resultado.idSolicitud().startsWith("SOL-"));
            assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado());
        }

        @ParameterizedTest(name = "prioridad {0}")
        @EnumSource(Prioridad.class)
        @DisplayName("acepta las tres prioridades del enunciado")
        void aceptaLasTresPrioridades(Prioridad prioridad) {
            DatosSolicitud datos = new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), "Indicación", "Justificación", prioridad);

            String id = service.solicitarPrueba(MEDICO, datos).idSolicitud();

            assertEquals(prioridad, repositorio.buscarPorId(id).orElseThrow().prioridad());
        }

        @Test
        @DisplayName("cada solicitud recibe un identificador distinto")
        void idsDistintos() {
            String id1 = service.solicitarPrueba(MEDICO, datosValidos()).idSolicitud();
            String id2 = service.solicitarPrueba(MEDICO, datosValidos()).idSolicitud();

            assertNotEquals(id1, id2);
            assertEquals(2, repositorio.vecesGuardado);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA2 - Valida campos obligatorios y conserva la solicitud asociada a paciente, médico y tipo")
    class CA2ValidacionYAsociacion {

        @Test
        @DisplayName("guarda la solicitud vinculada a paciente, médico prescriptor y tipo de prueba")
        void guardaSolicitudVinculada() {
            String id = service.solicitarPrueba(MEDICO, datosValidos()).idSolicitud();
            SolicitudPruebaDiagnostica guardada = repositorio.buscarPorId(id).orElseThrow();

            assertAll(
                    () -> assertEquals(PACIENTE, guardada.idPaciente()),
                    () -> assertEquals(MEDICO, guardada.idMedicoPrescriptor()),
                    () -> assertEquals(RX_TORAX.codigo(), guardada.codigoTipoPrueba()),
                    () -> assertEquals("Tos persistente de 3 semanas", guardada.indicacionClinica()),
                    () -> assertEquals("Descartar neumonía", guardada.justificacion()),
                    () -> assertEquals(Prioridad.PREFERENTE, guardada.prioridad()),
                    () -> assertEquals(AHORA, guardada.fechaSolicitud()),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, guardada.estado()));
        }

        @Test
        @DisplayName("elimina los espacios sobrantes de indicación y justificación")
        void normalizaEspacios() {
            DatosSolicitud datos = new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), "  Dolor torácico  ",
                    "\tSospecha de neumotórax\n", Prioridad.URGENTE);

            SolicitudPruebaDiagnostica guardada = repositorio
                    .buscarPorId(service.solicitarPrueba(MEDICO, datos).idSolicitud()).orElseThrow();

            assertEquals("Dolor torácico", guardada.indicacionClinica());
            assertEquals("Sospecha de neumotórax", guardada.justificacion());
        }

        @Test
        @DisplayName("rechaza datos nulos")
        void rechazaDatosNulos() {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, null));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @ParameterizedTest(name = "indicación = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t\n"})
        @DisplayName("indicación clínica obligatoria")
        void indicacionObligatoria(String indicacion) {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, conIndicacion(indicacion)));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @ParameterizedTest(name = "justificación = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t\n"})
        @DisplayName("justificación obligatoria")
        void justificacionObligatoria(String justificacion) {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, conJustificacion(justificacion)));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @ParameterizedTest(name = "paciente = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" "})
        @DisplayName("paciente obligatorio")
        void pacienteObligatorio(String idPaciente) {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, conPaciente(idPaciente)));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @ParameterizedTest(name = "tipo = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" "})
        @DisplayName("tipo de prueba obligatorio")
        void tipoObligatorio(String codigoTipo) {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, conTipo(codigoTipo)));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("prioridad obligatoria")
        void prioridadObligatoria() {
            DatosSolicitud datos = new DatosSolicitud(PACIENTE, RX_TORAX.codigo(), "Indicación", "Justificación", null);

            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, datos));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("rechaza un tipo de prueba que no está en el catálogo")
        void tipoFueraDeCatalogo() {
            assertThrows(IllegalArgumentException.class, () -> service.solicitarPrueba(MEDICO, conTipo("ECO-INVENTADA")));
            assertEquals(0, repositorio.vecesGuardado);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA3 - La solicitud queda disponible para citación y seguimiento")
    class CA3DisponibleParaGestion {

        @Test
        @DisplayName("aparece entre las solicitudes pendientes que consultará Admisión")
        void apareceEnPendientes() {
            String id = service.solicitarPrueba(MEDICO, datosValidos()).idSolicitud();

            assertTrue(repositorio.buscarPendientes().stream().anyMatch(s -> s.idSolicitud().equals(id)));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("CA4 - Un usuario sin permisos de médico no puede crear la solicitud")
    class CA4SinPermisos {

        @ParameterizedTest(name = "usuario = [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "ADM-1", "PAC-1"})
        @DisplayName("se rechaza con SecurityException y no se guarda nada")
        void usuarioNoMedicoRechazado(String idUsuario) {
            assertThrows(SecurityException.class, () -> service.solicitarPrueba(idUsuario, datosValidos()));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("se comprueban los permisos antes que los datos")
        void permisosAntesQueDatos() {
            // Con datos nulos, un no-médico debe recibir SecurityException, no IllegalArgumentException
            assertThrows(SecurityException.class, () -> service.solicitarPrueba("ADM-1", null));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("D-11 - Un médico solo solicita pruebas para pacientes a su cargo")
    class D11PacientesACargo {

        @Test
        @DisplayName("rechaza la solicitud para un paciente de otro médico")
        void pacienteDeOtroMedico() {
            assertThrows(SecurityException.class,
                    () -> service.solicitarPrueba(MEDICO, conPaciente(PACIENTE_DE_OTRO)));
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("el médico responsable sí puede solicitarla")
        void medicoResponsable() {
            assertEquals(EstadoSolicitud.PENDIENTE,
                    service.solicitarPrueba(OTRO_MEDICO, conPaciente(PACIENTE_DE_OTRO)).estado());
        }

        @Test
        @DisplayName("rechaza un paciente que no existe, con el mismo error que uno de otro médico")
        void pacienteInexistenteMismoErrorQueAjeno() {
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> service.solicitarPrueba(MEDICO, conPaciente(PACIENTE_INEXISTENTE)));
            SecurityException ajeno = assertThrows(SecurityException.class,
                    () -> service.solicitarPrueba(MEDICO, conPaciente(PACIENTE_DE_OTRO)));

            assertEquals(ajeno.getMessage(), inexistente.getMessage());
            assertEquals(0, repositorio.vecesGuardado);
        }

        @Test
        @DisplayName("el mensaje de error no contiene el identificador del paciente")
        void mensajeSinIdPaciente() {
            SecurityException error = assertThrows(SecurityException.class,
                    () -> service.solicitarPrueba(MEDICO, conPaciente(PACIENTE_DE_OTRO)));

            assertFalse(error.getMessage().contains(PACIENTE_DE_OTRO));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Consulta del catálogo para el formulario del cliente")
    class ConsultaCatalogo {

        @Test
        @DisplayName("devuelve los tipos de prueba del catálogo")
        void devuelveTipos() {
            assertEquals(List.of(RX_TORAX, TAC_ABDOMINAL), service.consultarCatalogo());
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Mejora - Se devuelven los requisitos de la prueba al médico")
    class RequisitosDevueltos {

        @Test
        @DisplayName("prueba con contraste: devuelve preparación, contraste, consentimiento y seguridad")
        void pruebaConRequisitos() {
            RequisitosPrueba req = service.solicitarPrueba(MEDICO, conTipo(TAC_ABDOMINAL.codigo())).requisitos();

            assertAll(
                    () -> assertEquals("Ayuno de 6 horas", req.preparacionPrevia()),
                    () -> assertTrue(req.requiereContraste()),
                    () -> assertTrue(req.requiereConsentimiento()),
                    () -> assertEquals("Comprobar alergia al contraste yodado", req.requisitosSeguridad()));
        }

        @Test
        @DisplayName("prueba sin requisitos especiales: no devuelve avisos")
        void pruebaSinRequisitos() {
            RequisitosPrueba req = service.solicitarPrueba(MEDICO, datosValidos()).requisitos();

            assertAll(
                    () -> assertTrue(req.preparacionPrevia().isEmpty()),
                    () -> assertFalse(req.requiereContraste()),
                    () -> assertFalse(req.requiereConsentimiento()),
                    () -> assertTrue(req.requisitosSeguridad().isEmpty()));
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Construcción del servicio")
    class Construccion {

        @Test
        @DisplayName("rechaza dependencias nulas")
        void dependenciasNulas() {
            RegistroPacientesFalso registro = new RegistroPacientesFalso();
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceImpl(null, registro, catalogo, repositorio, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceImpl(controlAcceso, null, catalogo, repositorio, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceImpl(controlAcceso, registro, null, repositorio, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceImpl(controlAcceso, registro, catalogo, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new SolicitudPruebasServiceImpl(controlAcceso, registro, catalogo, repositorio, null)));
        }
    }
}
