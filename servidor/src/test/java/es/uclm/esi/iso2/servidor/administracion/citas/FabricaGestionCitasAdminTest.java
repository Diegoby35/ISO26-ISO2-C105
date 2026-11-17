package es.uclm.esi.iso2.servidor.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;

/** Tests de la fábrica del CU25 con datos de ejemplo y de su control de acceso simulado. */
@DisplayName("CU25 - Fábrica con datos de ejemplo")
class FabricaGestionCitasAdminTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    @Test
    @DisplayName("Monta un servicio con una cita futura y otra realizada del paciente de ejemplo")
    void datosDeEjemplo() {
        // Preparar
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        // Ejecutar
        IGestionCitasAdminService servicio = FabricaGestionCitasAdmin.crearConDatosDeEjemplo(citas, RELOJ);
        List<ResultadoCita> historial = servicio.consultarHistorialPaciente(
                FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO, "PAC-1");
        // Comprobar
        assertAll(
                () -> assertEquals(2, citas.obtenerTodas().size()),
                () -> assertEquals(2, historial.size()),
                () -> assertTrue(historial.stream().anyMatch(c -> c.getEstado() == EstadoCita.REALIZADA)));
    }

    @Test
    @DisplayName("La variante sin parámetros solo admite al administrativo de ejemplo")
    void sinParametros() {
        // Preparar
        IGestionCitasAdminService servicio = FabricaGestionCitasAdmin.crearConDatosDeEjemplo();
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("CITA-EJ-2", servicio.consultarCita(
                        FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO, "CITA-EJ-2").getIdCita()),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarCita("MED-1", "CITA-EJ-2")));
    }

    @Test
    @DisplayName("El control de acceso en memoria reconoce solo a los administrativos indicados")
    void controlAcceso() {
        // Preparar
        IControlAccesoAdministrativo control = new ControlAccesoAdministrativoEnMemoria(Set.of("ADMVO-1"));
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(control.esAdministrativo("ADMVO-1")),
                () -> assertFalse(control.esAdministrativo("MED-1")),
                () -> assertFalse(control.esAdministrativo(null)));
    }
}
