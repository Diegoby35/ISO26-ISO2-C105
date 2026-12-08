package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosAltaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosFiltroListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.IGestionListaEsperaService;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU28 / CU35 - Auditoría de gestión de lista de espera")
class GestionListaEsperaServiceAuditadoTest {

    private static final String ADMIN = FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria accesos;
    private IGestionListaEsperaService auditado;

    @BeforeEach
    void setUp() {
        accesos = new AccesoClinicoRepositoryEnMemoria();
        IListaEsperaRepository repoLista = new ListaEsperaRepositoryEnMemoria();
        IGestionListaEsperaService real = FabricaGestionListaEspera.crearConDatosDeEjemplo(
                repoLista, new SolicitudRepositoryEnMemoria(), FabricaGestionPacientes.repositorioDeEjemplo(), RELOJ);
        auditado = new GestionListaEsperaServiceAuditado(real, new AuditoriaClinica(accesos, RELOJ), repoLista);
    }

    @Test
    @DisplayName("Registra consulta, alta y retirada permitidas con TipoRecursoClinico.LISTA_ESPERA")
    void registraOperacionesPermitidas() {
        // Ejecutar
        auditado.consultarListaEspera(ADMIN, null);
        ResultadoEntradaListaEspera alta = auditado.anadirEntrada(ADMIN,
                new DatosAltaListaEspera("PAC-3", FabricaGestionListaEspera.SOLICITUD_ELEGIBLE_LIBRE, Prioridad.PREFERENTE, "Obs"));
        auditado.retirarEntrada(ADMIN, alta.idEntrada());

        // Comprobar
        List<AccesoClinico> trazas = accesos.obtenerTodas();
        assertAll(
                () -> assertEquals(4, trazas.size()), // 2 de consulta + 1 alta + 1 retirada
                () -> assertTrue(trazas.stream().allMatch(t -> t.recurso() == TipoRecursoClinico.LISTA_ESPERA)),
                () -> assertEquals(2, trazas.stream().filter(t -> t.operacion() == OperacionClinica.CONSULTAR).count()),
                () -> assertEquals(1, trazas.stream().filter(t -> t.operacion() == OperacionClinica.CREAR).count()),
                () -> assertEquals(1, trazas.stream().filter(t -> t.operacion() == OperacionClinica.MODIFICAR).count()));
    }

    @Test
    @DisplayName("Registra accesos DENEGADOS cuando falla la autorización")
    void registraAccesosDenegados() {
        // Ejecutar & Comprobar
        assertAll(
                () -> assertThrows(SecurityException.class, () -> auditado.consultarListaEspera("MED-1", new DatosFiltroListaEspera("PAC-1", null, null))),
                () -> assertThrows(SecurityException.class, () -> auditado.consultarListaEspera("MED-1", null)),
                () -> assertThrows(SecurityException.class, () -> auditado.anadirEntrada("MED-1", new DatosAltaListaEspera("PAC-1", "SOL-1", Prioridad.URGENTE, ""))),
                () -> assertThrows(SecurityException.class, () -> auditado.anadirEntrada("MED-1", null)),
                () -> assertThrows(SecurityException.class, () -> auditado.retirarEntrada("MED-1", FabricaGestionListaEspera.ENTRADA_EJEMPLO_1)),
                () -> assertThrows(SecurityException.class, () -> auditado.retirarEntrada("MED-1", "LE-INEXISTENTE")));

        List<AccesoClinico> trazas = accesos.obtenerTodas();
        assertAll(
                () -> assertEquals(6, trazas.size()),
                () -> assertTrue(trazas.stream().allMatch(t -> t.resultado() == ResultadoAcceso.DENEGADO)));
    }

    @Test
    @DisplayName("CU29: registra modificación de prioridad permitida y denegada sobre LISTA_ESPERA")
    void registraModificacionPrioridad() {
        // Ejecutar
        ResultadoEntradaListaEspera res = auditado.modificarPrioridad(
                ADMIN, FabricaGestionListaEspera.ENTRADA_EJEMPLO_1, Prioridad.URGENTE, "Urgencia clínica");
        assertThrows(SecurityException.class, () -> auditado.modificarPrioridad(
                "MED-1", FabricaGestionListaEspera.ENTRADA_EJEMPLO_1, Prioridad.ORDINARIA, "No permitido"));
        assertThrows(SecurityException.class, () -> auditado.modificarPrioridad(
                "MED-1", "LE-NO-EXISTE", Prioridad.ORDINARIA, null));

        // Comprobar
        List<AccesoClinico> trazas = accesos.obtenerTodas();
        assertAll(
                () -> assertEquals(3, trazas.size()),
                () -> assertEquals("CU29", trazas.get(0).casoDeUso()),
                () -> assertEquals(ResultadoAcceso.PERMITIDO, trazas.get(0).resultado()),
                () -> assertEquals(OperacionClinica.MODIFICAR, trazas.get(0).operacion()),
                () -> assertEquals(TipoRecursoClinico.LISTA_ESPERA, trazas.get(0).recurso()),
                () -> assertEquals(res.idEntrada(), trazas.get(0).idRecurso()),
                () -> assertEquals(ResultadoAcceso.DENEGADO, trazas.get(1).resultado()),
                () -> assertEquals("PAC-1", trazas.get(1).idPaciente()),
                () -> assertEquals(ResultadoAcceso.DENEGADO, trazas.get(2).resultado()),
                () -> assertNull(trazas.get(2).idPaciente()));
    }
}
