package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.seguimiento.IGeneracionCitasSeguimientoService;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadCita;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.ResultadoNecesidadesCita;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;

@DisplayName("CU13 - Auditoría de la generación de citas de seguimiento")
class GeneracionCitasSeguimientoServiceAuditadoTest {

    private static final ResultadoNecesidadCita NECESIDAD = new ResultadoNecesidadCita("P1-R1", "P1", "PAC-1",
            "RX-TORAX", 1, LocalDate.of(2026, 11, 30), LocalDateTime.of(2026, 11, 30, 10, 0),
            EstadoNecesidadCita.PENDIENTE);

    /** Doble del servicio: devuelve una necesidad o lanza SecurityException si se le indica. */
    private static final class ServicioFalso implements IGeneracionCitasSeguimientoService {
        boolean sinPermisos;

        @Override
        public ResultadoGeneracionSeguimiento generarNecesidadesVencidas() {
            return new ResultadoGeneracionSeguimiento(1, 0, List.of(NECESIDAD));
        }

        @Override
        public ResultadoGeneracionSeguimiento generarAhora(String idAdministrativo) {
            if (sinPermisos) {
                throw new SecurityException("sin permisos");
            }
            return generarNecesidadesVencidas();
        }

        @Override
        public ResultadoNecesidadesCita consultarPendientes(String idAdministrativo) {
            if (sinPermisos) {
                throw new SecurityException("sin permisos");
            }
            return new ResultadoNecesidadesCita(List.of(NECESIDAD));
        }
    }

    private AccesoClinicoRepositoryEnMemoria accesos;
    private ServicioFalso falso;
    private GeneracionCitasSeguimientoServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        accesos = new AccesoClinicoRepositoryEnMemoria();
        falso = new ServicioFalso();
        servicio = new GeneracionCitasSeguimientoServiceAuditado(falso, new AuditoriaClinica(accesos,
                Clock.fixed(java.time.Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)));
    }

    @Test
    @DisplayName("La generación del temporizador deja una traza CREAR del usuario SISTEMA por necesidad")
    void generacionDelSistema() {
        servicio.generarNecesidadesVencidas();

        AccesoClinico traza = accesos.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(1, accesos.obtenerTodas().size()),
                () -> assertEquals("CU13", traza.casoDeUso()),
                () -> assertEquals(GeneracionCitasSeguimientoServiceAuditado.USUARIO_SISTEMA, traza.idUsuario()),
                () -> assertEquals("PAC-1", traza.idPaciente()),
                () -> assertEquals(TipoRecursoClinico.NECESIDAD_CITA, traza.recurso()),
                () -> assertEquals("P1-R1", traza.idRecurso()),
                () -> assertEquals(OperacionClinica.CREAR, traza.operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado()));
    }

    @Test
    @DisplayName("La generación manual y la consulta registran al administrativo")
    void manualYConsulta() {
        servicio.generarAhora("ADMVO-1");
        servicio.consultarPendientes("ADMVO-1");

        List<AccesoClinico> trazas = accesos.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertEquals(OperacionClinica.CREAR, trazas.get(0).operacion()),
                () -> assertEquals("ADMVO-1", trazas.get(0).idUsuario()),
                () -> assertEquals(OperacionClinica.CONSULTAR, trazas.get(1).operacion()),
                () -> assertEquals("PAC-1", trazas.get(1).idPaciente()));
    }

    @Test
    @DisplayName("ERR: lo rechazado por permisos queda DENEGADO y se relanza")
    void denegado() {
        falso.sinPermisos = true;

        assertAll(
                () -> assertThrows(SecurityException.class, () -> servicio.generarAhora("MED-1")),
                () -> assertThrows(SecurityException.class, () -> servicio.consultarPendientes("MED-1")),
                () -> assertEquals(2, accesos.obtenerTodas().size()),
                () -> assertTrue(accesos.obtenerTodas().stream()
                        .allMatch(a -> a.resultado() == ResultadoAcceso.DENEGADO)));
    }

    @Test
    @DisplayName("ERR: servicio y auditoría son obligatorios")
    void nulos() {
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new GeneracionCitasSeguimientoServiceAuditado(null, (c, u, p, r, i, o, s) -> null)),
                () -> assertThrows(NullPointerException.class,
                        () -> new GeneracionCitasSeguimientoServiceAuditado(falso, null)));
    }
}
