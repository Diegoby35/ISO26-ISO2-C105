package es.uclm.esi.iso2.servidor.medico.estadisticas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU22 - Fábrica del servicio de estadísticas de solicitudes")
class FabricaEstadisticasSolicitudesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final DatosFiltroEstadisticas DIEZ_SEMANAS =
            new DatosFiltroEstadisticas(HOY.minusDays(70), HOY, null, null);

    @Test
    @DisplayName("CE: los datos de ejemplo cubren todos los estados y solo cuentan los del médico de ejemplo")
    void datosDeEjemplo() {
        // Preparar
        IEstadisticasSolicitudesService servicio = FabricaEstadisticasSolicitudes.crearConDatosDeEjemplo(RELOJ);

        // Ejecutar
        ResultadoEstadisticasSolicitudes r = servicio.consultarEstadisticas(
                FabricaEstadisticasSolicitudes.MEDICO_EJEMPLO, DIEZ_SEMANAS);

        // Comprobar
        var s = r.solicitudes();
        assertAll(
                () -> assertEquals(5, s.total()),
                () -> assertEquals(1, s.pendientes()),
                () -> assertEquals(1, s.citadas()),
                () -> assertEquals(1, s.realizadas()),
                () -> assertEquals(1, s.informadas()),
                () -> assertEquals(1, s.canceladas()),
                () -> assertEquals(2.0, r.esperas().stream().filter(e -> e.prioridad() == Prioridad.URGENTE)
                        .findFirst().orElseThrow().diasMediosHastaCita(), 1e-9),
                () -> assertEquals(1, r.adherencia().prescripcionesActivas()),
                () -> assertEquals(3, r.adherencia().revisionesVencidas()),
                () -> assertEquals(1, r.adherencia().revisionesCumplidas()));
    }

    @Test
    @DisplayName("CE: el otro médico de ejemplo solo ve su solicitud")
    void otroMedico() {
        IEstadisticasSolicitudesService servicio = FabricaEstadisticasSolicitudes.crearConDatosDeEjemplo(RELOJ);
        assertEquals(1, servicio.consultarEstadisticas(FabricaEstadisticasSolicitudes.OTRO_MEDICO_EJEMPLO, DIEZ_SEMANAS)
                .solicitudes().total());
    }

    @Test
    @DisplayName("CE: con el reloj del sistema también se crea")
    void conRelojDelSistema() {
        assertNotNull(FabricaEstadisticasSolicitudes.crearConDatosDeEjemplo());
    }

    @Test
    @DisplayName("ERR: un administrativo no es un médico autorizado")
    void administrativoNoAutorizado() {
        IEstadisticasSolicitudesService servicio = FabricaEstadisticasSolicitudes.crearConDatosDeEjemplo(RELOJ);
        assertThrows(SecurityException.class, () -> servicio.consultarEstadisticas("ADMVO-1", DIEZ_SEMANAS));
    }
}
