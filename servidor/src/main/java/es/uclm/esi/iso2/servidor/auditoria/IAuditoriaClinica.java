package es.uclm.esi.iso2.servidor.auditoria;

/**
 * Punto único para registrar accesos a datos clínicos (CU35, D-20). Lo usan los decoradores de
 * {@code auditoria.integracion} y lo debe usar cualquier caso de uso nuevo que toque datos clínicos de un
 * paciente (por ejemplo, el registro de la realización de una prueba o los informes).
 */
public interface IAuditoriaClinica {

    /**
     * Registra un acceso. La fecha y hora y el identificador de la traza los pone la auditoría.
     *
     * @param casoDeUso  caso de uso que accede, por ejemplo "CU11"
     * @param idUsuario  usuario que hace la petición (puede ser null si no se indicó)
     * @param idPaciente paciente cuyos datos se tocan (null si no se sabe)
     * @param recurso    tipo de dato clínico
     * @param idRecurso  identificador del dato (null si no existe o no se sabe)
     * @param operacion  operación realizada
     * @param resultado  si se permitió o se denegó
     * @return la traza registrada
     */
    AccesoClinico registrar(String casoDeUso, String idUsuario, String idPaciente, TipoRecursoClinico recurso,
                            String idRecurso, OperacionClinica operacion, ResultadoAcceso resultado);
}
