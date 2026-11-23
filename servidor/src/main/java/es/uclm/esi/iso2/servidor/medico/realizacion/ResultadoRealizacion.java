package es.uclm.esi.iso2.servidor.medico.realizacion;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/**
 * Lo que el servidor devuelve al cliente al abrir una cita o registrar su realización (CU20, D-20): los
 * datos de la prueba que el médico necesita, lo que decide qué casillas se muestran y el estado resultante.
 * No incluye datos clínicos del paciente (D-05).
 *
 * @param idCita                 cita
 * @param fechaHoraCita          fecha y hora en que estaba citada la prueba
 * @param idSalaOEquipo          sala o equipo de la cita
 * @param codigoTipoPrueba       código del tipo de prueba en el catálogo
 * @param nombreTipoPrueba       nombre del tipo de prueba
 * @param preparacionPrevia      instrucciones de preparación; vacío si no exige ninguna
 * @param requiereConsentimiento si el tipo de prueba exige consentimiento informado
 * @param estadoCita             estado de la cita
 * @param estadoSolicitud        estado de la solicitud de la que procede
 * @param realizacion            datos registrados de la realización; null si todavía no se ha realizado
 */
public record ResultadoRealizacion(
        String idCita,
        LocalDateTime fechaHoraCita,
        String idSalaOEquipo,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        String preparacionPrevia,
        boolean requiereConsentimiento,
        EstadoCita estadoCita,
        EstadoSolicitud estadoSolicitud,
        RegistroRealizacion realizacion) {

    public ResultadoRealizacion {
        preparacionPrevia = preparacionPrevia == null ? "" : preparacionPrevia;
    }

    /** Si el tipo de prueba exige preparación previa que el médico debe confirmar. */
    public boolean requierePreparacion() {
        return !preparacionPrevia.isBlank();
    }

    /** Si todavía se puede registrar la realización: la cita no está realizada ni cancelada. */
    public boolean registrable() {
        return estadoCita == EstadoCita.PROGRAMADA || estadoCita == EstadoCita.REPROGRAMADA;
    }
}
