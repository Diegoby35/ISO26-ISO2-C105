package es.uclm.esi.iso2.servidor.medico.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del servidor del CU18 (sub-issue #112), agrupados por criterio de aceptación y decisión de la issue
 * #35. Clases de equivalencia, valores límite (4.000 caracteres) y conjetura de errores. "Ahora" es siempre
 * el 20/11/2026 a las 10:00 (reloj fijo). PAC-1 está a cargo de MED-1; PAC-2, de MED-2, y PAC-3, de los dos.
 */
@DisplayName("CU18 - Creación de informes")
class CreacionInformesServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDate AYER = AHORA.toLocalDate().minusDays(1);
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    private static final String ERROR_ACCESO = "La prueba indicada no existe o no es de un paciente a su cargo";

    private static final ICatalogoPruebas CATALOGO = new CatalogoPruebasEnMemoria(List.of(
            new TipoPrueba("RX", "Radiografía", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno())));

    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;
    private final IRegistroPacientes pacientes = new RegistroPacientesEnMemoria(Map.of(
            "PAC-1", Set.of(MEDICO), "PAC-2", Set.of(OTRO_MEDICO), "PAC-3", Set.of(MEDICO, OTRO_MEDICO)));
    private ICitaRepository citas;
    private ISolicitudRepository solicitudes;
    private IRealizacionRepository realizaciones;
    private IInformeRepository informes;
    private CreacionInformesServiceImpl servicio;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        realizaciones = new RealizacionRepositoryEnMemoria();
        informes = new InformeRepositoryEnMemoria();
        servicio = new CreacionInformesServiceImpl(controlAcceso, pacientes, citas, solicitudes, CATALOGO,
                realizaciones, informes, RELOJ);
        solicitud("SOL-RX", "RX", EstadoSolicitud.REALIZADA);
        prueba("CITA-RX", "PAC-1", EstadoCita.REALIZADA, "SOL-RX", true);
    }

    private void solicitud(String id, String tipo, EstadoSolicitud estado) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(id, "PAC-1", MEDICO, tipo, "Indicación", "Justificación",
                Prioridad.ORDINARIA, AYER.minusDays(5).atTime(9, 0), estado));
    }

    private void prueba(String id, String paciente, EstadoCita estado, String idSolicitud, boolean conRealizacion) {
        citas.guardar(new Cita(id, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", AYER.atTime(10, 0),
                estado, idSolicitud));
        if (conRealizacion) {
            realizaciones.guardar(new RegistroRealizacion(id, idSolicitud, MEDICO, AYER.atTime(10, 20), null,
                    false, false));
        }
    }

    private static DatosInforme completo(String idCita) {
        return new DatosInforme(idCita, "Sin alteraciones", "Estudio normal", "Ninguna");
    }

    private ResultadoInforme firmado(String idCita) {
        servicio.guardarBorrador(MEDICO, completo(idCita));
        return servicio.firmarInforme(MEDICO, idCita);
    }

    private EstadoSolicitud estadoSolicitud(String idSolicitud) {
        return solicitudes.buscarPorId(idSolicitud).orElseThrow().estado();
    }

    @Nested
    @DisplayName("Permisos: solo un médico autorizado")
    class Permisos {

        @Test
        @DisplayName("I01: un usuario nulo, en blanco o que no es médico no puede hacer ninguna operación")
        void usuarioNoAutorizado() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPrueba(null, "CITA-RX")),
                    () -> assertThrows(SecurityException.class, () -> servicio.guardarBorrador("  ", completo("CITA-RX"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.firmarInforme("ADMVO-1", "CITA-RX")),
                    () -> assertThrows(SecurityException.class, () -> servicio.crearNuevaVersion("PAC-1", "CITA-RX")),
                    () -> assertTrue(informes.buscarPorCita("CITA-RX").isEmpty()));
        }

        @Test
        @DisplayName("I02: los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.guardarBorrador("ADMVO-1", null));
        }
    }

    @Nested
    @DisplayName("CA1: solo se puede crear el informe de una prueba realizada de sus pacientes")
    class PruebaRealizadaDeSusPacientes {

        @Test
        @DisplayName("I03: una prueba de un paciente que no está a su cargo y una que no existe dan el mismo error")
        void pacienteNoACargo() {
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.guardarBorrador(OTRO_MEDICO, completo("CITA-RX")));
            SecurityException noExiste = assertThrows(SecurityException.class,
                    () -> servicio.consultarPrueba(MEDICO, "CITA-NO"));
            // Comprobar
            assertAll(
                    () -> assertEquals(ERROR_ACCESO, ajena.getMessage()),
                    () -> assertEquals(ERROR_ACCESO, noExiste.getMessage()),
                    () -> assertTrue(informes.buscarPorCita("CITA-RX").isEmpty()));
        }

        @Test
        @DisplayName("I04: faltan los datos o la cita, o la cita es de una consulta")
        void datosDeLaCita() {
            // Preparar
            citas.guardar(new Cita("CITA-CONS", "PAC-1", TipoCita.CONSULTA, MEDICO, null, AYER.atTime(9, 0),
                    EstadoCita.REALIZADA));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.guardarBorrador(MEDICO, null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.guardarBorrador(MEDICO, completo(null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarPrueba(MEDICO, " ")),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.consultarPrueba(MEDICO, "CITA-CONS")));
        }

        @Test
        @DisplayName("I05: una prueba programada o cancelada no se puede informar")
        void pruebaNoRealizada() {
            // Preparar
            solicitud("SOL-P", "RX", EstadoSolicitud.CITADA);
            prueba("CITA-PROG", "PAC-1", EstadoCita.PROGRAMADA, "SOL-P", false);
            prueba("CITA-CANC", "PAC-1", EstadoCita.CANCELADA, "SOL-P", false);
            // Ejecutar
            IllegalStateException programada = assertThrows(IllegalStateException.class,
                    () -> servicio.guardarBorrador(MEDICO, completo("CITA-PROG")));
            // Comprobar
            assertAll(
                    () -> assertEquals("Solo se puede informar una prueba realizada; la cita está PROGRAMADA",
                            programada.getMessage()),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-CANC")),
                    () -> assertTrue(informes.buscarPorCita("CITA-PROG").isEmpty()));
        }

        @Test
        @DisplayName("I06: una prueba sin registro de realización, sin solicitud o de un tipo fuera del catálogo")
        void pruebaRealizadaIncompleta() {
            // Preparar
            solicitud("SOL-XX", "XX", EstadoSolicitud.REALIZADA);
            prueba("CITA-SIN-REG", "PAC-1", EstadoCita.REALIZADA, "SOL-RX", false);
            prueba("CITA-SIN-SOL", "PAC-1", EstadoCita.REALIZADA, "SOL-NO", true);
            prueba("CITA-XX", "PAC-1", EstadoCita.REALIZADA, "SOL-XX", true);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-SIN-REG")),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-SIN-SOL")),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-XX")));
        }

        @Test
        @DisplayName("I20: cita, realización y solicitud deben cuadrar: la solicitud REALIZADA o INFORMADA y la misma en los tres")
        void estadosIncoherentes() {
            // Preparar: una cita realizada cuya solicitud no avanzó, otra con la solicitud cancelada y otra cuya
            // realización se registró para otra solicitud
            solicitud("SOL-CITADA", "RX", EstadoSolicitud.CITADA);
            solicitud("SOL-CANC", "RX", EstadoSolicitud.CANCELADA);
            prueba("CITA-SOL-CITADA", "PAC-1", EstadoCita.REALIZADA, "SOL-CITADA", true);
            prueba("CITA-SOL-CANC", "PAC-1", EstadoCita.REALIZADA, "SOL-CANC", true);
            prueba("CITA-CRUZADA", "PAC-1", EstadoCita.REALIZADA, "SOL-RX", false);
            realizaciones.guardar(new RegistroRealizacion("CITA-CRUZADA", "SOL-OTRA", MEDICO, AYER.atTime(10, 20),
                    null, false, false));
            // Ejecutar
            IllegalStateException citada = assertThrows(IllegalStateException.class,
                    () -> servicio.guardarBorrador(MEDICO, completo("CITA-SOL-CITADA")));
            // Comprobar
            assertAll(
                    () -> assertEquals("La solicitud de la prueba no está realizada; está CITADA", citada.getMessage()),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-SOL-CANC")),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(MEDICO, "CITA-CRUZADA")),
                    () -> assertTrue(informes.buscarPorCita("CITA-SOL-CITADA").isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA2: el informe contiene hallazgos, conclusión y recomendaciones (borrador)")
    class Borrador {

        @Test
        @DisplayName("I07: el primer borrador es la versión 1, sin espacios, y no cambia la solicitud")
        void primerBorrador() {
            // Ejecutar
            ResultadoInforme resultado = servicio.guardarBorrador(" " + MEDICO + " ",
                    new DatosInforme(" CITA-RX ", " Sin alteraciones ", "Estudio normal", "Ninguna"));
            Informe informe = resultado.actual();
            // Comprobar
            assertAll(
                    () -> assertEquals(1, resultado.versiones().size()),
                    () -> assertEquals(1, informe.version()),
                    () -> assertEquals(EstadoInforme.BORRADOR, informe.estado()),
                    () -> assertEquals("Sin alteraciones", informe.hallazgos()),
                    () -> assertEquals("SOL-RX", informe.idSolicitud()),
                    () -> assertEquals("PAC-1", informe.idPaciente()),
                    () -> assertEquals(MEDICO, informe.idMedico()),
                    () -> assertEquals(AHORA, informe.fechaActualizacion()),
                    () -> assertNull(informe.fechaFirma()),
                    () -> assertTrue(informe.idInforme().startsWith("INF-")),
                    () -> assertTrue(resultado.editable()),
                    () -> assertTrue(resultado.versionCreada()),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-RX")));
        }

        @Test
        @DisplayName("I08: un borrador incompleto se guarda; los apartados en blanco quedan a null")
        void borradorIncompleto() {
            // Ejecutar
            Informe informe = servicio.guardarBorrador(MEDICO,
                    new DatosInforme("CITA-RX", "Hallazgos", "   ", null)).actual();
            // Comprobar
            assertAll(
                    () -> assertEquals("Hallazgos", informe.hallazgos()),
                    () -> assertNull(informe.conclusion()),
                    () -> assertNull(informe.recomendaciones()),
                    () -> assertFalse(informe.completo()));
        }

        @Test
        @DisplayName("I09 (VL): cada apartado admite 4.000 caracteres y rechaza 4.001")
        void longitudMaxima() {
            // Preparar
            String limite = "x".repeat(ICreacionInformesService.MAX_TEXTO);
            String excedido = limite + "x";
            // Ejecutar y comprobar
            assertAll(
                    () -> assertDoesNotThrow(() -> servicio.guardarBorrador(MEDICO,
                            new DatosInforme("CITA-RX", limite, limite, limite))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.guardarBorrador(MEDICO,
                            new DatosInforme("CITA-RX", excedido, null, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.guardarBorrador(MEDICO,
                            new DatosInforme("CITA-RX", null, excedido, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.guardarBorrador(MEDICO,
                            new DatosInforme("CITA-RX", null, null, excedido))),
                    () -> assertEquals(limite, informes.buscarPorCita("CITA-RX").get(0).hallazgos()));
        }

        @Test
        @DisplayName("I10: guardar otra vez actualiza el mismo borrador, sin crear otra versión")
        void actualizarBorrador() {
            // Preparar
            String id = servicio.guardarBorrador(MEDICO, new DatosInforme("CITA-RX", "Primero", null, null))
                    .actual().idInforme();
            // Ejecutar
            ResultadoInforme resultado = servicio.guardarBorrador(MEDICO, completo("CITA-RX"));
            // Comprobar
            assertAll(
                    () -> assertEquals(1, resultado.versiones().size()),
                    () -> assertEquals(id, resultado.actual().idInforme()),
                    () -> assertEquals("Sin alteraciones", resultado.actual().hallazgos()),
                    () -> assertFalse(resultado.versionCreada()));
        }
    }

    @Nested
    @DisplayName("Firma del informe")
    class Firma {

        @Test
        @DisplayName("I11: firmar un borrador completo lo cierra con la fecha de firma y la solicitud pasa a INFORMADA")
        void firmar() {
            // Ejecutar
            ResultadoInforme resultado = firmado("CITA-RX");
            Informe informe = resultado.actual();
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoInforme.FIRMADO, informe.estado()),
                    () -> assertEquals(AHORA, informe.fechaFirma()),
                    () -> assertEquals(MEDICO, informe.idMedico()),
                    () -> assertEquals(EstadoSolicitud.INFORMADA, resultado.estadoSolicitud()),
                    () -> assertEquals(EstadoSolicitud.INFORMADA, estadoSolicitud("SOL-RX")),
                    () -> assertFalse(resultado.editable()),
                    () -> assertTrue(resultado.versionable()),
                    () -> assertFalse(resultado.versionCreada()));
        }

        @Test
        @DisplayName("I12: sin alguno de los tres apartados no se firma y sigue en borrador")
        void firmarIncompleto() {
            // Preparar
            servicio.guardarBorrador(MEDICO, new DatosInforme("CITA-RX", "Hallazgos", "Conclusión", " "));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.firmarInforme(MEDICO, "CITA-RX")),
                    () -> assertEquals(EstadoInforme.BORRADOR, informes.buscarPorCita("CITA-RX").get(0).estado()),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-RX")));
        }

        @Test
        @DisplayName("I13: no se puede firmar si todavía no hay borrador")
        void firmarSinBorrador() {
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> servicio.firmarInforme(MEDICO, "CITA-RX"));
        }
    }

    @Nested
    @DisplayName("Decisión: un informe firmado queda cerrado y solo se versiona")
    class Versiones {

        @Test
        @DisplayName("I14: un informe firmado no se modifica ni se vuelve a firmar")
        void firmadoCerrado() {
            // Preparar
            Informe original = firmado("CITA-RX").actual();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.guardarBorrador(MEDICO, new DatosInforme("CITA-RX", "Otro", "Otra", "Otras"))),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.firmarInforme(MEDICO, "CITA-RX")),
                    () -> assertEquals(List.of(original), informes.buscarPorCita("CITA-RX")));
        }

        @Test
        @DisplayName("I15: la nueva versión es un borrador con el mismo contenido que apunta al firmado, que no cambia")
        void nuevaVersion() {
            // Preparar
            Informe v1 = firmado("CITA-RX").actual();
            // Ejecutar
            ResultadoInforme resultado = servicio.crearNuevaVersion(MEDICO, "CITA-RX");
            Informe v2 = resultado.actual();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(v1, v2), resultado.versiones()),
                    () -> assertEquals(2, v2.version()),
                    () -> assertEquals(EstadoInforme.BORRADOR, v2.estado()),
                    () -> assertEquals(v1.idInforme(), v2.idInformeAnterior()),
                    () -> assertEquals(v1.conclusion(), v2.conclusion()),
                    () -> assertFalse(v1.idInforme().equals(v2.idInforme())),
                    () -> assertTrue(resultado.versionCreada()),
                    () -> assertTrue(resultado.editable()));
        }

        @Test
        @DisplayName("I16: no hay nueva versión de un borrador ni de una prueba sin informe")
        void nuevaVersionNoPermitida() {
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> servicio.crearNuevaVersion(MEDICO, "CITA-RX"));
            servicio.guardarBorrador(MEDICO, completo("CITA-RX"));
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> servicio.crearNuevaVersion(MEDICO, "CITA-RX")),
                    () -> assertEquals(1, informes.buscarPorCita("CITA-RX").size()));
        }

        @Test
        @DisplayName("I17: al firmar la versión 2 las dos quedan firmadas y la solicitud sigue INFORMADA")
        void firmarSegundaVersion() {
            // Preparar
            firmado("CITA-RX");
            servicio.crearNuevaVersion(MEDICO, "CITA-RX");
            servicio.guardarBorrador(MEDICO, new DatosInforme("CITA-RX", "Corregido", "Estudio normal", "Ninguna"));
            // Ejecutar
            ResultadoInforme resultado = servicio.firmarInforme(MEDICO, "CITA-RX");
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.versiones().stream().allMatch(Informe::firmado)),
                    () -> assertEquals("Corregido", resultado.actual().hallazgos()),
                    () -> assertEquals(resultado.actual(), resultado.vigente()),
                    () -> assertEquals("Sin alteraciones", resultado.versiones().get(0).hallazgos()),
                    () -> assertEquals(EstadoSolicitud.INFORMADA, estadoSolicitud("SOL-RX")));
        }

        @Test
        @DisplayName("I21: mientras la nueva versión es borrador, sigue vigente la última firmada; sin firmar no hay vigente")
        void informeVigente() {
            // Preparar
            ResultadoInforme sinFirmar = servicio.guardarBorrador(MEDICO, completo("CITA-RX"));
            Informe v1 = servicio.firmarInforme(MEDICO, "CITA-RX").actual();
            // Ejecutar
            ResultadoInforme enCorreccion = servicio.crearNuevaVersion(MEDICO, "CITA-RX");
            // Comprobar
            assertAll(
                    () -> assertNull(sinFirmar.vigente()),
                    () -> assertEquals(v1, enCorreccion.vigente()),
                    () -> assertEquals(2, enCorreccion.actual().version()),
                    () -> assertEquals(EstadoSolicitud.INFORMADA, enCorreccion.estadoSolicitud()));
        }
    }

    @Nested
    @DisplayName("Borradores del autor: con un paciente a cargo de dos médicos")
    class BorradoresDelAutor {

        @BeforeEach
        void pruebaCompartida() {
            solicitud("SOL-COMP", "RX", EstadoSolicitud.REALIZADA);
            prueba("CITA-COMP", "PAC-3", EstadoCita.REALIZADA, "SOL-COMP", true);
            servicio.guardarBorrador(MEDICO, new DatosInforme("CITA-COMP", "Borrador privado", null, null));
        }

        @Test
        @DisplayName("I24: otro médico a cargo ve la prueba y quién redacta, pero no el contenido del borrador")
        void otroMedicoNoVeElBorrador() {
            // Ejecutar
            ResultadoInforme otro = servicio.consultarPrueba(OTRO_MEDICO, "CITA-COMP");
            ResultadoInforme autor = servicio.consultarPrueba(MEDICO, "CITA-COMP");
            // Comprobar
            assertAll(
                    () -> assertTrue(otro.versiones().isEmpty()),
                    () -> assertEquals(MEDICO, otro.autorBorradorAjeno()),
                    () -> assertFalse(otro.editable()),
                    () -> assertFalse(otro.versionable()),
                    () -> assertNull(otro.vigente()),
                    () -> assertEquals("Borrador privado", autor.actual().hallazgos()),
                    () -> assertNull(autor.autorBorradorAjeno()),
                    () -> assertTrue(autor.editable()));
        }

        @Test
        @DisplayName("I25: otro médico no puede modificar ni firmar el borrador, ni crear otro; nada cambia")
        void otroMedicoNoLoToca() {
            // Preparar
            Informe antes = informes.buscarPorCita("CITA-COMP").get(0);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.guardarBorrador(OTRO_MEDICO, completo("CITA-COMP"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.firmarInforme(OTRO_MEDICO, "CITA-COMP")),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.crearNuevaVersion(OTRO_MEDICO, "CITA-COMP")),
                    () -> assertEquals(List.of(antes), informes.buscarPorCita("CITA-COMP")),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-COMP")));
        }

        @Test
        @DisplayName("I26: una vez firmado, cualquier médico a cargo ve el vigente y puede corregirlo; ese borrador es suyo")
        void nuevaVersionDeOtroMedico() {
            // Preparar
            servicio.guardarBorrador(MEDICO, completo("CITA-COMP"));
            Informe v1 = servicio.firmarInforme(MEDICO, "CITA-COMP").actual();
            // Ejecutar
            ResultadoInforme otro = servicio.consultarPrueba(OTRO_MEDICO, "CITA-COMP");
            ResultadoInforme correccion = servicio.crearNuevaVersion(OTRO_MEDICO, "CITA-COMP");
            ResultadoInforme autorOriginal = servicio.consultarPrueba(MEDICO, "CITA-COMP");
            // Comprobar
            assertAll(
                    () -> assertEquals(v1, otro.vigente()),
                    () -> assertTrue(otro.versionable()),
                    () -> assertEquals(OTRO_MEDICO, correccion.actual().idMedico()),
                    () -> assertTrue(correccion.editable()),
                    () -> assertEquals(OTRO_MEDICO, autorOriginal.autorBorradorAjeno()),
                    () -> assertEquals(List.of(v1), autorOriginal.versiones()),
                    () -> assertEquals(v1, autorOriginal.vigente()),
                    () -> assertThrows(SecurityException.class, () -> servicio.firmarInforme(MEDICO, "CITA-COMP")));
        }
    }

    @Nested
    @DisplayName("Operaciones a la vez sobre la misma prueba")
    class Concurrencia {

        /** Lanza la misma operación desde varios hilos a la vez y devuelve cuántas terminaron sin error. */
        private int aLaVez(int hilos, Runnable operacion) throws InterruptedException {
            ExecutorService ejecutor = Executors.newFixedThreadPool(hilos);
            CountDownLatch salida = new CountDownLatch(1);
            AtomicInteger correctas = new AtomicInteger();
            for (int i = 0; i < hilos; i++) {
                ejecutor.execute(() -> {
                    try {
                        salida.await();
                        operacion.run();
                        correctas.incrementAndGet();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } catch (IllegalStateException e) {
                        // Esperado para las que llegan tarde
                    }
                });
            }
            salida.countDown();
            ejecutor.shutdown();
            assertTrue(ejecutor.awaitTermination(10, TimeUnit.SECONDS));
            return correctas.get();
        }

        @Test
        @DisplayName("I22: varios primeros borradores a la vez dejan una sola versión 1, también con dos instancias del servicio")
        void borradoresALaVez() throws InterruptedException {
            // Preparar: otra instancia del servicio sobre los mismos repositorios
            CreacionInformesServiceImpl otraInstancia = new CreacionInformesServiceImpl(controlAcceso, pacientes,
                    citas, solicitudes, CATALOGO, realizaciones, informes, RELOJ);
            AtomicInteger turno = new AtomicInteger();
            // Ejecutar
            aLaVez(8, () -> (turno.getAndIncrement() % 2 == 0 ? servicio : otraInstancia)
                    .guardarBorrador(MEDICO, completo("CITA-RX")));
            // Comprobar
            assertEquals(1, informes.buscarPorCita("CITA-RX").size());
        }

        @Test
        @DisplayName("I23: dos firmas o dos nuevas versiones a la vez: solo una sale bien y no hay dos borradores")
        void firmasYVersionesALaVez() throws InterruptedException {
            // Preparar
            servicio.guardarBorrador(MEDICO, completo("CITA-RX"));
            // Ejecutar
            int firmas = aLaVez(2, () -> servicio.firmarInforme(MEDICO, "CITA-RX"));
            int versiones = aLaVez(2, () -> servicio.crearNuevaVersion(MEDICO, "CITA-RX"));
            // Comprobar
            assertAll(
                    () -> assertEquals(1, firmas),
                    () -> assertEquals(1, versiones),
                    () -> assertEquals(2, informes.buscarPorCita("CITA-RX").size()));
        }
    }

    @Nested
    @DisplayName("Consulta de la prueba")
    class Consulta {

        @Test
        @DisplayName("I18: una prueba sin informe muestra la realización y se puede escribir")
        void sinInforme() {
            // Ejecutar
            ResultadoInforme resultado = servicio.consultarPrueba(MEDICO, "CITA-RX");
            // Comprobar
            assertAll(
                    () -> assertEquals("CITA-RX", resultado.idCita()),
                    () -> assertEquals("Radiografía", resultado.nombreTipoPrueba()),
                    () -> assertEquals("RX", resultado.codigoTipoPrueba()),
                    () -> assertEquals(AYER.atTime(10, 0), resultado.fechaHoraCita()),
                    () -> assertEquals(AYER.atTime(10, 20), resultado.realizacion().fechaHora()),
                    () -> assertNull(resultado.actual()),
                    () -> assertTrue(resultado.editable()),
                    () -> assertFalse(resultado.versionable()));
        }
    }

    @Nested
    @DisplayName("Construcción del servicio y del informe")
    class Construccion {

        @Test
        @DisplayName("I19: el servicio exige todas sus dependencias")
        void dependenciasObligatorias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new CreacionInformesServiceImpl(null,
                            pacientes, citas, solicitudes, CATALOGO, realizaciones, informes, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new CreacionInformesServiceImpl(
                            controlAcceso, pacientes, citas, solicitudes, CATALOGO, realizaciones, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new CreacionInformesServiceImpl(
                            controlAcceso, pacientes, citas, solicitudes, CATALOGO, realizaciones, informes, null)));
        }
    }
}
