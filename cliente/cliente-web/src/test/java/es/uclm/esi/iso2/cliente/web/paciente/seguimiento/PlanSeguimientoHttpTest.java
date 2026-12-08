package es.uclm.esi.iso2.cliente.web.paciente.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.FabricaPlanSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;

@DisplayName("CU10 cliente - Atención de peticiones HTTP del plan de seguimiento")
class PlanSeguimientoHttpTest {

    private static final String PACIENTE = FabricaPlanSeguimiento.PACIENTE_EJEMPLO;

    private final PlanSeguimientoControlador controlador = new PlanSeguimientoControlador(
            FabricaPlanSeguimiento.crearConDatosDeEjemplo(new PrescripcionSeguimientoRepositoryEnMemoria(),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), FabricaPlanSeguimiento.registroPacientesDeEjemplo(),
                    Clock.fixed(Instant.parse("2026-12-09T09:00:00Z"), ZoneId.of("Europe/Madrid"))));

    private String get(String uri) throws IOException {
        IntercambioFalso intercambio = IntercambioFalso.get(uri);
        PlanSeguimientoHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin paciente muestra el acceso; con paciente, su plan con las revisiones estimadas")
    void accesoYPlan() throws IOException {
        // Ejecutar
        String acceso = get(PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO);
        String plan = get(PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO + "?idPaciente=" + PACIENTE);
        // Comprobar
        assertAll(
                () -> assertTrue(acceso.contains("Ver mi plan de seguimiento")),
                () -> assertFalse(acceso.contains("<section>")),
                () -> assertTrue(plan.contains("TAC abdominal con contraste")),
                () -> assertTrue(plan.contains("<td>2 de 4</td><td>09/12/2026</td>")),
                () -> assertTrue(plan.contains("Mamografía")),
                () -> assertTrue(plan.contains("Ecografía abdominal (finalizado)")),
                () -> assertFalse(plan.contains("Radiografía de tórax")));
    }

    @Test
    @DisplayName("GET de un usuario que no es paciente muestra el error de permisos sin datos")
    void noPaciente() throws IOException {
        // Ejecutar
        String html = get(PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO + "?idPaciente=MED-1");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertFalse(html.contains("<section>")));
    }
}
