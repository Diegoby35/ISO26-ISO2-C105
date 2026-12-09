package es.uclm.esi.iso2.servidor.administracion.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CU31 - Datos de ejemplo de los informes operativos")
class FabricaInformesOperativosTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);

    @Test
    @DisplayName("CE: el día de ejemplo da un informe con todas las secciones rellenas")
    void informeDeEjemplo() {
        // Preparar
        IInformesOperativosService servicio = FabricaInformesOperativos.crearConDatosDeEjemplo(
                Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC));
        // Ejecutar
        ResultadoInformeOperativo informe = servicio.generarInforme(FabricaInformesOperativos.ADMINISTRATIVO_EJEMPLO,
                new DatosInformeOperativo(HOY.minusDays(7), HOY.plusDays(7), null, null));
        // Comprobar
        assertAll(
                () -> assertEquals(2, informe.citas().pendientes()),
                () -> assertEquals(2, informe.citas().atendidas()),
                () -> assertEquals(2, informe.citas().canceladas()),
                () -> assertEquals(1, informe.cancelaciones().porPaciente()),
                () -> assertEquals(1, informe.cancelaciones().porAdministrativo()),
                () -> assertEquals(1, informe.ocupacion().size()),
                () -> assertEquals(1, informe.ocupacion().get(0).ocupados()),
                () -> assertEquals(1, informe.esperas().enListaDeEspera()),
                () -> assertEquals(1, informe.incidencias().size()),
                () -> assertTrue(informe.cargaMedicos().size() >= 2));
    }

    @Test
    @DisplayName("CE: la variante sin argumentos también monta el servicio")
    void varianteSinArgumentos() {
        // Ejecutar
        IInformesOperativosService servicio = FabricaInformesOperativos.crearConDatosDeEjemplo();
        LocalDate hoy = LocalDate.now();
        // Comprobar
        assertTrue(servicio.generarInforme(FabricaInformesOperativos.ADMINISTRATIVO_EJEMPLO,
                new DatosInformeOperativo(hoy.minusDays(7), hoy.plusDays(7), null, null)).citas().total() >= 6);
    }
}
