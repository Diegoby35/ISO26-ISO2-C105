package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.medico.seguimiento.RespuestaSeguimiento.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.seguimiento.DatosPrescripcion;
import es.uclm.esi.iso2.servidor.medico.seguimiento.IPrescripcionSeguimientoService;
import es.uclm.esi.iso2.servidor.medico.seguimiento.ResultadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.UnidadPeriodicidad;

/**
 * Tests del controlador del CU12 en el cliente web, con un doble del servicio escrito a mano que guarda la
 * última llamada y devuelve o lanza lo que se le indique.
 */
@DisplayName("CU12 cliente - Controlador de prescripciones de seguimiento")
class SeguimientoControladorTest {

    private static final TipoPrueba RX = new TipoPrueba("RX-TORAX", "Radiografía de tórax", Modalidad.RADIOGRAFIA,
            RequisitosPrueba.ninguno());
    private static final ResultadoPrescripcion RESULTADO = new ResultadoPrescripcion("PSG-1", "PAC-1", "MED-1",
            "RX-TORAX", "Radiografía de tórax", MotivoSeguimiento.CRIBADO, "",
            new Periodicidad(6, UnidadPeriodicidad.MESES, null), LocalDate.of(2026, 12, 1),
            LocalDateTime.of(2026, 11, 27, 10, 0), EstadoPrescripcion.ACTIVA, List.of(LocalDate.of(2026, 12, 1)));

    /** Doble del servicio: recuerda la última llamada y responde lo que se le indique. */
    private static final class ServicioFalso implements IPrescripcionSeguimientoService {
        String ultimoMedico;
        String ultimoPaciente;
        DatosPrescripcion ultimosDatos;
        Supplier<ResultadoPrescripcion> alPrescribir = () -> RESULTADO;
        Supplier<List<ResultadoPrescripcion>> alConsultar = () -> List.of(RESULTADO);

        @Override
        public ResultadoPrescripcion prescribir(String idMedico, DatosPrescripcion datos) {
            ultimoMedico = idMedico;
            ultimosDatos = datos;
            return alPrescribir.get();
        }

        @Override
        public List<ResultadoPrescripcion> consultarPorPaciente(String idMedico, String idPaciente) {
            ultimoMedico = idMedico;
            ultimoPaciente = idPaciente;
            return alConsultar.get();
        }

        @Override
        public List<TipoPrueba> consultarCatalogo() {
            return List.of(RX);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final SeguimientoControlador controlador = new SeguimientoControlador(servicio);

    private static FormularioPrescripcion formularioValido() {
        return new FormularioPrescripcion("PAC-1", "RX-TORAX", "control_nodulos", "Nódulo", " 6 ", "MESES", "4",
                "2026-12-01");
    }

    private static Supplier<ResultadoPrescripcion> lanza(RuntimeException e) {
        return () -> {
            throw e;
        };
    }

    @Nested
    @DisplayName("Prescribir")
    class Prescribir {

        @Test
        @DisplayName("Convierte el formulario en los datos del contrato y devuelve la prescripción")
        void convierteYDevuelve() {
            // Ejecutar
            RespuestaSeguimiento respuesta = controlador.prescribir("MED-1", formularioValido());
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertSame(RESULTADO, respuesta.resultado()),
                    () -> assertEquals("MED-1", servicio.ultimoMedico),
                    () -> assertEquals(new DatosPrescripcion("PAC-1", "RX-TORAX", MotivoSeguimiento.CONTROL_NODULOS,
                            "Nódulo", 6, UnidadPeriodicidad.MESES, 4, LocalDate.of(2026, 12, 1)), servicio.ultimosDatos));
        }

        @Test
        @DisplayName("ERR: textos no válidos llegan al servidor como null, sin validarlos en el cliente")
        void textosNoValidos() {
            // Preparar
            FormularioPrescripcion formulario = new FormularioPrescripcion("PAC-1", "RX-TORAX", "NO-EXISTE", "",
                    "seis", "DIAS", "", "01/12/2026");
            // Ejecutar
            controlador.prescribir("MED-1", formulario);
            // Comprobar
            DatosPrescripcion datos = servicio.ultimosDatos;
            assertAll(
                    () -> assertNull(datos.motivo()),
                    () -> assertNull(datos.intervalo()),
                    () -> assertNull(datos.unidad()),
                    () -> assertNull(datos.numeroRevisiones()),
                    () -> assertNull(datos.fechaInicio()));
        }

        @Test
        @DisplayName("ERR: sin formulario es un error de datos y no llama al servidor")
        void sinFormulario() {
            // Ejecutar
            RespuestaSeguimiento respuesta = controlador.prescribir("MED-1", null);
            // Comprobar
            assertAll(
                    () -> assertEquals(TipoError.VALIDACION, respuesta.tipoError()),
                    () -> assertNull(servicio.ultimosDatos));
        }

        @Test
        @DisplayName("SecurityException se traduce a PERMISOS")
        void permisos() {
            // Preparar
            servicio.alPrescribir = lanza(new SecurityException("Sin permiso"));
            // Ejecutar
            RespuestaSeguimiento respuesta = controlador.prescribir("ADMVO-1", formularioValido());
            // Comprobar
            assertAll(
                    () -> assertFalse(respuesta.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, respuesta.tipoError()),
                    () -> assertEquals("Sin permiso", respuesta.mensaje()));
        }

        @Test
        @DisplayName("IllegalArgumentException se traduce a VALIDACION")
        void validacion() {
            // Preparar
            servicio.alPrescribir = lanza(new IllegalArgumentException("Dato mal"));
            // Ejecutar y comprobar
            assertEquals(TipoError.VALIDACION, controlador.prescribir("MED-1", formularioValido()).tipoError());
        }

        @Test
        @DisplayName("IllegalStateException se traduce a CONFLICTO")
        void conflicto() {
            // Preparar
            servicio.alPrescribir = lanza(new IllegalStateException("Estado"));
            // Ejecutar y comprobar
            assertEquals(TipoError.CONFLICTO, controlador.prescribir("MED-1", formularioValido()).tipoError());
        }
    }

    @Nested
    @DisplayName("Consultar las prescripciones de un paciente")
    class Consultar {

        @Test
        @DisplayName("Pasa médico y paciente y devuelve el listado")
        void listado() {
            // Ejecutar
            RespuestaSeguimiento respuesta = controlador.consultar("MED-1", "PAC-1");
            // Comprobar
            assertAll(
                    () -> assertTrue(respuesta.esCorrecta()),
                    () -> assertEquals(List.of(RESULTADO), respuesta.prescripciones()),
                    () -> assertEquals("PAC-1", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("Un rechazo por permisos se traduce a PERMISOS")
        void permisos() {
            // Preparar
            servicio.alConsultar = () -> {
                throw new SecurityException("No es suyo");
            };
            // Ejecutar y comprobar
            assertEquals(TipoError.PERMISOS, controlador.consultar("MED-1", "PAC-2").tipoError());
        }

        @Test
        @DisplayName("El catálogo es el del servicio")
        void catalogo() {
            // Ejecutar y comprobar
            assertEquals(List.of(RX), controlador.tiposDisponibles());
        }
    }

    @Nested
    @DisplayName("Conversiones de texto")
    class Conversiones {

        @ParameterizedTest(name = "ERR: entero \"{0}\" es null")
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "abc", "1.5", "99999999999"})
        void enteroNoValido(String texto) {
            // Ejecutar y comprobar
            assertNull(SeguimientoControlador.aEntero(texto));
        }

        @ParameterizedTest(name = "ERR: fecha \"{0}\" es null")
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "2026-13-01", "01/12/2026"})
        void fechaNoValida(String texto) {
            // Ejecutar y comprobar
            assertNull(SeguimientoControlador.aFecha(texto));
        }

        @ParameterizedTest(name = "ERR: unidad \"{0}\" es null")
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "DIAS"})
        void unidadNoValida(String texto) {
            // Ejecutar y comprobar
            assertNull(SeguimientoControlador.aEnum(UnidadPeriodicidad.class, texto));
        }

        @Test
        @DisplayName("CE válidas: entero con espacios, fecha ISO y enum en minúsculas")
        void validas() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(12, SeguimientoControlador.aEntero(" 12 ")),
                    () -> assertEquals(LocalDate.of(2026, 2, 28), SeguimientoControlador.aFecha("2026-02-28")),
                    () -> assertEquals(UnidadPeriodicidad.SEMANAS,
                            SeguimientoControlador.aEnum(UnidadPeriodicidad.class, "semanas")));
        }
    }
}
