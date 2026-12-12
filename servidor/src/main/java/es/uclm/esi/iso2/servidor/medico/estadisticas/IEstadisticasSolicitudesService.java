package es.uclm.esi.iso2.servidor.medico.estadisticas;

import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/**
 * Contrato del CU22 - Estadísticas de solicitudes del médico (RF22, D-51). Solo consulta: calcula las
 * estadísticas a partir de las solicitudes que ha pedido el propio médico y no modifica ningún dato.
 */
public interface IEstadisticasSolicitudesService {

    /**
     * Estadísticas de las solicitudes del médico en el periodo y con los filtros indicados.
     *
     * @param idMedico médico autenticado (SSO simulado)
     * @param filtro   periodo obligatorio (fecha de la solicitud) y, opcionales, tipo de prueba y prioridad
     * @return datos agregados, sin identificadores de pacientes ni contenido clínico
     * @throws SecurityException        si el usuario no es un médico autorizado
     * @throws IllegalArgumentException si el periodo falta, está al revés, pasa de un año o el tipo no existe
     */
    ResultadoEstadisticasSolicitudes consultarEstadisticas(String idMedico, DatosFiltroEstadisticas filtro);

    /** Tipos de prueba del catálogo, para el desplegable del filtro. */
    List<TipoPrueba> tiposDePrueba();
}
