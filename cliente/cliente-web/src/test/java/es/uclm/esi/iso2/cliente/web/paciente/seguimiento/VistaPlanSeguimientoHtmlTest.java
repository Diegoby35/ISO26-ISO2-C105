package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.RespuestaPlanSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.RevisionPrevista;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

@DisplayName("CU10 cliente - Vista del plan de seguimiento")
class VistaPlanSeguimientoHtmlTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 9);
    private static final String PELIGROSO = "<script>alert(1)</script>";

    private static ResultadoSeguimiento seguimiento(String nombre, MotivoSeguimiento objetivo, String explicacion,
                                                    Periodicidad periodicidad, EstadoPrescripcion estado,
                                                    List<String> indicaciones, List<RevisionPrevista> revisiones) {
        return new ResultadoSeguimiento("PSG-1", nombre, "TAC", objetivo, explicacion, periodicidad, DIA, estado,
                indicaciones, revisiones);
    }

    private static String plan(ResultadoSeguimiento... seguimientos) {
        return VistaPlanSeguimientoHtml.plan("PAC-3",
                RespuestaPlanSeguimiento.conPlan(new ResultadoPlanSeguimiento("PAC-3", List.of(seguimientos))));
    }

    @Test
    @DisplayName("CE: el acceso tiene el formulario GET con el paciente rellenado y su etiqueta")
    void acceso() {
        // Ejecutar
        String html = VistaPlanSeguimientoHtml.acceso("PAC-3");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/plan-seguimiento\">")),
                () -> assertTrue(html.contains("<label for=\"idPaciente\">")),
                () -> assertTrue(html.contains("value=\"PAC-3\"")),
                () -> assertTrue(html.contains("lang=\"es\"")));
    }

    @Test
    @DisplayName("CE: cada seguimiento muestra objetivo, explicación, frecuencia, indicaciones y revisiones estimadas")
    void seguimientoActivo() {
        // Ejecutar
        String html = plan(seguimiento("TAC abdominal con contraste", MotivoSeguimiento.REVISION_ONCOLOGICA,
                "Control tras la intervención", new Periodicidad(6, UnidadPeriodicidad.MESES, 4),
                EstadoPrescripcion.ACTIVA, List.of("Ayuno de 6 horas"),
                List.of(new RevisionPrevista(2, DIA), new RevisionPrevista(3, DIA.plusMonths(6)))));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h2>TAC abdominal con contraste</h2>")),
                () -> assertTrue(html.contains("Revisión oncológica")),
                () -> assertTrue(html.contains("Control tras la intervención")),
                () -> assertTrue(html.contains("Cada 6 meses, 4 revisiones en total")),
                () -> assertTrue(html.contains("<li>Ayuno de 6 horas</li>")),
                () -> assertTrue(html.contains("<td>2 de 4</td><td>09/12/2026</td>")),
                () -> assertTrue(html.contains("<td>3 de 4</td><td>09/06/2027</td>")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas?idPaciente=PAC-3\"")),
                () -> assertFalse(html.contains("Explicación de su médico</dt><dd></dd>")));
    }

    @Test
    @DisplayName("VL: sin fin fijado, sin indicaciones y sin explicación se dice con claridad")
    void indefinidoSinIndicaciones() {
        // Ejecutar
        String html = plan(seguimiento("Mamografía", MotivoSeguimiento.CRIBADO, "",
                new Periodicidad(1, UnidadPeriodicidad.SEMANAS, null), EstadoPrescripcion.ACTIVA, List.of(),
                List.of(new RevisionPrevista(1, DIA))));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Cada semana, sin número de revisiones fijado")),
                () -> assertTrue(html.contains("No necesita preparación especial.")),
                () -> assertTrue(html.contains("<td>1</td>")),
                () -> assertTrue(html.contains("no tiene fecha de fin")),
                () -> assertFalse(html.contains("Explicación de su médico")));
    }

    @Test
    @DisplayName("CE: un seguimiento finalizado y uno activo sin revisiones pendientes no muestran tabla")
    void sinRevisionesPendientes() {
        // Ejecutar
        String html = plan(
                seguimiento("Ecografía", MotivoSeguimiento.OTRO, "Vesícula",
                        new Periodicidad(3, UnidadPeriodicidad.MESES, 2), EstadoPrescripcion.FINALIZADA, List.of(),
                        List.of()),
                seguimiento("Radiografía", MotivoSeguimiento.CONTROL_NODULOS, "",
                        new Periodicidad(1, UnidadPeriodicidad.MESES, 1), EstadoPrescripcion.ACTIVA, List.of(),
                        List.of()));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h2>Ecografía (finalizado)</h2>")),
                () -> assertTrue(html.contains("El seguimiento ha finalizado")),
                () -> assertTrue(html.contains("No le quedan revisiones pendientes")),
                () -> assertTrue(html.contains("Cada mes, 1 revisión en total")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("VL: un plan vacío lo dice y sigue enlazando con el historial")
    void planVacio() {
        // Ejecutar
        String html = plan();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No tiene pruebas de seguimiento")),
                () -> assertTrue(html.contains("Ver mi historial de pruebas realizadas")));
    }

    @Test
    @DisplayName("ERR: el texto que viene de fuera se escapa")
    void escapa() {
        // Ejecutar
        String html = plan(seguimiento(PELIGROSO, MotivoSeguimiento.OTRO, PELIGROSO,
                new Periodicidad(2, UnidadPeriodicidad.SEMANAS, 2), EstadoPrescripcion.ACTIVA, List.of(PELIGROSO),
                List.of()));
        String acceso = VistaPlanSeguimientoHtml.acceso(PELIGROSO);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains(PELIGROSO)),
                () -> assertFalse(acceso.contains(PELIGROSO)),
                () -> assertTrue(html.contains("&lt;script&gt;")));
    }

    @Test
    @DisplayName("ERR: cada error muestra su título, el mensaje y el formulario para volver a intentarlo")
    void errores() {
        // Ejecutar
        String permisos = VistaPlanSeguimientoHtml.plan("MED-1",
                RespuestaPlanSeguimiento.error(TipoError.PERMISOS, "Solo un paciente identificado"));
        String validacion = VistaPlanSeguimientoHtml.plan("X", RespuestaPlanSeguimiento.error(TipoError.VALIDACION, "m"));
        String conflicto = VistaPlanSeguimientoHtml.plan("X", RespuestaPlanSeguimiento.error(TipoError.CONFLICTO, "m"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("Sin permisos")),
                () -> assertTrue(permisos.contains("role=\"alert\"")),
                () -> assertTrue(permisos.contains("Solo un paciente identificado")),
                () -> assertTrue(permisos.contains("value=\"MED-1\"")),
                () -> assertTrue(validacion.contains("Revise los datos")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @ParameterizedTest
    @EnumSource(MotivoSeguimiento.class)
    @DisplayName("CE: todos los objetivos tienen un texto para el paciente")
    void objetivos(MotivoSeguimiento motivo) {
        // Ejecutar y comprobar
        assertFalse(VistaPlanSeguimientoHtml.objetivo(motivo).isBlank());
    }

    @Test
    @DisplayName("VL: sin objetivo ni frecuencia se indica que no constan, y el enlace codifica el paciente")
    void sinDatos() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("No indicado", VistaPlanSeguimientoHtml.objetivo(null)),
                () -> assertEquals("No indicada", VistaPlanSeguimientoHtml.frecuencia(null)),
                () -> assertEquals("Cada 2 semanas, 3 revisiones en total",
                        VistaPlanSeguimientoHtml.frecuencia(new Periodicidad(2, UnidadPeriodicidad.SEMANAS, 3))),
                () -> assertEquals("/plan-seguimiento?idPaciente=PAC+3", VistaPlanSeguimientoHtml.enlacePlan("PAC 3")));
    }
}
