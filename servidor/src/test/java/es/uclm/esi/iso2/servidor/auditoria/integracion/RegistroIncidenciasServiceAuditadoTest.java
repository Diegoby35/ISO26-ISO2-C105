package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.DatosIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.IRegistroIncidenciasService;
import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

@DisplayName("CU35 - Auditoría del registro de incidencias de la prueba (CU21)")
class RegistroIncidenciasServiceAuditadoTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 30, 9, 0);

    private final AccesoClinicoRepositoryEnMemoria registro = new AccesoClinicoRepositoryEnMemoria();
    private final AuditoriaClinica auditoria = new AuditoriaClinica(registro,
            Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC));
    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private RuntimeException error;
    private List<IncidenciaPrueba> incidencias = List.of();
    private String registrada;

    private final IRegistroIncidenciasService real = new IRegistroIncidenciasService() {
        @Override
        public ResultadoIncidencias consultarPrueba(String idMedico, String idCita) {
            return responder(() -> resultado(idCita, null));
        }

        @Override
        public ResultadoIncidencias registrarIncidencia(String idMedico, DatosIncidencia datos) {
            return responder(() -> resultado(datos.idCita(), registrada));
        }
    };

    private ResultadoIncidencias resultado(String idCita, String idRegistrada) {
        return new ResultadoIncidencias(idCita, "SOL-1", FECHA, "SALA-1", "ECO-ABD", "Ecografía abdominal",
                EstadoCita.REALIZADA, true, null, incidencias, idRegistrada, "K-2");
    }

    private <T> T responder(Supplier<T> resultado) {
        if (error != null) {
            throw error;
        }
        return resultado.get();
    }

    private IRegistroIncidenciasService auditado() {
        citas.guardar(new Cita("CITA-1", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", FECHA,
                EstadoCita.REALIZADA, "SOL-1"));
        return new RegistroIncidenciasServiceAuditado(real, auditoria, citas);
    }

    private static IncidenciaPrueba incidencia(String id) {
        return new IncidenciaPrueba(id, "CITA-1", "MED-1", FECHA, TipoIncidencia.TECNICA, GravedadIncidencia.LEVE, "Algo");
    }

    @Test
    @DisplayName("CE: consultar deja un CONSULTAR sobre la cita y otro por incidencia; registrar, un CREAR sobre la que devuelve el servicio, sin depender del orden de la lista")
    void operacionesTrazadas() {
        // Preparar
        incidencias = List.of(incidencia("INC-2"), incidencia("INC-1"));
        registrada = "INC-3";
        IRegistroIncidenciasService servicio = auditado();
        // Ejecutar
        servicio.consultarPrueba("MED-1", "CITA-1");
        servicio.registrarIncidencia("MED-1", new DatosIncidencia("CITA-1", TipoIncidencia.TECNICA,
                GravedadIncidencia.LEVE, "Algo", "K-1"));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CONSULTAR, OperacionClinica.CONSULTAR,
                        OperacionClinica.CREAR), trazas.stream().map(AccesoClinico::operacion).toList()),
                () -> assertEquals(List.of(TipoRecursoClinico.CITA, TipoRecursoClinico.INCIDENCIA_PRUEBA,
                        TipoRecursoClinico.INCIDENCIA_PRUEBA, TipoRecursoClinico.INCIDENCIA_PRUEBA),
                        trazas.stream().map(AccesoClinico::recurso).toList()),
                () -> assertEquals(List.of("CITA-1", "INC-2", "INC-1", "INC-3"),
                        trazas.stream().map(AccesoClinico::idRecurso).toList()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU21".equals(t.casoDeUso()) && "MED-1".equals(t.idUsuario())
                        && "PAC-2".equals(t.idPaciente()) && !t.denegado())));
    }

    @Test
    @DisplayName("ERR: los accesos denegados se trazan como DENEGADO con el paciente de la cita, si existe")
    void denegados() {
        // Preparar
        IRegistroIncidenciasService servicio = auditado();
        error = new SecurityException("sin permiso");
        // Ejecutar
        SecurityException consultar = assertThrows(SecurityException.class, () -> servicio.consultarPrueba("X", "CITA-1"));
        assertThrows(SecurityException.class, () -> servicio.registrarIncidencia("X", null));
        assertThrows(SecurityException.class, () -> servicio.registrarIncidencia("X",
                new DatosIncidencia(" ", null, null, null, "K-1")));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertSame(error, consultar),
                () -> assertTrue(trazas.stream().allMatch(AccesoClinico::denegado)),
                () -> assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.CREAR, OperacionClinica.CREAR),
                        trazas.stream().map(AccesoClinico::operacion).toList()),
                () -> assertEquals("PAC-2", trazas.get(0).idPaciente()),
                () -> assertNull(trazas.get(1).idPaciente()),
                () -> assertNull(trazas.get(2).idRecurso()));
    }

    @Test
    @DisplayName("ERR: los errores de datos o de estado no se trazan")
    void erroresNoTrazados() {
        // Preparar
        IRegistroIncidenciasService servicio = auditado();
        // Ejecutar
        error = new IllegalArgumentException("datos");
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarPrueba("MED-1", "CITA-1"));
        error = new IllegalStateException("estado");
        assertThrows(IllegalStateException.class, () -> servicio.registrarIncidencia("MED-1",
                new DatosIncidencia("CITA-1", TipoIncidencia.CLINICA, GravedadIncidencia.GRAVE, "Algo", "K-1")));
        // Comprobar
        assertTrue(registro.obtenerTodas().isEmpty());
    }

    @Test
    @DisplayName("VL: si el servicio no devuelve la incidencia registrada, el CREAR queda sin identificador de recurso")
    void creacionSinIncidenciasEnResultado() {
        // Preparar
        IRegistroIncidenciasService servicio = auditado();
        // Ejecutar
        servicio.registrarIncidencia("MED-1", new DatosIncidencia("CITA-1", TipoIncidencia.PACIENTE,
                GravedadIncidencia.MODERADA, "Algo", "K-1"));
        // Comprobar
        assertNull(registro.obtenerTodas().get(0).idRecurso());
    }
}
