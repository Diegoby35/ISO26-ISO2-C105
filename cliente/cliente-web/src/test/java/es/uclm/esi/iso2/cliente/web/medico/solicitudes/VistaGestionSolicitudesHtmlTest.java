package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoGestionSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/** Tests de la vista del CU14: contenido de cada pantalla y escapado del texto externo. */
@DisplayName("CU14 cliente - Vista de gestión de solicitudes")
class VistaGestionSolicitudesHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 21, 9, 5);
    private static final List<TipoPrueba> TIPOS = List.of(
            new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC, RequisitosPrueba.ninguno()));

    private static ResultadoGestionSolicitud solicitud(String id, EstadoSolicitud estado, boolean gestionable) {
        return new ResultadoGestionSolicitud(id, "PAC-1", "TAC-ABD", "TAC abdominal", "Dolor", "Valorar",
                Prioridad.URGENTE, FECHA, estado, gestionable);
    }

    @Nested
    @DisplayName("Lista de solicitudes")
    class Listado {

        @Test
        @DisplayName("muestra cada solicitud y solo da acciones a las que el servidor marca como gestionables")
        void accionesSegunServidor() {
            // Preparar
            RespuestaGestionSolicitudes r = RespuestaGestionSolicitudes.correcta(List.of(
                    solicitud("SOL-1", EstadoSolicitud.PENDIENTE, true),
                    solicitud("SOL-2", EstadoSolicitud.CITADA, false)));
            // Ejecutar
            String html = VistaGestionSolicitudesHtml.listado("MED-1", r, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>SOL-1</td>")),
                    () -> assertTrue(html.contains("<td>21/11/2026 09:05</td>")),
                    () -> assertTrue(html.contains("<td>TAC abdominal</td>")),
                    () -> assertTrue(html.contains("<td>CITADA</td>")),
                    () -> assertTrue(html.contains("/mis-solicitudes/modificar?idMedico=MED-1&amp;idSolicitud=SOL-1")),
                    () -> assertTrue(html.contains("/mis-solicitudes/eliminar?idMedico=MED-1&amp;idSolicitud=SOL-1")),
                    () -> assertFalse(html.contains("idSolicitud=SOL-2")),
                    () -> assertFalse(html.contains("role=\"status\"")));
        }

        @Test
        @DisplayName("muestra la confirmación de la última operación")
        void conAviso() {
            String html = VistaGestionSolicitudesHtml.listado("MED-1",
                    RespuestaGestionSolicitudes.correcta(List.of()), "Solicitud SOL-1 modificada.");
            assertAll(
                    () -> assertTrue(html.contains("<p class=\"aviso\" role=\"status\">Solicitud SOL-1 modificada.</p>")),
                    () -> assertTrue(html.contains("No tiene solicitudes de pruebas.")));
        }

        @Test
        @DisplayName("un error se muestra con role=alert y un enlace para volver")
        void conError() {
            String html = VistaGestionSolicitudesHtml.listado("ADM-1",
                    RespuestaGestionSolicitudes.error(TipoError.PERMISOS, "Solo médicos"), null);
            assertAll(
                    () -> assertTrue(html.contains("role=\"alert\"><strong>Sin permisos:</strong> Solo médicos")),
                    () -> assertTrue(html.contains("<a href=\"/mis-solicitudes\">Volver</a>")));
        }

        @Test
        @DisplayName("escapa los datos que vienen del servidor y del usuario")
        void escapa() {
            ResultadoGestionSolicitud s = new ResultadoGestionSolicitud(PELIGROSO, PELIGROSO, "X", PELIGROSO,
                    "I", "J", Prioridad.ORDINARIA, FECHA, EstadoSolicitud.PENDIENTE, true);
            String html = VistaGestionSolicitudesHtml.listado(PELIGROSO, RespuestaGestionSolicitudes.correcta(s), PELIGROSO);
            assertAll(
                    () -> assertFalse(html.contains(PELIGROSO)),
                    () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")));
        }
    }

    @Nested
    @DisplayName("Modificación")
    class Modificacion {

        @Test
        @DisplayName("el formulario sale relleno con los datos actuales de la solicitud")
        void formularioRelleno() {
            // Ejecutar
            String html = VistaGestionSolicitudesHtml.modificar("MED-1", TIPOS,
                    RespuestaGestionSolicitudes.correcta(solicitud("SOL-1", EstadoSolicitud.PENDIENTE, true)));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/mis-solicitudes/modificar\">")),
                    () -> assertTrue(html.contains("name=\"idSolicitud\" value=\"SOL-1\"")),
                    () -> assertTrue(html.contains("name=\"idMedico\" value=\"MED-1\"")),
                    () -> assertTrue(html.contains("<option value=\"TAC-ABD\" selected>")),
                    () -> assertFalse(html.contains("<option value=\"RX-TORAX\" selected>")),
                    () -> assertTrue(html.contains("<label for=\"justificacion\">")),
                    () -> assertTrue(html.contains(">Dolor</textarea>")),
                    () -> assertTrue(html.contains("value=\"URGENTE\" checked")),
                    () -> assertFalse(html.contains("role=\"alert\"")));
        }

        @Test
        @DisplayName("una solicitud no gestionable no muestra el formulario")
        void noGestionable() {
            String html = VistaGestionSolicitudesHtml.modificar("MED-1", TIPOS,
                    RespuestaGestionSolicitudes.correcta(solicitud("SOL-2", EstadoSolicitud.REALIZADA, false)));
            assertAll(
                    () -> assertTrue(html.contains("No se puede modificar esta solicitud porque está REALIZADA")),
                    () -> assertFalse(html.contains("<form")));
        }

        @Test
        @DisplayName("si la solicitud no se puede consultar, muestra el error")
        void errorAlConsultar() {
            String html = VistaGestionSolicitudesHtml.modificar("MED-1", TIPOS,
                    RespuestaGestionSolicitudes.error(TipoError.PERMISOS, "No es suya"));
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos:")),
                    () -> assertTrue(html.contains("Volver a mis solicitudes")));
        }

        @Test
        @DisplayName("tras un error conserva lo que el médico había escrito y muestra el error")
        void conservaLoEscrito() {
            // Preparar
            FormularioModificacion escrito = new FormularioModificacion("SOL-1", "RX-TORAX", PELIGROSO, "", "PREFERENTE");
            // Ejecutar
            String html = VistaGestionSolicitudesHtml.formularioModificacion("MED-1", TIPOS, escrito,
                    RespuestaGestionSolicitudes.error(TipoError.VALIDACION, "Falta la justificación"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos:</strong> Falta la justificación")),
                    () -> assertTrue(html.contains("<option value=\"RX-TORAX\" selected>")),
                    () -> assertTrue(html.contains("value=\"PREFERENTE\" checked")),
                    () -> assertTrue(html.contains("&lt;script&gt;")),
                    () -> assertFalse(html.contains(PELIGROSO)));
        }
    }

    @Nested
    @DisplayName("Eliminación")
    class Eliminacion {

        @Test
        @DisplayName("pide confirmación mostrando los datos de la solicitud")
        void confirmacion() {
            String html = VistaGestionSolicitudesHtml.confirmarEliminacion("MED-1",
                    RespuestaGestionSolicitudes.correcta(solicitud("SOL-1", EstadoSolicitud.PENDIENTE, true)));
            assertAll(
                    () -> assertTrue(html.contains("¿Seguro que quiere eliminar esta solicitud?")),
                    () -> assertTrue(html.contains("<li>Prueba: TAC abdominal</li>")),
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/mis-solicitudes/eliminar\">")),
                    () -> assertTrue(html.contains("Confirmar eliminación")),
                    () -> assertTrue(html.contains("href=\"/mis-solicitudes?idMedico=MED-1\"")));
        }

        @Test
        @DisplayName("una solicitud no gestionable no ofrece el botón de confirmar")
        void noGestionable() {
            String html = VistaGestionSolicitudesHtml.confirmarEliminacion("MED-1",
                    RespuestaGestionSolicitudes.correcta(solicitud("SOL-2", EstadoSolicitud.CITADA, false)));
            assertAll(
                    () -> assertTrue(html.contains("No se puede eliminar esta solicitud porque está CITADA")),
                    () -> assertFalse(html.contains("Confirmar eliminación")));
        }

        @Test
        @DisplayName("si la solicitud no se puede consultar, muestra el error")
        void errorAlConsultar() {
            String html = VistaGestionSolicitudesHtml.confirmarEliminacion("MED-1",
                    RespuestaGestionSolicitudes.error(TipoError.PERMISOS, "No es suya"));
            assertTrue(html.contains("Sin permisos:</strong> No es suya"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(TipoError.class)
    @DisplayName("cada tipo de error tiene su título")
    void tituloDeCadaError(TipoError tipo) {
        String html = VistaGestionSolicitudesHtml.error("MED-1", RespuestaGestionSolicitudes.error(tipo, "mensaje"));
        String titulo = switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        assertTrue(html.contains("<strong>" + titulo + ":</strong> mensaje"));
    }

    @Test
    @DisplayName("la identificación pide el médico con su etiqueta")
    void identificacion() {
        String html = VistaGestionSolicitudesHtml.identificacion(PELIGROSO);
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/mis-solicitudes\">")),
                () -> assertTrue(html.contains("<label for=\"idMedico\">")),
                () -> assertTrue(html.contains("lang=\"es\"")),
                () -> assertFalse(html.contains(PELIGROSO)));
    }
}
