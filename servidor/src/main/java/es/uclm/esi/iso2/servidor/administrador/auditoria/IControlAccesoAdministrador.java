package es.uclm.esi.iso2.servidor.administrador.auditoria;

/**
 * Comprueba si un usuario es administrador del sistema (D-05). Desacopla el CU35 del SSO y de la gestión
 * de roles del CU33, igual que {@code IControlAccesoMedico} e {@code IControlAccesoAdministrativo}.
 */
@FunctionalInterface
public interface IControlAccesoAdministrador {

    boolean esAdministrador(String idUsuario);
}
