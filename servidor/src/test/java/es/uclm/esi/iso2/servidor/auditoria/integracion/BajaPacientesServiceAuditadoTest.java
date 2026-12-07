package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.bajas.DatosBaja;
import es.uclm.esi.iso2.servidor.administracion.bajas.FabricaBajaPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/** Tests del decorador que audita la baja de pacientes del CU24 (D-22, D-37), sobre el servicio y el registro reales. */
@DisplayName("CU24 - Auditoría de la baja de pacientes")
class BajaPacientesServiceAuditadoTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 7).atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private BajaPacientesServiceAuditado service;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        service = new BajaPacientesServiceAuditado(
                FabricaBajaPacientes.crear(FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ),
                new AuditoriaClinica(registro, RELOJ));
    }

    private void assertTraza(String usuario, String idPaciente, OperacionClinica operacion, ResultadoAcceso resultado) {
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(1, trazas.size());
        AccesoClinico traza = trazas.get(0);
        assertAll(
                () -> assertEquals("CU24", traza.casoDeUso()),
                () -> assertEquals(usuario, traza.idUsuario()),
                () -> assertEquals(idPaciente, traza.idPaciente()),
                () -> assertEquals(idPaciente, traza.idRecurso()),
                () -> assertEquals(TipoRecursoClinico.FICHA_PACIENTE, traza.recurso()),
                () -> assertEquals(operacion, traza.operacion()),
                () -> assertEquals(resultado, traza.resultado()));
    }

    @Nested
    @DisplayName("Accesos permitidos")
    class Permitidos {

        @Test
        @DisplayName("la baja es MODIFICAR, porque la ficha no desaparece (D-12), y no copia el motivo")
        void baja() {
            // Ejecutar
            service.darDeBaja(ADMINISTRATIVO, new DatosBaja(" PAC-1 ", "Motivo con datos"));
            // Comprobar
            assertTraza(ADMINISTRATIVO, "PAC-1", OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            assertFalse(registro.obtenerTodas().get(0).toString().contains("Motivo con datos"));
        }

        @Test
        @DisplayName("la confirmación es CONSULTAR")
        void confirmacion() {
            // Ejecutar
            service.consultarPaciente(ADMINISTRATIVO, "PAC-2");
            // Comprobar
            assertTraza(ADMINISTRATIVO, "PAC-2", OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }

        @Test
        @DisplayName("el listado deja una traza CONSULTAR por paciente mostrado")
        void listado() {
            // Ejecutar
            service.consultarPacientesActivos(ADMINISTRATIVO, null);
            // Comprobar
            assertEquals(List.of("PAC-2", "PAC-3", "PAC-1"),
                    registro.obtenerTodas().stream().map(AccesoClinico::idPaciente).toList());
            assertTrue(registro.obtenerTodas().stream().allMatch(t -> t.operacion() == OperacionClinica.CONSULTAR));
        }
    }

    @Nested
    @DisplayName("Accesos rechazados")
    class Rechazados {

        @Test
        @DisplayName("sin permisos, la baja queda como DENEGADO con el paciente pedido")
        void bajaDenegada() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.darDeBaja("MED-1", new DatosBaja("PAC-1", "Motivo")));
            // Comprobar
            assertTraza("MED-1", "PAC-1", OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
        }

        @Test
        @DisplayName("sin permisos, el listado queda como un único DENEGADO, sin paciente")
        void listadoDenegado() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.consultarPacientesActivos("MED-1", null));
            // Comprobar
            assertTraza("MED-1", null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
        }

        @Test
        @DisplayName("ERR: sin permisos y sin datos, la baja queda como DENEGADO sin paciente")
        void bajaSinDatosDenegada() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.darDeBaja("MED-1", null));
            // Comprobar
            assertTraza("MED-1", null, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
        }

        @Test
        @DisplayName("sin permisos, la confirmación queda como DENEGADO")
        void confirmacionDenegada() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.consultarPaciente("MED-1", "PAC-3"));
            // Comprobar
            assertTraza("MED-1", "PAC-3", OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
        }

        @Test
        @DisplayName("los errores de datos o de estado no se registran")
        void erroresNoSeRegistran() {
            // Preparar
            service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "Primera"));
            int antes = registro.obtenerTodas().size();
            // Ejecutar
            assertThrows(IllegalArgumentException.class, () -> service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-9", "M")));
            assertThrows(IllegalStateException.class, () -> service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "M")));
            assertThrows(IllegalStateException.class, () -> service.consultarPaciente(ADMINISTRATIVO, "PAC-1"));
            // Comprobar
            assertEquals(antes, registro.obtenerTodas().size());
        }
    }

    @Test
    @DisplayName("ERR: el decorador no admite dependencias nulas")
    void dependenciasNulas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new BajaPacientesServiceAuditado(null, new AuditoriaClinica(registro, RELOJ))),
                () -> assertThrows(NullPointerException.class,
                        () -> new BajaPacientesServiceAuditado(FabricaBajaPacientes.crearConDatosDeEjemplo(), null)));
    }
}
