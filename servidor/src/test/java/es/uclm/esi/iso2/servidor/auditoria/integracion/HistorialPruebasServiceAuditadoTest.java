package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.historial.IHistorialPruebasService;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoPruebaRealizada;

@DisplayName("CU35 - Auditoría de la consulta del historial de pruebas (CU07)")
class HistorialPruebasServiceAuditadoTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 10, 0);

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final AuditoriaClinica auditoria = new AuditoriaClinica(registro,
            Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC));
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private RuntimeException error;
    private boolean conInforme;

    private final IHistorialPruebasService real = new IHistorialPruebasService() {
        @Override
        public ResultadoHistorialPruebas consultarHistorial(String idPaciente) {
            return responder(() -> new ResultadoHistorialPruebas(idPaciente, List.of(
                    new ResultadoPruebaRealizada("CITA-1", "Radiografía de tórax", "RADIOGRAFIA", FECHA, true),
                    new ResultadoPruebaRealizada("CITA-2", "Ecografía abdominal", "ECOGRAFIA", FECHA, false))));
        }

        @Override
        public ResultadoDetallePrueba consultarPrueba(String idPaciente, String idCita) {
            return responder(() -> conInforme
                    ? new ResultadoDetallePrueba(idCita, idPaciente, "Radiografía de tórax", "RADIOGRAFIA", FECHA,
                            "INF-2", 2, FECHA, "H", "C", "R")
                    : new ResultadoDetallePrueba(idCita, idPaciente, "Ecografía abdominal", "ECOGRAFIA", FECHA,
                            null, null, null, null, null, null));
        }
    };

    private <T> T responder(Supplier<T> resultado) {
        if (error != null) {
            throw error;
        }
        return resultado.get();
    }

    private IHistorialPruebasService auditado() {
        return new HistorialPruebasServiceAuditado(real, auditoria, citas);
    }

    @Test
    @DisplayName("CE: el historial deja un CONSULTAR de la CITA por cada prueba mostrada, del CU07")
    void historialTrazado() {
        // Ejecutar
        auditado().consultarHistorial("PAC-1");
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.casoDeUso().equals("CU07")
                        && t.idUsuario().equals("PAC-1") && t.idPaciente().equals("PAC-1")
                        && t.recurso() == TipoRecursoClinico.CITA && t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO)),
                () -> assertEquals(List.of("CITA-1", "CITA-2"), trazas.stream().map(AccesoClinico::idRecurso).toList()));
    }

    @Test
    @DisplayName("CE: abrir una prueba informada traza el INFORME vigente; sin informe, la CITA")
    void detalleTrazado() {
        // Ejecutar
        conInforme = true;
        auditado().consultarPrueba("PAC-1", "CITA-1");
        conInforme = false;
        auditado().consultarPrueba("PAC-1", "CITA-2");
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(TipoRecursoClinico.INFORME, trazas.get(0).recurso()),
                () -> assertEquals("INF-2", trazas.get(0).idRecurso()),
                () -> assertEquals(TipoRecursoClinico.CITA, trazas.get(1).recurso()),
                () -> assertEquals("CITA-2", trazas.get(1).idRecurso()));
    }

    @Test
    @DisplayName("ERR: un historial denegado queda como DENEGADO y la excepción llega al cliente")
    void historialDenegado() {
        // Preparar
        error = new SecurityException("No");
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado().consultarHistorial("MED-1"));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                () -> assertEquals("MED-1", traza.idUsuario()));
    }

    @Test
    @DisplayName("ERR: abrir la prueba de otro paciente queda DENEGADO a nombre del dueño de la cita")
    void pruebaAjenaDenegada() {
        // Preparar
        citas.guardar(new Cita("CITA-AJENA", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", FECHA,
                EstadoCita.REALIZADA));
        error = new SecurityException("No");
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado().consultarPrueba("PAC-1", " CITA-AJENA "));
        assertThrows(SecurityException.class, () -> auditado().consultarPrueba("PAC-1", "CITA-NO-EXISTE"));
        assertThrows(SecurityException.class, () -> auditado().consultarPrueba("MED-1", null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals("PAC-2", trazas.get(0).idPaciente()),
                () -> assertEquals("CITA-AJENA", trazas.get(0).idRecurso()),
                () -> assertEquals("PAC-1", trazas.get(1).idPaciente()),
                () -> assertEquals("MED-1", trazas.get(2).idPaciente()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO)));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no son accesos y no se trazan")
    void erroresNoTrazados() {
        // Preparar
        error = new IllegalStateException("No realizada");
        // Ejecutar
        assertThrows(IllegalStateException.class, () -> auditado().consultarPrueba("PAC-1", "CITA-1"));
        error = new IllegalArgumentException("Falta la prueba");
        assertThrows(IllegalArgumentException.class, () -> auditado().consultarPrueba("PAC-1", null));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }
}
