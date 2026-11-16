package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.util.Set;

/** Control de acceso simulado, en lugar del SSO (D-04/D-05): una lista fija de médicos autorizados. */
public class ControlAccesoMedicoEnMemoria implements IControlAccesoMedico {

    private final Set<String> medicosAutorizados;

    public ControlAccesoMedicoEnMemoria(Set<String> medicosAutorizados) {
        this.medicosAutorizados = Set.copyOf(medicosAutorizados);
    }

    @Override
    public boolean esMedicoAutorizado(String idUsuario) {
        return idUsuario != null && medicosAutorizados.contains(idUsuario);
    }
}
