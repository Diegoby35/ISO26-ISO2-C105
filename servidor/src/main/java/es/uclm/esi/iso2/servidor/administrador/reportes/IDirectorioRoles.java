package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.util.Optional;

import es.uclm.esi.iso2.servidor.Rol;

/**
 * Dice qué tipo de usuario es cada identificador que aparece en los registros de uso (CU38, D-55). Los
 * registros del CU34 y del CU35 solo guardan el identificador, así que el reporte necesita este directorio
 * para agrupar y filtrar por tipo de usuario.
 */
@FunctionalInterface
public interface IDirectorioRoles {

    /** Rol del usuario, o vacío si no se conoce (identificador nulo, vacío o que no está en el directorio). */
    Optional<Rol> rolDe(String idUsuario);
}
