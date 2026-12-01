package es.uclm.esi.iso2.servidor.medico.incidencias;

import java.time.LocalDateTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;

/**
 * Lo que el servidor devuelve al abrir la prueba de una cita o registrar una incidencia (CU21, D-35): los datos
 * de la prueba que el médico necesita, si se pueden añadir incidencias y sus incidencias. No incluye datos
 * personales del paciente (D-05).
 *
 * @param idCita                cita
 * @param idSolicitud           solicitud de la que procede la cita
 * @param fechaHoraCita         fecha y hora en que estaba citada la prueba
 * @param idSalaOEquipo         sala o equipo de la cita
 * @param codigoTipoPrueba      código del tipo de prueba en el catálogo
 * @param nombreTipoPrueba      nombre del tipo de prueba
 * @param estadoCita            estado de la cita
 * @param puedeAnadirIncidencia si se puede registrar una incidencia nueva; lo calcula el servidor
 * @param motivoNoAnadir        por qué no se puede añadir; null si se puede
 * @param incidencias           incidencias de la cita, de la más reciente a la más antigua
 * @param idIncidenciaRegistrada incidencia que se acaba de registrar; null al consultar. Así quien llama (por
 *                               ejemplo, la auditoría) la identifica sin depender del orden de la lista
 * @param claveEnvio            identificador de envío nuevo para el formulario de esta pantalla; el cliente lo
 *                               devuelve al registrar y el servidor solo lo acepta una vez (D-35)
 */
public record ResultadoIncidencias(
        String idCita,
        String idSolicitud,
        LocalDateTime fechaHoraCita,
        String idSalaOEquipo,
        String codigoTipoPrueba,
        String nombreTipoPrueba,
        EstadoCita estadoCita,
        boolean puedeAnadirIncidencia,
        String motivoNoAnadir,
        List<IncidenciaPrueba> incidencias,
        String idIncidenciaRegistrada,
        String claveEnvio) {

    public ResultadoIncidencias {
        incidencias = incidencias == null ? List.of() : List.copyOf(incidencias);
    }
}
