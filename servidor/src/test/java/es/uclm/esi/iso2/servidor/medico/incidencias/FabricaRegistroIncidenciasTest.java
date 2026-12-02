package es.uclm.esi.iso2.servidor.medico.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU21 - Fábrica con datos de ejemplo")
class FabricaRegistroIncidenciasTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDateTime.of(2026, 11, 30, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("CE: la prueba de ayer admite incidencias y ya tiene una; la de mañana y la cancelada no admiten")
    void datosDeEjemplo() {
        // Preparar
        IRegistroIncidenciasService servicio = FabricaRegistroIncidencias.crearConDatosDeEjemplo(
                new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(), new IncidenciaRepositoryEnMemoria(),
                RELOJ, CatalogoPruebasEnMemoria.conDatosDeEjemplo());
        String medico = FabricaRegistroIncidencias.MEDICO_EJEMPLO;
        // Ejecutar
        ResultadoIncidencias pasada = servicio.consultarPrueba(medico, FabricaRegistroIncidencias.CITA_PASADA);
        ResultadoIncidencias futura = servicio.consultarPrueba(medico, FabricaRegistroIncidencias.CITA_FUTURA);
        ResultadoIncidencias cancelada = servicio.consultarPrueba(FabricaRegistroIncidencias.OTRO_MEDICO_EJEMPLO,
                FabricaRegistroIncidencias.CITA_CANCELADA);
        // Comprobar
        assertAll(
                () -> assertTrue(pasada.puedeAnadirIncidencia()),
                () -> assertEquals(1, pasada.incidencias().size()),
                () -> assertEquals(TipoIncidencia.TECNICA, pasada.incidencias().get(0).tipo()),
                () -> assertFalse(futura.puedeAnadirIncidencia()),
                () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_NO_EMPEZADA, futura.motivoNoAnadir()),
                () -> assertFalse(cancelada.puedeAnadirIncidencia()),
                () -> assertEquals(RegistroIncidenciasServiceImpl.MOTIVO_CANCELADA, cancelada.motivoNoAnadir()));
    }

    @Test
    @DisplayName("CE: la variante sin parámetros usa el reloj del sistema y la prueba de ayer admite incidencias")
    void sinParametros() {
        // Ejecutar
        ResultadoIncidencias pasada = FabricaRegistroIncidencias.crearConDatosDeEjemplo()
                .consultarPrueba(FabricaRegistroIncidencias.MEDICO_EJEMPLO, FabricaRegistroIncidencias.CITA_PASADA);
        // Comprobar
        assertTrue(pasada.puedeAnadirIncidencia());
    }
}
