package es.uclm.esi.iso2.servidor.notificacion;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Envío de un aviso de informe disponible al paciente por su canal (CU06, D-49). Es el adaptador hacia los
 * sistemas externos de mensajería (D-04), como {@link IEnvioNotificaciones} en el CU05: el servicio solo depende de
 * esta interfaz y la implementación simulada ({@link EnvioAvisosInformeSimulado}) se cambia por la real sin tocarlo.
 */
public interface IEnvioAvisosInforme {

    /**
     * Envía el aviso al paciente por el canal del aviso.
     *
     * @param aviso        aviso que se envía
     * @param destinatario ficha del paciente, con el correo y el teléfono
     * @throws IllegalStateException si el sistema externo no acepta el envío
     */
    void enviar(AvisoInforme aviso, FichaPaciente destinatario);
}
