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
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.DatosSolicitudCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ICancelacionCitasPacienteService;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoCitaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

@DisplayName("CU35 - Auditoría de la cancelación de citas por el paciente (CU04)")
class CancelacionCitasPacienteServiceAuditadoTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 9, 30);

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final AuditoriaClinica auditoria = new AuditoriaClinica(registro,
            Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC));
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private RuntimeException error;

    private final ICancelacionCitasPacienteService real = new ICancelacionCitasPacienteService() {
        @Override
        public ResultadoAgendaPaciente consultarAgenda(String idPaciente) {
            return responder(() -> new ResultadoAgendaPaciente(idPaciente, List.of(
                    new ResultadoCitaPaciente("CITA-1", TipoCita.CONSULTA, FECHA, "MED-1", null, EstadoCita.PROGRAMADA),
                    new ResultadoCitaPaciente("CITA-2", TipoCita.CONSULTA, FECHA, "MED-1", null, EstadoCita.PROGRAMADA)),
                    List.of()));
        }

        @Override
        public ResultadoSolicitudCancelacion solicitarCancelacion(String idPaciente, DatosSolicitudCancelacion datos) {
            return responder(() -> new ResultadoSolicitudCancelacion("CAN-1", datos.idCita(), FECHA, FECHA.minusDays(3),
                    OrigenCancelacion.PACIENTE, datos.motivo(), "Cancelada"));
        }
    };

    private <T> T responder(Supplier<T> resultado) {
        if (error != null) {
            throw error;
        }
        return resultado.get();
    }

    private ICancelacionCitasPacienteService auditado() {
        return new CancelacionCitasPacienteServiceAuditado(real, auditoria, citas);
    }

    @Test
    @DisplayName("CE: consultar deja un CONSULTAR por cita pendiente y cancelar un MODIFICAR, sobre CITA y del CU04")
    void operacionesTrazadas() {
        // Ejecutar
        auditado().consultarAgenda("PAC-1");
        auditado().solicitarCancelacion("PAC-1", new DatosSolicitudCancelacion("CITA-1", "Motivo"));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(3, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.casoDeUso().equals("CU04")
                        && t.recurso() == TipoRecursoClinico.CITA && t.idUsuario().equals("PAC-1")
                        && t.idPaciente().equals("PAC-1") && t.resultado() == ResultadoAcceso.PERMITIDO)),
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CONSULTAR,
                        OperacionClinica.MODIFICAR), trazas.stream().map(AccesoClinico::operacion).toList()));
    }

    @Test
    @DisplayName("ERR: consultar sin permiso queda DENEGADO y la excepción llega al cliente")
    void consultaDenegada() {
        // Preparar
        error = new SecurityException("No");
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado().consultarAgenda("ADMVO-1"));
        // Comprobar
        assertEquals(ResultadoAcceso.DENEGADO, registro.obtenerTodas().get(0).resultado());
    }

    @Test
    @DisplayName("ERR: cancelar la cita de otro paciente queda DENEGADO a nombre del dueño de la cita")
    void cancelacionAjenaDenegada() {
        // Preparar
        citas.guardar(new Cita("CITA-AJENA", "PAC-2", TipoCita.CONSULTA, "MED-1", null, FECHA));
        error = new SecurityException("No");
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado().solicitarCancelacion("PAC-1",
                new DatosSolicitudCancelacion(" CITA-AJENA ", "Motivo")));
        assertThrows(SecurityException.class, () -> auditado().solicitarCancelacion("PAC-1",
                new DatosSolicitudCancelacion("CITA-NO", "Motivo")));
        assertThrows(SecurityException.class, () -> auditado().solicitarCancelacion("ADMVO-1", null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals("PAC-2", trazas.get(0).idPaciente()),
                () -> assertEquals("CITA-AJENA", trazas.get(0).idRecurso()),
                () -> assertEquals("PAC-1", trazas.get(1).idPaciente()),
                () -> assertEquals("ADMVO-1", trazas.get(2).idPaciente()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && t.operacion() == OperacionClinica.MODIFICAR)));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no se trazan")
    void erroresNoTrazados() {
        // Preparar
        error = new IllegalStateException("Ya cancelada");
        // Ejecutar
        assertThrows(IllegalStateException.class, () -> auditado().solicitarCancelacion("PAC-1",
                new DatosSolicitudCancelacion("CITA-1", "Motivo")));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }
}
