package es.uclm.esi.iso2.servidor.medico.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests de la fábrica del CU18: datos de ejemplo suficientes para probar la pantalla a mano. */
@DisplayName("CU18 - Fábrica con datos de ejemplo")
class FabricaCreacionInformesTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 20).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Carga una prueba realizada sin informe y otra con el informe firmado, de pacientes distintos")
    void datosDeEjemplo() {
        // Ejecutar
        ICreacionInformesService servicio = FabricaCreacionInformes.crearConDatosDeEjemplo(
                new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                new RealizacionRepositoryEnMemoria(), new InformeRepositoryEnMemoria(), RELOJ);
        ResultadoInforme sinInforme = servicio.consultarPrueba(FabricaCreacionInformes.MEDICO_EJEMPLO,
                FabricaCreacionInformes.PRUEBA_SIN_INFORME);
        ResultadoInforme firmado = servicio.consultarPrueba(FabricaCreacionInformes.OTRO_MEDICO_EJEMPLO,
                FabricaCreacionInformes.PRUEBA_CON_INFORME_FIRMADO);
        // Comprobar
        assertAll(
                () -> assertEquals(LocalDate.of(2026, 11, 18), sinInforme.fechaHoraCita().toLocalDate()),
                () -> assertNull(sinInforme.actual()),
                () -> assertEquals(EstadoSolicitud.REALIZADA, sinInforme.estadoSolicitud()),
                () -> assertTrue(firmado.versionable()),
                () -> assertEquals(EstadoSolicitud.INFORMADA, firmado.estadoSolicitud()),
                // Cada paciente está a cargo de su médico (D-11)
                () -> assertThrows(SecurityException.class, () -> servicio.consultarPrueba(
                        FabricaCreacionInformes.MEDICO_EJEMPLO, FabricaCreacionInformes.PRUEBA_CON_INFORME_FIRMADO)));
    }

    @Test
    @DisplayName("La variante sin parámetros monta un servicio que funciona")
    void sinParametros() {
        // Ejecutar
        ICreacionInformesService servicio = FabricaCreacionInformes.crearConDatosDeEjemplo();
        // Comprobar
        assertFalse(servicio.consultarPrueba(FabricaCreacionInformes.MEDICO_EJEMPLO,
                FabricaCreacionInformes.PRUEBA_SIN_INFORME).versionable());
    }
}
