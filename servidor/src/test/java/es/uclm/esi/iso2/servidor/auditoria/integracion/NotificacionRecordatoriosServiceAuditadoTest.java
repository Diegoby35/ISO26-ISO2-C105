package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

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
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.FabricaNotificacionRecordatorios;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests del decorador de auditoría del CU05 (D-22, D-43): qué traza deja cada operación. */
@DisplayName("CU05 - Auditoría de las notificaciones y recordatorios de citas")
class NotificacionRecordatoriosServiceAuditadoTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 1, 10, 0).atZone(ZONA).toInstant(), ZONA);

    private AccesoClinicoRepositoryEnMemoria accesos;
    private INotificacionRecordatoriosService servicio;

    @BeforeEach
    void setUp() {
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        PacienteRepositoryEnMemoria pacientes = new PacienteRepositoryEnMemoria(Map.of());
        pacientes.darDeAlta(new FichaPaciente("PAC-1", new DocumentoIdentidad("12345678Z"), "Ana", "García",
                LocalDate.of(1990, 5, 10), "600111222", "ana@ejemplo.es"));
        citas.guardar(new Cita("CIT-1", "PAC-1", TipoCita.CONSULTA, "MED-1", null, LocalDateTime.of(2026, 12, 2, 9, 0)));
        accesos = new AccesoClinicoRepositoryEnMemoria();
        servicio = FabricaNotificacionRecordatorios.crearAuditado(citas, pacientes, new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), new NotificacionCitaRepositoryEnMemoria(),
                new AuditoriaClinica(accesos, RELOJ), RELOJ);
    }

    private AccesoClinico ultima() {
        List<AccesoClinico> todas = accesos.obtenerTodas();
        return todas.get(todas.size() - 1);
    }

    private static void comprobar(AccesoClinico traza, String usuario, TipoRecursoClinico recurso, String idRecurso,
                                  OperacionClinica operacion, ResultadoAcceso resultado) {
        assertAll(
                () -> assertEquals("CU05", traza.casoDeUso()),
                () -> assertEquals(usuario, traza.idUsuario()),
                () -> assertEquals(recurso, traza.recurso()),
                () -> assertEquals(idRecurso, traza.idRecurso()),
                () -> assertEquals(operacion, traza.operacion()),
                () -> assertEquals(resultado, traza.resultado()));
    }

    @Test
    @DisplayName("el procesamiento del sistema deja un CREAR por cada recordatorio enviado")
    void procesamiento() {
        servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        comprobar(ultima(), "SISTEMA", TipoRecursoClinico.NOTIFICACION_CITA, "NOTIF-CIT-1-202612020900-24H-APP_MOVIL",
                OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("consultar el buzón deja un CONSULTAR por recordatorio y marcarlo como leído un MODIFICAR")
    void buzonYLeida() {
        // Preparar
        servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        // Ejecutar y comprobar
        servicio.recibirRecordatorios("PAC-1", "PAC-1");
        comprobar(ultima(), "PAC-1", TipoRecursoClinico.NOTIFICACION_CITA, "NOTIF-CIT-1-202612020900-24H-APP_MOVIL",
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        ResultadoNotificacionCita leida = servicio.marcarComoLeida("PAC-1", "NOTIF-CIT-1-202612020900-24H-APP_MOVIL");
        comprobar(ultima(), "PAC-1", TipoRecursoClinico.NOTIFICACION_CITA, leida.idNotificacion(),
                OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("un buzón vacío también deja la traza de la consulta")
    void buzonVacio() {
        servicio.recibirRecordatorios("PAC-1", "PAC-1");
        comprobar(ultima(), "PAC-1", TipoRecursoClinico.NOTIFICACION_CITA, null,
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
    }

    @Test
    @DisplayName("ERR: los accesos sin permiso quedan como DENEGADO y se relanza la excepción")
    void denegados() {
        assertThrows(SecurityException.class, () -> servicio.recibirRecordatorios("PAC-2", "PAC-1"));
        comprobar(ultima(), "PAC-2", TipoRecursoClinico.NOTIFICACION_CITA, null,
                OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
        assertThrows(SecurityException.class, () -> servicio.consultarInstruccionesPreparacion("PAC-2", "PAC-1", "CIT-1"));
        comprobar(ultima(), "PAC-2", TipoRecursoClinico.CITA, "CIT-1",
                OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
        assertThrows(SecurityException.class, () -> servicio.marcarComoLeida(" ", "NOTIF-X"));
        comprobar(ultima(), AccesoClinico.USUARIO_DESCONOCIDO, TipoRecursoClinico.NOTIFICACION_CITA, "NOTIF-X",
                OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("ERR: un recordatorio que no se encuentra no deja traza (no es un acceso)")
    void noEncontradoSinTraza() {
        int antes = accesos.obtenerTodas().size();
        assertThrows(IllegalArgumentException.class, () -> servicio.marcarComoLeida("PAC-1", "NOTIF-X"));
        assertEquals(antes, accesos.obtenerTodas().size());
    }

    @Test
    @DisplayName("consultar las instrucciones de una cita propia deja un CONSULTAR de la cita")
    void instrucciones() {
        servicio.consultarInstruccionesPreparacion("PAC-1", "PAC-1", "CIT-1");
        assertTrue(accesos.obtenerTodas().stream().anyMatch(t -> "PAC-1".equals(t.idUsuario())
                && t.recurso() == TipoRecursoClinico.CITA && "CIT-1".equals(t.idRecurso())
                && t.resultado() == ResultadoAcceso.PERMITIDO));
    }
}
