package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.util.Map;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.Rol;

/** Directorio de roles en memoria, a partir de un mapa identificador → rol (datos ficticios, D-08). */
public class DirectorioRolesEnMemoria implements IDirectorioRoles {

    private final Map<String, Rol> roles;

    public DirectorioRolesEnMemoria(Map<String, Rol> roles) {
        this.roles = Map.copyOf(roles);
    }

    @Override
    public Optional<Rol> rolDe(String idUsuario) {
        if (idUsuario == null || idUsuario.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(roles.get(idUsuario.strip()));
    }
}
