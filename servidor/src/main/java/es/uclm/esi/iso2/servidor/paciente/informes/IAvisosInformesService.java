package es.uclm.esi.iso2.servidor.paciente.informes;

import java.util.List;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;

/**
 * CU06 - Notificación de disponibilidad de informes (D-49).
 *
 * <p>El <strong>sistema</strong> avisa al paciente cuando se firma un informe de una de sus pruebas
 * ({@link #procesarInformesDisponibles(CanalNotificacion)}, lo llama un temporizador). El paciente consulta sus avisos,
 * abre el informe desde el aviso (enlace al detalle de la prueba del CU07) y los marca como leídos.</p>
 *
 * <p>Errores: {@link SecurityException} si quien pide no es un paciente identificado o el aviso no existe o no es
 * suyo (mismo error en los dos casos, para no revelar avisos de otros); {@link IllegalArgumentException} si falta un
 * dato obligatorio.</p>
 */
public interface IAvisosInformesService {

    /**
     * Avisa de los informes firmados que todavía no tienen aviso. Por cada prueba solo se avisa de la versión vigente
     * (la última firmada): si se firma una corrección, el aviso nuevo dice que el informe se ha actualizado. Los
     * borradores no generan aviso. Lo llama el sistema; el paciente no tiene ningún botón para esto.
     *
     * @param canal canal por el que se envían los avisos nuevos
     * @return los avisos enviados en esta pasada y los informes que no se han podido avisar
     */
    ResultadoProcesamientoAvisos procesarInformesDisponibles(CanalNotificacion canal);

    /**
     * Avisos de informes del paciente, el más reciente primero. Solo lee: no los marca como leídos.
     *
     * @param idPaciente paciente que consulta (SSO simulado: su propio identificador)
     */
    List<ResultadoAvisoInforme> consultarAvisos(String idPaciente);

    /**
     * Marca un aviso del paciente como leído. Si ya lo estaba, lo devuelve sin cambios.
     *
     * @param idPaciente paciente que marca el aviso
     * @param idAviso    aviso que se marca
     */
    ResultadoAvisoInforme marcarComoLeido(String idPaciente, String idAviso);
}
