package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.FabricaConsultaCitasPaciente;
import es.uclm.esi.iso2.servidor.paciente.citas.FiltroCitas;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests del decorador que audita la consulta de citas del CU01 (D-22, D-41), sobre el servicio y el registro reales. */
@DisplayName("CU01 - Auditoría de la consulta de citas del paciente")
class ConsultaCitasPacienteServiceAuditadoTest {

    private static final String PACIENTE = FabricaConsultaCitasPaciente.PACIENTE_EJEMPLO;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 7).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private ConsultaCitasPacienteServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        servicio = new ConsultaCitasPacienteServiceAuditado(FabricaConsultaCitasPaciente.crearConDatosDeEjemplo(
                new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                FabricaConsultaCitasPaciente.registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                RELOJ), new AuditoriaClinica(registro, RELOJ));
    }

    @Test
    @DisplayName("CE: deja un CONSULTAR de la CITA por cada cita mostrada, en todos los bloques")
    void unaTrazaPorCita() {
        // Ejecutar
        servicio.consultarCitas(PACIENTE, null);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(5, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU01".equals(t.casoDeUso())
                        && PACIENTE.equals(t.idUsuario()) && PACIENTE.equals(t.idPaciente())
                        && t.recurso() == TipoRecursoClinico.CITA && t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO)),
                () -> assertTrue(trazas.stream().anyMatch(t -> FabricaConsultaCitasPaciente.PRUEBA_REALIZADA.equals(t.idRecurso()))),
                () -> assertTrue(trazas.stream().anyMatch(t -> FabricaConsultaCitasPaciente.CONSULTA_CANCELADA.equals(t.idRecurso()))));
    }

    @Test
    @DisplayName("CE: con un filtro, solo traza las citas que se muestran")
    void soloLasMostradas() {
        // Ejecutar
        servicio.consultarCitas(PACIENTE, new FiltroCitas(null, null, null, EstadoCita.REALIZADA));
        // Comprobar
        assertEquals(List.of(FabricaConsultaCitasPaciente.PRUEBA_REALIZADA),
                registro.obtenerTodas().stream().map(AccesoClinico::idRecurso).toList());
    }

    @Test
    @DisplayName("ERR: sin permisos queda un DENEGADO a nombre del usuario pedido y sin cita")
    void denegado() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarCitas("MED-1", null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(1, trazas.size()),
                () -> assertEquals(ResultadoAcceso.DENEGADO, trazas.get(0).resultado()),
                () -> assertEquals("MED-1", trazas.get(0).idUsuario()),
                () -> assertNull(trazas.get(0).idRecurso()));
    }

    @Test
    @DisplayName("ERR: un filtro no válido no es un acceso y no se traza")
    void filtroNoValido() {
        // Preparar
        LocalDate hoy = LocalDate.of(2026, 12, 7);
        // Ejecutar
        assertThrows(IllegalArgumentException.class,
                () -> servicio.consultarCitas(PACIENTE, new FiltroCitas(hoy, hoy.minusDays(1), null, null)));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("ERR: el decorador no admite dependencias nulas")
    void dependenciasNulas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new ConsultaCitasPacienteServiceAuditado(null, new AuditoriaClinica(registro, RELOJ))),
                () -> assertThrows(NullPointerException.class,
                        () -> new ConsultaCitasPacienteServiceAuditado(FabricaConsultaCitasPaciente.crearConDatosDeEjemplo(), null)));
    }
}
