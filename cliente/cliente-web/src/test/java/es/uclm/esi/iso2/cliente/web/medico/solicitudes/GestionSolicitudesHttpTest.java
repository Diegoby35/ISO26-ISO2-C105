package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaGestionSolicitudes;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU14 con el {@link IntercambioFalso} común y el servicio
 * de la fábrica con sus datos de ejemplo (SOL-EJ-1 pendiente, SOL-EJ-2 citada, SOL-EJ-4 de otro médico).
 */
@DisplayName("CU14 cliente - Atención de peticiones HTTP de gestión de solicitudes")
class GestionSolicitudesHttpTest {

    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 21, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final SolicitudRepositoryEnMemoria repositorio = new SolicitudRepositoryEnMemoria();
    private final GestionSolicitudesControlador controlador = new GestionSolicitudesControlador(
            FabricaGestionSolicitudes.crearConDatosDeEjemplo(repositorio, RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        GestionSolicitudesHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private EstadoSolicitud estado(String idSolicitud) {
        return repositorio.buscarPorId(idSolicitud).orElseThrow().estado();
    }

    @Nested
    @DisplayName("GET muestra pantallas sin cambiar datos")
    class Pantallas {

        @Test
        @DisplayName("sin médico pide identificarse")
        void sinMedico() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes"));
            assertTrue(html.contains("Ver mis solicitudes"));
        }

        @Test
        @DisplayName("con médico muestra solo sus solicitudes")
        void lista() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes?idMedico=MED-1"));
            assertAll(
                    () -> assertTrue(html.contains("<td>SOL-EJ-1</td>")),
                    () -> assertTrue(html.contains("<td>SOL-EJ-2</td>")),
                    () -> assertFalse(html.contains("SOL-EJ-4")));
        }

        @Test
        @DisplayName("un usuario que no es médico ve el error de permisos")
        void noMedico() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes?idMedico=ADMVO-1"));
            assertTrue(html.contains("Sin permisos"));
        }

        @Test
        @DisplayName("GET /modificar muestra el formulario de una solicitud pendiente")
        void formularioModificar() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes/modificar?idMedico=MED-1&idSolicitud=SOL-EJ-1"));
            assertTrue(html.contains("Guardar cambios"));
        }

        @Test
        @DisplayName("GET /eliminar pide confirmación y la solicitud sigue pendiente")
        void confirmarEliminar() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes/eliminar?idMedico=MED-1&idSolicitud=SOL-EJ-1"));
            assertAll(
                    () -> assertTrue(html.contains("Confirmar eliminación")),
                    () -> assertEquals(EstadoSolicitud.PENDIENTE, estado("SOL-EJ-1")));
        }

        @Test
        @DisplayName("GET /eliminar de una solicitud ajena muestra el error de permisos")
        void eliminarAjena() throws IOException {
            String html = atender(IntercambioFalso.get("/mis-solicitudes/eliminar?idMedico=MED-1&idSolicitud=SOL-EJ-4"));
            assertTrue(html.contains("Sin permisos"));
        }
    }

    @Nested
    @DisplayName("POST aplica la acción y vuelve al estado actualizado")
    class Acciones {

        @Test
        @DisplayName("POST /modificar guarda los cambios y vuelve a la lista con la confirmación")
        void modificar() throws IOException {
            String html = atender(IntercambioFalso.post("/mis-solicitudes/modificar", "idMedico=MED-1"
                    + "&idSolicitud=SOL-EJ-1&codigoTipoPrueba=TAC-ABD&indicacionClinica=Dolor"
                    + "&justificacion=Valorar&prioridad=URGENTE"));
            assertAll(
                    () -> assertTrue(html.contains("Solicitud SOL-EJ-1 modificada.")),
                    () -> assertTrue(html.contains("<td>TAC abdominal con contraste</td>")),
                    () -> assertEquals("TAC-ABD", repositorio.buscarPorId("SOL-EJ-1").orElseThrow().codigoTipoPrueba()));
        }

        @Test
        @DisplayName("POST /modificar con error vuelve al formulario con lo escrito")
        void modificarConError() throws IOException {
            String html = atender(IntercambioFalso.post("/mis-solicitudes/modificar", "idMedico=MED-1"
                    + "&idSolicitud=SOL-EJ-1&codigoTipoPrueba=TAC-ABD&indicacionClinica=Texto+nuevo"
                    + "&justificacion=&prioridad=URGENTE"));
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos")),
                    () -> assertTrue(html.contains(">Texto nuevo</textarea>")),
                    () -> assertEquals("RX-TORAX", repositorio.buscarPorId("SOL-EJ-1").orElseThrow().codigoTipoPrueba()));
        }

        @Test
        @DisplayName("POST /eliminar cancela la solicitud y vuelve a la lista con la confirmación")
        void eliminar() throws IOException {
            String html = atender(IntercambioFalso.post("/mis-solicitudes/eliminar",
                    "idMedico=MED-1&idSolicitud=SOL-EJ-1"));
            assertAll(
                    () -> assertTrue(html.contains("Solicitud SOL-EJ-1 eliminada")),
                    () -> assertEquals(EstadoSolicitud.CANCELADA, estado("SOL-EJ-1")));
        }

        @Test
        @DisplayName("POST /eliminar de una solicitud citada muestra el conflicto y no la cambia")
        void eliminarCitada() throws IOException {
            String html = atender(IntercambioFalso.post("/mis-solicitudes/eliminar",
                    "idMedico=MED-1&idSolicitud=SOL-EJ-2"));
            assertAll(
                    () -> assertTrue(html.contains("No se puede realizar la operación")),
                    () -> assertEquals(EstadoSolicitud.CITADA, estado("SOL-EJ-2")));
        }
    }
}
