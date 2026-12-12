package es.uclm.esi.iso2.servidor.notificacion;

/**
 * Envío de avisos al personal de Admisión (CU08, D-53). Es el adaptador hacia el canal que use el hospital (D-04),
 * como {@link IEnvioAvisosInforme} en el CU06: el servicio solo depende de esta interfaz y la implementación
 * simulada ({@link AvisoAdmisionSimulado}) se cambia por la real sin tocarlo.
 */
public interface IAvisoAdmision {

    /**
     * Avisa a Admisión de una incidencia nueva.
     *
     * @throws IllegalStateException si el canal no acepta el aviso
     */
    void avisar(AvisoIncidenciaAdmision aviso);
}
