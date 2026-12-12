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
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.incidencias.DatosCierreIncidencia;
import es.uclm.esi.iso2.servidor.administracion.incidencias.FabricaGestionIncidenciasPaciente;
import es.uclm.esi.iso2.servidor.administracion.incidencias.GestionIncidenciasPacienteServiceImpl;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;

/** Tests del decorador que audita la parte de Admisión del CU08 (D-22, D-53), sobre el servicio y el registro reales. */
@DisplayName("CU08 - Auditoría de la gestión de incidencias (Admisión)")
class GestionIncidenciasPacienteServiceAuditadoTest {

    private static final String ADMINISTRATIVO = FabricaGestionIncidenciasPaciente.ADMINISTRATIVO_EJEMPLO;
    private static final String PACIENTE = FabricaComunicacionIncidencias.PACIENTE_EJEMPLO;
    private static final String ABIERTA = FabricaComunicacionIncidencias.INCIDENCIA_ABIERTA;
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 11).atTime(10, 0).toInstant(ZoneOffset.UTC),
            ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private IncidenciaPacienteRepositoryEnMemoria incidencias;
    private GestionIncidenciasPacienteServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        incidencias = new IncidenciaPacienteRepositoryEnMemoria();
        servicio = new GestionIncidenciasPacienteServiceAuditado(FabricaGestionIncidenciasPaciente
                .crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), incidencias, RELOJ),
                new AuditoriaClinica(registro, RELOJ), incidencias);
    }

    @Test
    @DisplayName("CE: consultar la bandeja deja un CONSULTAR por cada incidencia, a nombre de su paciente")
    void consultarTrazaCadaIncidencia() {
        // Ejecutar
        servicio.consultarIncidencias(ADMINISTRATIVO);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(List.of(ABIERTA, FabricaComunicacionIncidencias.INCIDENCIA_CERRADA),
                        trazas.stream().map(AccesoClinico::idRecurso).toList()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU08".equals(t.casoDeUso())
                        && t.recurso() == TipoRecursoClinico.INCIDENCIA_PACIENTE
                        && t.operacion() == OperacionClinica.CONSULTAR && t.resultado() == ResultadoAcceso.PERMITIDO
                        && PACIENTE.equals(t.idPaciente()) && ADMINISTRATIVO.equals(t.idUsuario()))));
    }

    @Test
    @DisplayName("CE: una bandeja vacía deja un solo CONSULTAR sin recurso ni paciente")
    void consultarVacia() {
        // Preparar
        IncidenciaPacienteRepositoryEnMemoria sinIncidencias = new IncidenciaPacienteRepositoryEnMemoria();
        GestionIncidenciasPacienteServiceAuditado vacio = new GestionIncidenciasPacienteServiceAuditado(
                new GestionIncidenciasPacienteServiceImpl(new ControlAccesoAdministrativoEnMemoria(
                        Set.of(ADMINISTRATIVO)), sinIncidencias, new CitaRepositoryEnMemoria(), RELOJ),
                new AuditoriaClinica(registro, RELOJ), sinIncidencias);
        // Ejecutar
        vacio.consultarIncidencias(ADMINISTRATIVO);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(1, trazas.size()),
                () -> assertNull(trazas.get(0).idRecurso()),
                () -> assertNull(trazas.get(0).idPaciente()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, trazas.get(0).resultado()));
    }

    @Test
    @DisplayName("ERR: consultar sin permisos deja un DENEGADO sin paciente")
    void consultarDenegado() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarIncidencias(PACIENTE));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(ResultadoAcceso.DENEGADO, traza.resultado()),
                () -> assertNull(traza.idPaciente()));
    }

    @Test
    @DisplayName("CE: cerrar deja un MODIFICAR sobre la incidencia, a nombre de su paciente")
    void cerrarTrazaModificar() {
        // Ejecutar
        servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia(ABIERTA, "Resuelta"));
        // Comprobar
        AccesoClinico traza = registro.obtenerTodas().get(0);
        assertAll(
                () -> assertEquals(OperacionClinica.MODIFICAR, traza.operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, traza.resultado()),
                () -> assertEquals(ABIERTA, traza.idRecurso()),
                () -> assertEquals(PACIENTE, traza.idPaciente()));
    }

    @Test
    @DisplayName("ERR: cerrar sin permisos deja un DENEGADO a nombre del paciente si la incidencia existe")
    void cerrarDenegado() {
        // Ejecutar
        assertThrows(SecurityException.class,
                () -> servicio.cerrarIncidencia("MED-1", new DatosCierreIncidencia(" " + ABIERTA + " ", "R")));
        assertThrows(SecurityException.class,
                () -> servicio.cerrarIncidencia("MED-1", new DatosCierreIncidencia("I-NO", "R")));
        assertThrows(SecurityException.class, () -> servicio.cerrarIncidencia("MED-1", null));
        assertThrows(SecurityException.class,
                () -> servicio.cerrarIncidencia("MED-1", new DatosCierreIncidencia(" ", "R")));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && t.operacion() == OperacionClinica.MODIFICAR)),
                () -> assertEquals(PACIENTE, trazas.get(0).idPaciente()),
                () -> assertEquals(ABIERTA, trazas.get(0).idRecurso()),
                () -> assertNull(trazas.get(1).idPaciente()),
                () -> assertNull(trazas.get(1).idRecurso()),
                () -> assertNull(trazas.get(2).idPaciente()),
                () -> assertNull(trazas.get(3).idPaciente()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no se trazan")
    void erroresSinTraza() {
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.cerrarIncidencia(ADMINISTRATIVO, null));
        assertThrows(IllegalStateException.class, () -> servicio.cerrarIncidencia(ADMINISTRATIVO,
                new DatosCierreIncidencia(FabricaComunicacionIncidencias.INCIDENCIA_CERRADA, "R")));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }
}
