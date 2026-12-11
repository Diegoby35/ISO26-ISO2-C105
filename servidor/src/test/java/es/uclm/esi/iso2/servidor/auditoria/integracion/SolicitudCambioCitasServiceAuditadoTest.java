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
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.cambios.DatosSolicitudCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.FabricaSolicitudCambioCitas;
import es.uclm.esi.iso2.servidor.paciente.cambios.FranjaHoraria;
import es.uclm.esi.iso2.servidor.paciente.cambios.PreferenciaCambio;
import es.uclm.esi.iso2.servidor.paciente.cambios.SolicitudCambioRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/** Tests del decorador que audita las solicitudes de cambio del CU03 (D-22, D-48), sobre el servicio y el registro reales. */
@DisplayName("CU03 - Auditoría de la solicitud de cambio de citas")
class SolicitudCambioCitasServiceAuditadoTest {

    private static final String PACIENTE = FabricaSolicitudCambioCitas.PACIENTE_EJEMPLO;
    private static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final List<PreferenciaCambio> PREFERENCIAS =
            List.of(new PreferenciaCambio(HOY.plusDays(20), FranjaHoraria.TARDE));

    private AccesoClinicoRepositoryEnMemoria registro;
    private CitaRepositoryEnMemoria citas;
    private SolicitudCambioCitasServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        citas = new CitaRepositoryEnMemoria();
        servicio = new SolicitudCambioCitasServiceAuditado(FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(citas,
                new SolicitudCambioRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(), RELOJ),
                new AuditoriaClinica(registro, RELOJ), citas);
    }

    @Test
    @DisplayName("CE: consultar la agenda deja un CONSULTAR de la CITA por cada cita mostrada")
    void consultarTrazaCadaCita() {
        // Ejecutar
        servicio.consultarAgenda(PACIENTE);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU03".equals(t.casoDeUso())
                        && t.recurso() == TipoRecursoClinico.CITA && t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO && PACIENTE.equals(t.idPaciente()))));
    }

    @Test
    @DisplayName("CE: pedir un cambio deja un CREAR sobre la cita")
    void solicitarTrazaCrear() {
        // Ejecutar
        servicio.solicitarCambio(PACIENTE, new DatosSolicitudCambio(FabricaSolicitudCambioCitas.CONSULTA_CAMBIABLE,
                "Viaje", PREFERENCIAS));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(1, trazas.size()),
                () -> assertEquals(OperacionClinica.CREAR, trazas.get(0).operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, trazas.get(0).resultado()),
                () -> assertEquals(FabricaSolicitudCambioCitas.CONSULTA_CAMBIABLE, trazas.get(0).idRecurso()));
    }

    @Test
    @DisplayName("ERR: pedir el cambio de una cita ajena deja un DENEGADO a nombre de su dueño; de una que no existe, del usuario")
    void denegadoConDuenio() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.solicitarCambio(PACIENTE, new DatosSolicitudCambio(
                " " + FabricaSolicitudCambioCitas.CITA_DE_OTRO_PACIENTE + " ", "M", PREFERENCIAS)));
        assertThrows(SecurityException.class,
                () -> servicio.solicitarCambio(PACIENTE, new DatosSolicitudCambio("CITA-NO", "M", PREFERENCIAS)));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertEquals(FabricaSolicitudCambioCitas.OTRO_PACIENTE_EJEMPLO, trazas.get(0).idPaciente()),
                () -> assertEquals(FabricaSolicitudCambioCitas.CITA_DE_OTRO_PACIENTE, trazas.get(0).idRecurso()),
                () -> assertEquals(PACIENTE, trazas.get(1).idPaciente()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && t.operacion() == OperacionClinica.CREAR)));
    }

    @Test
    @DisplayName("ERR: quien no es paciente deja un DENEGADO sin cita, al consultar y al pedir sin datos o sin cita")
    void denegadoSinCita() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarAgenda("MED-1"));
        assertThrows(SecurityException.class, () -> servicio.solicitarCambio("MED-1", null));
        assertThrows(SecurityException.class,
                () -> servicio.solicitarCambio("MED-1", new DatosSolicitudCambio(" ", "M", PREFERENCIAS)));
        assertThrows(SecurityException.class,
                () -> servicio.solicitarCambio("MED-1", new DatosSolicitudCambio(null, "M", PREFERENCIAS)));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(4, trazas.size()),
                () -> assertEquals(OperacionClinica.CONSULTAR, trazas.get(0).operacion()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && "MED-1".equals(t.idPaciente()))),
                () -> assertNull(trazas.get(1).idRecurso()),
                () -> assertNull(trazas.get(2).idRecurso()),
                () -> assertNull(trazas.get(3).idRecurso()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no son accesos y no se trazan")
    void erroresNoSeTrazan() {
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCambio(PACIENTE,
                new DatosSolicitudCambio(FabricaSolicitudCambioCitas.CONSULTA_CAMBIABLE, " ", PREFERENCIAS)));
        assertThrows(IllegalStateException.class, () -> servicio.solicitarCambio(PACIENTE,
                new DatosSolicitudCambio(FabricaSolicitudCambioCitas.PRUEBA_CON_SOLICITUD, "M", PREFERENCIAS)));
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
                        () -> new SolicitudCambioCitasServiceAuditado(null, auditoria, citas)),
                () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCitasServiceAuditado(
                        FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(), null, citas)),
                () -> assertThrows(NullPointerException.class, () -> new SolicitudCambioCitasServiceAuditado(
                        FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(), auditoria, null)));
    }
}
