package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import java.util.Map;

/**
 * Datos de la realización tal y como los rellena el médico en el formulario del CU20 (texto sin convertir).
 * El cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 *
 * @param idMedico       médico que registra (identificador del SSO simulado)
 * @param idCita         cita de la prueba
 * @param fechaHora      fecha y hora en formato ISO (aaaa-mm-ddThh:mm), como la envía un campo datetime-local
 * @param observaciones  observaciones e incidencias
 * @param preparacion    valor de la casilla de preparación previa; vacío o null si no está marcada
 * @param consentimiento valor de la casilla de consentimiento; vacío o null si no está marcada
 */
public record FormularioRealizacion(
        String idMedico,
        String idCita,
        String fechaHora,
        String observaciones,
        String preparacion,
        String consentimiento) {

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioRealizacion desdeCampos(Map<String, String> campos) {
        return new FormularioRealizacion(campos.get("idMedico"), campos.get("idCita"), campos.get("fechaHora"),
                campos.get("observaciones"), campos.get("preparacion"), campos.get("consentimiento"));
    }

    /** Formulario sin datos de la realización, para abrir una cita. */
    public static FormularioRealizacion soloCita(String idMedico, String idCita) {
        return new FormularioRealizacion(idMedico, idCita, null, null, null, null);
    }
}
