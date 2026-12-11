package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.incidencias.RespuestaIncidenciasAdmision.TipoError;
import es.uclm.esi.iso2.servidor.administracion.incidencias.IncidenciaAdmision;
import es.uclm.esi.iso2.servidor.administracion.incidencias.ResultadoBandejaIncidencias;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/** Tests de las páginas HTML del CU08 (Admisión), con resultados construidos a mano. */
@DisplayName("CU08 cliente - Vista de la gestión de incidencias (Admisión)")
class VistaIncidenciasAdmisionHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 8, 12, 40);

    private static IncidenciaAdmision abierta(String id, String descripcion) {
        return new IncidenciaAdmision(id, "PAC-3", "C-1", FECHA, TipoCita.PRUEBA_DIAGNOSTICA,
                TipoIncidenciaPaciente.RETRASO, descripcion, FECHA.plusDays(1), EstadoIncidencia.ABIERTA, null, null,
                null);
    }

    private static RespuestaIncidenciasAdmision bandeja(List<IncidenciaAdmision> abiertas,
                                                        List<IncidenciaAdmision> cerradas) {
        return RespuestaIncidenciasAdmision.conBandeja(new ResultadoBandejaIncidencias(abiertas, cerradas));
    }

    @Test
    @DisplayName("CE: cada abierta tiene su formulario con un campo de respuesta distinto; la cerrada, su respuesta")
    void tablas() {
        // Preparar
        IncidenciaAdmision cerrada = new IncidenciaAdmision("I-3", "PAC-1", "C-NO", null, null,
                TipoIncidenciaPaciente.OTRA, "Sin cita", FECHA, EstadoIncidencia.CERRADA, "ADMVO-1", "Hecho",
                FECHA.plusDays(2));
        IncidenciaAdmision consulta = new IncidenciaAdmision("I-2", "PAC-3", "C-2", FECHA, TipoCita.CONSULTA,
                TipoIncidenciaPaciente.ATENCION, "Consulta", FECHA, EstadoIncidencia.ABIERTA, null, null, null);
        // Ejecutar
        String html = VistaIncidenciasAdmisionHtml.bandeja("ADMVO-1",
                bandeja(List.of(abierta("I-1", "Tarde"), consulta), List.of(cerrada)),
                new FormularioCierre(" I-2 ", "Escrita"), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>09/12/2026 12:40</td><td>PAC-3</td>"
                        + "<td>C-1: Prueba del 08/12/2026 12:40</td><td>Retraso o espera</td><td>Tarde</td>")),
                () -> assertTrue(html.contains("<td>C-2: Consulta del 08/12/2026 12:40</td>")),
                () -> assertTrue(html.contains("id=\"respuesta1\" name=\"respuesta\" rows=\"3\"></textarea>")),
                () -> assertTrue(html.contains("id=\"respuesta2\" name=\"respuesta\" rows=\"3\">Escrita</textarea>")),
                () -> assertTrue(html.contains("<td>C-NO (no disponible)</td>")),
                () -> assertTrue(html.contains("<td>Hecho</td><td>10/12/2026 12:40 (ADMVO-1)</td>")),
                () -> assertTrue(html.contains("Incidencias abiertas (2)")));
    }

    @Test
    @DisplayName("CE: sin incidencias lo dice en cada tabla; el aviso y el error se muestran arriba")
    void vaciaYMensajes() {
        // Ejecutar
        String conAviso = VistaIncidenciasAdmisionHtml.bandeja("ADMVO-1", bandeja(List.of(), List.of()),
                FormularioCierre.VACIO, "Cerrada", null);
        String conError = VistaIncidenciasAdmisionHtml.bandeja("ADMVO-1", bandeja(List.of(), List.of()),
                FormularioCierre.VACIO, "", RespuestaIncidenciasAdmision.error(TipoError.VALIDACION, "Falta"));
        // Comprobar
        assertAll(
                () -> assertTrue(conAviso.contains("No hay incidencias abiertas.")),
                () -> assertTrue(conAviso.contains("No hay incidencias cerradas.")),
                () -> assertTrue(conAviso.contains("role=\"status\">Cerrada")),
                () -> assertFalse(conError.contains("role=\"status\"")),
                () -> assertTrue(conError.contains("Revise los datos:</strong> Falta")));
    }

    @Test
    @DisplayName("ERR: escapa lo que escribió el paciente, la respuesta y el usuario")
    void escapa() {
        // Ejecutar
        String html = VistaIncidenciasAdmisionHtml.bandeja("<ADM>",
                bandeja(List.of(abierta("I-1", "<script>")), List.of()), new FormularioCierre("I-1", "</textarea>"),
                null, null);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains("<script>")),
                () -> assertFalse(html.contains("<ADM>")),
                () -> assertTrue(html.contains("&lt;/textarea&gt;</textarea>")));
    }

    @Test
    @DisplayName("ERR: sin permisos, el error y el enlace al acceso; con otro error, el acceso")
    void erroresDeConsulta() {
        // Ejecutar
        String permisos = VistaIncidenciasAdmisionHtml.bandeja("X",
                RespuestaIncidenciasAdmision.error(TipoError.PERMISOS, "No"), FormularioCierre.VACIO, null, null);
        String otro = VistaIncidenciasAdmisionHtml.bandeja("X",
                RespuestaIncidenciasAdmision.error(TipoError.CONFLICTO, "No"), FormularioCierre.VACIO, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("Volver al acceso")),
                () -> assertFalse(permisos.contains("name=\"idAdministrativo\"")),
                () -> assertTrue(otro.contains("name=\"idAdministrativo\"")),
                () -> assertTrue(VistaIncidenciasAdmisionHtml.acceso().contains("Ver las incidencias")),
                () -> assertTrue(VistaIncidenciasAdmisionHtml.enlaceBandeja("ADMVO-1")
                        .endsWith("?idAdministrativo=ADMVO-1")));
    }
}
