package es.uclm.esi.iso2.servidor.medico.consultainformes;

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
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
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
import es.uclm.esi.iso2.servidor.integracion.pacs.EstudioImagen;
import es.uclm.esi.iso2.servidor.integracion.pacs.IRisPacs;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsSimulado;
import es.uclm.esi.iso2.servidor.integracion.pacs.SerieImagen;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.paciente.BajaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del servidor del CU19 (sub-issue #114), agrupados por criterio de aceptación de la issue #36 y por la
 * D-42. Clases de equivalencia, valores límite (extremos del intervalo de fechas) y conjetura de errores. "Hoy" es
 * el 07/12/2026 (reloj fijo). PAC-1 está a cargo de MED-1; PAC-2, de MED-2, y PAC-3, de los dos.
 */
@DisplayName("CU19 - Consulta de informes e imágenes")
class ConsultaInformesServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);
    private static final Clock RELOJ = Clock.fixed(HOY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";

    private static final ICatalogoPruebas CATALOGO = new CatalogoPruebasEnMemoria(List.of(
            new TipoPrueba("RX", "Radiografía", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("ECO", "Ecografía", Modalidad.ECOGRAFIA, RequisitosPrueba.ninguno())));

    private final IControlAccesoMedico controlAcceso = Set.of(MEDICO, OTRO_MEDICO)::contains;
    private IPacienteRepository pacientes;
    private ICitaRepository citas;
    private ISolicitudRepository solicitudes;
    private IRealizacionRepository realizaciones;
    private IInformeRepository informes;
    private RisPacsSimulado risPacs;
    private ConsultaInformesServiceImpl servicio;

    @BeforeEach
    void preparar() {
        pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        realizaciones = new RealizacionRepositoryEnMemoria();
        informes = new InformeRepositoryEnMemoria();
        risPacs = new RisPacsSimulado();
        servicio = new ConsultaInformesServiceImpl(controlAcceso, pacientes, citas, solicitudes, realizaciones,
                informes, CATALOGO, risPacs);
    }

    /** Prueba realizada del paciente, con su solicitud, su cita y su registro de realización (CU20). */
    private void prueba(String idCita, String idPaciente, String tipo, LocalDateTime realizada) {
        String idSolicitud = "SOL-" + idCita;
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, idPaciente, MEDICO, tipo, "Indicación",
                "Justificación", Prioridad.ORDINARIA, realizada.minusDays(10), EstadoSolicitud.INFORMADA));
        citas.guardar(new Cita(idCita, idPaciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                realizada.minusMinutes(10), EstadoCita.REALIZADA, idSolicitud));
        realizaciones.guardar(new RegistroRealizacion(idCita, idSolicitud, MEDICO, realizada, null, false, false));
    }

    private Informe informe(String idCita, int version, boolean firmado) {
        Cita cita = citas.buscarPorId(idCita).orElseThrow();
        LocalDateTime fecha = HOY.atTime(8, 0).plusMinutes(version);
        Informe informe = new Informe("INF-" + idCita + "-" + version, idCita, cita.getIdSolicitud(),
                cita.getIdPaciente(), version, version == 1 ? null : "INF-" + idCita + "-" + (version - 1),
                firmado ? EstadoInforme.FIRMADO : EstadoInforme.BORRADOR, "Hallazgos v" + version,
                "Conclusión v" + version, "Recomendaciones v" + version, MEDICO, fecha, firmado ? fecha : null);
        informes.guardar(informe);
        return informe;
    }

    private void informada(String idCita, String idPaciente, String tipo, LocalDateTime realizada) {
        prueba(idCita, idPaciente, tipo, realizada);
        informe(idCita, 1, true);
    }

    private static List<String> citasDe(List<ResumenInforme> resumenes) {
        return resumenes.stream().map(ResumenInforme::idCita).toList();
    }

    private EstudioImagen estudio(String idCita, String idPaciente) {
        return new EstudioImagen("1.2.3." + idCita, idCita, idPaciente, Modalidad.RADIOGRAFIA, HOY.atTime(9, 0),
                "Estudio", List.of(new SerieImagen("1.2.3." + idCita + ".1", 1, "PA", 1),
                        new SerieImagen("1.2.3." + idCita + ".2", 2, "Lateral", 2)));
    }

    @Nested
    @DisplayName("CA1 - Un médico solo accede a informes e imágenes de sus pacientes")
    class SoloSusPacientes {

        @ParameterizedTest(name = "médico «{0}»")
        @NullSource
        @ValueSource(strings = {"", "   ", "MED-9", "med-1"})
        @DisplayName("Un usuario que no es un médico autorizado no puede buscar, abrir ni ver imágenes")
        void medicoNoAutorizado(String medico) {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            assertEquals(ConsultaInformesServiceImpl.SIN_PERMISO, assertThrows(SecurityException.class,
                    () -> servicio.buscarInformes(medico, FiltroInformes.ninguno())).getMessage());
            assertEquals(ConsultaInformesServiceImpl.SIN_PERMISO, assertThrows(SecurityException.class,
                    () -> servicio.consultarInforme(medico, "C1")).getMessage());
            assertEquals(ConsultaInformesServiceImpl.SIN_PERMISO, assertThrows(SecurityException.class,
                    () -> servicio.consultarImagenes(medico, "C1")).getMessage());
        }

        @Test
        @DisplayName("Sin filtro, cada médico ve solo los informes de los pacientes que tiene a su cargo")
        void soloSusPacientes() {
            informada("C1", "PAC-1", "RX", HOY.minusDays(1).atTime(9, 0));
            informada("C2", "PAC-2", "RX", HOY.minusDays(2).atTime(9, 0));
            informada("C3", "PAC-3", "RX", HOY.minusDays(3).atTime(9, 0));

            assertEquals(List.of("C1", "C3"), citasDe(servicio.buscarInformes(MEDICO, null)));
            assertEquals(List.of("C2", "C3"), citasDe(servicio.buscarInformes(OTRO_MEDICO, FiltroInformes.ninguno())));
        }

        @ParameterizedTest(name = "paciente {0}")
        @ValueSource(strings = {"PAC-2", "PAC-9"})
        @DisplayName("Filtrar por un paciente ajeno o inexistente se rechaza sin decir cuál de los dos es")
        void filtroPacienteAjeno(String paciente) {
            informada("C2", "PAC-2", "RX", HOY.atTime(9, 0));
            SecurityException error = assertThrows(SecurityException.class,
                    () -> servicio.buscarInformes(MEDICO, new FiltroInformes(paciente, null, null, null)));
            assertEquals(ConsultaInformesServiceImpl.PACIENTE_AJENO, error.getMessage());
        }

        @ParameterizedTest(name = "cita {0}")
        @ValueSource(strings = {"C2", "NO-EXISTE"})
        @DisplayName("Abrir el informe o las imágenes de una prueba ajena o inexistente se rechaza igual")
        void pruebaAjena(String cita) {
            informada("C2", "PAC-2", "RX", HOY.atTime(9, 0));
            risPacs.registrarEstudio(estudio("C2", "PAC-2"));
            assertEquals(ConsultaInformesServiceImpl.PRUEBA_AJENA, assertThrows(SecurityException.class,
                    () -> servicio.consultarInforme(MEDICO, cita)).getMessage());
            assertEquals(ConsultaInformesServiceImpl.PRUEBA_AJENA, assertThrows(SecurityException.class,
                    () -> servicio.consultarImagenes(MEDICO, cita)).getMessage());
        }

        @ParameterizedTest(name = "cita «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  "})
        @DisplayName("Abrir un informe sin indicar la prueba es un dato no válido")
        void sinCita(String cita) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarInforme(MEDICO, cita));
            assertEquals("Indique la cita de la prueba", error.getMessage());
        }

        @Test
        @DisplayName("Un paciente compartido lo ven los dos médicos y los identificadores se limpian de espacios")
        void pacienteCompartido() {
            informada("C3", "PAC-3", "RX", HOY.atTime(9, 0));
            assertEquals("INF-C3-1", servicio.consultarInforme(" " + OTRO_MEDICO + " ", " C3 ").informe().idInforme());
            assertEquals("INF-C3-1", servicio.consultarInforme(MEDICO, "C3").informe().idInforme());
        }
    }

    @Nested
    @DisplayName("CA2 - Se puede filtrar por paciente, fecha y tipo de prueba")
    class Filtros {

        @BeforeEach
        void datos() {
            informada("C1", "PAC-1", "RX", LocalDate.of(2026, 12, 1).atTime(9, 0));
            informada("C2", "PAC-1", "ECO", LocalDate.of(2026, 12, 3).atTime(9, 0));
            informada("C3", "PAC-3", "RX", LocalDate.of(2026, 12, 5).atTime(23, 59));
        }

        @Test
        @DisplayName("Los resultados salen de la prueba más reciente a la más antigua")
        void orden() {
            assertEquals(List.of("C3", "C2", "C1"), citasDe(servicio.buscarInformes(MEDICO, FiltroInformes.ninguno())));
        }

        @Test
        @DisplayName("Por paciente: solo sus informes (con espacios alrededor también)")
        void porPaciente() {
            assertEquals(List.of("C2", "C1"),
                    citasDe(servicio.buscarInformes(MEDICO, new FiltroInformes(" PAC-1 ", null, null, null))));
        }

        @Test
        @DisplayName("Por tipo de prueba: solo los de ese código del catálogo")
        void porTipo() {
            assertEquals(List.of("C3", "C1"),
                    citasDe(servicio.buscarInformes(MEDICO, new FiltroInformes(null, null, null, "RX"))));
        }

        @Test
        @DisplayName("Un tipo de prueba que no está en el catálogo es un dato no válido")
        void tipoInexistente() {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> servicio.buscarInformes(MEDICO, new FiltroInformes(null, null, null, "TAC")));
            assertEquals("El tipo de prueba «TAC» no está en el catálogo", error.getMessage());
        }

        @ParameterizedTest(name = "desde {0} hasta {1} → {2}")
        @CsvSource(delimiter = ';', nullValues = "-", value = {
            "2026-12-03; 2026-12-03; C2",          // un solo día, los dos extremos incluidos
            "2026-12-02; 2026-12-04; C2",          // intervalo que solo contiene el 03
            "2026-12-04; -; C3",                   // solo desde
            "-; 2026-12-01; C1",                   // solo hasta (límite: el mismo día)
            "2026-12-05; 2026-12-05; C3",          // una prueba a las 23:59 cuenta en su día
            "2026-12-06; -; ''"                    // límite: el día siguiente al último ya no tiene nada
        })
        @DisplayName("Por intervalo de fechas de realización, con los extremos incluidos")
        void porFechas(LocalDate desde, LocalDate hasta, String esperadas) {
            List<String> esperado = esperadas.isEmpty() ? List.of() : List.of(esperadas.split(","));
            assertEquals(esperado, citasDe(servicio.buscarInformes(MEDICO, new FiltroInformes(null, desde, hasta, null))));
        }

        @Test
        @DisplayName("Una fecha «desde» posterior a «hasta» es un dato no válido")
        void fechasAlReves() {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> new FiltroInformes(null, LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 3), null));
            assertEquals("La fecha «desde» no puede ser posterior a la fecha «hasta»", error.getMessage());
        }

        @Test
        @DisplayName("Los filtros se combinan")
        void combinados() {
            assertEquals(List.of("C1"), citasDe(servicio.buscarInformes(MEDICO,
                    new FiltroInformes("PAC-1", LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 2), "RX"))));
        }
    }

    @Nested
    @DisplayName("D-23 - Solo se muestra el informe vigente (la última versión firmada)")
    class InformeVigente {

        @Test
        @DisplayName("Una prueba con solo un borrador no aparece y no se puede abrir")
        void soloBorrador() {
            prueba("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            informe("C1", 1, false);
            assertTrue(servicio.buscarInformes(MEDICO, FiltroInformes.ninguno()).isEmpty());
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.consultarInforme(MEDICO, "C1"));
            assertEquals(ConsultaInformesServiceImpl.SIN_INFORME_FIRMADO, error.getMessage());
        }

        @Test
        @DisplayName("Una prueba sin informe no se puede abrir ni ver sus imágenes")
        void sinInforme() {
            prueba("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            risPacs.registrarEstudio(estudio("C1", "PAC-1"));
            assertEquals(ConsultaInformesServiceImpl.SIN_INFORME_FIRMADO, assertThrows(IllegalStateException.class,
                    () -> servicio.consultarImagenes(MEDICO, "C1")).getMessage());
        }

        @Test
        @DisplayName("Si hay una nueva versión en borrador, se sigue mostrando la firmada")
        void nuevaVersionEnBorrador() {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            informe("C1", 2, false);
            InformeConsultado consultado = servicio.consultarInforme(MEDICO, "C1");
            assertEquals(1, consultado.informe().version());
            assertEquals(1, consultado.versionesFirmadas());
            assertEquals(1, servicio.buscarInformes(MEDICO, FiltroInformes.ninguno()).get(0).version());
        }

        @Test
        @DisplayName("Si la nueva versión ya está firmada, se muestra esa y una sola fila por prueba")
        void nuevaVersionFirmada() {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            informe("C1", 2, true);
            InformeConsultado consultado = servicio.consultarInforme(MEDICO, "C1");
            assertEquals("INF-C1-2", consultado.informe().idInforme());
            assertEquals("Conclusión v2", consultado.informe().conclusion());
            assertEquals(2, consultado.versionesFirmadas());
            List<ResumenInforme> lista = servicio.buscarInformes(MEDICO, FiltroInformes.ninguno());
            assertEquals(1, lista.size());
            assertEquals(2, lista.get(0).version());
        }

        @Test
        @DisplayName("El resumen lleva los datos de la prueba, del catálogo y de la firma")
        void datosDelResumen() {
            informada("C1", "PAC-1", "ECO", HOY.atTime(9, 15));
            ResumenInforme resumen = servicio.consultarInforme(MEDICO, "C1").resumen();
            assertEquals(new ResumenInforme("C1", "PAC-1", false, HOY.atTime(9, 15), "ECO", "Ecografía",
                    Modalidad.ECOGRAFIA, "INF-C1-1", 1, MEDICO, HOY.atTime(8, 1)), resumen);
        }
    }

    @Nested
    @DisplayName("D-37 / D-42 - Pacientes dados de baja")
    class PacientesDeBaja {

        @Test
        @DisplayName("Los informes de un paciente dado de baja se siguen viendo, marcados")
        void deBaja() {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            pacientes.darDeBaja(new BajaPaciente("PAC-1", HOY, "Traslado a otra comunidad"));
            ResumenInforme resumen = servicio.buscarInformes(MEDICO, FiltroInformes.ninguno()).get(0);
            assertTrue(resumen.pacienteDeBaja());
            assertTrue(servicio.consultarInforme(MEDICO, "C1").resumen().pacienteDeBaja());
        }

        @Test
        @DisplayName("Un paciente activo no sale marcado")
        void activo() {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
            assertFalse(servicio.consultarInforme(MEDICO, "C1").resumen().pacienteDeBaja());
        }
    }

    @Nested
    @DisplayName("CA3 - Desde el informe se accede a las imágenes asociadas (RIS/PACS)")
    class Imagenes {

        @BeforeEach
        void datos() {
            informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
        }

        @Test
        @DisplayName("Si el PACS tiene el estudio, se devuelve con sus series")
        void conEstudio() {
            risPacs.registrarEstudio(estudio("C1", "PAC-1"));
            ResultadoImagenes resultado = servicio.consultarImagenes(MEDICO, "C1");
            assertTrue(resultado.hayEstudio());
            assertNull(resultado.aviso());
            assertEquals(2, resultado.estudio().series().size());
            assertEquals(3, resultado.estudio().numeroImagenes());
            assertEquals("INF-C1-1", resultado.resumen().idInforme());
        }

        @Test
        @DisplayName("Si el PACS no tiene el estudio, se avisa sin error")
        void sinEstudio() {
            ResultadoImagenes resultado = servicio.consultarImagenes(MEDICO, "C1");
            assertFalse(resultado.hayEstudio());
            assertEquals(ResultadoImagenes.AVISO_SIN_ESTUDIO, resultado.aviso());
        }

        @Test
        @DisplayName("Si el PACS no responde, se avisa sin error y vuelve a funcionar cuando responde")
        void pacsCaido() {
            risPacs.registrarEstudio(estudio("C1", "PAC-1"));
            risPacs.setDisponible(false);
            assertEquals(ResultadoImagenes.AVISO_PACS_NO_DISPONIBLE, servicio.consultarImagenes(MEDICO, "C1").aviso());
            risPacs.setDisponible(true);
            assertTrue(servicio.consultarImagenes(MEDICO, "C1").hayEstudio());
        }

        @Test
        @DisplayName("Conjetura de errores: un estudio del PACS de otro paciente no se muestra")
        void estudioDeOtroPaciente() {
            risPacs.registrarEstudio(estudio("C1", "PAC-2"));
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.consultarImagenes(MEDICO, "C1"));
            assertEquals("El estudio del PACS no corresponde al paciente del informe", error.getMessage());
        }

        @Test
        @DisplayName("Conjetura de errores: un estudio del PACS de otra prueba del mismo paciente no se muestra")
        void estudioDeOtraPrueba() {
            IRisPacs pacsEquivocado = idCita -> Optional.of(estudio("OTRA", "PAC-1"));
            ConsultaInformesServiceImpl conPacsEquivocado = new ConsultaInformesServiceImpl(controlAcceso, pacientes,
                    citas, solicitudes, realizaciones, informes, CATALOGO, pacsEquivocado);
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> conPacsEquivocado.consultarImagenes(MEDICO, "C1"));
            assertEquals("El estudio del PACS no corresponde a la prueba del informe", error.getMessage());
        }
    }

    @Test
    @DisplayName("El filtro de tipos ofrece los tipos del catálogo")
    void tiposDePrueba() {
        assertEquals(List.of("RX", "ECO"), servicio.tiposDePrueba().stream().map(TipoPrueba::codigo).toList());
    }

    @Test
    @DisplayName("Conjetura de errores: un informe cuya cita ya no existe no rompe el listado")
    void datosIncoherentes() {
        informada("C1", "PAC-1", "RX", HOY.atTime(9, 0));
        informes.guardar(new Informe("INF-HUERFANO", "SIN-CITA", "SOL-X", "PAC-1", 1, null, EstadoInforme.FIRMADO,
                "h", "c", "r", MEDICO, HOY.atTime(10, 0), HOY.atTime(10, 0)));
        assertEquals(List.of("C1"), citasDe(servicio.buscarInformes(MEDICO, FiltroInformes.ninguno())));
    }
}
