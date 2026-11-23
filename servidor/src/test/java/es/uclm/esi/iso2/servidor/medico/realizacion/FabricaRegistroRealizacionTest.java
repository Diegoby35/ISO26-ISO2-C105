package es.uclm.esi.iso2.servidor.medico.realizacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests de la fábrica del CU20: datos de ejemplo suficientes para probar la pantalla a mano. */
@DisplayName("CU20 - Fábrica con datos de ejemplo")
class FabricaRegistroRealizacionTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 20).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Carga dos pruebas citadas ayer, una sin requisitos y otra con preparación y consentimiento")
    void datosDeEjemplo() {
        // Preparar
        ICitaRepository citas = new CitaRepositoryEnMemoria();
        // Ejecutar
        IRegistroRealizacionService servicio = FabricaRegistroRealizacion.crearConDatosDeEjemplo(citas,
                new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(), RELOJ);
        ResultadoRealizacion rx = servicio.consultarCita(FabricaRegistroRealizacion.MEDICO_EJEMPLO,
                FabricaRegistroRealizacion.CITA_SIN_REQUISITOS);
        ResultadoRealizacion tac = servicio.consultarCita(FabricaRegistroRealizacion.OTRO_MEDICO_EJEMPLO,
                FabricaRegistroRealizacion.CITA_CON_REQUISITOS);
        // Comprobar
        assertAll(
                () -> assertEquals(2, citas.obtenerTodas().size()),
                () -> assertEquals(LocalDate.of(2026, 11, 19), rx.fechaHoraCita().toLocalDate()),
                () -> assertEquals(EstadoCita.PROGRAMADA, rx.estadoCita()),
                () -> assertFalse(rx.requierePreparacion() || rx.requiereConsentimiento()),
                () -> assertTrue(tac.requierePreparacion() && tac.requiereConsentimiento()));
    }

    @Test
    @DisplayName("La variante sin parámetros monta un servicio que funciona")
    void sinParametros() {
        // Ejecutar
        IRegistroRealizacionService servicio = FabricaRegistroRealizacion.crearConDatosDeEjemplo();
        // Comprobar
        assertTrue(servicio.consultarCita(FabricaRegistroRealizacion.MEDICO_EJEMPLO,
                FabricaRegistroRealizacion.CITA_SIN_REQUISITOS).registrable());
    }
}
