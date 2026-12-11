package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.informe.EstadoInforme;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.informes.FabricaAvisosInformes;
import es.uclm.esi.iso2.servidor.paciente.informes.IAvisosInformesService;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Tests del decorador de auditoría del CU06 (D-22, D-49): qué traza deja cada operación. */
@DisplayName("CU06 - Auditoría de los avisos de informes disponibles")
class AvisosInformesServiceAuditadoTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 9, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    private AccesoClinicoRepositoryEnMemoria accesos;
    private InformeRepositoryEnMemoria informes;
    private IAvisosInformesService servicio;

    @BeforeEach
    void setUp() {
        PacienteRepositoryEnMemoria pacientes = new PacienteRepositoryEnMemoria(Map.of());
        pacientes.darDeAlta(new FichaPaciente("PAC-1", new DocumentoIdentidad("00000000T"), "Ana", "Uno",
                LocalDate.of(1980, 1, 1), "", ""));
        pacientes.darDeAlta(new FichaPaciente("PAC-2", new DocumentoIdentidad("00000001R"), "Luis", "Dos",
                LocalDate.of(1980, 1, 1), "", ""));
        informes = new InformeRepositoryEnMemoria();
        accesos = new AccesoClinicoRepositoryEnMemoria();
        servicio = new AvisosInformesServiceAuditado(FabricaAvisosInformes.crear(informes,
                new SolicitudRepositoryEnMemoria(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), pacientes, RELOJ),
                new AuditoriaClinica(accesos, RELOJ));
    }

    private void avisoDe(String idInforme, String idPaciente) {
        informes.guardar(new Informe(idInforme, "CITA-" + idInforme, "SOL-1", idPaciente, 1, null,
                EstadoInforme.FIRMADO, "H", "C", "R", "MED-1", AHORA, AHORA));
        servicio.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
    }

    private AccesoClinico ultima() {
        List<AccesoClinico> todas = accesos.obtenerTodas();
        return todas.get(todas.size() - 1);
    }

    private static void comprobar(AccesoClinico traza, String usuario, String paciente, String idRecurso,
                                  OperacionClinica operacion, ResultadoAcceso resultado) {
        assertAll(
                () -> assertEquals("CU06", traza.casoDeUso()),
                () -> assertEquals(usuario, traza.idUsuario()),
                () -> assertEquals(paciente, traza.idPaciente()),
                () -> assertEquals(TipoRecursoClinico.AVISO_INFORME, traza.recurso()),
                () -> assertEquals(idRecurso, traza.idRecurso()),
                () -> assertEquals(operacion, traza.operacion()),
                () -> assertEquals(resultado, traza.resultado()));
    }

    @Test
    @DisplayName("cada aviso que envía el sistema deja un CREAR con el usuario SISTEMA")
    void procesar() {
        // Ejecutar
        avisoDe("INF-1", "PAC-1");
        // Comprobar
        assertAll(
                () -> assertEquals(1, accesos.obtenerTodas().size()),
                () -> comprobar(ultima(), "SISTEMA", "PAC-1", "AVISO-INF-1", OperacionClinica.CREAR,
                        ResultadoAcceso.PERMITIDO));
    }

    @Test
    @DisplayName("consultar deja un CONSULTAR por aviso y, sin avisos, uno sin recurso")
    void consultar() {
        // Preparar
        avisoDe("INF-1", "PAC-1");
        // Ejecutar
        servicio.consultarAvisos("PAC-1");
        AccesoClinico conAviso = ultima();
        servicio.consultarAvisos("PAC-2");
        AccesoClinico sinAvisos = ultima();
        // Comprobar
        assertAll(
                () -> comprobar(conAviso, "PAC-1", "PAC-1", "AVISO-INF-1", OperacionClinica.CONSULTAR,
                        ResultadoAcceso.PERMITIDO),
                () -> comprobar(sinAvisos, "PAC-2", "PAC-2", null, OperacionClinica.CONSULTAR,
                        ResultadoAcceso.PERMITIDO));
    }

    @Test
    @DisplayName("consultar sin ser paciente queda como DENEGADO, con el paciente pedido (como el CU07)")
    void consultarDenegado() {
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.consultarAvisos("MED-1"));
        // Comprobar
        comprobar(ultima(), "MED-1", "MED-1", null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("marcar como leído deja un MODIFICAR")
    void marcar() {
        // Preparar
        avisoDe("INF-1", "PAC-1");
        // Ejecutar
        servicio.marcarComoLeido("PAC-1", "AVISO-INF-1");
        // Comprobar
        comprobar(ultima(), "PAC-1", "PAC-1", "AVISO-INF-1", OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
    }

    @ParameterizedTest(name = "aviso ''{0}'' queda como ''{1}''")
    @CsvSource(value = {"AVISO-INF-1, AVISO-INF-1", "' AVISO-NO ', AVISO-NO"}, ignoreLeadingAndTrailingWhitespace = false)
    @DisplayName("marcar un aviso ajeno o inexistente queda como DENEGADO, sin decir de quién es")
    void marcarDenegado(String pedido, String traza) {
        // Preparar
        avisoDe("INF-1", "PAC-1");
        // Ejecutar
        assertThrows(SecurityException.class, () -> servicio.marcarComoLeido("PAC-2", pedido));
        // Comprobar
        comprobar(ultima(), "PAC-2", null, traza.strip(), OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
    }

    @Test
    @DisplayName("un error de datos no es un acceso y no se traza")
    void errorDeDatos() {
        // Preparar
        int antes = accesos.obtenerTodas().size();
        // Ejecutar
        assertThrows(IllegalArgumentException.class, () -> servicio.marcarComoLeido("PAC-1", " "));
        // Comprobar
        assertTrue(accesos.obtenerTodas().size() == antes);
    }
}
