package es.uclm.esi.iso2.cliente.web.administracion.agendas;

/**
 * Campos recibidos del formulario web para crear o modificar un evento de agenda (CU27).
 */
public record FormularioEvento(
        String idDoctor,
        String fecha,
        String horaInicio,
        String horaFin,
        String tipo,
        String descripcion
) {
    public static FormularioEvento vacio(String idDoctor, String fecha) {
        return new FormularioEvento(idDoctor, fecha, "", "", "CONSULTA", "");
    }
}
