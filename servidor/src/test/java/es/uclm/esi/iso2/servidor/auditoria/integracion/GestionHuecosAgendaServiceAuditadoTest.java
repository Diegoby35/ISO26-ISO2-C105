package es.uclm.esi.iso2.servidor.auditoria.integracion;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.huecos.DatosAsignarHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.FabricaGestionHuecosAgenda;
import es.uclm.esi.iso2.servidor.administracion.huecos.IGestionHuecosAgendaService;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoAsignacionHueco;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU30 / CU35 - Auditoría de gestión de huecos en la agenda")
class GestionHuecosAgendaServiceAuditadoTest {

    private static final String ADMIN = FabricaGestionHuecosAgenda.ADMINISTRATIVO_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria accesos;
    private IGestionHuecosAgendaService auditado;

    @BeforeEach
    void setUp() {
        accesos = new AccesoClinicoRepositoryEnMemoria();
        IListaEsperaRepository repoLista = new ListaEsperaRepositoryEnMemoria();
        IGestionHuecosAgendaService real = FabricaGestionHuecosAgenda.crearConDatosDeEjemplo(
                new AgendaRepositoryEnMemoria(),
                new CitaRepositoryEnMemoria(),
                repoLista,
                new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                RELOJ);
        auditado = new GestionHuecosAgendaServiceAuditado(real, new AuditoriaClinica(accesos, RELOJ), repoLista);
    }

    @Test
    @DisplayName("Registra consulta y asignación permitidas y accesos denegados")
    void registraOperaciones() {
        // Ejecutar
        auditado.consultarHuecosDisponibles(ADMIN, null);
        ResultadoAsignacionHueco res = auditado.asignarHueco(ADMIN,
                new DatosAsignarHueco(FabricaGestionHuecosAgenda.AGENDA_EJEMPLO_RX, LocalTime.of(9, 0),
                        FabricaGestionListaEspera.ENTRADA_EJEMPLO_1));
        assertThrows(SecurityException.class, () -> auditado.consultarHuecosDisponibles("MED-1", null));
        assertThrows(SecurityException.class, () -> auditado.asignarHueco("MED-1",
                new DatosAsignarHueco(FabricaGestionHuecosAgenda.AGENDA_EJEMPLO_RX, LocalTime.of(9, 30),
                        FabricaGestionListaEspera.ENTRADA_EJEMPLO_2)));

        // Comprobar
        List<AccesoClinico> trazas = accesos.obtenerTodas();
        assertAll(
                () -> assertTrue(trazas.stream().allMatch(t -> "CU30".equals(t.casoDeUso()))),
                () -> assertEquals(2, trazas.stream().filter(t -> t.operacion() == OperacionClinica.CONSULTAR
                        && t.resultado() == ResultadoAcceso.PERMITIDO).count()),
                () -> assertTrue(trazas.stream().anyMatch(t -> t.recurso() == TipoRecursoClinico.CITA
                        && t.operacion() == OperacionClinica.CREAR && t.idRecurso().equals(res.idCita()))),
                () -> assertTrue(trazas.stream().anyMatch(t -> t.recurso() == TipoRecursoClinico.LISTA_ESPERA
                        && t.operacion() == OperacionClinica.MODIFICAR && t.resultado() == ResultadoAcceso.PERMITIDO)),
                () -> assertEquals(2, trazas.stream().filter(t -> t.resultado() == ResultadoAcceso.DENEGADO).count()));
    }
}
