package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import java.util.Map;

/**
 * Datos de una incidencia tal y como los rellena el médico en el formulario del CU21 (texto sin convertir). El
 * cliente no valida reglas de negocio: eso lo hace el servidor (D-13, D-35).
 *
 * @param idMedico    médico que registra (identificador del SSO simulado)
 * @param idCita      cita de la prueba
 * @param tipo        nombre del tipo de incidencia (TECNICA, CLINICA, PACIENTE)
 * @param gravedad    nombre de la gravedad (URGENTE, PREFERENTE, ORDINARIA)
 * @param descripcion qué ocurrió
 */
public record FormularioIncidencia(String idMedico, String idCita, String tipo, String gravedad, String descripcion) {

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioIncidencia desdeCampos(Map<String, String> campos) {
        return new FormularioIncidencia(campos.get("idMedico"), campos.get("idCita"), campos.get("tipo"),
                campos.get("gravedad"), campos.get("descripcion"));
    }

    /** Formulario sin datos de la incidencia, para abrir una prueba. */
    public static FormularioIncidencia soloPrueba(String idMedico, String idCita) {
        return new FormularioIncidencia(idMedico, idCita, null, null, null);
    }
}
