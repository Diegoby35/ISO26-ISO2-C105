package es.uclm.esi.iso2.servidor.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.EsperaPorPrioridad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenAdherencia;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU22 - Estadísticas de solicitudes del médico")
class EstadisticasSolicitudesServiceTest {

    private static final String MEDICO = "MED-1";
    private static final String OTRO_MEDICO = "MED-2";
    /** "Hoy" de los tests: 9 de diciembre de 2026 a las 10:00. */
    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final LocalDate INICIO_MES = LocalDate.of(2026, 12, 1);

    private final SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
    private final PrescripcionSeguimientoRepositoryEnMemoria prescripciones =
            new PrescripcionSeguimientoRepositoryEnMemoria();
    private final IEstadisticasSolicitudesService servicio = new EstadisticasSolicitudesServiceImpl(
            new ControlAccesoMedicoEnMemoria(Set.of(MEDICO, OTRO_MEDICO)), solicitudes, citas, realizaciones,
            prescripciones, CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
            Clock.fixed(HOY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private ResultadoEstadisticasSolicitudes estadisticas(LocalDate desde, LocalDate hasta, String tipo,
                                                         Prioridad prioridad) {
        return servicio.consultarEstadisticas(MEDICO, new DatosFiltroEstadisticas(desde, hasta, tipo, prioridad));
    }

    private ResultadoEstadisticasSolicitudes delMes() {
        return estadisticas(INICIO_MES, HOY, null, null);
    }

    private void solicitud(String id, String medico, String tipo, Prioridad prioridad, LocalDate dia,
                           EstadoSolicitud estado) {
        solicitud(id, "PAC-1", medico, tipo, prioridad, dia, estado);
    }

    private void solicitud(String id, String paciente, String medico, String tipo, Prioridad prioridad,
                           LocalDate dia, EstadoSolicitud estado) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(id, paciente, medico, tipo, "Indicación", "Justificación",
                prioridad, dia.atTime(9, 0), estado));
    }

    private void cita(String id, String paciente, String idSolicitud, LocalDate dia, EstadoCita estado) {
        citas.guardar(new Cita(id, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", dia.atTime(11, 0), estado,
                idSolicitud));
    }

    private void prescripcion(String id, String medico, String tipo, LocalDate inicio, Periodicidad periodicidad,
                              EstadoPrescripcion estado) {
        prescripciones.guardar(new PrescripcionSeguimiento(id, "PAC-1", medico, tipo, MotivoSeguimiento.CRIBADO,
                null, periodicidad, inicio, inicio.atTime(8, 0), estado));
    }

    /** Prueba realizada al PAC-1 del tipo indicado en el día dado, pedida por otro médico. */
    private void pruebaRealizada(String id, String tipo, LocalDate dia) {
        solicitud("SOL-" + id, "PAC-1", OTRO_MEDICO, tipo, Prioridad.ORDINARIA, dia.minusDays(1),
                EstadoSolicitud.REALIZADA);
        cita("CITA-" + id, "PAC-1", "SOL-" + id, dia, EstadoCita.REALIZADA);
    }

    private static EsperaPorPrioridad espera(ResultadoEstadisticasSolicitudes r, Prioridad prioridad) {
        return r.esperas().stream().filter(e -> e.prioridad() == prioridad).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("CA1 - Solo un médico autorizado consulta las estadísticas de sus solicitudes")
    class ControlDeAcceso {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "ADMVO-1", "med-1"})
        @DisplayName("ERR: un usuario vacío, desconocido o escrito de otra forma no puede consultarlas")
        void usuarioNoAutorizado(String usuario) {
            // Preparar
            DatosFiltroEstadisticas filtro = new DatosFiltroEstadisticas(INICIO_MES, HOY, null, null);

            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas(usuario, filtro));
        }

        @Test
        @DisplayName("ERR: los permisos se comprueban antes que los filtros")
        void permisosAntesQueFiltros() {
            assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas("X", null));
        }

        @Test
        @DisplayName("CE: el identificador con espacios alrededor se acepta")
        void identificadorConEspacios() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            ResultadoEstadisticasSolicitudes r = servicio.consultarEstadisticas(" " + MEDICO + " ",
                    new DatosFiltroEstadisticas(HOY, HOY, null, null));

            // Comprobar
            assertEquals(1, r.solicitudes().total());
        }
    }

    @Nested
    @DisplayName("CA3 - Filtros por fechas, tipo de prueba y prioridad")
    class ValidacionDelFiltro {

        @Test
        @DisplayName("NV: sin filtro, sin desde o sin hasta")
        void periodoObligatorio() {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.consultarEstadisticas(MEDICO, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> estadisticas(null, HOY, null, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> estadisticas(HOY, null, null, null)));
        }

        @Test
        @DisplayName("NV: la fecha de inicio es posterior a la de fin")
        void periodoAlReves() {
            assertThrows(IllegalArgumentException.class, () -> estadisticas(HOY, HOY.minusDays(1), null, null));
        }

        @Test
        @DisplayName("VL: un solo día y 366 días se aceptan; 367 no")
        void limitesDelPeriodo() {
            assertAll(
                    () -> assertEquals(HOY, estadisticas(HOY, HOY, null, null).desde()),
                    () -> assertEquals(HOY.minusDays(365), estadisticas(HOY.minusDays(365), HOY, null, null).desde()),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> estadisticas(HOY.minusDays(366), HOY, null, null)));
        }

        @Test
        @DisplayName("NV: el tipo de prueba no existe en el catálogo")
        void tipoInexistente() {
            assertThrows(IllegalArgumentException.class, () -> estadisticas(INICIO_MES, HOY, "NO-EXISTE", null));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("CE: un tipo vacío significa todos los tipos")
        void tipoVacioEsTodos(String tipo) {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S2", MEDICO, "TAC-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            ResultadoEstadisticasSolicitudes r = estadisticas(INICIO_MES, HOY, tipo, null);

            // Comprobar
            assertAll(() -> assertNull(r.codigoTipoPrueba()), () -> assertEquals(2, r.solicitudes().total()));
        }
    }

    @Nested
    @DisplayName("CA1 y CA4 - Resumen de sus propias solicitudes, calculado en el momento")
    class ResumenPorEstado {

        @Test
        @DisplayName("CE: cuenta cada estado y solo las solicitudes del propio médico")
        void cuentaPorEstado() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.CITADA);
            solicitud("S3", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.REALIZADA);
            solicitud("S4", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.INFORMADA);
            solicitud("S5", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.CANCELADA);
            solicitud("S6", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S7", OTRO_MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            ResumenSolicitudes r = delMes().solicitudes();

            // Comprobar
            assertAll(
                    () -> assertEquals(2, r.pendientes()),
                    () -> assertEquals(1, r.citadas()),
                    () -> assertEquals(1, r.realizadas()),
                    () -> assertEquals(1, r.informadas()),
                    () -> assertEquals(1, r.canceladas()),
                    () -> assertEquals(6, r.total()));
        }

        @Test
        @DisplayName("VL: cuentan las pedidas el primer y el último día del periodo, no las de fuera")
        void bordesDelPeriodo() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, INICIO_MES, EstadoSolicitud.PENDIENTE);
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S3", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, INICIO_MES.minusDays(1),
                    EstadoSolicitud.PENDIENTE);
            solicitud("S4", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY.plusDays(1), EstadoSolicitud.PENDIENTE);

            // Ejecutar y comprobar
            assertEquals(2, delMes().solicitudes().total());
        }

        @Test
        @DisplayName("CE: los filtros de tipo y prioridad se combinan")
        void filtrosDeTipoYPrioridad() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.URGENTE, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S3", MEDICO, "TAC-ABD", Prioridad.URGENTE, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            ResultadoEstadisticasSolicitudes r = estadisticas(INICIO_MES, HOY, " ECO-ABD ", Prioridad.URGENTE);

            // Comprobar
            assertAll(
                    () -> assertEquals("ECO-ABD", r.codigoTipoPrueba()),
                    () -> assertEquals(Prioridad.URGENTE, r.prioridad()),
                    () -> assertEquals(1, r.solicitudes().total()),
                    () -> assertEquals(1, espera(r, Prioridad.URGENTE).solicitudes()),
                    () -> assertEquals(0, espera(r, Prioridad.ORDINARIA).solicitudes()));
        }

        @Test
        @DisplayName("CA4: una solicitud nueva o un cambio de estado aparecen en la siguiente consulta")
        void datosEnTiempoReal() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            int antes = delMes().solicitudes().pendientes();

            // Ejecutar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.CITADA);
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            ResumenSolicitudes despues = delMes().solicitudes();

            // Comprobar
            assertAll(() -> assertEquals(1, antes), () -> assertEquals(1, despues.pendientes()),
                    () -> assertEquals(1, despues.citadas()));
        }

        @Test
        @DisplayName("CE: sin solicitudes todo vale cero")
        void sinSolicitudes() {
            // Ejecutar
            ResultadoEstadisticasSolicitudes r = delMes();

            // Comprobar
            assertAll(
                    () -> assertEquals(0, r.solicitudes().total()),
                    () -> assertEquals(3, r.esperas().size()),
                    () -> assertTrue(r.esperas().stream().allMatch(e -> e.solicitudes() == 0
                            && e.diasMediosHastaCita() == 0 && e.diasMaximosSinCitar() == 0)),
                    () -> assertTrue(r.usoRecursos().isEmpty()),
                    () -> assertEquals(HOY.atTime(10, 0), r.generadoEn()));
        }
    }

    @Nested
    @DisplayName("CA2 - Tiempos de espera promedio por prioridad")
    class TiemposDeEspera {

        @Test
        @DisplayName("CE: días medios hasta la cita y hasta la realización registrada en el CU20")
        void hastaCitaYRealizacion() {
            // Preparar: pedidas el 1 y el 3; citadas a 4 y 6 días; la primera se realizó a los 5 días
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.URGENTE, INICIO_MES, EstadoSolicitud.REALIZADA);
            cita("C1", "PAC-1", "S1", INICIO_MES.plusDays(4), EstadoCita.REALIZADA);
            realizaciones.guardar(new RegistroRealizacion("C1", "S1", MEDICO, INICIO_MES.plusDays(5).atTime(9, 0),
                    null, true, true));
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.URGENTE, INICIO_MES.plusDays(2), EstadoSolicitud.CITADA);
            cita("C2", "PAC-1", "S2", INICIO_MES.plusDays(8), EstadoCita.PROGRAMADA);

            // Ejecutar
            EsperaPorPrioridad e = espera(delMes(), Prioridad.URGENTE);

            // Comprobar
            assertAll(
                    () -> assertEquals(2, e.solicitudes()),
                    () -> assertEquals(2, e.citadas()),
                    () -> assertEquals(5.0, e.diasMediosHastaCita(), 1e-9),
                    () -> assertEquals(1, e.realizadas()),
                    () -> assertEquals(5.0, e.diasMediosHastaRealizacion(), 1e-9),
                    () -> assertEquals(0, e.sinCitar()));
        }

        @Test
        @DisplayName("ERR: sin registro de realización se usa la fecha de la cita realizada")
        void realizacionSinRegistro() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.PREFERENTE, INICIO_MES, EstadoSolicitud.REALIZADA);
            cita("C1", "PAC-1", "S1", INICIO_MES.plusDays(3), EstadoCita.REALIZADA);

            // Ejecutar
            EsperaPorPrioridad e = espera(delMes(), Prioridad.PREFERENTE);

            // Comprobar
            assertAll(() -> assertEquals(1, e.realizadas()),
                    () -> assertEquals(3.0, e.diasMediosHastaRealizacion(), 1e-9));
        }

        @Test
        @DisplayName("ERR: una cita cancelada no cuenta; vale la que siga teniendo la solicitud")
        void citaCanceladaNoCuenta() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, INICIO_MES, EstadoSolicitud.CITADA);
            cita("C1", "PAC-1", "S1", INICIO_MES.plusDays(1), EstadoCita.CANCELADA);
            cita("C2", "PAC-1", "S1", INICIO_MES.plusDays(7), EstadoCita.REPROGRAMADA);
            cita("C3", "PAC-1", "OTRA", INICIO_MES.plusDays(2), EstadoCita.PROGRAMADA);

            // Ejecutar
            EsperaPorPrioridad e = espera(delMes(), Prioridad.ORDINARIA);

            // Comprobar
            assertAll(() -> assertEquals(1, e.citadas()),
                    () -> assertEquals(7.0, e.diasMediosHastaCita(), 1e-9));
        }

        @Test
        @DisplayName("CE: las pendientes sin cita, con su espera media y máxima hasta hoy")
        void pendientesSinCitar() {
            // Preparar: llevan 8 y 2 días; la cancelada sin cita no cuenta como espera
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, INICIO_MES, EstadoSolicitud.PENDIENTE);
            solicitud("S2", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY.minusDays(2), EstadoSolicitud.PENDIENTE);
            solicitud("S3", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY.minusDays(3), EstadoSolicitud.CANCELADA);

            // Ejecutar
            EsperaPorPrioridad e = espera(delMes(), Prioridad.ORDINARIA);

            // Comprobar
            assertAll(
                    () -> assertEquals(2, e.sinCitar()),
                    () -> assertEquals(5.0, e.diasMediosSinCitar(), 1e-9),
                    () -> assertEquals(8, e.diasMaximosSinCitar()),
                    () -> assertEquals(0, e.citadas()),
                    () -> assertEquals(0.0, e.diasMediosHastaCita(), 1e-9));
        }

        @Test
        @DisplayName("VL: una cita anterior a la solicitud cuenta como cero días")
        void citaAnteriorCuentaCero() {
            // Preparar
            solicitud("S1", MEDICO, "ECO-ABD", Prioridad.URGENTE, HOY, EstadoSolicitud.CITADA);
            cita("C1", "PAC-1", "S1", HOY.minusDays(1), EstadoCita.PROGRAMADA);

            // Ejecutar y comprobar
            assertEquals(0.0, espera(delMes(), Prioridad.URGENTE).diasMediosHastaCita(), 1e-9);
        }

        @Test
        @DisplayName("CE: las esperas salen en orden urgente, preferente y ordinaria")
        void ordenDePrioridades() {
            assertEquals(List.of(Prioridad.URGENTE, Prioridad.PREFERENTE, Prioridad.ORDINARIA),
                    delMes().esperas().stream().map(EsperaPorPrioridad::prioridad).toList());
        }
    }

    @Nested
    @DisplayName("CA2 - Uso de recursos técnicos por tipo de prueba")
    class UsoDeRecursos {

        @Test
        @DisplayName("CE: solicitadas, realizadas (o informadas) y canceladas, de más a menos usado")
        void usoPorTipo() {
            // Preparar
            solicitud("S1", MEDICO, "TAC-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.REALIZADA);
            solicitud("S2", MEDICO, "TAC-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.INFORMADA);
            solicitud("S3", MEDICO, "TAC-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.CANCELADA);
            solicitud("S4", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);
            solicitud("S5", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, HOY, EstadoSolicitud.CITADA);
            solicitud("S6", MEDICO, "MAMO", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            List<UsoTipoPrueba> uso = delMes().usoRecursos();

            // Comprobar
            UsoTipoPrueba tac = uso.get(0);
            assertAll(
                    () -> assertEquals(List.of("TAC-ABD", "ECO-ABD", "MAMO"),
                            uso.stream().map(UsoTipoPrueba::codigoTipoPrueba).toList()),
                    () -> assertEquals("TAC abdominal con contraste", tac.nombre()),
                    () -> assertEquals(Modalidad.TAC, tac.modalidad()),
                    () -> assertEquals(3, tac.solicitadas()),
                    () -> assertEquals(2, tac.realizadas()),
                    () -> assertEquals(1, tac.canceladas()),
                    () -> assertEquals(0, uso.get(1).realizadas()));
        }

        @Test
        @DisplayName("ERR: un tipo que ya no está en el catálogo sale con su código y sin modalidad")
        void tipoRetiradoDelCatalogo() {
            // Preparar
            solicitud("S1", MEDICO, "RETIRADA", Prioridad.ORDINARIA, HOY, EstadoSolicitud.PENDIENTE);

            // Ejecutar
            UsoTipoPrueba uso = delMes().usoRecursos().get(0);

            // Comprobar
            assertAll(() -> assertEquals("RETIRADA", uso.nombre()), () -> assertNull(uso.modalidad()));
        }
    }

    @Nested
    @DisplayName("RF22 - Adherencia al seguimiento")
    class Adherencia {

        private final Periodicidad semanalDe4 = new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 4);

        @Test
        @DisplayName("CE: cuenta las revisiones vencidas y las cumplidas con una prueba del mismo tipo")
        void vencidasYCumplidas() {
            // Preparar: revisiones el 1, 8, 15 y 22 de diciembre; hoy (9) han vencido la del 1 y la del 8
            prescripcion("P1", MEDICO, "ECO-ABD", INICIO_MES, semanalDe4, EstadoPrescripcion.ACTIVA);
            pruebaRealizada("R1", "ECO-ABD", INICIO_MES.plusDays(2));

            // Ejecutar
            ResumenAdherencia a = delMes().adherencia();

            // Comprobar
            assertAll(
                    () -> assertEquals(1, a.prescripcionesActivas()),
                    () -> assertEquals(2, a.revisionesVencidas()),
                    () -> assertEquals(1, a.revisionesCumplidas()),
                    () -> assertEquals(1, a.revisionesSinCumplir()),
                    () -> assertEquals(50.0, a.porcentajeAdherencia(), 1e-9));
        }

        @Test
        @DisplayName("VL: la prueba del día previsto la cumple; la del día de la siguiente revisión ya es de esa")
        void ventanaDeLaRevision() {
            // Preparar: pruebas el 1 (día de la primera revisión) y el 8 (día de la segunda)
            prescripcion("P1", MEDICO, "ECO-ABD", INICIO_MES, semanalDe4, EstadoPrescripcion.ACTIVA);
            pruebaRealizada("R1", "ECO-ABD", INICIO_MES);
            pruebaRealizada("R2", "ECO-ABD", INICIO_MES.plusDays(7));

            // Ejecutar y comprobar
            assertEquals(2, delMes().adherencia().revisionesCumplidas());
        }

        @Test
        @DisplayName("ERR: una prueba anterior a la revisión, de otro tipo, no realizada o sin solicitud no la cumple")
        void pruebasQueNoCumplen() {
            // Preparar: una revisión vencida el 1 de diciembre (la siguiente, el 1 de enero)
            prescripcion("P1", MEDICO, "ECO-ABD", INICIO_MES, new Periodicidad(1, UnidadPeriodicidad.MESES, 2),
                    EstadoPrescripcion.ACTIVA);
            pruebaRealizada("R1", "ECO-ABD", INICIO_MES.minusDays(1));
            pruebaRealizada("R2", "TAC-ABD", INICIO_MES.plusDays(1));
            solicitud("SOL-R3", "PAC-1", MEDICO, "ECO-ABD", Prioridad.ORDINARIA, INICIO_MES, EstadoSolicitud.CITADA);
            cita("CITA-R3", "PAC-1", "SOL-R3", INICIO_MES.plusDays(2), EstadoCita.PROGRAMADA);
            citas.guardar(new Cita("CITA-R4", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    INICIO_MES.plusDays(3).atTime(9, 0), EstadoCita.REALIZADA));
            cita("CITA-R5", "PAC-1", "SOL-INEXISTENTE", INICIO_MES.plusDays(4), EstadoCita.REALIZADA);

            // Ejecutar
            ResumenAdherencia a = delMes().adherencia();

            // Comprobar
            assertAll(() -> assertEquals(1, a.revisionesVencidas()), () -> assertEquals(0, a.revisionesCumplidas()));
        }

        @Test
        @DisplayName("CE: la última revisión no tiene siguiente, así que la cumple cualquier prueba posterior")
        void ultimaRevision() {
            // Preparar: una sola revisión, el 1 de noviembre; prueba hecha el 5 de diciembre
            prescripcion("P1", MEDICO, "ECO-ABD", LocalDate.of(2026, 11, 1),
                    new Periodicidad(1, UnidadPeriodicidad.SEMANAS, 1), EstadoPrescripcion.ACTIVA);
            pruebaRealizada("R1", "ECO-ABD", LocalDate.of(2026, 12, 5));

            // Ejecutar
            ResumenAdherencia a = estadisticas(LocalDate.of(2026, 11, 1), HOY, null, null).adherencia();

            // Comprobar
            assertAll(() -> assertEquals(1, a.revisionesVencidas()), () -> assertEquals(1, a.revisionesCumplidas()));
        }

        @Test
        @DisplayName("VL: solo cuentan las revisiones dentro del periodo y no posteriores a hoy")
        void revisionesFueraDelPeriodo() {
            // Preparar: seguimiento semanal indefinido desde el 1 de noviembre (domingo)
            prescripcion("P1", MEDICO, "ECO-ABD", LocalDate.of(2026, 11, 1),
                    new Periodicidad(1, UnidadPeriodicidad.SEMANAS, null), EstadoPrescripcion.ACTIVA);

            // Ejecutar: periodo de diciembre entero; hoy es el 9, así que solo vence la del 6 de diciembre
            ResumenAdherencia a = estadisticas(INICIO_MES, LocalDate.of(2026, 12, 31), null, null).adherencia();

            // Comprobar
            assertEquals(1, a.revisionesVencidas());
        }

        @Test
        @DisplayName("ERR: no cuentan las prescripciones de otro médico, las finalizadas ni las de otro tipo filtrado")
        void prescripcionesExcluidas() {
            // Preparar
            prescripcion("P1", OTRO_MEDICO, "ECO-ABD", INICIO_MES, semanalDe4, EstadoPrescripcion.ACTIVA);
            prescripcion("P2", MEDICO, "ECO-ABD", INICIO_MES, semanalDe4, EstadoPrescripcion.FINALIZADA);
            prescripcion("P3", MEDICO, "TAC-ABD", INICIO_MES, semanalDe4, EstadoPrescripcion.ACTIVA);

            // Ejecutar
            ResumenAdherencia todas = delMes().adherencia();
            ResumenAdherencia soloEco = estadisticas(INICIO_MES, HOY, "ECO-ABD", null).adherencia();

            // Comprobar
            assertAll(
                    () -> assertEquals(1, todas.prescripcionesActivas()),
                    () -> assertEquals(2, todas.revisionesVencidas()),
                    () -> assertEquals(0, soloEco.prescripcionesActivas()),
                    () -> assertEquals(0, soloEco.revisionesVencidas()));
        }

        @Test
        @DisplayName("VL: sin revisiones vencidas la adherencia es 0 %")
        void sinRevisionesVencidas() {
            // Preparar: empieza mañana
            prescripcion("P1", MEDICO, "ECO-ABD", HOY.plusDays(1), semanalDe4, EstadoPrescripcion.ACTIVA);

            // Ejecutar
            ResumenAdherencia a = delMes().adherencia();

            // Comprobar
            assertAll(() -> assertEquals(1, a.prescripcionesActivas()),
                    () -> assertEquals(0, a.revisionesVencidas()),
                    () -> assertEquals(0.0, a.porcentajeAdherencia(), 1e-9));
        }
    }

    @Nested
    @DisplayName("CA5 - Solo datos agregados de consulta, sin pacientes ni datos clínicos")
    class Privacidad {

        @Test
        @DisplayName("ERR: ningún componente del resultado guarda pacientes, indicaciones ni justificaciones")
        void sinDatosDePacientes() {
            // Preparar
            List<Class<?>> clases = List.of(ResultadoEstadisticasSolicitudes.class, ResumenSolicitudes.class,
                    EsperaPorPrioridad.class, UsoTipoPrueba.class, ResumenAdherencia.class);

            // Ejecutar
            List<String> nombres = clases.stream().flatMap(c -> Arrays.stream(c.getRecordComponents()))
                    .map(RecordComponent::getName).map(String::toLowerCase).toList();

            // Comprobar
            assertFalse(nombres.stream().anyMatch(n -> n.contains("paciente") || n.contains("indicacion")
                    || n.contains("justificacion") || n.contains("observacion") || n.contains("idsolicitud")));
        }

        @Test
        @DisplayName("CE: las listas del resultado no se pueden modificar")
        void listasInmutables() {
            ResultadoEstadisticasSolicitudes r = delMes();
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> r.esperas().clear()),
                    () -> assertThrows(UnsupportedOperationException.class, () -> r.usoRecursos().clear()));
        }
    }

    @Nested
    @DisplayName("Construcción y catálogo")
    class Construccion {

        @Test
        @DisplayName("CE: el desplegable recibe los tipos del catálogo")
        void tiposDePrueba() {
            assertEquals(5, servicio.tiposDePrueba().size());
        }

        @Test
        @DisplayName("NV: todas las dependencias son obligatorias")
        void dependenciasObligatorias() {
            var acceso = new ControlAccesoMedicoEnMemoria(Set.of(MEDICO));
            var catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
            Clock reloj = Clock.systemUTC();
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            null, solicitudes, citas, realizaciones, prescripciones, catalogo, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, null, citas, realizaciones, prescripciones, catalogo, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, solicitudes, null, realizaciones, prescripciones, catalogo, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, solicitudes, citas, null, prescripciones, catalogo, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, solicitudes, citas, realizaciones, null, catalogo, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, solicitudes, citas, realizaciones, prescripciones, null, reloj)),
                    () -> assertThrows(NullPointerException.class, () -> new EstadisticasSolicitudesServiceImpl(
                            acceso, solicitudes, citas, realizaciones, prescripciones, catalogo, null)));
        }
    }
}
