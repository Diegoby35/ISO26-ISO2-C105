package es.uclm.esi.iso2.servidor.administracion.citas;

/**
 * Contrato de autorización para validar si un usuario posee credenciales de administrativo.
 * Aplica el principio de inversión de dependencias (DIP) y desacopla la autenticación (SSO / roles) del caso de uso.
 */
public interface IControlAccesoAdministrativo {

    /**
     * Comprueba si el usuario indicado dispone de rol administrativo para gestionar citas.
     * @param idUsuario Identificador del usuario.
     * @return true si tiene rol administrativo, false en caso contrario.
     */
    boolean esAdministrativo(String idUsuario);
}
