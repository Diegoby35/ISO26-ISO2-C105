package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.cancelaciones.DatosCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ICancelacionCitasService;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitaCancelable;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

@DisplayName("CU35 - Auditoría de la cancelación de citas (CU26)")
class CancelacionCitasServiceAuditadoTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 3, 9, 30);

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final AuditoriaClinica auditoria = new AuditoriaClinica(registro,
            Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC));
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private RuntimeException error;

    private final ICancelacionCitasService real = new ICancelacionCitasService() {
        @Override
        public ResultadoCitasPaciente consultarCitasPaciente(String idAdministrativo, String idPaciente) {
            return responder(() -> new ResultadoCitasPaciente(idPaciente, List.of(
                    new ResultadoCitaCancelable("CITA-1", idPaciente, TipoCita.CONSULTA, FECHA, "MED-1", null, EstadoCita.PROGRAMADA),
                    new ResultadoCitaCancelable("CITA-2", idPaciente, TipoCita.CONSULTA, FECHA, "MED-1", null, EstadoCita.PROGRAMADA)),
                    List.of()));
        }

        @Override
        public ResultadoCancelacion cancelarCita(String idAdministrativo, DatosCancelacion datos) {
            return responder(() -> new ResultadoCancelacion("CAN-1", datos.idCita(), "PAC-2", FECHA, FECHA.minusDays(3),
                    idAdministrativo, OrigenCancelacion.ADMINISTRATIVO, datos.motivo(), "Cancelada"));
        }
    };

    private <T> T responder(Supplier<T> resultado) {
        if (error != null) {
            throw error;
        }
        return resultado.get();
    }

    private ICancelacionCitasService auditado() {
        return new CancelacionCitasServiceAuditado(real, auditoria, citas);
    }

    @Test
    @DisplayName("CE: consultar deja un CONSULTAR por cita mostrada y cancelar un MODIFICAR, todo sobre CITA y del CU26")
    void operacionesTrazadas() {
        // Ejecutar
        auditado().consultarCitasPaciente("ADMVO-1", "PAC-2");
        auditado().cancelarCita("ADMVO-1", new DatosCancelacion("CITA-1", "Motivo"));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CONSULTAR, OperacionClinica.MODIFICAR),
                        trazas.stream().map(AccesoClinico::operacion).toList()),
                () -> assertEquals(List.of("CITA-1", "CITA-2", "CITA-1"), trazas.stream().map(AccesoClinico::idRecurso).toList()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU26".equals(t.casoDeUso()) && "ADMVO-1".equals(t.idUsuario())
                        && "PAC-2".equals(t.idPaciente()) && t.recurso() == TipoRecursoClinico.CITA && !t.denegado())));
    }

    @Test
    @DisplayName("ERR: los accesos denegados se trazan con el paciente del filtro o de la cita, si existe")
    void denegados() {
        // Preparar
        citas.guardar(new Cita("CITA-7", "PAC-3", TipoCita.CONSULTA, "MED-1", null, FECHA));
        error = new SecurityException("No es administrativo");
        // Ejecutar
        assertThrows(SecurityException.class, () -> auditado().consultarCitasPaciente("MED-1", "PAC-2"));
        assertThrows(SecurityException.class, () -> auditado().cancelarCita("MED-1", new DatosCancelacion(" CITA-7 ", "M")));
        assertThrows(SecurityException.class, () -> auditado().cancelarCita("MED-1", new DatosCancelacion("CITA-99", "M")));
        assertThrows(SecurityException.class, () -> auditado().cancelarCita("MED-1", new DatosCancelacion(" ", "M")));
        assertThrows(SecurityException.class, () -> auditado().cancelarCita("MED-1", null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertTrue(trazas.stream().allMatch(AccesoClinico::denegado)),
                () -> assertEquals(Arrays.asList("PAC-2", "PAC-3", null, null, null),
                        trazas.stream().map(AccesoClinico::idPaciente).toList()),
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.MODIFICAR, OperacionClinica.MODIFICAR,
                        OperacionClinica.MODIFICAR, OperacionClinica.MODIFICAR), trazas.stream().map(AccesoClinico::operacion).toList()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no se trazan y las dependencias son obligatorias")
    void erroresNoSeTrazan() {
        // Preparar
        error = new IllegalStateException("Ya cancelada");
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalStateException.class, () -> auditado().cancelarCita("ADMVO-1", new DatosCancelacion("CITA-1", "M"))),
                () -> assertThrows(IllegalStateException.class, () -> auditado().consultarCitasPaciente("ADMVO-1", "PAC-2")),
                () -> assertTrue(registro.obtenerTodas().isEmpty()),
                () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceAuditado(null, auditoria, citas)),
                () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceAuditado(real, null, citas)),
                () -> assertThrows(NullPointerException.class, () -> new CancelacionCitasServiceAuditado(real, auditoria, null)));
    }
}
