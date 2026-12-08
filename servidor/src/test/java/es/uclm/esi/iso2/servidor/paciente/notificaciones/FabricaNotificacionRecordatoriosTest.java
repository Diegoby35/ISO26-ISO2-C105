package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.integracion.NotificacionRecordatoriosServiceAuditado;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioNotificaciones;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCita;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests de la fábrica del CU05 (D-43): valores por defecto, envío propio (D-04) y versión auditada. */
@DisplayName("CU05 - Fábrica del servicio de recordatorios")
class FabricaNotificacionRecordatoriosTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(LocalDateTime.of(2026, 12, 1, 10, 0).atZone(ZONA).toInstant(), ZONA);

    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();

    FabricaNotificacionRecordatoriosTest() {
        citas.guardar(new Cita("CIT-1", "PAC-1", TipoCita.CONSULTA, "MED-1", null, LocalDateTime.of(2026, 12, 2, 9, 0)));
    }

    @Test
    @DisplayName("sin repositorio, envío ni reloj usa los de por defecto y el servicio funciona")
    void valoresPorDefecto() {
        INotificacionRecordatoriosService servicio = FabricaNotificacionRecordatorios.crear(citas,
                FabricaGestionPacientes.repositorioDeEjemplo(), new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), null, null, null);
        ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion("CIT-1", 24, CanalNotificacion.APP_MOVIL);
        assertAll(
                () -> assertInstanceOf(NotificacionRecordatoriosServiceImpl.class, servicio),
                () -> assertEquals("NOTIF-CIT-1-202612020900-24H-APP_MOVIL", prog.idNotificacion()));
    }

    @Test
    @DisplayName("el envío indicado sustituye al simulado sin tocar el servicio (D-04)")
    void envioPropio() {
        // Preparar
        List<String> enviados = new ArrayList<>();
        IEnvioNotificaciones envio = (NotificacionCita n, FichaPaciente p) ->
                enviados.add(n.idNotificacion() + "->" + p.idPaciente());
        INotificacionRecordatoriosService servicio = FabricaNotificacionRecordatorios.crear(citas,
                FabricaGestionPacientes.repositorioDeEjemplo(), new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), null, envio, RELOJ);
        // Ejecutar
        servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        // Comprobar
        assertEquals(List.of("NOTIF-CIT-1-202612020900-24H-APP_MOVIL->PAC-1"), enviados);
    }

    @Test
    @DisplayName("crearAuditado envuelve el servicio en el decorador de auditoría")
    void auditado() {
        AccesoClinicoRepositoryEnMemoria accesos = new AccesoClinicoRepositoryEnMemoria();
        INotificacionRecordatoriosService servicio = FabricaNotificacionRecordatorios.crearAuditado(citas,
                FabricaGestionPacientes.repositorioDeEjemplo(), new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), null, new AuditoriaClinica(accesos, RELOJ), RELOJ);
        servicio.recibirRecordatorios("PAC-1", "PAC-1");
        assertAll(
                () -> assertInstanceOf(NotificacionRecordatoriosServiceAuditado.class, servicio),
                () -> assertEquals(1, accesos.obtenerTodas().size()));
    }
}
