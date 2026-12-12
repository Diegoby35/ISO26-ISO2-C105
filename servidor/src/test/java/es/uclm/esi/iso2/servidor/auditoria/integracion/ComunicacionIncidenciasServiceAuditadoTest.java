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
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.notificacion.AvisoAdmisionSimulado;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.incidencias.DatosIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;

/** Tests del decorador que audita la parte del paciente del CU08 (D-22, D-53), sobre el servicio y el registro reales. */
@DisplayName("CU08 - Auditoría de la comunicación de incidencias (paciente)")
class ComunicacionIncidenciasServiceAuditadoTest {

    private static final String PACIENTE = FabricaComunicacionIncidencias.PACIENTE_EJEMPLO;
    private static final String OTRO = FabricaComunicacionIncidencias.OTRO_PACIENTE_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 11).atTime(10, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private ComunicacionIncidenciasServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        servicio = new ComunicacionIncidenciasServiceAuditado(FabricaComunicacionIncidencias.crearConDatosDeEjemplo(
                citas, new IncidenciaPacienteRepositoryEnMemoria(), FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                new AvisoAdmisionSimulado(), RELOJ), new AuditoriaClinica(registro, RELOJ), citas);
    }

    private static DatosIncidenciaPaciente datos(String idCita) {
        return new DatosIncidenciaPaciente(idCita, TipoIncidenciaPaciente.OTRA, "D", "K1");
    }

    @Test
    @DisplayName("CE: consultar deja un CONSULTAR de cada incidencia mostrada")
    void consultarTrazaCadaIncidencia() {
        // Ejecutar
        servicio.consultarIncidencias(PACIENTE);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(List.of(FabricaComunicacionIncidencias.INCIDENCIA_ABIERTA,
                        FabricaComunicacionIncidencias.INCIDENCIA_CERRADA),
                        trazas.stream().map(AccesoClinico::idRecurso).toList()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU08".equals(t.casoDeUso())
                        && t.recurso() == TipoRecursoClinico.INCIDENCIA_PACIENTE
                        && t.operacion() == OperacionClinica.CONSULTAR && t.resultado() == ResultadoAcceso.PERMITIDO
                        && PACIENTE.equals(t.idPaciente()))));
    }

    @Test
    @DisplayName("CE: un paciente sin incidencias deja un solo CONSULTAR sin recurso")
    void consultarSinIncidencias() {
        // Ejecutar
        servicio.consultarIncidencias(OTRO);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(1, trazas.size()),
                () -> assertNull(trazas.get(0).idRecurso()),
                () -> assertEquals(OTRO, trazas.get(0).idPaciente()));
    }

    @Test
    @DisplayName("ERR: consultar sin permisos deja un DENEGADO y relanza el error")
    void consultarDenegado() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarIncidencias("MED-1"));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                () -> assertEquals(OperacionClinica.CONSULTAR, traza.operacion()),
                () -> assertEquals("MED-1", traza.idUsuario()));
    }

    @Test
    @DisplayName("CE: comunicar deja un CREAR sobre la incidencia nueva")
    void comunicarTrazaCrear() {
        // Ejecutar
        ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(PACIENTE,
                datos(FabricaComunicacionIncidencias.CONSULTA_FUTURA));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(OperacionClinica.CREAR, traza.operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado()),
                () -> assertEquals(resultado.idIncidencia(), traza.idRecurso()),
                () -> assertEquals(PACIENTE, traza.idPaciente()));
    }

    @Test
    @DisplayName("ERR: comunicar sobre la cita de otro paciente deja un DENEGADO a nombre del dueño de la cita")
    void comunicarCitaAjena() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.comunicarIncidencia(PACIENTE,
                datos(" " + FabricaComunicacionIncidencias.CITA_DE_OTRO_PACIENTE + " ")));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                () -> assertEquals(OperacionClinica.CREAR, traza.operacion()),
                () -> assertEquals(OTRO, traza.idPaciente()),
                () -> assertNull(traza.idRecurso()));
    }

    @Test
    @DisplayName("ERR: sin permisos y sin datos o con una cita que no existe, la traza va a nombre del propio usuario")
    void comunicarDenegadoSinCita() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.comunicarIncidencia("MED-1", null));
        assertThrows(SecurityException.class, () -> servicio.comunicarIncidencia("MED-1", datos("  ")));
        assertThrows(SecurityException.class, () -> servicio.comunicarIncidencia(PACIENTE, datos("C-NO")));
        // Comprobar
        assertEquals(List.of("MED-1", "MED-1", PACIENTE),
                registro.obtenerTodas().stream().map(AccesoClinico::idPaciente).toList());
    }

    @Test
    @DisplayName("ERR: los errores de datos no se trazan")
    void erroresDeDatos() {
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.comunicarIncidencia(PACIENTE, null));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }
}
