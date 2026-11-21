package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/**
 * Contrato del servidor para el CU14 - Gestión de solicitudes de pruebas (issue #51, D-19).
 *
 * <p>El médico consulta las solicitudes que él ha prescrito y puede modificar o eliminar las que siguen
 * {@code PENDIENTE}. Todas las operaciones comprueban primero que el usuario es un médico autorizado y
 * después que la solicitud es suya; si una operación se rechaza, no se modifica ningún dato.
 */
public interface IGestionSolicitudesService {

    /**
     * Solicitudes prescritas por el médico, de la más reciente a la más antigua, en cualquier estado.
     * Cada una indica si todavía se puede gestionar.
     *
     * @throws SecurityException si el usuario no es un médico autorizado
     */
    List<ResultadoGestionSolicitud> consultarSolicitudes(String idMedico);

    /**
     * Detalle de una solicitud del médico, para el formulario de modificación o la confirmación de borrado.
     *
     * @throws SecurityException si el usuario no es un médico autorizado, o si la solicitud no existe o
     *                           no la prescribió él (el mismo error en los dos casos, D-11)
     */
    ResultadoGestionSolicitud consultarSolicitud(String idMedico, String idSolicitud);

    /**
     * Cambia el tipo de prueba, la indicación clínica, la justificación y la prioridad de una solicitud
     * pendiente. El paciente, el médico prescriptor, la fecha y el identificador no cambian.
     *
     * @return la solicitud actualizada
     * @throws SecurityException        si el usuario no es un médico autorizado, o la solicitud no es suya
     * @throws IllegalArgumentException si faltan datos o el tipo de prueba no está en el catálogo
     * @throws IllegalStateException    si la solicitud ya no está pendiente
     */
    ResultadoGestionSolicitud modificarSolicitud(String idMedico, DatosModificacionSolicitud datos);

    /**
     * Elimina una solicitud pendiente. Es un borrado lógico: pasa a {@code CANCELADA} y se conserva para
     * la trazabilidad clínica (D-12, D-19).
     *
     * @return la solicitud ya cancelada
     * @throws SecurityException     si el usuario no es un médico autorizado, o la solicitud no es suya
     * @throws IllegalStateException si la solicitud ya no está pendiente
     */
    ResultadoGestionSolicitud eliminarSolicitud(String idMedico, String idSolicitud);

    /** Tipos de prueba del catálogo, para el desplegable del formulario de modificación. */
    List<TipoPrueba> consultarCatalogo();
}
