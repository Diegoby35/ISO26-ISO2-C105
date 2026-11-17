package es.uclm.esi.iso2.servidor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsultaSolicitudesServiceTest {

    private IConsultaSolicitudesService service;

    @BeforeEach
    void setUp() {
        List<SolicitudPrueba> datos = List.of(
                new SolicitudPrueba("SOL-1", "MED-1", "PAC-1", "Paciente Uno", "RX Torax", LocalDate.of(2026, 11, 10), EstadoSolicitud.PENDIENTE),
                new SolicitudPrueba("SOL-2", "MED-1", "PAC-2", "Paciente Dos", "RMN Craneal", LocalDate.of(2026, 11, 12), EstadoSolicitud.COMPLETADA),
                new SolicitudPrueba("SOL-3", "MED-2", "PAC-3", "Paciente Tres", "TAC", LocalDate.of(2026, 11, 15), EstadoSolicitud.EN_PROCESO)
        );
        service = new ConsultaSolicitudesServiceImpl(datos);
    }

    @Test
    void medicoAutorizadoConsultaSoloSusSolicitudes() {
        List<SolicitudPrueba> res = service.consultarSolicitudes("MED-1", true, null, null, null, null);
        assertEquals(2, res.size());
        assertTrue(res.stream().allMatch(s -> s.getIdMedico().equals("MED-1")));
    }

    @Test
    void medicoNoAutorizadoLanzaExcepcion() {
        assertThrows(SecurityException.class, () ->
                service.consultarSolicitudes("MED-1", false, null, null, null, null));
    }

    @Test
    void operacionEsDeSoloLectura() {
        List<SolicitudPrueba> res = service.consultarSolicitudes("MED-1", true, null, null, null, null);
        assertThrows(UnsupportedOperationException.class, res::clear);
    }
}