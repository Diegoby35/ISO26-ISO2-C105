package es.uclm.esi.iso2.servidor.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("Fábrica del servicio de solicitudes con datos de ejemplo")
class FabricaSolicitudPruebasTest {

    @Test
    @DisplayName("monta un servicio que registra una solicitud de extremo a extremo")
    void flujoCompleto() {
        SolicitudRepositoryEnMemoria repositorio = new SolicitudRepositoryEnMemoria();
        ISolicitudPruebasService service = FabricaSolicitudPruebas.crearConDatosDeEjemplo(repositorio);
        String codigo = service.consultarCatalogo().get(0).codigo();

        ResultadoSolicitud resultado = service.solicitarPrueba(FabricaSolicitudPruebas.MEDICO_EJEMPLO,
                new DatosSolicitud("PAC-1", codigo, "Indicación", "Justificación", Prioridad.ORDINARIA));

        assertEquals(EstadoSolicitud.PENDIENTE, resultado.estado());
        assertEquals(1, repositorio.buscarPendientes().size());
    }

    @Test
    @DisplayName("aplica los permisos con los datos de ejemplo")
    void aplicaPermisos() {
        ISolicitudPruebasService service = FabricaSolicitudPruebas.crearConDatosDeEjemplo();
        DatosSolicitud paraPac2 = new DatosSolicitud("PAC-2", "RX-TORAX", "Indicación", "Justificación",
                Prioridad.URGENTE);

        assertThrows(SecurityException.class,
                () -> service.solicitarPrueba(FabricaSolicitudPruebas.MEDICO_EJEMPLO, paraPac2));
        assertEquals(EstadoSolicitud.PENDIENTE,
                service.solicitarPrueba(FabricaSolicitudPruebas.OTRO_MEDICO_EJEMPLO, paraPac2).estado());
    }
}
