package es.uclm.esi.iso2.servidor.administrador.auditoria;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/**
 * Tests unitarios del CU35 - Auditoría de accesos a datos clínicos (issues #46 y #147). Solo JUnit Jupiter:
 * el control de acceso es una lambda y el registro, el repositorio en memoria real. Los casos se agrupan
 * por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura
 * de errores (ERR).
 */
@DisplayName("CU35 - Auditoría de accesos a datos clínicos")
class AuditoriaAccesosServiceTest {

    private static final String ADMINISTRADOR = "ADMIN-1";
    private static final LocalDate HOY = LocalDate.of(2026, 11, 23);

    private final IControlAccesoAdministrador controlAcceso = Set.of(ADMINISTRADOR)::contains;

    private AccesoClinicoRepositoryEnMemoria registro;
    private IAuditoriaAccesosService service;

    private static AccesoClinico traza(String id, LocalDateTime cuando, String usuario, String idPaciente,
                                       ResultadoAcceso resultado) {
        return new AccesoClinico(id, cuando, "CU14", usuario, idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA,
                "SOL-1", OperacionClinica.CONSULTAR, resultado);
    }

    private static List<String> ids(ResultadoAuditoria resultado) {
        return resultado.accesos().stream().map(AccesoClinico::id).toList();
    }

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        registro.anadir(traza("A-ANTEAYER", HOY.minusDays(2).atTime(9, 0), "MED-1", "PAC-1", ResultadoAcceso.PERMITIDO));
        registro.anadir(traza("A-AYER", HOY.minusDays(1).atTime(23, 59), "MED-2", "PAC-1", ResultadoAcceso.DENEGADO));
        registro.anadir(traza("A-HOY", HOY.atTime(0, 0), "MED-1", "PAC-1", ResultadoAcceso.PERMITIDO));
        registro.anadir(traza("A-OTRO", HOY.atTime(8, 0), "MED-2", "PAC-2", ResultadoAcceso.PERMITIDO));
        service = new AuditoriaAccesosServiceImpl(controlAcceso, registro);
    }

    @Nested
    @DisplayName("CA2 - El administrador audita el historial de accesos de un paciente concreto")
    class HistorialDeUnPaciente {

        @Test
        @DisplayName("CE: devuelve solo los accesos del paciente, del más reciente al más antiguo")
        void accesosDelPaciente() {
            // Ejecutar
            ResultadoAuditoria resultado = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria(" PAC-1 ", null, null));
            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-1", resultado.idPaciente()),
                    () -> assertEquals(List.of("A-HOY", "A-AYER", "A-ANTEAYER"), ids(resultado)),
                    () -> assertEquals(1, resultado.accesosDenegados()));
        }

        @Test
        @DisplayName("CE: incluye los accesos denegados, que sirven para resolver reclamaciones de privacidad")
        void incluyeDenegados() {
            // Ejecutar
            ResultadoAuditoria resultado = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria("PAC-1", null, null));
            // Comprobar
            AccesoClinico denegado = resultado.accesos().get(1);
            assertAll(
                    () -> assertTrue(denegado.denegado()),
                    () -> assertEquals("MED-2", denegado.idUsuario()));
        }

        @Test
        @DisplayName("VL: el rango de fechas incluye el primer y el último día enteros")
        void rangoDeFechasInclusivo() {
            // Ejecutar
            ResultadoAuditoria soloAyer = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria("PAC-1", HOY.minusDays(1), HOY.minusDays(1)));
            ResultadoAuditoria desdeAyer = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria("PAC-1", HOY.minusDays(1), null));
            ResultadoAuditoria hastaAyer = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria("PAC-1", null, HOY.minusDays(1)));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("A-AYER"), ids(soloAyer)),
                    () -> assertEquals(List.of("A-HOY", "A-AYER"), ids(desdeAyer)),
                    () -> assertEquals(List.of("A-AYER", "A-ANTEAYER"), ids(hastaAyer)),
                    () -> assertEquals(HOY.minusDays(1), soloAyer.desde()),
                    () -> assertEquals(HOY.minusDays(1), soloAyer.hasta()));
        }

        @Test
        @DisplayName("CE: un paciente sin accesos o un rango sin trazas devuelve la lista vacía")
        void sinAccesos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(service.consultarAccesos(ADMINISTRADOR,
                            new DatosConsultaAuditoria("PAC-99", null, null)).accesos().isEmpty()),
                    () -> assertTrue(service.consultarAccesos(ADMINISTRADOR,
                            new DatosConsultaAuditoria("PAC-1", HOY.plusDays(1), null)).accesos().isEmpty()));
        }

        @Test
        @DisplayName("ERR: falta el paciente o la fecha inicial es posterior a la final")
        void datosIncorrectos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> service.consultarAccesos(ADMINISTRADOR, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.consultarAccesos(ADMINISTRADOR,
                            new DatosConsultaAuditoria(null, null, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.consultarAccesos(ADMINISTRADOR,
                            new DatosConsultaAuditoria(" ", null, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> service.consultarAccesos(ADMINISTRADOR,
                            new DatosConsultaAuditoria("PAC-1", HOY, HOY.minusDays(1)))));
        }
    }

    @Nested
    @DisplayName("CA3 - Trazabilidad estricta: la consulta no permite alterar los accesos")
    class SoloLectura {

        @Test
        @DisplayName("ERR: la lista del resultado no se puede modificar y la consulta no cambia el registro")
        void resultadoInmutable() {
            // Ejecutar
            ResultadoAuditoria resultado = service.consultarAccesos(ADMINISTRADOR,
                    new DatosConsultaAuditoria("PAC-1", null, null));
            // Comprobar
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> resultado.accesos().clear()),
                    () -> assertEquals(4, registro.obtenerTodas().size()));
        }
    }

    @Nested
    @DisplayName("Permisos - Solo el administrador del sistema consulta la auditoría")
    class Permisos {

        @Test
        @DisplayName("ERR: un médico, un usuario nulo o vacío no puede consultar")
        void sinPermisos() {
            // Preparar
            DatosConsultaAuditoria datos = new DatosConsultaAuditoria("PAC-1", null, null);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarAccesos("MED-1", datos)),
                    () -> assertThrows(SecurityException.class, () -> service.consultarAccesos(null, datos)),
                    () -> assertThrows(SecurityException.class, () -> service.consultarAccesos(" ", datos)));
        }

        @Test
        @DisplayName("ERR: los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> service.consultarAccesos("MED-1", null));
        }

        @Test
        @DisplayName("El control de acceso en memoria reconoce solo a los administradores indicados")
        void controlDeAccesoEnMemoria() {
            // Preparar
            IControlAccesoAdministrador control = new ControlAccesoAdministradorEnMemoria(Set.of("ADMIN-1"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(control.esAdministrador("ADMIN-1")),
                    () -> assertTrue(!control.esAdministrador("MED-1")),
                    () -> assertTrue(!control.esAdministrador(null)),
                    () -> assertThrows(NullPointerException.class, () -> new AuditoriaAccesosServiceImpl(null, registro)),
                    () -> assertThrows(NullPointerException.class, () -> new AuditoriaAccesosServiceImpl(controlAcceso, null)));
        }
    }
}
