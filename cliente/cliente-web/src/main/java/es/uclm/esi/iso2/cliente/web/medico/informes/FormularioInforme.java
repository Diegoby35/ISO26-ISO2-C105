package es.uclm.esi.iso2.cliente.web.medico.informes;

import java.util.Map;

/**
 * Datos del informe tal y como los escribe el médico en el formulario del CU18 (texto sin convertir). El
 * cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 *
 * @param idMedico        médico que redacta (identificador del SSO simulado)
 * @param idCita          cita de la prueba
 * @param hallazgos       hallazgos de la prueba
 * @param conclusion      conclusión
 * @param recomendaciones recomendaciones
 */
public record FormularioInforme(
        String idMedico,
        String idCita,
        String hallazgos,
        String conclusion,
        String recomendaciones) {

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioInforme desdeCampos(Map<String, String> campos) {
        return new FormularioInforme(campos.get("idMedico"), campos.get("idCita"), campos.get("hallazgos"),
                campos.get("conclusion"), campos.get("recomendaciones"));
    }

    /** Formulario sin contenido, para abrir una prueba; la vista muestra entonces el borrador guardado. */
    public static FormularioInforme soloPrueba(String idMedico, String idCita) {
        return new FormularioInforme(idMedico, idCita, null, null, null);
    }

    /** Si el médico no ha enviado ningún apartado. */
    public boolean sinContenido() {
        return hallazgos == null && conclusion == null && recomendaciones == null;
    }
}
