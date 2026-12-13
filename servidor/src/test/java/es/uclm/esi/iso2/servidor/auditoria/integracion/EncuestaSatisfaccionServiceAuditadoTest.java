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
import es.uclm.esi.iso2.servidor.paciente.encuestas.DatosEncuesta;
import es.uclm.esi.iso2.servidor.paciente.encuestas.EncuestaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.encuestas.FabricaEncuestaSatisfaccion;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests del decorador que audita las encuestas del CU09 (D-22, D-57), sobre el servicio y el registro reales. */
@DisplayName("CU09 - Auditoría de las encuestas de satisfacción")
class EncuestaSatisfaccionServiceAuditadoTest {

    private static final String PACIENTE = FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO;
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 13).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private CitaRepositoryEnMemoria citas;
    private EncuestaSatisfaccionServiceAuditado servicio;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        citas = new CitaRepositoryEnMemoria();
        servicio = new EncuestaSatisfaccionServiceAuditado(FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(citas,
                new SolicitudRepositoryEnMemoria(), new RealizacionRepositoryEnMemoria(), new EncuestaRepositoryEnMemoria(),
                FabricaHistorialPruebas.registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ),
                new AuditoriaClinica(registro, RELOJ), citas);
    }

    @Test
    @DisplayName("CE: consultar deja un CONSULTAR de la CITA por cada prueba mostrada")
    void consultarTrazaCadaPrueba() {
        // Ejecutar
        servicio.consultarEncuestas(PACIENTE);
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> "CU09".equals(t.casoDeUso())
                        && t.recurso() == TipoRecursoClinico.CITA && t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO && PACIENTE.equals(t.idPaciente()))));
    }

    @Test
    @DisplayName("CE: responder deja un CREAR sobre la prueba")
    void responderTrazaCrear() {
        // Ejecutar
        servicio.responder(PACIENTE, new DatosEncuesta(FabricaEncuestaSatisfaccion.PRUEBA_POR_VALORAR, 5, null));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(1, trazas.size()),
                () -> assertEquals(OperacionClinica.CREAR, trazas.get(0).operacion()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, trazas.get(0).resultado()),
                () -> assertEquals(FabricaEncuestaSatisfaccion.PRUEBA_POR_VALORAR, trazas.get(0).idRecurso()));
    }

    @Test
    @DisplayName("ERR: valorar una prueba ajena deja un DENEGADO a nombre de su dueño; una que no existe, del usuario")
    void denegadoConDuenio() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.responder(PACIENTE,
                new DatosEncuesta(" " + FabricaEncuestaSatisfaccion.PRUEBA_DE_OTRO_PACIENTE + " ", 5, null)));
        assertThrows(SecurityException.class, () -> servicio.responder(PACIENTE, new DatosEncuesta("CITA-NO", 5, null)));
        // Comprobar
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertAll(
                () -> assertEquals(2, trazas.size()),
                () -> assertEquals(FabricaEncuestaSatisfaccion.OTRO_PACIENTE_EJEMPLO, trazas.get(0).idPaciente()),
                () -> assertEquals(FabricaEncuestaSatisfaccion.PRUEBA_DE_OTRO_PACIENTE, trazas.get(0).idRecurso()),
                () -> assertEquals(PACIENTE, trazas.get(1).idPaciente()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO
                        && t.operacion() == OperacionClinica.CREAR)));
    }

    @Test
    @DisplayName("ERR: quien no es paciente deja un DENEGADO sin prueba, al consultar y al responder sin datos o sin prueba")
    void denegadoSinPrueba() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarEncuestas("MED-1"));
        assertThrows(SecurityException.class, () -> servicio.responder("MED-1", null));
        assertThrows(SecurityException.class, () -> servicio.responder("MED-1", new DatosEncuesta(" ", 5, null)));
        assertThrows(SecurityException.class, () -> servicio.responder("MED-1", new DatosEncuesta(null, 5, null)));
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
        assertThrows(IllegalArgumentException.class, () -> servicio.responder(PACIENTE,
                new DatosEncuesta(FabricaEncuestaSatisfaccion.PRUEBA_POR_VALORAR, 9, null)));
        assertThrows(IllegalStateException.class, () -> servicio.responder(PACIENTE,
                new DatosEncuesta(FabricaEncuestaSatisfaccion.PRUEBA_VALORADA, 5, null)));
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
                        () -> new EncuestaSatisfaccionServiceAuditado(null, auditoria, citas)),
                () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceAuditado(
                        FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(), null, citas)),
                () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceAuditado(
                        FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(), auditoria, null)));
    }
}
