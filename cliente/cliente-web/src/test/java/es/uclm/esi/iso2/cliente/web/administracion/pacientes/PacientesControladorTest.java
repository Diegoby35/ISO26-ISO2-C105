package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.RespuestaPaciente.TipoError;
import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosFichaPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesAdminService;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

@DisplayName("CU23 cliente - Controlador de pacientes")
class PacientesControladorTest {

    private static final FichaPaciente FICHA = new FichaPaciente(
            "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", "");

    private static final class ServicioFalso implements IGestionPacientesAdminService {
        String ultimoAdmin;
        String ultimoPaciente;
        DatosFichaPaciente ultimosDatos;
        RuntimeException errorALanzar;

        private void registrar(String admin, String idPaciente, DatosFichaPaciente datos) {
            ultimoAdmin = admin;
            ultimoPaciente = idPaciente;
            ultimosDatos = datos;
            if (errorALanzar != null) {
                throw errorALanzar;
            }
        }

        @Override
        public List<FichaPaciente> consultarPacientes(String idUsuarioAdmin) {
            registrar(idUsuarioAdmin, null, null);
            return List.of(FICHA);
        }

        @Override
        public Optional<FichaPaciente> consultarPaciente(String idUsuarioAdmin, String idPaciente) {
            registrar(idUsuarioAdmin, idPaciente, null);
            return Optional.of(FICHA);
        }

        @Override
        public FichaPaciente darAlta(String idUsuarioAdmin, DatosFichaPaciente datos) {
            registrar(idUsuarioAdmin, null, datos);
            return FICHA;
        }

        @Override
        public FichaPaciente modificar(String idUsuarioAdmin, String idPaciente, DatosFichaPaciente datos) {
            registrar(idUsuarioAdmin, idPaciente, datos);
            return FICHA;
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final PacientesControlador controlador = new PacientesControlador(servicio);

    @Nested
    @DisplayName("Operaciones del caso de uso")
    class Operaciones {

        @Test
        @DisplayName("Consultar lista y ficha conserva los identificadores")
        void consultarPacientes() {
            // Ejecutar
            RespuestaPaciente lista = controlador.consultar("ADM-1");
            RespuestaPaciente ficha = controlador.editar("ADM-1", "PAC-1");

            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FICHA), lista.pacientes()),
                    () -> assertSame(FICHA, ficha.paciente()),
                    () -> assertEquals("ADM-1", servicio.ultimoAdmin),
                    () -> assertEquals("PAC-1", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("Alta y modificación convierten la fecha y pasan los datos al contrato")
        void altaYModificacion() {
            // Preparar
            FormularioPaciente formulario =
                    new FormularioPaciente("00000000T", "Ana", "Ejemplo", "1980-01-01", "", "");

            // Ejecutar
            RespuestaPaciente alta = controlador.darAlta("ADM-1", formulario);
            RespuestaPaciente modificacion = controlador.modificar("ADM-1", "PAC-1", formulario);

            // Comprobar
            assertAll(
                    () -> assertTrue(alta.esCorrecta()),
                    () -> assertTrue(modificacion.esCorrecta()),
                    () -> assertEquals(LocalDate.of(1980, 1, 1), servicio.ultimosDatos.fechaNacimiento()),
                    () -> assertEquals("PAC-1", servicio.ultimoPaciente));
        }

        @Test
        @DisplayName("Una fecha vacía o inválida se envía como null para validarla en el servidor")
        void fechaInvalidaSeDelega() {
            // Ejecutar
            controlador.darAlta("ADM-1",
                    new FormularioPaciente("00000000T", "Ana", "Ejemplo", "mañana", "", ""));

            // Comprobar
            assertNull(servicio.ultimosDatos.fechaNacimiento());
        }
    }

    @Nested
    @DisplayName("Errores devueltos por el servidor")
    class Errores {

        @Test
        @DisplayName("Traduce permisos, validación y conflicto a sus tipos de respuesta")
        void traduceErrores() {
            // Ejecutar
            servicio.errorALanzar = new SecurityException("Sin acceso");
            RespuestaPaciente permisos = controlador.consultar("MED-1");
            servicio.errorALanzar = new IllegalArgumentException("Documento inválido");
            RespuestaPaciente validacion = controlador.darAlta("ADM-1", null);
            servicio.errorALanzar = new IllegalStateException("Documento duplicado");
            RespuestaPaciente conflicto = controlador.modificar("ADM-1", "PAC-1", null);

            // Comprobar
            assertAll(
                    () -> assertFalse(permisos.esCorrecta()),
                    () -> assertEquals(TipoError.PERMISOS, permisos.tipoError()),
                    () -> assertEquals(TipoError.VALIDACION, validacion.tipoError()),
                    () -> assertEquals(TipoError.CONFLICTO, conflicto.tipoError()),
                    () -> assertEquals("Documento duplicado", conflicto.mensaje()));
        }

        @Test
        @DisplayName("Argumentos obligatorios no aceptan un servicio ni una respuesta nulos")
        void argumentosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new PacientesControlador(null)),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaPaciente.correcta(null, "ok")),
                    () -> assertThrows(NullPointerException.class, () -> RespuestaPaciente.error(null, "error")));
        }
    }
}
