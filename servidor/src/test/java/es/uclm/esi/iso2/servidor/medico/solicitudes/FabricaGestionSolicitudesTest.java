package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU14 - Fábrica del servicio de gestión de solicitudes con datos de ejemplo")
class FabricaGestionSolicitudesTest {

    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 21, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("el médico de ejemplo ve sus tres solicitudes y solo la pendiente es gestionable")
    void datosDeEjemplo() {
        // Preparar
        IGestionSolicitudesService service =
                FabricaGestionSolicitudes.crearConDatosDeEjemplo(new SolicitudRepositoryEnMemoria(), RELOJ);
        // Ejecutar
        List<ResultadoGestionSolicitud> suyas = service.consultarSolicitudes(FabricaGestionSolicitudes.MEDICO_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(FabricaGestionSolicitudes.SOLICITUD_PENDIENTE_EJEMPLO,
                                FabricaGestionSolicitudes.SOLICITUD_CITADA_EJEMPLO,
                                FabricaGestionSolicitudes.SOLICITUD_REALIZADA_EJEMPLO),
                        suyas.stream().map(ResultadoGestionSolicitud::idSolicitud).toList()),
                () -> assertEquals(List.of(true, false, false),
                        suyas.stream().map(ResultadoGestionSolicitud::gestionable).toList()));
    }

    @Test
    @DisplayName("el médico de ejemplo no puede tocar la solicitud del otro médico")
    void aplicaPermisos() {
        IGestionSolicitudesService service = FabricaGestionSolicitudes.crearConDatosDeEjemplo();
        assertThrows(SecurityException.class, () -> service.eliminarSolicitud(
                FabricaGestionSolicitudes.MEDICO_EJEMPLO, FabricaGestionSolicitudes.SOLICITUD_DE_OTRO_MEDICO_EJEMPLO));
        assertEquals(EstadoSolicitud.CANCELADA, service.eliminarSolicitud(FabricaGestionSolicitudes.OTRO_MEDICO_EJEMPLO,
                FabricaGestionSolicitudes.SOLICITUD_DE_OTRO_MEDICO_EJEMPLO).estado());
    }

    @Test
    @DisplayName("comparte el repositorio con el CU11: una solicitud recién creada se puede gestionar")
    void compartidoConCu11() {
        // Preparar
        SolicitudRepositoryEnMemoria repositorio = new SolicitudRepositoryEnMemoria();
        IGestionSolicitudesService gestion = FabricaGestionSolicitudes.crearConDatosDeEjemplo(repositorio, RELOJ);
        ISolicitudPruebasService solicitud = FabricaSolicitudPruebas.crearConDatosDeEjemplo(repositorio);
        // Ejecutar
        String id = solicitud.solicitarPrueba(FabricaSolicitudPruebas.MEDICO_EJEMPLO,
                new DatosSolicitud("PAC-1", "MAMO", "Indicación", "Justificación", Prioridad.ORDINARIA)).idSolicitud();
        // Comprobar
        ResultadoGestionSolicitud nueva = gestion.consultarSolicitud(FabricaGestionSolicitudes.MEDICO_EJEMPLO, id);
        assertAll(
                () -> assertTrue(nueva.gestionable()),
                () -> assertEquals("Mamografía", nueva.nombreTipoPrueba()),
                () -> assertFalse(gestion.consultarCatalogo().isEmpty()));
    }
}
