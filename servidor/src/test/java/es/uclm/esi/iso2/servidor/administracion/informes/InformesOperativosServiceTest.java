package es.uclm.esi.iso2.servidor.administracion.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.CargaMedico;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.IncidenciaOperativa;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.OcupacionAgenda;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU31 - Informes operativos de ocupación, esperas y cancelaciones")
class InformesOperativosServiceTest {

    private static final String ADMVO = "ADMVO-1";
    /** "Hoy" de los tests: 9 de diciembre de 2026 a las 10:00. */
    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final LocalDateTime AHORA = HOY.atTime(10, 0);

    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final AgendaRepositoryEnMemoria agendas = new AgendaRepositoryEnMemoria();
    private final RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
    private final CancelacionRepositoryEnMemoria cancelaciones = new CancelacionRepositoryEnMemoria();
    private final ListaEsperaRepositoryEnMemoria listaEspera = new ListaEsperaRepositoryEnMemoria();
    private final SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
    private final IncidenciaRepositoryEnMemoria incidencias = new IncidenciaRepositoryEnMemoria();
    private final IInformesOperativosService servicio = new InformesOperativosServiceImpl(
            new ControlAccesoAdministrativoEnMemoria(Set.of(ADMVO)), citas, agendas, realizaciones, cancelaciones,
            listaEspera, solicitudes, incidencias, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
            Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private ResultadoInformeOperativo informe(LocalDate desde, LocalDate hasta, String medico, String tipo) {
        return servicio.generarInforme(ADMVO, new DatosInformeOperativo(desde, hasta, medico, tipo));
    }

    private ResultadoInformeOperativo informeDeHoy() {
        return informe(HOY, HOY, null, null);
    }

    private void consulta(String id, String medico, LocalDateTime fecha, EstadoCita estado) {
        citas.guardar(new Cita(id, "PAC-1", TipoCita.CONSULTA, medico, null, fecha, estado));
    }

    private void prueba(String id, String tipoPrueba, String sala, LocalDateTime fecha, EstadoCita estado,
                        String medicoQueRealiza) {
        String idSolicitud = "SOL-" + id;
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, "PAC-1", "MED-1", tipoPrueba, "I", "J",
                Prioridad.ORDINARIA, fecha.minusDays(5), EstadoSolicitud.CITADA));
        citas.guardar(new Cita(id, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, sala, fecha, estado, idSolicitud));
        if (medicoQueRealiza != null) {
            realizaciones.guardar(new RegistroRealizacion(id, idSolicitud, medicoQueRealiza, fecha.plusMinutes(5), null,
                    false, false));
        }
    }

    private void cancelada(String idCita, LocalDateTime fecha, OrigenCancelacion origen) {
        cancelaciones.anadir(new CancelacionCita("CAN-" + idCita, idCita, "PAC-1", fecha, AHORA.minusDays(1),
                origen == OrigenCancelacion.PACIENTE ? "PAC-1" : ADMVO, origen, "Motivo"));
    }

    @Nested
    @DisplayName("CA4 - Solo administrativos y solo datos operativos")
    class Acceso {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "MED-1", "PAC-1", "ADMIN-1"})
        @DisplayName("ERR: quien no es administrativo no obtiene el informe (SecurityException)")
        void noAdministrativo(String usuario) {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.generarInforme(usuario,
                    new DatosInformeOperativo(HOY, HOY, null, null)));
        }

        @Test
        @DisplayName("ERR: el permiso se comprueba antes que los filtros")
        void permisoAntesQueFiltros() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.generarInforme("MED-1", null));
        }

        @Test
        @DisplayName("CE: el informe no lleva pacientes, citas, solicitudes ni la descripción de las incidencias")
        void sinDatosClinicos() {
            // Preparar: una incidencia con una descripción clínica
            prueba("CITA-1", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 0), EstadoCita.REALIZADA, "MED-2");
            incidencias.anadir("CITA-1", "MED-2", HOY.atTime(9, 20), TipoIncidencia.CLINICA, GravedadIncidencia.GRAVE,
                    "Reacción alérgica al contraste del paciente PAC-1");
            // Ejecutar
            ResultadoInformeOperativo resultado = informeDeHoy();
            // Comprobar: ningún componente de los registros del informe es un dato del paciente o clínico
            List<String> campos = Arrays.stream(IncidenciaOperativa.class.getRecordComponents())
                    .map(RecordComponent::getName).toList();
            assertAll(
                    () -> assertFalse(resultado.toString().contains("PAC-1")),
                    () -> assertFalse(resultado.toString().contains("CITA-1")),
                    () -> assertFalse(resultado.toString().contains("SOL-")),
                    () -> assertFalse(resultado.toString().contains("contraste")),
                    () -> assertEquals(List.of("fechaRegistro", "idSalaOEquipo", "tipo", "gravedad"), campos));
        }
    }

    @Nested
    @DisplayName("CA3 - Filtro por rango de fechas y validación de filtros")
    class Filtros {

        @Test
        @DisplayName("VL: el periodo incluye el primer y el último día, a cualquier hora")
        void periodoInclusivo() {
            // Preparar
            consulta("ANTES", "MED-1", HOY.minusDays(1).atTime(23, 59), EstadoCita.REALIZADA);
            consulta("PRIMERA", "MED-1", HOY.atTime(0, 0), EstadoCita.REALIZADA);
            consulta("ULTIMA", "MED-1", HOY.plusDays(1).atTime(23, 59), EstadoCita.PROGRAMADA);
            consulta("DESPUES", "MED-1", HOY.plusDays(2).atTime(0, 0), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoInformeOperativo resultado = informe(HOY, HOY.plusDays(1), null, null);
            // Comprobar
            assertAll(
                    () -> assertEquals(2, resultado.citas().total()),
                    () -> assertEquals(HOY, resultado.desde()),
                    () -> assertEquals(HOY.plusDays(1), resultado.hasta()),
                    () -> assertEquals(AHORA, resultado.generadoEn()));
        }

        @Test
        @DisplayName("ERR: sin periodo, con el inicio después del fin o con más de un año (IllegalArgumentException)")
        void periodoInvalido() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.generarInforme(ADMVO, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> informe(null, HOY, null, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> informe(HOY, null, null, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> informe(HOY, HOY.minusDays(1), null, null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> informe(HOY, HOY.plusDays(InformesOperativosServiceImpl.MAX_DIAS_PERIODO), null, null)));
        }

        @Test
        @DisplayName("VL: un periodo de exactamente 366 días se admite")
        void periodoMaximo() {
            // Ejecutar
            ResultadoInformeOperativo resultado = informe(HOY,
                    HOY.plusDays(InformesOperativosServiceImpl.MAX_DIAS_PERIODO - 1), null, null);
            // Comprobar
            assertEquals(0, resultado.citas().total());
        }

        @Test
        @DisplayName("ERR: un tipo de prueba que no está en el catálogo no se admite")
        void tipoInexistente() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> informe(HOY, HOY, null, "NO-EXISTE"));
        }

        @Test
        @DisplayName("VL: los filtros vacíos o con espacios cuentan como 'todos'")
        void filtrosVacios() {
            // Preparar
            consulta("C1", "MED-1", HOY.atTime(9, 0), EstadoCita.REALIZADA);
            // Ejecutar
            ResultadoInformeOperativo resultado = informe(HOY, HOY, "  ", "");
            // Comprobar
            assertAll(
                    () -> assertNull(resultado.idMedico()),
                    () -> assertNull(resultado.codigoTipoPrueba()),
                    () -> assertEquals(1, resultado.citas().total()));
        }

        @Test
        @DisplayName("CE: el filtro de médico deja sus consultas y las pruebas que realizó")
        void filtroMedico() {
            // Preparar
            consulta("C-MED1", "MED-1", HOY.atTime(9, 0), EstadoCita.REALIZADA);
            consulta("C-MED2", "MED-2", HOY.atTime(9, 0), EstadoCita.REALIZADA);
            prueba("P-MED1", "RX-TORAX", "SALA-RX-1", HOY.atTime(11, 0), EstadoCita.REALIZADA, "MED-1");
            prueba("P-OTRO", "RX-TORAX", "SALA-RX-1", HOY.atTime(12, 0), EstadoCita.REALIZADA, "MED-2");
            prueba("P-SIN", "RX-TORAX", "SALA-RX-1", HOY.atTime(13, 0), EstadoCita.PROGRAMADA, null);
            // Ejecutar
            ResultadoInformeOperativo resultado = informe(HOY, HOY, " MED-1 ", null);
            // Comprobar
            assertAll(
                    () -> assertEquals("MED-1", resultado.idMedico()),
                    () -> assertEquals(2, resultado.citas().atendidas()),
                    () -> assertEquals(0, resultado.citas().pendientes()),
                    () -> assertEquals(List.of("MED-1"),
                            resultado.cargaMedicos().stream().map(CargaMedico::idMedico).toList()));
        }

        @Test
        @DisplayName("CE: el filtro de tipo de prueba deja solo las pruebas de ese tipo (sin consultas)")
        void filtroTipo() {
            // Preparar
            consulta("C1", "MED-1", HOY.atTime(9, 0), EstadoCita.REALIZADA);
            prueba("ECO", "ECO-ABD", "SALA-ECO-1", HOY.atTime(10, 0), EstadoCita.REALIZADA, "MED-2");
            prueba("RX", "RX-TORAX", "SALA-RX-1", HOY.atTime(10, 0), EstadoCita.REALIZADA, "MED-2");
            citas.guardar(new Cita("SIN-SOL", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                    HOY.atTime(12, 0), EstadoCita.REALIZADA));
            // Ejecutar
            ResultadoInformeOperativo resultado = informe(HOY, HOY, null, "ECO-ABD");
            // Comprobar
            assertAll(
                    () -> assertEquals("ECO-ABD", resultado.codigoTipoPrueba()),
                    () -> assertEquals(1, resultado.citas().total()),
                    () -> assertEquals(1, resultado.cargaMedicos().get(0).pruebasRealizadas()));
        }
    }

    @Nested
    @DisplayName("CA2 - Citas atendidas frente a canceladas")
    class Citas {

        @Test
        @DisplayName("CE: cuenta pendientes, atendidas y canceladas y calcula el porcentaje de cancelación")
        void resumen() {
            // Preparar: 3 atendidas, 1 cancelada, 2 pendientes (una reprogramada)
            consulta("A1", "MED-1", HOY.atTime(8, 0), EstadoCita.REALIZADA);
            consulta("A2", "MED-1", HOY.atTime(8, 30), EstadoCita.REALIZADA);
            prueba("A3", "RX-TORAX", "SALA-RX-1", HOY.atTime(9, 0), EstadoCita.REALIZADA, "MED-2");
            consulta("X1", "MED-2", HOY.atTime(9, 0), EstadoCita.CANCELADA);
            consulta("P1", "MED-1", HOY.atTime(12, 0), EstadoCita.PROGRAMADA);
            consulta("P2", "MED-2", HOY.atTime(12, 0), EstadoCita.REPROGRAMADA);
            // Ejecutar
            ResultadoInformeOperativo.ResumenCitas resumen = informeDeHoy().citas();
            // Comprobar
            assertAll(
                    () -> assertEquals(2, resumen.pendientes()),
                    () -> assertEquals(3, resumen.atendidas()),
                    () -> assertEquals(1, resumen.canceladas()),
                    () -> assertEquals(6, resumen.total()),
                    () -> assertEquals(25.0, resumen.porcentajeCancelacion()));
        }

        @Test
        @DisplayName("VL: sin atendidas ni canceladas el porcentaje es 0, sin dividir entre cero")
        void sinCitas() {
            // Ejecutar
            ResultadoInformeOperativo resultado = informeDeHoy();
            // Comprobar
            assertAll(
                    () -> assertEquals(0, resultado.citas().total()),
                    () -> assertEquals(0.0, resultado.citas().porcentajeCancelacion()),
                    () -> assertTrue(resultado.cargaMedicos().isEmpty()),
                    () -> assertTrue(resultado.ocupacion().isEmpty()),
                    () -> assertTrue(resultado.incidencias().isEmpty()));
        }

        @Test
        @DisplayName("CE: las canceladas se reparten según quién las canceló; las antiguas sin registro aparte")
        void cancelacionesPorOrigen() {
            // Preparar
            consulta("X-PAC", "MED-1", HOY.atTime(8, 0), EstadoCita.CANCELADA);
            cancelada("X-PAC", HOY.atTime(8, 0), OrigenCancelacion.PACIENTE);
            consulta("X-ADM1", "MED-1", HOY.atTime(9, 0), EstadoCita.CANCELADA);
            cancelada("X-ADM1", HOY.atTime(9, 0), OrigenCancelacion.ADMINISTRATIVO);
            consulta("X-ADM2", "MED-1", HOY.atTime(10, 0), EstadoCita.CANCELADA);
            cancelada("X-ADM2", HOY.atTime(10, 0), OrigenCancelacion.ADMINISTRATIVO);
            consulta("X-VIEJA", "MED-1", HOY.atTime(11, 0), EstadoCita.CANCELADA);
            // Ejecutar
            ResultadoInformeOperativo.ResumenCancelaciones resumen = informeDeHoy().cancelaciones();
            // Comprobar
            assertAll(
                    () -> assertEquals(1, resumen.porPaciente()),
                    () -> assertEquals(2, resumen.porAdministrativo()),
                    () -> assertEquals(1, resumen.sinRegistro()),
                    () -> assertEquals(4, resumen.total()));
        }
    }

    @Nested
    @DisplayName("CA1 - Carga de trabajo de todos los médicos y ocupación de las agendas")
    class Carga {

        @Test
        @DisplayName("CE: carga por médico (consultas por estado y pruebas realizadas), de más a menos carga")
        void cargaPorMedico() {
            // Preparar
            consulta("C1", "MED-1", HOY.atTime(8, 0), EstadoCita.REALIZADA);
            consulta("C2", "MED-1", HOY.atTime(9, 0), EstadoCita.PROGRAMADA);
            consulta("C3", "MED-1", HOY.atTime(10, 0), EstadoCita.CANCELADA);
            consulta("C4", "MED-3", HOY.atTime(8, 0), EstadoCita.PROGRAMADA);
            prueba("P1", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 0), EstadoCita.REALIZADA, "MED-2");
            prueba("P2", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 30), EstadoCita.REALIZADA, "MED-2");
            prueba("P3", "ECO-ABD", "SALA-ECO-1", HOY.atTime(10, 0), EstadoCita.REALIZADA, "MED-2");
            // Ejecutar
            List<CargaMedico> carga = informeDeHoy().cargaMedicos();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("MED-2", "MED-1", "MED-3"),
                            carga.stream().map(CargaMedico::idMedico).toList()),
                    () -> assertEquals(new CargaMedico("MED-2", 0, 0, 0, 3), carga.get(0)),
                    () -> assertEquals(new CargaMedico("MED-1", 1, 1, 1, 0), carga.get(1)),
                    () -> assertEquals(2, carga.get(1).carga()),
                    () -> assertEquals(1, carga.get(2).carga()));
        }

        @Test
        @DisplayName("VL: un médico filtrado sin citas sale con todo a cero")
        void medicoSinCitas() {
            // Ejecutar
            List<CargaMedico> carga = informe(HOY, HOY, "MED-9", null).cargaMedicos();
            // Comprobar
            assertEquals(List.of(new CargaMedico("MED-9", 0, 0, 0, 0)), carga);
        }

        @Test
        @DisplayName("CE: ocupación de la agenda: huecos, bloqueados, ocupados (sin canceladas) y libres")
        void ocupacionAgenda() {
            // Preparar: agenda de 9:00 a 11:00 con huecos de 30 min (4), uno bloqueado
            AgendaRealizacion agenda = new AgendaRealizacion("AG-1", "SALA-ECO-1", Modalidad.ECOGRAFIA, "MED-2", HOY,
                    LocalTime.of(9, 0), LocalTime.of(11, 0), 30);
            agenda.bloquear(LocalTime.of(10, 30), "Mantenimiento");
            agendas.guardar(agenda);
            prueba("OCUPA", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 0), EstadoCita.PROGRAMADA, null);
            prueba("DENTRO", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 45), EstadoCita.REALIZADA, "MED-2");
            prueba("CANCEL", "ECO-ABD", "SALA-ECO-1", HOY.atTime(10, 0), EstadoCita.CANCELADA, null);
            prueba("OTRA-SALA", "ECO-ABD", "SALA-ECO-2", HOY.atTime(10, 0), EstadoCita.PROGRAMADA, null);
            // Ejecutar
            OcupacionAgenda ocupacion = informeDeHoy().ocupacion().get(0);
            // Comprobar
            assertAll(
                    () -> assertEquals(4, ocupacion.huecos()),
                    () -> assertEquals(1, ocupacion.bloqueados()),
                    () -> assertEquals(2, ocupacion.ocupados()),
                    () -> assertEquals(1, ocupacion.libres()),
                    () -> assertEquals(66.7, ocupacion.porcentajeOcupacion()),
                    () -> assertEquals("SALA-ECO-1", ocupacion.idSalaOEquipo()),
                    () -> assertEquals(Modalidad.ECOGRAFIA, ocupacion.modalidad()));
        }

        @Test
        @DisplayName("CE: las agendas se filtran por periodo, médico responsable y modalidad del tipo de prueba")
        void filtrosAgendas() {
            // Preparar
            agendas.guardar(new AgendaRealizacion("AG-ECO", "SALA-ECO-1", Modalidad.ECOGRAFIA, "MED-2", HOY,
                    LocalTime.of(9, 0), LocalTime.of(10, 0), 30));
            agendas.guardar(new AgendaRealizacion("AG-RX", "SALA-RX-1", Modalidad.RADIOGRAFIA, "MED-1", HOY,
                    LocalTime.of(9, 0), LocalTime.of(10, 0), 30));
            agendas.guardar(new AgendaRealizacion("AG-MANANA", "SALA-ECO-1", Modalidad.ECOGRAFIA, "MED-2",
                    HOY.plusDays(1), LocalTime.of(9, 0), LocalTime.of(10, 0), 30));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("AG-ECO", "AG-RX"), ids(informeDeHoy().ocupacion())),
                    () -> assertEquals(List.of("AG-RX"), ids(informe(HOY, HOY, "MED-1", null).ocupacion())),
                    () -> assertEquals(List.of("AG-ECO", "AG-MANANA"),
                            ids(informe(HOY, HOY.plusDays(1), null, "ECO-ABD").ocupacion())));
        }

        @Test
        @DisplayName("VL: una agenda con todos los huecos bloqueados tiene 0 % de ocupación, sin dividir entre cero")
        void todoBloqueado() {
            // Preparar
            AgendaRealizacion agenda = new AgendaRealizacion("AG-1", "SALA-ECO-1", Modalidad.ECOGRAFIA, "MED-2", HOY,
                    LocalTime.of(9, 0), LocalTime.of(9, 30), 30);
            agenda.bloquear(LocalTime.of(9, 0), "Urgencias");
            agendas.guardar(agenda);
            // Ejecutar
            OcupacionAgenda ocupacion = informeDeHoy().ocupacion().get(0);
            // Comprobar
            assertAll(
                    () -> assertEquals(0.0, ocupacion.porcentajeOcupacion()),
                    () -> assertEquals(0, ocupacion.libres()));
        }

        private List<String> ids(List<OcupacionAgenda> ocupacion) {
            return ocupacion.stream().map(OcupacionAgenda::idAgenda).toList();
        }
    }

    @Nested
    @DisplayName("Esperas e incidencias")
    class EsperasEIncidencias {

        @Test
        @DisplayName("CE: lista de espera activa por prioridad con días medios y máximos, y solicitudes sin citar")
        void esperas() {
            // Preparar
            solicitudes.guardar(new SolicitudPruebaDiagnostica("S1", "PAC-1", "MED-1", "TAC-ABD", "I", "J",
                    Prioridad.URGENTE, AHORA.minusDays(4), EstadoSolicitud.PENDIENTE));
            solicitudes.guardar(new SolicitudPruebaDiagnostica("S2", "PAC-2", "MED-2", "ECO-ABD", "I", "J",
                    Prioridad.ORDINARIA, AHORA.minusDays(11), EstadoSolicitud.PENDIENTE));
            listaEspera.guardar(new EntradaListaEspera("LE-1", "PAC-1", "S1", "TAC-ABD", Prioridad.URGENTE, null,
                    AHORA.minusDays(2), EstadoEntradaListaEspera.ACTIVA));
            listaEspera.guardar(new EntradaListaEspera("LE-2", "PAC-2", "S2", "ECO-ABD", Prioridad.ORDINARIA, null,
                    AHORA.minusDays(9), EstadoEntradaListaEspera.ACTIVA));
            listaEspera.guardar(new EntradaListaEspera("LE-3", "PAC-3", "S3", "ECO-ABD", Prioridad.ORDINARIA, null,
                    AHORA.minusDays(30), EstadoEntradaListaEspera.RETIRADA));
            // Ejecutar
            ResultadoInformeOperativo.ResumenEsperas todas = informeDeHoy().esperas();
            ResultadoInformeOperativo.ResumenEsperas soloEco = informe(HOY, HOY, null, "ECO-ABD").esperas();
            ResultadoInformeOperativo.ResumenEsperas soloMed1 = informe(HOY, HOY, "MED-1", null).esperas();
            // Comprobar
            assertAll(
                    () -> assertEquals(2, todas.enListaDeEspera()),
                    () -> assertEquals(5.5, todas.diasMediosEnLista()),
                    () -> assertEquals(9, todas.diasMaximosEnLista()),
                    () -> assertEquals(Map.of(Prioridad.URGENTE, 1, Prioridad.ORDINARIA, 1), todas.enListaPorPrioridad()),
                    () -> assertEquals(2, todas.solicitudesSinCitar()),
                    () -> assertEquals(7.5, todas.diasMediosSinCitar()),
                    () -> assertEquals(1, soloEco.enListaDeEspera()),
                    () -> assertEquals(1, soloEco.solicitudesSinCitar()),
                    () -> assertEquals(1, soloMed1.enListaDeEspera()),
                    () -> assertEquals(1, soloMed1.solicitudesSinCitar()));
        }

        @Test
        @DisplayName("VL: sin esperas las medias son 0, sin dividir entre cero")
        void sinEsperas() {
            // Ejecutar
            ResultadoInformeOperativo.ResumenEsperas esperas = informeDeHoy().esperas();
            // Comprobar
            assertAll(
                    () -> assertEquals(0, esperas.enListaDeEspera()),
                    () -> assertEquals(0.0, esperas.diasMediosEnLista()),
                    () -> assertEquals(0, esperas.diasMaximosEnLista()),
                    () -> assertTrue(esperas.enListaPorPrioridad().isEmpty()),
                    () -> assertEquals(0.0, esperas.diasMediosSinCitar()));
        }

        @Test
        @DisplayName("CE: incidencias de las pruebas del periodo con sala, tipo y gravedad, de la más reciente a la más antigua")
        void incidencias() {
            // Preparar
            prueba("P1", "ECO-ABD", "SALA-ECO-1", HOY.atTime(9, 0), EstadoCita.REALIZADA, "MED-2");
            prueba("P2", "RX-TORAX", "SALA-RX-1", HOY.atTime(11, 0), EstadoCita.REALIZADA, "MED-1");
            prueba("P-AYER", "RX-TORAX", "SALA-RX-1", HOY.minusDays(1).atTime(11, 0), EstadoCita.REALIZADA, "MED-1");
            incidencias.anadir("P1", "MED-2", HOY.atTime(9, 10), TipoIncidencia.TECNICA, GravedadIncidencia.LEVE, "a");
            incidencias.anadir("P2", "MED-1", HOY.atTime(11, 10), TipoIncidencia.PACIENTE, GravedadIncidencia.MODERADA,
                    "b");
            incidencias.anadir("P-AYER", "MED-1", HOY.minusDays(1).atTime(11, 10), TipoIncidencia.CLINICA,
                    GravedadIncidencia.CRITICA, "c");
            // Ejecutar
            List<IncidenciaOperativa> resultado = informeDeHoy().incidencias();
            // Comprobar
            assertEquals(List.of(
                    new IncidenciaOperativa(HOY.atTime(11, 10), "SALA-RX-1", TipoIncidencia.PACIENTE,
                            GravedadIncidencia.MODERADA),
                    new IncidenciaOperativa(HOY.atTime(9, 10), "SALA-ECO-1", TipoIncidencia.TECNICA,
                            GravedadIncidencia.LEVE)), resultado);
        }

        @Test
        @DisplayName("VL: las incidencias cuentan por su fecha de registro, no por la de la prueba (revisión de la D-46)")
        void incidenciasPorFechaDeRegistro() {
            // Preparar: prueba de hace dos días con la incidencia registrada hoy
            prueba("P-ANTES", "RX-TORAX", "SALA-RX-1", HOY.minusDays(2).atTime(11, 0), EstadoCita.REALIZADA, "MED-1");
            incidencias.anadir("P-ANTES", "MED-1", HOY.atTime(8, 0), TipoIncidencia.TECNICA, GravedadIncidencia.GRAVE,
                    "registrada tarde");
            // Ejecutar
            List<IncidenciaOperativa> hoy = informeDeHoy().incidencias();
            List<IncidenciaOperativa> diaDeLaPrueba = informe(HOY.minusDays(2), HOY.minusDays(2), null, null)
                    .incidencias();
            List<IncidenciaOperativa> deOtroMedico = informe(HOY, HOY, "MED-2", null).incidencias();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(new IncidenciaOperativa(HOY.atTime(8, 0), "SALA-RX-1",
                            TipoIncidencia.TECNICA, GravedadIncidencia.GRAVE)), hoy),
                    () -> assertTrue(diaDeLaPrueba.isEmpty()),
                    () -> assertTrue(deOtroMedico.isEmpty()));
        }
    }

    @Test
    @DisplayName("ERR: el servicio exige todas sus dependencias")
    void dependenciasObligatorias() {
        // Preparar
        var control = new ControlAccesoAdministrativoEnMemoria(Set.of(ADMVO));
        var catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        Clock reloj = Clock.systemUTC();
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(null, citas,
                        agendas, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, null,
                        agendas, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        null, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, null, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, null, listaEspera, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, cancelaciones, null, solicitudes, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, cancelaciones, listaEspera, null, incidencias, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, cancelaciones, listaEspera, solicitudes, null, catalogo, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, null, reloj)),
                () -> assertThrows(NullPointerException.class, () -> new InformesOperativosServiceImpl(control, citas,
                        agendas, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, null)));
    }
}
