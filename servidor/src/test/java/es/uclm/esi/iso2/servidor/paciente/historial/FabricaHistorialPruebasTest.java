package es.uclm.esi.iso2.servidor.paciente.historial;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU07 - Datos de ejemplo del historial de pruebas")
class FabricaHistorialPruebasTest {

    private final IHistorialPruebasService servicio = FabricaHistorialPruebas.crearConDatosDeEjemplo(
            new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(),
            new InformeRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
            CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
            Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneId.of("Europe/Madrid")));

    @Test
    @DisplayName("CE: el paciente de ejemplo ve sus tres pruebas realizadas, de la más reciente a la más antigua")
    void historialDeEjemplo() {
        // Ejecutar
        ResultadoHistorialPruebas historial = servicio.consultarHistorial(FabricaHistorialPruebas.PACIENTE_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(FabricaHistorialPruebas.PRUEBA_SIN_INFORME,
                        FabricaHistorialPruebas.PRUEBA_INFORME_EN_BORRADOR, FabricaHistorialPruebas.PRUEBA_INFORMADA),
                        historial.pruebas().stream().map(ResultadoPruebaRealizada::idCita).toList()),
                () -> assertEquals(List.of(false, false, true),
                        historial.pruebas().stream().map(ResultadoPruebaRealizada::informeDisponible).toList()));
    }

    @Test
    @DisplayName("CE: la radiografía muestra la versión 2 del informe y la ecografía no enseña el borrador")
    void detallesDeEjemplo() {
        // Ejecutar
        ResultadoDetallePrueba informada = servicio.consultarPrueba(FabricaHistorialPruebas.PACIENTE_EJEMPLO,
                FabricaHistorialPruebas.PRUEBA_INFORMADA);
        ResultadoDetallePrueba borrador = servicio.consultarPrueba(FabricaHistorialPruebas.PACIENTE_EJEMPLO,
                FabricaHistorialPruebas.PRUEBA_INFORME_EN_BORRADOR);
        // Comprobar
        assertAll(
                () -> assertEquals(2, informada.versionInforme()),
                () -> assertNotNull(informada.conclusion()),
                () -> assertFalse(borrador.informeDisponible()));
    }

    @Test
    @DisplayName("ERR: la prueba programada y la de otro paciente dan los errores de ejemplo")
    void erroresDeEjemplo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalStateException.class, () -> servicio.consultarPrueba(
                        FabricaHistorialPruebas.PACIENTE_EJEMPLO, FabricaHistorialPruebas.PRUEBA_PROGRAMADA)),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarPrueba(
                        FabricaHistorialPruebas.PACIENTE_EJEMPLO, FabricaHistorialPruebas.PRUEBA_DE_OTRO_PACIENTE)),
                () -> assertEquals(1, servicio.consultarHistorial(FabricaHistorialPruebas.OTRO_PACIENTE_EJEMPLO)
                        .pruebas().size()));
    }

    @Test
    @DisplayName("CE: la variante sin argumentos también monta el servicio con los datos de ejemplo")
    void varianteSinArgumentos() {
        // Ejecutar
        IHistorialPruebasService porDefecto = FabricaHistorialPruebas.crearConDatosDeEjemplo();
        // Comprobar
        assertTrue(porDefecto.consultarHistorial(FabricaHistorialPruebas.PACIENTE_EJEMPLO).pruebas().size() >= 3);
    }
}
