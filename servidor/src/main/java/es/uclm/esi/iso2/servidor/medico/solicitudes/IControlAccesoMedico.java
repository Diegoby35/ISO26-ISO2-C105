package es.uclm.esi.iso2.servidor.medico.solicitudes;

/** Comprueba la identidad y los permisos de médico (lo resolverá el SSO, D-04/D-05). */
@FunctionalInterface
public interface IControlAccesoMedico {
    boolean esMedicoAutorizado(String idUsuario);
}
