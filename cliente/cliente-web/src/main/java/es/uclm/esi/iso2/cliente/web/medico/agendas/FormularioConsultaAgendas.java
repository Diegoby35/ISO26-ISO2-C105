package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.util.Map;

/**
 * Filtros de la consulta de agendas del CU17 tal y como los rellena el médico en el formulario (texto sin
 * convertir). El cliente no valida reglas de negocio: eso lo hace el servidor (D-13).
 *
 * @param idMedico         médico que consulta (identificador del SSO simulado)
 * @param desde            primera fecha en formato aaaa-mm-dd, como la envía un campo date
 * @param hasta            última fecha en formato aaaa-mm-dd
 * @param modalidad        nombre de la modalidad (RADIOGRAFIA, TAC...)
 * @param codigoTipoPrueba código del tipo de prueba del catálogo
 * @param idSalaOEquipo    sala o equipo concreto
 */
public record FormularioConsultaAgendas(
        String idMedico,
        String desde,
        String hasta,
        String modalidad,
        String codigoTipoPrueba,
        String idSalaOEquipo) {

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioConsultaAgendas desdeCampos(Map<String, String> campos) {
        return new FormularioConsultaAgendas(campos.get("idMedico"), campos.get("desde"), campos.get("hasta"),
                campos.get("modalidad"), campos.get("codigoTipoPrueba"), campos.get("idSalaOEquipo"));
    }
}
