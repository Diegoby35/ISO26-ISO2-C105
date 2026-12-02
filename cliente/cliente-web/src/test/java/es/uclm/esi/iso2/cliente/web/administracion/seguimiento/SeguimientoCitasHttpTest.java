package es.uclm.esi.iso2.cliente.web.administracion.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.FabricaGeneracionCitasSeguimiento;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.medico.seguimiento.FabricaPrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;

@DisplayName("CU13 cliente - Atención de peticiones HTTP de citas de seguimiento")
class SeguimientoCitasHttpTest {

    private static final String ADMIN = FabricaGeneracionCitasSeguimiento.ADMINISTRATIVO_EJEMPLO;
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);

    private SeguimientoCitasControlador controlador;

    @BeforeEach
    void setUp() {
        controlador = new SeguimientoCitasControlador(FabricaGeneracionCitasSeguimiento.crearConDatosDeEjemplo(
                new PrescripcionSeguimientoRepositoryEnMemoria(), new NecesidadCitaRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), FabricaPrescripcionSeguimiento.registroDeEjemplo(),
                RELOJ));
    }

    @Test
    @DisplayName("GET sin usuario muestra el acceso y con usuario el listado vacío al principio")
    void getAccesoYListado() throws IOException {
        IntercambioFalso sinAdmin = IntercambioFalso.get(SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS);
        SeguimientoCitasHttp.atender(sinAdmin, controlador);
        IntercambioFalso conAdmin = IntercambioFalso.get(
                SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS + "?idAdministrativo=" + ADMIN);
        SeguimientoCitasHttp.atender(conAdmin, controlador);

        assertAll(
                () -> assertEquals(200, sinAdmin.getResponseCode()),
                () -> assertTrue(sinAdmin.html().contains("Consultar citas de seguimiento")),
                () -> assertEquals(200, conAdmin.getResponseCode()),
                () -> assertTrue(conAdmin.html().contains("No hay citas de seguimiento pendientes")));
    }

    @Test
    @DisplayName("POST /generar crea las necesidades vencidas y el listado las muestra; repetirlo no duplica")
    void postGenerar() throws IOException {
        String ruta = SeguimientoCitasHttp.RUTA_GENERAR;
        IntercambioFalso primera = IntercambioFalso.post(ruta, "idAdministrativo=" + ADMIN);
        SeguimientoCitasHttp.atender(primera, controlador);
        IntercambioFalso segunda = IntercambioFalso.post(ruta, "idAdministrativo=" + ADMIN);
        SeguimientoCitasHttp.atender(segunda, controlador);

        assertAll(
                () -> assertEquals(200, primera.getResponseCode()),
                () -> assertTrue(primera.html().contains(FabricaGeneracionCitasSeguimiento.PRESCRIPCION_VENCIDA + "-R1")),
                () -> assertTrue(primera.html().contains("3 necesidades nuevas")),
                () -> assertTrue(segunda.html().contains("0 necesidades nuevas")),
                () -> assertFalse(primera.html().contains(FabricaGeneracionCitasSeguimiento.PRESCRIPCION_FINALIZADA)));
    }

    @Test
    @DisplayName("ERR: quien no es administrativo ve Sin permisos, también al generar")
    void sinPermisos() throws IOException {
        IntercambioFalso get = IntercambioFalso.get(SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS + "?idAdministrativo=MED-1");
        SeguimientoCitasHttp.atender(get, controlador);
        IntercambioFalso post = IntercambioFalso.post(SeguimientoCitasHttp.RUTA_GENERAR, "idAdministrativo=MED-1");
        SeguimientoCitasHttp.atender(post, controlador);

        assertAll(
                () -> assertEquals(200, get.getResponseCode()),
                () -> assertTrue(get.html().contains("Sin permisos")),
                () -> assertTrue(post.html().contains("Sin permisos")));
    }

    @Test
    @DisplayName("GET a /generar no ejecuta nada: solo consulta")
    void getGenerarNoGenera() throws IOException {
        IntercambioFalso get = IntercambioFalso.get(SeguimientoCitasHttp.RUTA_GENERAR + "?idAdministrativo=" + ADMIN);
        SeguimientoCitasHttp.atender(get, controlador);

        assertTrue(get.html().contains("No hay citas de seguimiento pendientes"));
    }
}
