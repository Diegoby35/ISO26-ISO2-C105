package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.RespuestaPacientes.TipoError;
import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesService;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoListadoPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.ResultadoPaciente;

/**
 * Controlador del CU23 en el cliente web. Convierte el texto del formulario al DTO del contrato, llama al
 * servidor y traduce el resultado o el error a una {@link RespuestaPacientes} para la vista. No valida nada:
 * si la fecha no se entiende, la envía como null y la rechaza el servidor (D-13).
 */
public class PacientesControlador {

    private final IGestionPacientesService servicio;

    public PacientesControlador(IGestionPacientesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Pacientes que cumplen el filtro. */
    public RespuestaPacientes<ResultadoListadoPacientes> listar(String idAdministrativo, String filtro) {
        return llamar(() -> servicio.consultarPacientes(idAdministrativo, filtro));
    }

    /** Ficha de un paciente. */
    public RespuestaPacientes<ResultadoPaciente> consultar(String idAdministrativo, String idPaciente) {
        return llamar(() -> servicio.consultarPaciente(idAdministrativo, idPaciente));
    }

    /** Da de alta a un paciente. */
    public RespuestaPacientes<ResultadoPaciente> darDeAlta(String idAdministrativo, FormularioPaciente formulario) {
        return llamar(() -> servicio.darDeAlta(idAdministrativo, aDatos(formulario)));
    }

    /** Modifica la ficha de un paciente. */
    public RespuestaPacientes<ResultadoPaciente> modificar(String idAdministrativo, String idPaciente,
                                                           FormularioPaciente formulario) {
        return llamar(() -> servicio.modificar(idAdministrativo, idPaciente, aDatos(formulario)));
    }

    /** Llama al servidor y traduce siempre igual las tres excepciones estándar, para que ninguna rompa la página. */
    private static <T> RespuestaPacientes<T> llamar(Supplier<T> operacion) {
        try {
            return RespuestaPacientes.correcta(operacion.get());
        } catch (SecurityException e) {
            return RespuestaPacientes.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaPacientes.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaPacientes.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static DatosPaciente aDatos(FormularioPaciente formulario) {
        return new DatosPaciente(formulario.documento(), formulario.nombre(), formulario.apellidos(),
                aFecha(formulario.fechaNacimiento()), formulario.telefono(), formulario.correo());
    }

    /** Fecha en formato AAAA-MM-DD (el de un input type="date"); null si no se reconoce. */
    private static LocalDate aFecha(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
