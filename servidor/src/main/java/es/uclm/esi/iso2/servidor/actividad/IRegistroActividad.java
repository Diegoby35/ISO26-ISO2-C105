package es.uclm.esi.iso2.servidor.actividad;

/**
 * Punto único para registrar eventos de la auditoría del sistema (CU34, D-38). Lo usa el propio CU34 para
 * dejar constancia de cada consulta, y lo deben usar el inicio de sesión simulado (D-17) y las acciones
 * administrativas (CU32, CU33...) cuando sus responsables lo integren.
 */
public interface IRegistroActividad {

    /**
     * Registra un evento. La fecha y hora y el identificador los pone el registro.
     *
     * @param casoDeUso caso de uso que lo produce, por ejemplo "CU33"
     * @param idUsuario usuario que lo provoca (puede ser null si no se indicó)
     * @param tipo      tipo de evento
     * @param detalle   descripción breve, sin datos clínicos
     * @param resultado si la acción se hizo, se denegó o falló
     * @return el evento registrado
     */
    EventoSistema registrar(String casoDeUso, String idUsuario, TipoEventoSistema tipo, String detalle,
                            ResultadoEvento resultado);
}
