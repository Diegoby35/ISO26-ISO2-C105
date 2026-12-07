package es.uclm.esi.iso2.servidor.paciente;

import java.util.Objects;

/**
 * Control de acceso simulado del paciente: un usuario es paciente si tiene ficha en el registro de pacientes
 * (CU23). Sustituye al SSO del SESCAM mientras no exista (D-05, D-13, D-39).
 *
 * <p>Un paciente dado de baja (CU24) sigue teniendo ficha y, por tanto, puede consultar su historial: la baja
 * no le quita el derecho de acceso a sus propios datos clínicos.</p>
 */
public class ControlAccesoPacienteRegistrado implements IControlAccesoPaciente {

    private final IRegistroPacientes pacientes;

    public ControlAccesoPacienteRegistrado(IRegistroPacientes pacientes) {
        this.pacientes = Objects.requireNonNull(pacientes, "El registro de pacientes es obligatorio");
    }

    @Override
    public boolean esPaciente(String idUsuario) {
        return idUsuario != null && !idUsuario.isBlank() && pacientes.existePaciente(idUsuario);
    }
}
