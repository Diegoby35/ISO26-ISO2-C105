package es.uclm.esi.iso2.servidor.administrador.auditoria;

import java.util.Set;

/** Control de acceso simulado, en lugar del SSO (D-04/D-05): una lista fija de administradores. */
public class ControlAccesoAdministradorEnMemoria implements IControlAccesoAdministrador {

    private final Set<String> administradores;

    public ControlAccesoAdministradorEnMemoria(Set<String> administradores) {
        this.administradores = Set.copyOf(administradores);
    }

    @Override
    public boolean esAdministrador(String idUsuario) {
        return idUsuario != null && administradores.contains(idUsuario);
    }
}
