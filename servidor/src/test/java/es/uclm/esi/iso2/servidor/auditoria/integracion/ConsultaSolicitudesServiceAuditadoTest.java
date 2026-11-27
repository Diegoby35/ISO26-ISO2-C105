package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ConsultaSolicitudesServiceImpl;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ControlAccesoMedicoEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU15 - Auditoría de las consultas de solicitudes (D-22)")
class ConsultaSolicitudesServiceAuditadoTest {

    private static final String MEDICO = "MED-1";
    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 27, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private ConsultaSolicitudesServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
        solicitudes.guardar(solicitud("SOL-1", "PAC-1"));
        solicitudes.guardar(solicitud("SOL-2", "PAC-2"));
        servicio = new ConsultaSolicitudesServiceAuditado(
                new ConsultaSolicitudesServiceImpl(new ControlAccesoMedicoEnMemoria(Set.of(MEDICO)), solicitudes),
                new AuditoriaClinica(registro, RELOJ));
    }

    @Test
    @DisplayName("registra una traza CONSULTAR permitida por cada solicitud mostrada")
    void auditaResultados() {
        servicio.consultarSolicitudes(MEDICO, null, null, null, null);

        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(2, trazas.size());
        assertEquals(Set.of("SOL-1", "SOL-2"), trazas.stream().map(AccesoClinico::idRecurso).collect(
                java.util.stream.Collectors.toSet()));
        for (AccesoClinico traza : trazas) {
            assertEquals("CU15", traza.casoDeUso());
            assertEquals(MEDICO, traza.idUsuario());
            assertEquals(TipoRecursoClinico.SOLICITUD_PRUEBA, traza.recurso());
            assertEquals(OperacionClinica.CONSULTAR, traza.operacion());
            assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado());
        }
    }

    @Test
    @DisplayName("registra un intento no autorizado sin revelar solicitudes")
    void auditaDenegacion() {
        assertThrows(SecurityException.class,
                () -> servicio.consultarSolicitudes("MED-2", null, null, null, null));

        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertEquals("CU15", traza.casoDeUso());
        assertEquals("MED-2", traza.idUsuario());
        assertNull(traza.idPaciente());
        assertNull(traza.idRecurso());
        assertEquals(OperacionClinica.CONSULTAR, traza.operacion());
        assertEquals(ResultadoAcceso.DENEGADO, traza.resultado());
    }

    @Test
    @DisplayName("una consulta sin resultados no crea trazas de recursos que no se mostraron")
    void sinResultadosNoAuditaRecursos() {
        servicio.consultarSolicitudes(MEDICO, "PAC-INEXISTENTE", null, null, null);
        assertEquals(List.of(), registro.obtenerTodas());
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String paciente) {
        return new SolicitudPruebaDiagnostica(id, paciente, MEDICO, "RX-TORAX", "Indicación", "Justificación",
                Prioridad.ORDINARIA, LocalDateTime.of(2026, 11, 20, 9, 0), EstadoSolicitud.PENDIENTE);
    }
}
