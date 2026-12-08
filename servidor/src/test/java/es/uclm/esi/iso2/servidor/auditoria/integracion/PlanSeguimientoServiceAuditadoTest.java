package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.IPlanSeguimientoService;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoPlanSeguimiento;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.ResultadoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;

@DisplayName("CU35 - Auditoría de la consulta del plan de seguimiento (CU10)")
class PlanSeguimientoServiceAuditadoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final AuditoriaClinica auditoria = new AuditoriaClinica(registro,
            Clock.fixed(Instant.parse("2026-12-09T09:00:00Z"), ZoneOffset.UTC));
    private RuntimeException error;
    private ResultadoPlanSeguimiento devuelto;

    private final IPlanSeguimientoService real = idPaciente -> {
        if (error != null) {
            throw error;
        }
        devuelto = new ResultadoPlanSeguimiento(idPaciente, List.of(seguimiento("PSG-1"), seguimiento("PSG-2")));
        return devuelto;
    };

    private static ResultadoSeguimiento seguimiento(String id) {
        return new ResultadoSeguimiento(id, "Mamografía", "MAMOGRAFIA", MotivoSeguimiento.CRIBADO, "", null, HOY,
                EstadoPrescripcion.ACTIVA, List.of(), List.of());
    }

    @Test
    @DisplayName("CE: el plan deja un CONSULTAR de la PRESCRIPCION_SEGUIMIENTO por cada seguimiento mostrado, del CU10")
    void planTrazado() {
        // Ejecutar
        ResultadoPlanSeguimiento plan = new PlanSeguimientoServiceAuditado(real, auditoria).consultarPlan("PAC-3");
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertSame(devuelto, plan),
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.casoDeUso().equals("CU10")
                        && t.idUsuario().equals("PAC-3") && t.idPaciente().equals("PAC-3")
                        && t.recurso() == TipoRecursoClinico.PRESCRIPCION_SEGUIMIENTO
                        && t.operacion() == OperacionClinica.CONSULTAR && t.resultado() == ResultadoAcceso.PERMITIDO)),
                () -> assertEquals(List.of("PSG-1", "PSG-2"), trazas.stream().map(AccesoClinico::idRecurso).toList()));
    }

    @Test
    @DisplayName("ERR: una consulta sin permisos queda como DENEGADO y la excepción llega al cliente")
    void denegado() {
        // Preparar
        error = new SecurityException("No");
        IPlanSeguimientoService auditado = new PlanSeguimientoServiceAuditado(real, auditoria);
        // Ejecutar
        SecurityException e = assertThrows(SecurityException.class, () -> auditado.consultarPlan("MED-1"));
        // Comprobar: llega la misma excepción, con su mensaje
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertSame(error, e),
                () -> assertEquals("No", e.getMessage()),
                () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                () -> assertEquals("MED-1", traza.idUsuario()),
                () -> assertEquals("MED-1", traza.idPaciente()),
                () -> assertNull(traza.idRecurso()));
    }

    @Test
    @DisplayName("ERR: otros errores no son accesos y no se trazan")
    void otrosErroresNoSeTrazan() {
        // Preparar
        error = new IllegalStateException("Fallo");
        IPlanSeguimientoService auditado = new PlanSeguimientoServiceAuditado(real, auditoria);
        // Ejecutar
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> auditado.consultarPlan("PAC-3"));
        // Comprobar
        assertAll(
                () -> assertEquals("Fallo", e.getMessage()),
                () -> assertTrue(registro.obtenerTodas().isEmpty()));
    }
}
