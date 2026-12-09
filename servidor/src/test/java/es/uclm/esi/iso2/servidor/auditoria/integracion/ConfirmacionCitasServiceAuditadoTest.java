package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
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
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ConfirmacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.FabricaConfirmacionCitas;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/** Tests del decorador que audita la confirmación de citas del CU02 (D-22, D-45), sobre el servicio y el registro reales. */
@DisplayName("CU02 - Auditoría de la confirmación de citas del paciente")
class ConfirmacionCitasServiceAuditadoTest {

    private static final String PACIENTE = FabricaConfirmacionCitas.PACIENTE_EJEMPLO;
    private static final String OTRO = FabricaConfirmacionCitas.OTRO_PACIENTE_EJEMPLO;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 8).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private CitaRepositoryEnMemoria citas;
    private ConfirmacionCitasServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        citas = new CitaRepositoryEnMemoria();
        servicio = new ConfirmacionCitasServiceAuditado(FabricaConfirmacionCitas.crearConDatosDeEjemplo(citas,
                new ConfirmacionCitaRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(), RELOJ),
                new AuditoriaClinica(registro, RELOJ), citas);
    }

    private static boolean deCu02(AccesoClinico traza) {
        return "CU02".equals(traza.casoDeUso()) && traza.recurso() == TipoRecursoClinico.CITA;
    }

    @Test
    @DisplayName("CE: consultar la agenda deja un CONSULTAR de la CITA por cada cita mostrada")
    void consultarTrazaCadaCita() {
        // Ejecutar
        servicio.consultarAgenda(PACIENTE);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(3, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> deCu02(t) && PACIENTE.equals(t.idUsuario())
                        && PACIENTE.equals(t.idPaciente()) && t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO)));
    }

    @Test
    @DisplayName("CE: confirmar deja un MODIFICAR por cada cita confirmada")
    void confirmarTrazaCadaCita() {
        // Ejecutar
        servicio.confirmar(PACIENTE, List.of(FabricaConfirmacionCitas.CONSULTA_POR_CONFIRMAR,
                FabricaConfirmacionCitas.PRUEBA_POR_CONFIRMAR));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> deCu02(t) && t.operacion() == OperacionClinica.MODIFICAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO && PACIENTE.equals(t.idPaciente()))),
                () -> assertEquals(List.of(FabricaConfirmacionCitas.CONSULTA_POR_CONFIRMAR,
                        FabricaConfirmacionCitas.PRUEBA_POR_CONFIRMAR),
                        trazas.stream().map(AccesoClinico::idRecurso).toList()));
    }

    @Test
    @DisplayName("ERR: confirmar una cita ajena deja un DENEGADO por cita elegida, a nombre de su dueño")
    void denegadoConDuenio() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.confirmar(PACIENTE,
                Arrays.asList(FabricaConfirmacionCitas.CITA_DE_OTRO_PACIENTE, "CITA-NO-EXISTE", " ", null)));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && t.operacion() == OperacionClinica.MODIFICAR && PACIENTE.equals(t.idUsuario()))),
                () -> assertEquals(OTRO, trazas.get(0).idPaciente()),
                () -> assertEquals(PACIENTE, trazas.get(1).idPaciente()),
                () -> assertEquals("CITA-NO-EXISTE", trazas.get(1).idRecurso()));
    }

    @Test
    @DisplayName("ERR: quien no es paciente deja un DENEGADO sin cita, al consultar y al confirmar sin elegir")
    void denegadoSinCita() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarAgenda("MED-1"));
        assertThrows(SecurityException.class, () -> servicio.confirmar("MED-1", null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertEquals(OperacionClinica.CONSULTAR, trazas.get(0).operacion()),
                () -> assertEquals(OperacionClinica.MODIFICAR, trazas.get(1).operacion()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && "MED-1".equals(t.idUsuario()) && "MED-1".equals(t.idPaciente()))),
                () -> assertNull(trazas.get(0).idRecurso()),
                () -> assertNull(trazas.get(1).idRecurso()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no son accesos y no se trazan")
    void erroresNoSeTrazan() {
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.confirmar(PACIENTE, List.of()));
        assertThrows(IllegalStateException.class,
                () -> servicio.confirmar(PACIENTE, List.of(FabricaConfirmacionCitas.CONSULTA_CONFIRMADA)));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("ERR: el decorador no admite dependencias nulas")
    void dependenciasNulas() {
        // Preparar
        AuditoriaClinica auditoria = new AuditoriaClinica(registro, RELOJ);
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new ConfirmacionCitasServiceAuditado(null, auditoria, citas)),
                () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCitasServiceAuditado(
                        FabricaConfirmacionCitas.crearConDatosDeEjemplo(), null, citas)),
                () -> assertThrows(NullPointerException.class, () -> new ConfirmacionCitasServiceAuditado(
                        FabricaConfirmacionCitas.crearConDatosDeEjemplo(), auditoria, null)));
    }
}
