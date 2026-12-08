package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

@DisplayName("CU10 - Datos de ejemplo del plan de seguimiento")
class FabricaPlanSeguimientoTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-09T09:00:00Z"), ZoneId.of("Europe/Madrid"));
    private static final LocalDate HOY = LocalDate.now(RELOJ);

    private final PrescripcionSeguimientoRepositoryEnMemoria prescripciones = new PrescripcionSeguimientoRepositoryEnMemoria();

    private IPlanSeguimientoService servicio() {
        return FabricaPlanSeguimiento.crearConDatosDeEjemplo(prescripciones,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), FabricaPlanSeguimiento.registroPacientesDeEjemplo(),
                RELOJ);
    }

    @Test
    @DisplayName("CE: el paciente de ejemplo ve sus tres seguimientos, primero los activos")
    void planDeEjemplo() {
        // Ejecutar
        ResultadoPlanSeguimiento plan = servicio().consultarPlan(FabricaPlanSeguimiento.PACIENTE_EJEMPLO);
        // Comprobar
        assertEquals(List.of(FabricaPlanSeguimiento.SEGUIMIENTO_CRIBADO, FabricaPlanSeguimiento.SEGUIMIENTO_ONCOLOGICO,
                        FabricaPlanSeguimiento.SEGUIMIENTO_FINALIZADO),
                plan.seguimientos().stream().map(ResultadoSeguimiento::idPrescripcion).toList());
    }

    @Test
    @DisplayName("CE: la revisión oncológica tiene pendientes la 2.ª (hoy), la 3.ª y la 4.ª; la finalizada, ninguna")
    void revisionesDeEjemplo() {
        // Ejecutar
        List<ResultadoSeguimiento> seguimientos = servicio().consultarPlan(FabricaPlanSeguimiento.PACIENTE_EJEMPLO)
                .seguimientos();
        ResultadoSeguimiento oncologico = seguimientos.get(1);
        ResultadoSeguimiento finalizado = seguimientos.get(2);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(new RevisionPrevista(2, HOY), new RevisionPrevista(3, HOY.plusMonths(6)),
                        new RevisionPrevista(4, HOY.plusMonths(12))), oncologico.proximasRevisiones()),
                () -> assertFalse(oncologico.indicaciones().isEmpty()),
                () -> assertFalse(finalizado.activo()),
                () -> assertTrue(finalizado.proximasRevisiones().isEmpty()),
                () -> assertFalse(finalizado.explicacion().isBlank()));
    }

    @Test
    @DisplayName("CE: el otro paciente solo ve su seguimiento y un médico no ve ninguno")
    void otroPaciente() {
        // Preparar
        IPlanSeguimientoService servicio = servicio();
        // Ejecutar
        ResultadoPlanSeguimiento plan = servicio.consultarPlan(FabricaPlanSeguimiento.OTRO_PACIENTE_EJEMPLO);
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(FabricaPlanSeguimiento.SEGUIMIENTO_DE_OTRO_PACIENTE),
                        plan.seguimientos().stream().map(ResultadoSeguimiento::idPrescripcion).toList()),
                () -> assertEquals("Solo un paciente identificado puede consultar su plan de seguimiento.",
                        assertThrows(SecurityException.class, () -> servicio.consultarPlan("MED-1")).getMessage()));
    }

    @Test
    @DisplayName("CE: no pisa una prescripción que ya estaba en el repositorio compartido")
    void noPisaDatos() {
        // Preparar
        prescripciones.guardar(new PrescripcionSeguimiento(FabricaPlanSeguimiento.SEGUIMIENTO_CRIBADO, "PAC-2",
                "MED-2", "MAMO", MotivoSeguimiento.CRIBADO, "", new Periodicidad(1, UnidadPeriodicidad.MESES, 1),
                HOY, HOY.atStartOfDay(), EstadoPrescripcion.ACTIVA));
        // Ejecutar
        servicio();
        // Comprobar
        assertEquals("PAC-2", prescripciones.buscarPorId(FabricaPlanSeguimiento.SEGUIMIENTO_CRIBADO)
                .orElseThrow().idPaciente());
    }

    @Test
    @DisplayName("CE: la variante sin parámetros monta el servicio con sus propios datos")
    void sinParametros() {
        // Ejecutar
        IPlanSeguimientoService servicio = FabricaPlanSeguimiento.crearConDatosDeEjemplo();
        // Comprobar
        assertNotNull(servicio.consultarPlan(FabricaPlanSeguimiento.PACIENTE_EJEMPLO));
    }
}
