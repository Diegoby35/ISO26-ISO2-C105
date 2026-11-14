package es.uclm.esi.iso2.servidor.cu33;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class GestionRolesServiceImpl implements IGestionRolesService {

    private final Map<String, Usuario> usuarios = new HashMap<>();

    public GestionRolesServiceImpl(List<Usuario> usuariosIniciales) {
        if (usuariosIniciales != null) {
            for (Usuario u : usuariosIniciales) {
                usuarios.put(u.getIdUsuario(), u);
            }
        }
    }

    private void verificarAdministrador(String idSolicitante) {
        Usuario solicitante = usuarios.get(idSolicitante);
        if (solicitante == null || !solicitante.isActivo() || solicitante.getRol() != Rol.ADMINISTRADOR) {
            throw new SecurityException("Acceso denegado: solo un administrador activo puede gestionar roles y permisos.");
        }
    }

    private long contarAdministradoresActivos() {
        return usuarios.values().stream()
                .filter(u -> u.isActivo() && u.getRol() == Rol.ADMINISTRADOR)
                .count();
    }

    @Override
    public List<Usuario> buscarUsuarios(String idSolicitante, String filtroNombre) {
        verificarAdministrador(idSolicitante);
        return usuarios.values().stream()
                .filter(u -> filtroNombre == null || filtroNombre.isBlank()
                        || u.getNombre().toLowerCase().contains(filtroNombre.toLowerCase()))
                .collect(Collectors.toList());
    }

    @Override
    public void asignarOModificarRol(String idSolicitante, String idUsuarioObjetivo, Rol nuevoRol) {
        verificarAdministrador(idSolicitante);
        if (nuevoRol == null) {
            throw new IllegalArgumentException("El nuevo rol no puede ser nulo.");
        }
        Usuario objetivo = usuarios.get(idUsuarioObjetivo);
        if (objetivo == null) {
            throw new IllegalArgumentException("Usuario no encontrado.");
        }
        if (objetivo.isActivo() && objetivo.getRol() == Rol.ADMINISTRADOR
                && nuevoRol != Rol.ADMINISTRADOR && contarAdministradoresActivos() <= 1) {
            throw new IllegalStateException("No se puede dejar el sistema sin al menos un administrador activo.");
        }
        objetivo.setRol(nuevoRol);
    }

    @Override
    public void asignarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso) {
        verificarAdministrador(idSolicitante);
        Usuario objetivo = usuarios.get(idUsuarioObjetivo);
        if (objetivo == null) {
            throw new IllegalArgumentException("Usuario no encontrado.");
        }
        objetivo.agregarPermiso(permiso);
    }

    @Override
    public void revocarPermiso(String idSolicitante, String idUsuarioObjetivo, String permiso) {
        verificarAdministrador(idSolicitante);
        Usuario objetivo = usuarios.get(idUsuarioObjetivo);
        if (objetivo == null) {
            throw new IllegalArgumentException("Usuario no encontrado.");
        }
        objetivo.revocarPermiso(permiso);
    }
}
