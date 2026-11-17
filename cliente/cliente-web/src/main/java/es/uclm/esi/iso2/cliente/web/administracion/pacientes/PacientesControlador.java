package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.pacientes.RespuestaPaciente.TipoError;
import es.uclm.esi.iso2.servidor.administracion.pacientes.DatosFichaPaciente;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesAdminService;

/** Controlador del CU23. Delega validaciones y permisos al contrato del servidor. */
public class PacientesControlador {

    private final IGestionPacientesAdminService servicio;

    public PacientesControlador(IGestionPacientesAdminService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaPaciente consultar(String idUsuarioAdmin) {
        return llamar(() -> RespuestaPaciente.lista(servicio.consultarPacientes(idUsuarioAdmin)));
    }

    public RespuestaPaciente editar(String idUsuarioAdmin, String idPaciente) {
        return llamar(() -> servicio.consultarPaciente(idUsuarioAdmin, idPaciente)
                .map(paciente -> RespuestaPaciente.correcta(paciente, null))
                .orElseThrow(() -> new IllegalArgumentException("No existe la ficha del paciente")));
    }

    public RespuestaPaciente darAlta(String idUsuarioAdmin, FormularioPaciente formulario) {
        return llamar(() -> RespuestaPaciente.correcta(
                servicio.darAlta(idUsuarioAdmin, aDatos(formulario)), "Paciente dado de alta correctamente."));
    }

    public RespuestaPaciente modificar(
            String idUsuarioAdmin,
            String idPaciente,
            FormularioPaciente formulario) {
        return llamar(() -> RespuestaPaciente.correcta(
                servicio.modificar(idUsuarioAdmin, idPaciente, aDatos(formulario)),
                "Ficha de paciente modificada correctamente."));
    }

    private static RespuestaPaciente llamar(Supplier<RespuestaPaciente> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaPaciente.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaPaciente.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaPaciente.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    private static DatosFichaPaciente aDatos(FormularioPaciente formulario) {
        if (formulario == null) {
            return null;
        }
        return new DatosFichaPaciente(
                formulario.documentoIdentidad(),
                formulario.nombre(),
                formulario.apellidos(),
                aFecha(formulario.fechaNacimiento()),
                formulario.telefono(),
                formulario.correo());
    }

    private static LocalDate aFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
