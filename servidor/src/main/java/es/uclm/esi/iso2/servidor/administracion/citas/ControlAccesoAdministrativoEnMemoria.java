package es.uclm.esi.iso2.servidor.administracion.citas;

import java.util.Set;

/**
 * Control de acceso simulado del CU25: un usuario es administrativo si está en la lista indicada.
 * Sustituye al SSO del SESCAM mientras no exista (D-05, D-13).
 */
public class ControlAccesoAdministrativoEnMemoria implements IControlAccesoAdministrativo {

    private final Set<String> administrativos;

    public ControlAccesoAdministrativoEnMemoria(Set<String> administrativos) {
        this.administrativos = Set.copyOf(administrativos);
    }

    @Override
    public boolean esAdministrativo(String idUsuario) {
        return idUsuario != null && administrativos.contains(idUsuario);
    }
}
