package es.uclm.esi.iso2.servidor.cu33;

import java.util.List;

public interface IGestionRolesService {
    List<Usuario> buscarUsuarios(String idSolicitante, String filtroNombre);
    void asignarOModificarRol(String idSolicitante, String idUsuarioObjetivo, Rol nuevoRol);
    void asignarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso);
    void revocarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso);
}
