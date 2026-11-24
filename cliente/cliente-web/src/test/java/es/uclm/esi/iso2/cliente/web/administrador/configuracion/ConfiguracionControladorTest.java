package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administrador.configuracion.RespuestaConfiguracion.TipoError;
import es.uclm.esi.iso2.servidor.administrador.configuracion.DatosHorarioCitacion;
import es.uclm.esi.iso2.servidor.administrador.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.servidor.administrador.configuracion.IConfiguracionSistemaService;
import es.uclm.esi.iso2.servidor.administrador.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/**
 * Tests del controlador del CU32 en el cliente web (sub-issue #140). Solo JUnit Jupiter: el servicio del
 * servidor se sustituye por un doble escrito a mano que registra lo que recibe.
 */
@DisplayName("CU32 cliente - Controlador de la configuración del sistema")
class ConfiguracionControladorTest {

    private static final ResultadoConfiguracion RESULTADO =
            new ResultadoConfiguracion(List.of(), HorarioCitacion.deEjemplo(), null);

    /** Doble del servicio: guarda la última llamada y devuelve o lanza lo que se le indique. */
    private static final class ServicioFalso implements IConfiguracionSistemaService {
        String ultimaOperacion;
        String ultimoAdministrador;
        DatosTipoPrueba ultimoTipo;
        DatosHorarioCitacion ultimoHorario;
        RuntimeException errorALanzar;

        private ResultadoConfiguracion responder(String operacion, String idAdministrador) {
            ultimaOperacion = operacion;
            ultimoAdministrador = idAdministrador;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
            return RESULTADO;
        }

        @Override
        public ResultadoConfiguracion consultarConfiguracion(String idAdministrador) {
            return responder("consultar", idAdministrador);
        }

        @Override
        public ResultadoConfiguracion guardarTipoPrueba(String idAdministrador, DatosTipoPrueba datos) {
            ultimoTipo = datos;
            return responder("tipo", idAdministrador);
        }

        @Override
        public ResultadoConfiguracion guardarHorarioCitacion(String idAdministrador, DatosHorarioCitacion datos) {
            ultimoHorario = datos;
            return responder("horario", idAdministrador);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final ConfiguracionControlador controlador = new ConfiguracionControlador(servicio);

    private static FormularioTipoPrueba tipo(String modalidad, String contraste, String consentimiento) {
        return new FormularioTipoPrueba("ECO-PELV", "Ecografía pélvica", modalidad, "Vejiga llena", contraste,
                consentimiento, "");
    }

    @Nested
    @DisplayName("CA1 - Pasa al servidor lo que escribe el administrador")
    class Conversiones {

        @Test
        @DisplayName("CE: consultar llama al servidor con el administrador y devuelve su resultado")
        void consultar() {
            // Ejecutar
            RespuestaConfiguracion respuesta = controlador.consultar("ADMIN-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(RESULTADO, respuesta.resultado()),
                    () -> assertEquals("consultar", servicio.ultimaOperacion),
                    () -> assertEquals("ADMIN-1", servicio.ultimoAdministrador));
        }

        @Test
        @DisplayName("CE: convierte la modalidad y las casillas marcadas del tipo de prueba")
        void tipoConCasillasMarcadas() {
            // Ejecutar
            controlador.guardarTipoPrueba("ADMIN-1", tipo("ECOGRAFIA", "si", "si"));
            // Comprobar
            assertEquals(new DatosTipoPrueba("ECO-PELV", "Ecografía pélvica", Modalidad.ECOGRAFIA, "Vejiga llena",
                    true, true, ""), servicio.ultimoTipo);
        }

        @Test
        @DisplayName("CE: una casilla sin marcar (vacía o que no llega) es false")
        void casillasSinMarcar() {
            // Ejecutar
            controlador.guardarTipoPrueba("ADMIN-1", tipo("TAC", "", null));
            // Comprobar
            assertAll(
                    () -> assertFalse(servicio.ultimoTipo.requiereContraste()),
                    () -> assertFalse(servicio.ultimoTipo.requiereConsentimiento()));
        }

        @Test
        @DisplayName("ERR: una modalidad vacía o desconocida se envía como null para que la rechace el servidor")
        void modalidadNoValida() {
            // Ejecutar y comprobar
            controlador.guardarTipoPrueba("ADMIN-1", tipo("", null, null));
            assertNull(servicio.ultimoTipo.modalidad());
            controlador.guardarTipoPrueba("ADMIN-1", tipo("RAYOS", null, null));
            assertNull(servicio.ultimoTipo.modalidad());
            controlador.guardarTipoPrueba("ADMIN-1", tipo(null, null, null));
            assertNull(servicio.ultimoTipo.modalidad());
        }

        @Test
        @DisplayName("CE: convierte los días marcados y las horas del horario")
        void horario() {
            // Preparar
            FormularioHorario formulario = FormularioHorario.desdeCampos(Map.of(
                    "dia_MONDAY", "si", "dia_SATURDAY", "si", "dia_SUNDAY", "", "apertura", "09:00", "cierre", "14:30"));
            // Ejecutar
            controlador.guardarHorario("ADMIN-1", formulario);
            // Comprobar
            assertEquals(new DatosHorarioCitacion(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.SATURDAY),
                    LocalTime.of(9, 0), LocalTime.of(14, 30)), servicio.ultimoHorario);
        }

        @Test
        @DisplayName("ERR: horas no válidas o vacías y días desconocidos se envían como null o se ignoran")
        void horarioNoValido() {
            // Ejecutar
            controlador.guardarHorario("ADMIN-1", new FormularioHorario(List.of("LUNES"), "9h", " "));
            // Comprobar
            assertAll(
                    () -> assertEquals(Set.of(), servicio.ultimoHorario.diasLaborables()),
                    () -> assertNull(servicio.ultimoHorario.apertura()),
                    () -> assertNull(servicio.ultimoHorario.cierre()));
        }

        @Test
        @DisplayName("ERR: sin horas se envían como null")
        void horarioSinHoras() {
            // Ejecutar
            controlador.guardarHorario("ADMIN-1", new FormularioHorario(List.of("FRIDAY"), null, "25:00"));
            // Comprobar
            assertAll(
                    () -> assertEquals(Set.of(DayOfWeek.FRIDAY), servicio.ultimoHorario.diasLaborables()),
                    () -> assertNull(servicio.ultimoHorario.apertura()),
                    () -> assertNull(servicio.ultimoHorario.cierre()));
        }
    }

    @Nested
    @DisplayName("CA2 y CA4 - Traduce cada excepción del servidor a un error comprensible")
    class Errores {

        @Test
        @DisplayName("SecurityException es un error de PERMISOS")
        void permisos() {
            // Preparar
            servicio.errorALanzar = new SecurityException("Solo un administrador");
            // Ejecutar
            RespuestaConfiguracion respuesta = controlador.consultar("MED-1");
            // Comprobar
            assertAll(
                    () -> assertFalse(respuesta.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, respuesta.tipoError()),
                    () -> assertEquals("Solo un administrador", respuesta.mensaje()));
        }

        @Test
        @DisplayName("IllegalArgumentException es un error de VALIDACION")
        void validacion() {
            // Preparar
            servicio.errorALanzar = new IllegalArgumentException("El código no es válido");
            // Ejecutar y comprobar
            assertEquals(TipoError.VALIDACION,
                    controlador.guardarTipoPrueba("ADMIN-1", FormularioTipoPrueba.vacio()).tipoError());
        }

        @Test
        @DisplayName("IllegalStateException es un error de CONFLICTO")
        void conflicto() {
            // Preparar
            servicio.errorALanzar = new IllegalStateException("Conflicto");
            // Ejecutar y comprobar
            assertEquals(TipoError.CONFLICTO, controlador.guardarHorario("ADMIN-1",
                    new FormularioHorario(List.of(), null, null)).tipoError());
        }
    }

    @Test
    @DisplayName("Los formularios se rellenan con un tipo y un horario del servidor")
    void formulariosDesdeElServidor() {
        // Preparar
        TipoPrueba tipo = new TipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC,
                new RequisitosPrueba("Ayuno", true, false, "Alergias"));
        // Ejecutar
        FormularioTipoPrueba formularioTipo = FormularioTipoPrueba.desdeTipo(tipo);
        FormularioHorario formularioHorario = FormularioHorario.desdeHorario(HorarioCitacion.deEjemplo());
        // Comprobar
        assertAll(
                () -> assertEquals(new FormularioTipoPrueba("TAC-ABD", "TAC abdominal", "TAC", "Ayuno", "si", null,
                        "Alergias"), formularioTipo),
                () -> assertEquals(List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"), formularioHorario.dias()),
                () -> assertEquals("08:00", formularioHorario.apertura()),
                () -> assertEquals("20:00", formularioHorario.cierre()));
    }
}
