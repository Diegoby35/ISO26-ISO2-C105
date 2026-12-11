package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.administrador.integraciones.DatosConexion;
import es.uclm.esi.iso2.servidor.administrador.integraciones.FabricaIntegraciones;
import es.uclm.esi.iso2.servidor.administrador.integraciones.IIntegracionesService;
import es.uclm.esi.iso2.servidor.administrador.integraciones.ResultadoIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

@DisplayName("CU36 cliente - Controlador de las integraciones")
class IntegracionesControladorTest {

    private static final String ADMIN = FabricaIntegraciones.ADMINISTRADOR_EJEMPLO;

    /** Servicio doble que guarda los datos que le llegan, para ver cómo los convierte el controlador. */
    private static final class ServicioEspia implements IIntegracionesService {
        DatosConexion recibidos;

        @Override
        public ResultadoIntegraciones consultarIntegraciones(String idAdministrador) {
            return new ResultadoIntegraciones(List.of(), List.of(), null);
        }

        @Override
        public ResultadoIntegraciones guardarConexion(String idAdministrador, DatosConexion datos) {
            recibidos = datos;
            return consultarIntegraciones(idAdministrador);
        }

        @Override
        public ResultadoIntegraciones comprobarConexiones(String idAdministrador) {
            return consultarIntegraciones(idAdministrador);
        }
    }

    @Test
    @DisplayName("Convierte el formulario a los datos del contrato")
    void convierteElFormulario() {
        // Preparar
        ServicioEspia espia = new ServicioEspia();
        // Ejecutar
        new IntegracionesControlador(espia).guardarConexion(ADMIN,
                new FormularioConexion(" HCE ", "https://hce.hospital.es", "FHIR", "si", " 15 "));
        // Comprobar
        assertAll(
                () -> assertEquals(SistemaHospitalario.HCE, espia.recibidos.sistema()),
                () -> assertEquals("https://hce.hospital.es", espia.recibidos.direccion()),
                () -> assertEquals(EstandarIntercambio.FHIR, espia.recibidos.estandar()),
                () -> assertTrue(espia.recibidos.activa()),
                () -> assertEquals(15, espia.recibidos.tiempoEsperaSegundos()));
    }

    @ParameterizedTest(name = "sistema \"{0}\", estándar \"{1}\", activa \"{2}\", tiempo \"{3}\"")
    @CsvSource(value = {"NULL, NULL, NULL, NULL", "'', '', '', ''", "OTRO, XML, '  ', diez", "hce, fhir, '', 1.5"},
            nullValues = "NULL")
    @DisplayName("Lo que no entiende lo envía como null, false o 0, para que lo rechace el servidor")
    void noEntiende(String sistema, String estandar, String activa, String tiempo) {
        // Preparar
        ServicioEspia espia = new ServicioEspia();
        // Ejecutar
        new IntegracionesControlador(espia).guardarConexion(ADMIN,
                new FormularioConexion(sistema, "x", estandar, activa, tiempo));
        // Comprobar
        assertAll(
                () -> assertNull(espia.recibidos.sistema()),
                () -> assertNull(espia.recibidos.estandar()),
                () -> assertFalse(espia.recibidos.activa()),
                () -> assertEquals(0, espia.recibidos.tiempoEsperaSegundos()));
    }

    @Test
    @DisplayName("Traduce los errores del servidor a respuestas de permisos o de validación")
    void traduceErrores() {
        // Preparar
        IntegracionesControlador controlador = new IntegracionesControlador(FabricaIntegraciones.crearConDatosDeEjemplo());
        // Ejecutar
        RespuestaIntegraciones sinPermisos = controlador.comprobar("MED-1");
        RespuestaIntegraciones noValida = controlador.guardarConexion(ADMIN, FormularioConexion.nuevo("HCE"));
        RespuestaIntegraciones correcta = controlador.consultar(ADMIN);
        // Comprobar
        assertAll(
                () -> assertEquals(RespuestaIntegraciones.TipoError.PERMISOS, sinPermisos.tipoError()),
                () -> assertFalse(sinPermisos.esCorrecta()),
                () -> assertEquals(RespuestaIntegraciones.TipoError.VALIDACION, noValida.tipoError()),
                () -> assertEquals("El campo 'dirección' es obligatorio.", noValida.mensaje()),
                () -> assertTrue(correcta.esCorrecta()),
                () -> assertNull(correcta.tipoError()));
    }

    @Test
    @DisplayName("ERR: el controlador exige el servicio")
    void servicioObligatorio() {
        assertThrows(NullPointerException.class, () -> new IntegracionesControlador(null));
    }
}
