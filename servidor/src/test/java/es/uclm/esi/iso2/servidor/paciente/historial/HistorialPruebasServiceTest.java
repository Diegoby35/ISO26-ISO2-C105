package es.uclm.esi.iso2.servidor.paciente.historial;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU07 - Consulta del historial de pruebas realizadas")
class HistorialPruebasServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final String SIN_PRUEBAS = "PAC-3";
    private static final LocalDateTime DIA = LocalDateTime.of(2026, 11, 20, 10, 0);

    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
    private final RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
    private final InformeRepositoryEnMemoria informes = new InformeRepositoryEnMemoria();
    private final IHistorialPruebasService servicio = new HistorialPruebasServiceImpl(
            new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                    PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-1"), SIN_PRUEBAS, Set.of("MED-1")))),
            citas, solicitudes, CatalogoPruebasEnMemoria.conDatosDeEjemplo(), realizaciones, informes);

    /** Prueba realizada con solicitud del catálogo y registro de realización 15 minutos después de la cita. */
    private void realizada(String idCita, String idPaciente, String tipoPrueba, LocalDateTime fecha) {
        String idSolicitud = "SOL-" + idCita;
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, idPaciente, "MED-1", tipoPrueba, "Indicación",
                "Justificación", Prioridad.ORDINARIA, fecha.minusDays(5), EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita(idCita, idPaciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fecha,
                EstadoCita.REALIZADA, idSolicitud));
        realizaciones.guardar(new RegistroRealizacion(idCita, idSolicitud, "MED-1", fecha.plusMinutes(15),
                "Observación interna", false, false));
    }

    private Informe firmado(String idInforme, String idCita, int version, String conclusion) {
        return new Informe(idInforme, idCita, "SOL-" + idCita, PACIENTE, version, version == 1 ? null : "INF-ANT",
                EstadoInforme.FIRMADO, "Hallazgos v" + version, conclusion, "Recomendaciones v" + version, "MED-1",
                DIA.plusDays(version), DIA.plusDays(version));
    }

    @Nested
    @DisplayName("CA1 - Solo el paciente identificado consulta su historial")
    class Acceso {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "PAC-99", "MED-1"})
        @DisplayName("ERR: un usuario que no es paciente no ve el historial ni el detalle (SecurityException)")
        void noPaciente(String usuario) {
            // Preparar
            realizada("CITA-1", PACIENTE, "RX-TORAX", DIA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarHistorial(usuario)),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPrueba(usuario, "CITA-1")));
        }

        @Test
        @DisplayName("ERR: el permiso se comprueba antes que los datos (usuario no paciente y cita vacía)")
        void permisoAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.consultarPrueba("MED-1", null));
        }

        @Test
        @DisplayName("ERR: la prueba de otro paciente y una que no existe dan el mismo error, sin identificadores")
        void pruebaAjenaOInexistente() {
            // Preparar
            realizada("CITA-AJENA", OTRO_PACIENTE, "MAMO", DIA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.consultarPrueba(PACIENTE, "CITA-AJENA"));
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> servicio.consultarPrueba(PACIENTE, "CITA-NO-EXISTE"));
            // Comprobar
            assertAll(
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertFalse(ajena.getMessage().contains("CITA-AJENA")),
                    () -> assertFalse(ajena.getMessage().contains(OTRO_PACIENTE)));
        }
    }

    @Nested
    @DisplayName("CA1 - El historial tiene las pruebas realizadas del paciente")
    class Historial {

        @Test
        @DisplayName("CE: solo salen las pruebas diagnósticas realizadas del paciente")
        void soloRealizadasDelPaciente() {
            // Preparar
            realizada("CITA-RX", PACIENTE, "RX-TORAX", DIA);
            realizada("CITA-AJENA", OTRO_PACIENTE, "MAMO", DIA);
            citas.guardar(new Cita("CITA-PROG", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    DIA.plusDays(10), EstadoCita.PROGRAMADA));
            citas.guardar(new Cita("CITA-CANC", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    DIA.minusDays(3), EstadoCita.CANCELADA));
            citas.guardar(new Cita("CITA-CONS", PACIENTE, TipoCita.CONSULTA, "MED-1", null, DIA.minusDays(2),
                    EstadoCita.REALIZADA));
            // Ejecutar
            ResultadoHistorialPruebas historial = servicio.consultarHistorial(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, historial.idPaciente()),
                    () -> assertEquals(List.of("CITA-RX"), ids(historial)),
                    () -> assertEquals("Radiografía de tórax", historial.pruebas().get(0).nombrePrueba()),
                    () -> assertEquals("RADIOGRAFIA", historial.pruebas().get(0).modalidad()));
        }

        @Test
        @DisplayName("VL: un paciente sin pruebas realizadas tiene el historial vacío, sin error")
        void sinPruebas() {
            // Ejecutar
            ResultadoHistorialPruebas historial = servicio.consultarHistorial(SIN_PRUEBAS);
            // Comprobar
            assertTrue(historial.pruebas().isEmpty());
        }

        @Test
        @DisplayName("CE: indica qué pruebas tienen ya el informe firmado (un borrador no cuenta)")
        void informeDisponible() {
            // Preparar
            realizada("CITA-FIRMADA", PACIENTE, "RX-TORAX", DIA);
            realizada("CITA-BORRADOR", PACIENTE, "ECO-ABD", DIA.minusDays(1));
            informes.guardar(firmado("INF-1", "CITA-FIRMADA", 1, "Normal"));
            informes.guardar(Informe.primerBorrador("INF-2", "CITA-BORRADOR", "SOL-CITA-BORRADOR", PACIENTE,
                    "Borrador", null, null, "MED-1", DIA));
            // Ejecutar
            List<ResultadoPruebaRealizada> pruebas = servicio.consultarHistorial(PACIENTE).pruebas();
            // Comprobar
            assertAll(
                    () -> assertTrue(pruebas.get(0).informeDisponible()),
                    () -> assertFalse(pruebas.get(1).informeDisponible()));
        }
    }

    @Nested
    @DisplayName("CA2 - Las pruebas se presentan ordenadas por fecha")
    class Orden {

        @Test
        @DisplayName("CE: de la más reciente a la más antigua")
        void masRecientePrimero() {
            // Preparar
            realizada("CITA-ANTIGUA", PACIENTE, "RX-TORAX", DIA.minusMonths(6));
            realizada("CITA-RECIENTE", PACIENTE, "ECO-ABD", DIA);
            realizada("CITA-MEDIA", PACIENTE, "TAC-ABD", DIA.minusDays(20));
            // Ejecutar
            ResultadoHistorialPruebas historial = servicio.consultarHistorial(PACIENTE);
            // Comprobar
            assertEquals(List.of("CITA-RECIENTE", "CITA-MEDIA", "CITA-ANTIGUA"), ids(historial));
        }

        @Test
        @DisplayName("VL: con la misma fecha, se ordenan por identificador para que el orden sea siempre el mismo")
        void mismaFecha() {
            // Preparar
            realizada("CITA-B", PACIENTE, "RX-TORAX", DIA);
            realizada("CITA-A", PACIENTE, "ECO-ABD", DIA);
            // Ejecutar
            ResultadoHistorialPruebas historial = servicio.consultarHistorial(PACIENTE);
            // Comprobar
            assertEquals(List.of("CITA-A", "CITA-B"), ids(historial));
        }

        @Test
        @DisplayName("CE: la fecha es la de la realización; si no hay registro, la de la cita")
        void fechaDeRealizacion() {
            // Preparar: una prueba con registro a las 10:15 y otra realizada sin registro (datos antiguos)
            realizada("CITA-CON-REGISTRO", PACIENTE, "RX-TORAX", DIA);
            citas.guardar(new Cita("CITA-SIN-REGISTRO", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                    DIA.plusMinutes(10), EstadoCita.REALIZADA));
            // Ejecutar
            List<ResultadoPruebaRealizada> pruebas = servicio.consultarHistorial(PACIENTE).pruebas();
            // Comprobar: 10:15 (registro) va antes que 10:10 (cita)
            assertAll(
                    () -> assertEquals(DIA.plusMinutes(15), pruebas.get(0).fechaRealizacion()),
                    () -> assertEquals(DIA.plusMinutes(10), pruebas.get(1).fechaRealizacion()));
        }
    }

    @Nested
    @DisplayName("CA3 - El paciente ve la información de cada prueba y su resultado")
    class Detalle {

        @Test
        @DisplayName("CE: con informe corregido se ve la última versión firmada, no la primera")
        void informeVigente() {
            // Preparar
            realizada("CITA-1", PACIENTE, "RX-TORAX", DIA);
            informes.guardar(firmado("INF-1", "CITA-1", 1, "Conclusión antigua"));
            informes.guardar(firmado("INF-2", "CITA-1", 2, "Conclusión corregida"));
            // Ejecutar
            ResultadoDetallePrueba detalle = servicio.consultarPrueba(PACIENTE, "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(detalle.informeDisponible()),
                    () -> assertEquals("INF-2", detalle.idInforme()),
                    () -> assertEquals(2, detalle.versionInforme()),
                    () -> assertEquals("Conclusión corregida", detalle.conclusion()),
                    () -> assertEquals("Hallazgos v2", detalle.hallazgos()),
                    () -> assertEquals("Recomendaciones v2", detalle.recomendaciones()),
                    () -> assertEquals(DIA.plusDays(2), detalle.fechaFirma()),
                    () -> assertEquals("Radiografía de tórax", detalle.nombrePrueba()),
                    () -> assertEquals(DIA.plusMinutes(15), detalle.fechaRealizacion()));
        }

        @Test
        @DisplayName("CE: mientras se corrige, sigue viéndose la versión firmada y nunca el borrador nuevo")
        void correccionEnBorrador() {
            // Preparar
            realizada("CITA-1", PACIENTE, "RX-TORAX", DIA);
            Informe v1 = firmado("INF-1", "CITA-1", 1, "Conclusión firmada");
            informes.guardar(v1);
            informes.guardar(v1.nuevaVersion("INF-2", "MED-1", DIA.plusDays(3))
                    .conContenido("Texto a medias", "Sin terminar", null, "MED-1", DIA.plusDays(3)));
            // Ejecutar
            ResultadoDetallePrueba detalle = servicio.consultarPrueba(PACIENTE, "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertEquals("INF-1", detalle.idInforme()),
                    () -> assertEquals("Conclusión firmada", detalle.conclusion()));
        }

        @Test
        @DisplayName("CE: sin informe firmado no se ve contenido (solo hay un borrador)")
        void soloBorrador() {
            // Preparar
            realizada("CITA-1", PACIENTE, "ECO-ABD", DIA);
            informes.guardar(Informe.primerBorrador("INF-1", "CITA-1", "SOL-CITA-1", PACIENTE, "Borrador privado",
                    null, null, "MED-1", DIA));
            // Ejecutar
            ResultadoDetallePrueba detalle = servicio.consultarPrueba(PACIENTE, "CITA-1");
            // Comprobar
            assertAll(
                    () -> assertFalse(detalle.informeDisponible()),
                    () -> assertNull(detalle.idInforme()),
                    () -> assertNull(detalle.versionInforme()),
                    () -> assertNull(detalle.fechaFirma()),
                    () -> assertNull(detalle.hallazgos()),
                    () -> assertNull(detalle.conclusion()),
                    () -> assertNull(detalle.recomendaciones()),
                    () -> assertEquals("Ecografía abdominal", detalle.nombrePrueba()),
                    () -> assertEquals("ECOGRAFIA", detalle.modalidad()));
        }

        @Test
        @DisplayName("ERR: una prueba sin solicitud o con un tipo fuera del catálogo sale con un nombre genérico")
        void tipoDesconocido() {
            // Preparar
            citas.guardar(new Cita("CITA-SIN-SOL", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", DIA,
                    EstadoCita.REALIZADA));
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-X", PACIENTE, "MED-1", "NO-EXISTE", "I", "J",
                    Prioridad.ORDINARIA, DIA.minusDays(1), EstadoSolicitud.REALIZADA));
            citas.guardar(new Cita("CITA-TIPO-RARO", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", DIA,
                    EstadoCita.REALIZADA, "SOL-X"));
            // Ejecutar
            ResultadoDetallePrueba sinSolicitud = servicio.consultarPrueba(PACIENTE, "CITA-SIN-SOL");
            ResultadoDetallePrueba tipoRaro = servicio.consultarPrueba(PACIENTE, " CITA-TIPO-RARO ");
            // Comprobar
            assertAll(
                    () -> assertEquals(HistorialPruebasServiceImpl.PRUEBA_SIN_TIPO, sinSolicitud.nombrePrueba()),
                    () -> assertNull(sinSolicitud.modalidad()),
                    () -> assertEquals(DIA, sinSolicitud.fechaRealizacion()),
                    () -> assertEquals(HistorialPruebasServiceImpl.PRUEBA_SIN_TIPO, tipoRaro.nombrePrueba()),
                    () -> assertEquals("CITA-TIPO-RARO", tipoRaro.idCita()));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("ERR: sin indicar la prueba (IllegalArgumentException)")
        void sinCita(String idCita) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarPrueba(PACIENTE, idCita));
        }

        @Test
        @DisplayName("ERR: una consulta médica no es una prueba diagnóstica (IllegalArgumentException)")
        void noEsPrueba() {
            // Preparar
            citas.guardar(new Cita("CITA-CONS", PACIENTE, TipoCita.CONSULTA, "MED-1", null, DIA, EstadoCita.REALIZADA));
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.consultarPrueba(PACIENTE, "CITA-CONS"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"PROGRAMADA", "REPROGRAMADA", "CANCELADA"})
        @DisplayName("ERR: una prueba que no se ha realizado no tiene resultado (IllegalStateException)")
        void noRealizada(String estado) {
            // Preparar
            citas.guardar(new Cita("CITA-X", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", DIA,
                    EstadoCita.valueOf(estado)));
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(PACIENTE, "CITA-X"));
        }
    }

    @Test
    @DisplayName("ERR: el servicio exige todas sus dependencias")
    void dependenciasObligatorias() {
        // Preparar
        var control = new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of()));
        var catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(null, citas,
                        solicitudes, catalogo, realizaciones, informes)),
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(control, null,
                        solicitudes, catalogo, realizaciones, informes)),
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(control, citas,
                        null, catalogo, realizaciones, informes)),
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(control, citas,
                        solicitudes, null, realizaciones, informes)),
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(control, citas,
                        solicitudes, catalogo, null, informes)),
                () -> assertThrows(NullPointerException.class, () -> new HistorialPruebasServiceImpl(control, citas,
                        solicitudes, catalogo, realizaciones, null)));
    }

    private static List<String> ids(ResultadoHistorialPruebas historial) {
        return historial.pruebas().stream().map(ResultadoPruebaRealizada::idCita).toList();
    }
}
