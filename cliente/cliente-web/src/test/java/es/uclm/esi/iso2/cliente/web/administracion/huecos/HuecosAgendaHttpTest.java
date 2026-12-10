package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.huecos.FabricaGestionHuecosAgenda;
import es.uclm.esi.iso2.servidor.administracion.huecos.IGestionHuecosAgendaService;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU30 cliente - Atención de peticiones HTTP de gestión de huecos")
class HuecosAgendaHttpTest {

    private static final String ADMIN = FabricaGestionHuecosAgenda.ADMINISTRATIVO_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);

    private HuecosAgendaControlador controlador;

    @BeforeEach
    void setUp() {
        IGestionHuecosAgendaService servicio = FabricaGestionHuecosAgenda.crearConDatosDeEjemplo(
                new AgendaRepositoryEnMemoria(),
                new CitaRepositoryEnMemoria(),
                new ListaEsperaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                RELOJ);
        controlador = new HuecosAgendaControlador(servicio);
    }

    @Test
    @DisplayName("GET /huecos sin usuario muestra acceso y con usuario muestra huecos y filtro")
    void getAccesoYListado() throws IOException {
        IntercambioFalso sinAdmin = IntercambioFalso.get(HuecosAgendaHttp.RUTA_HUECOS);
        HuecosAgendaHttp.atender(sinAdmin, controlador);

        IntercambioFalso conAdmin = IntercambioFalso.get(HuecosAgendaHttp.RUTA_HUECOS + "?idAdministrativo=" + ADMIN);
        HuecosAgendaHttp.atender(conAdmin, controlador);

        IntercambioFalso filtrado = IntercambioFalso.get(
                HuecosAgendaHttp.RUTA_HUECOS + "?idAdministrativo=" + ADMIN + "&modalidad=RADIOGRAFIA");
        HuecosAgendaHttp.atender(filtrado, controlador);

        IntercambioFalso sinPermisos = IntercambioFalso.get(HuecosAgendaHttp.RUTA_HUECOS + "?idAdministrativo=MED-1");
        HuecosAgendaHttp.atender(sinPermisos, controlador);

        assertAll(
                () -> assertEquals(200, sinAdmin.getResponseCode()),
                () -> assertTrue(sinAdmin.html().contains("Consultar huecos disponibles")),
                () -> assertEquals(200, conAdmin.getResponseCode()),
                () -> assertTrue(conAdmin.html().contains("Liberado por cancelación")),
                () -> assertEquals(200, filtrado.getResponseCode()),
                () -> assertTrue(filtrado.html().contains(FabricaGestionHuecosAgenda.AGENDA_EJEMPLO_RX)),
                () -> assertFalse(filtrado.html().contains(FabricaGestionHuecosAgenda.AGENDA_EJEMPLO_RM)),
                () -> assertEquals(200, sinPermisos.getResponseCode()),
                () -> assertTrue(sinPermisos.html().contains("Sin permisos")));
    }

    @Test
    @DisplayName("POST /huecos/asignar asigna hueco disponible y muestra error si se intenta repetir")
    void postAsignarHueco() throws IOException {
        String cuerpo = "idAdministrativo=" + ADMIN
                + "&idAgenda=" + FabricaGestionHuecosAgenda.AGENDA_EJEMPLO_RX
                + "&hora=09:00"
                + "&idEntrada=" + FabricaGestionListaEspera.ENTRADA_EJEMPLO_1;
        IntercambioFalso ok = IntercambioFalso.post(HuecosAgendaHttp.RUTA_ASIGNAR, cuerpo);
        HuecosAgendaHttp.atender(ok, controlador);

        IntercambioFalso repetido = IntercambioFalso.post(HuecosAgendaHttp.RUTA_ASIGNAR, cuerpo);
        HuecosAgendaHttp.atender(repetido, controlador);

        assertAll(
                () -> assertEquals(200, ok.getResponseCode()),
                () -> assertTrue(ok.html().contains("Hueco asignado correctamente")),
                () -> assertEquals(200, repetido.getResponseCode()),
                () -> assertTrue(repetido.html().contains("No se puede realizar la operación")));
    }
}
