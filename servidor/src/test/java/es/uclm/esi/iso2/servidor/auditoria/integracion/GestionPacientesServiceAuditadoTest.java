package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/** Tests del decorador que audita la ficha de paciente del CU23 (D-21, D-22), sobre el servicio y el registro reales. */
@DisplayName("CU23 - Auditoría de los accesos a la ficha de paciente")
class GestionPacientesServiceAuditadoTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 25).atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final DatosPaciente DATOS =
            new DatosPaciente("12345678Z", "Eva", "Ruiz", LocalDate.of(2000, 1, 1), "", "");

    private AccesoClinicoRepositoryEnMemoria registro;
    private GestionPacientesServiceAuditado service;

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        service = new GestionPacientesServiceAuditado(
                FabricaGestionPacientes.crear(FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ),
                new AuditoriaClinica(registro, RELOJ));
    }

    private AccesoClinico unicaTraza() {
        List<AccesoClinico> trazas = registro.obtenerTodas();
        assertEquals(1, trazas.size());
        return trazas.get(0);
    }

    private void assertTraza(String usuario, String idPaciente, OperacionClinica operacion, ResultadoAcceso resultado) {
        AccesoClinico traza = unicaTraza();
        assertAll(
                () -> assertEquals("CU23", traza.casoDeUso()),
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
        @DisplayName("el alta es CREAR, con el identificador que ha generado el servidor")
        void alta() {
            // Ejecutar
            String id = service.darDeAlta(ADMINISTRATIVO, DATOS).ficha().idPaciente();
            // Comprobar
            assertTraza(ADMINISTRATIVO, id, OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
        }

        @Test
        @DisplayName("la modificación es MODIFICAR")
        void modificacion() {
            // Ejecutar
            service.modificar(ADMINISTRATIVO, " PAC-1 ", DATOS);
            // Comprobar
            assertTraza(ADMINISTRATIVO, "PAC-1", OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
        }

        @Test
        @DisplayName("ver una ficha es CONSULTAR")
        void consulta() {
            // Ejecutar
            service.consultarPaciente(ADMINISTRATIVO, "PAC-1");
            // Comprobar
            assertTraza(ADMINISTRATIVO, "PAC-1", OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }

        @Test
        @DisplayName("el listado deja una traza por ficha mostrada, y ninguna si no muestra nada")
        void listado() {
            // Ejecutar
            service.consultarPacientes(ADMINISTRATIVO, "nadie");
            service.consultarPacientes(ADMINISTRATIVO, "");
            // Comprobar
            assertAll(
                    () -> assertEquals(3, registro.obtenerTodas().size()),
                    () -> assertEquals(1, registro.buscarPorPaciente("PAC-1").size()),
                    () -> assertTrue(registro.obtenerTodas().stream()
                            .allMatch(t -> t.operacion() == OperacionClinica.CONSULTAR && !t.denegado())));
        }
    }

    @Nested
    @DisplayName("Accesos denegados y errores")
    class DenegadosYErrores {

        @Test
        @DisplayName("una consulta o modificación denegadas quedan con el paciente indicado")
        void denegadoConPaciente() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.consultarPaciente("MED-1", "PAC-1"));
            assertThrows(SecurityException.class, () -> service.modificar("MED-1", "PAC-1", DATOS));
            // Comprobar
            assertEquals(List.of(OperacionClinica.CONSULTAR, OperacionClinica.MODIFICAR),
                    registro.buscarPorPaciente("PAC-1").stream().filter(AccesoClinico::denegado)
                            .map(AccesoClinico::operacion).sorted().toList());
        }

        @Test
        @DisplayName("un alta denegada queda como CREAR, sin paciente")
        void altaDenegada() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.darDeAlta("MED-1", DATOS));
            // Comprobar
            assertTraza("MED-1", null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
        }

        @Test
        @DisplayName("un listado denegado queda como una sola traza, sin decir qué pacientes había")
        void listadoDenegado() {
            // Ejecutar
            assertThrows(SecurityException.class, () -> service.consultarPacientes("MED-1", "Ana"));
            // Comprobar
            assertTraza("MED-1", null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            assertNull(unicaTraza().idRecurso());
        }

        @Test
        @DisplayName("los errores de datos o de estado no se registran")
        void erroresSinTraza() {
            // Ejecutar
            assertThrows(IllegalArgumentException.class, () -> service.consultarPaciente(ADMINISTRATIVO, "PAC-9"));
            assertThrows(IllegalArgumentException.class, () -> service.darDeAlta(ADMINISTRATIVO, null));
            assertThrows(IllegalStateException.class, () -> service.darDeAlta(ADMINISTRATIVO,
                    new DatosPaciente("00000000T", "Eva", "Ruiz", LocalDate.of(2000, 1, 1), "", "")));
            // Comprobar
            assertEquals(List.of(), registro.obtenerTodas());
        }

        @Test
        @DisplayName("la traza no copia los datos de la ficha")
        void sinDatosPersonales() {
            // Ejecutar
            service.darDeAlta(ADMINISTRATIVO, DATOS);
            // Comprobar
            String traza = unicaTraza().toString();
            assertAll(
                    () -> assertFalse(traza.contains("12345678Z")),
                    () -> assertFalse(traza.contains("Ruiz")));
        }
    }

    @Test
    @DisplayName("ERR: el decorador necesita el servicio y la auditoría")
    void dependenciasObligatorias() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new GestionPacientesServiceAuditado(null, null)),
                () -> assertThrows(NullPointerException.class, () -> new GestionPacientesServiceAuditado(service, null)));
    }
}
