package es.uclm.esi.iso2.servidor.paciente.informes;

import java.util.List;

/**
 * Resumen de una pasada del temporizador del CU06.
 *
 * @param avisosEnviados avisos nuevos enviados en esta pasada
 * @param noAvisados     informes firmados que no se han podido avisar (paciente sin ficha, sin dato de contacto
 *                       para el canal o envío rechazado); se vuelven a intentar en la siguiente pasada
 */
public record ResultadoProcesamientoAvisos(List<ResultadoAvisoInforme> avisosEnviados, int noAvisados) {

    public ResultadoProcesamientoAvisos {
        avisosEnviados = List.copyOf(avisosEnviados);
    }
}
