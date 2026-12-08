package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.IGestionListaEsperaService;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

@DisplayName("CU28 cliente - Atención de peticiones HTTP de lista de espera")
class ListaEsperaHttpTest {

    private static final String ADMIN = FabricaGestionListaEspera.ADMINISTRATIVO_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);

    private ListaEsperaControlador controlador;

    @BeforeEach
    void setUp() {
        IGestionListaEsperaService servicio = FabricaGestionListaEspera.crearConDatosDeEjemplo(
                new ListaEsperaRepositoryEnMemoria(),
                new SolicitudRepositoryEnMemoria(),
                FabricaGestionPacientes.repositorioDeEjemplo(),
                RELOJ);
        controlador = new ListaEsperaControlador(servicio);
    }

    @Test
    @DisplayName("GET /lista-espera sin usuario muestra acceso y con usuario muestra listado")
    void getAccesoYListado() throws IOException {
        IntercambioFalso sinAdmin = IntercambioFalso.get(ListaEsperaHttp.RUTA_LISTA_ESPERA);
        ListaEsperaHttp.atender(sinAdmin, controlador);

        IntercambioFalso conAdmin = IntercambioFalso.get(ListaEsperaHttp.RUTA_LISTA_ESPERA + "?idAdministrativo=" + ADMIN);
        ListaEsperaHttp.atender(conAdmin, controlador);

        IntercambioFalso conFiltros = IntercambioFalso.get(ListaEsperaHttp.RUTA_LISTA_ESPERA + "?idAdministrativo=" + ADMIN
                + "&idPaciente=PAC-1&codigoTipoPrueba=RX-TORAX&prioridad=PREFERENTE");
        ListaEsperaHttp.atender(conFiltros, controlador);

        IntercambioFalso sinPermisos = IntercambioFalso.get(ListaEsperaHttp.RUTA_LISTA_ESPERA + "?idAdministrativo=MED-1");
        ListaEsperaHttp.atender(sinPermisos, controlador);

        assertAll(
                () -> assertEquals(200, sinAdmin.getResponseCode()),
                () -> assertTrue(sinAdmin.html().contains("Consultar lista de espera")),
                () -> assertEquals(200, conAdmin.getResponseCode()),
                () -> assertTrue(conAdmin.html().contains(FabricaGestionListaEspera.ENTRADA_EJEMPLO_1)),
                () -> assertTrue(conAdmin.html().contains(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2)),
                () -> assertEquals(200, conFiltros.getResponseCode()),
                () -> assertTrue(conFiltros.html().contains(FabricaGestionListaEspera.ENTRADA_EJEMPLO_1)),
                () -> assertFalse(conFiltros.html().contains(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2)),
                () -> assertEquals(200, sinPermisos.getResponseCode()),
                () -> assertTrue(sinPermisos.html().contains("Sin permisos")));
    }

    @Test
    @DisplayName("GET y POST /lista-espera/alta incluye solicitud válida y rechaza inválidas conservando campos")
    void getYPostAlta() throws IOException {
        IntercambioFalso getAlta = IntercambioFalso.get(ListaEsperaHttp.RUTA_ALTA + "?idAdministrativo=" + ADMIN);
        ListaEsperaHttp.atender(getAlta, controlador);

        String cuerpoValido = "idAdministrativo=" + ADMIN + "&idPaciente=PAC-3&idSolicitud="
                + FabricaGestionListaEspera.SOLICITUD_ELEGIBLE_LIBRE + "&prioridad=URGENTE&observaciones=Prueba";
        IntercambioFalso postValido = IntercambioFalso.post(ListaEsperaHttp.RUTA_ALTA, cuerpoValido);
        ListaEsperaHttp.atender(postValido, controlador);

        String cuerpoDuplicado = "idAdministrativo=" + ADMIN + "&idPaciente=PAC-1&idSolicitud=SOL-EJ-1"
                + "&prioridad=ORDINARIA&observaciones=Repetida";
        IntercambioFalso postError = IntercambioFalso.post(ListaEsperaHttp.RUTA_ALTA, cuerpoDuplicado);
        ListaEsperaHttp.atender(postError, controlador);

        assertAll(
                () -> assertEquals(200, getAlta.getResponseCode()),
                () -> assertTrue(getAlta.html().contains("Incluir en lista de espera")),
                () -> assertEquals(200, postValido.getResponseCode()),
                () -> assertTrue(postValido.html().contains("Entrada añadida correctamente")),
                () -> assertTrue(postValido.html().contains(FabricaGestionListaEspera.SOLICITUD_ELEGIBLE_LIBRE)),
                () -> assertEquals(200, postError.getResponseCode()),
                () -> assertTrue(postError.html().contains("No se puede realizar la operación")),
                () -> assertTrue(postError.html().contains("value=\"Repetida\"")));
    }

    @Test
    @DisplayName("POST /lista-espera/retirar retira entrada activa y muestra error si ya estaba retirada")
    void postRetirar() throws IOException {
        String cuerpo = "idAdministrativo=" + ADMIN + "&idEntrada=" + FabricaGestionListaEspera.ENTRADA_EJEMPLO_1;
        IntercambioFalso ok = IntercambioFalso.post(ListaEsperaHttp.RUTA_RETIRAR, cuerpo);
        ListaEsperaHttp.atender(ok, controlador);

        IntercambioFalso repetida = IntercambioFalso.post(ListaEsperaHttp.RUTA_RETIRAR, cuerpo);
        ListaEsperaHttp.atender(repetida, controlador);

        IntercambioFalso getRetirar = IntercambioFalso.get(ListaEsperaHttp.RUTA_RETIRAR + "?idAdministrativo=" + ADMIN);
        ListaEsperaHttp.atender(getRetirar, controlador);

        assertAll(
                () -> assertEquals(200, ok.getResponseCode()),
                () -> assertTrue(ok.html().contains("Entrada retirada correctamente")),
                () -> assertEquals(200, repetida.getResponseCode()),
                () -> assertTrue(repetida.html().contains("No se puede realizar la operación")),
                () -> assertEquals(200, getRetirar.getResponseCode()),
                () -> assertTrue(getRetirar.html().contains(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2)));
    }

    @Test
    @DisplayName("CU29: POST /lista-espera/prioridad actualiza prioridad, reordena y muestra conflicto si no cambia")
    void postModificarPrioridad() throws IOException {
        String cuerpoValido = "idAdministrativo=" + ADMIN + "&idEntrada=" + FabricaGestionListaEspera.ENTRADA_EJEMPLO_2
                + "&prioridad=ORDINARIA&motivo=Reevaluación";
        IntercambioFalso ok = IntercambioFalso.post(ListaEsperaHttp.RUTA_PRIORIDAD, cuerpoValido);
        ListaEsperaHttp.atender(ok, controlador);

        IntercambioFalso repetida = IntercambioFalso.post(ListaEsperaHttp.RUTA_PRIORIDAD, cuerpoValido);
        ListaEsperaHttp.atender(repetida, controlador);

        assertAll(
                () -> assertEquals(200, ok.getResponseCode()),
                () -> assertTrue(ok.html().contains("Prioridad modificada correctamente a ORDINARIA")),
                () -> assertTrue(ok.html().indexOf(FabricaGestionListaEspera.ENTRADA_EJEMPLO_1)
                        < ok.html().indexOf(FabricaGestionListaEspera.ENTRADA_EJEMPLO_2)),
                () -> assertEquals(200, repetida.getResponseCode()),
                () -> assertTrue(repetida.html().contains("No se puede realizar la operación")));
    }
}
