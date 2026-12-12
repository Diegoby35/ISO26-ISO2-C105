package es.uclm.esi.iso2.servidor.notificacion;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;

/**
 * Aviso a Admisión de que un paciente ha comunicado una incidencia (CU08, D-53). No lleva la descripción ni datos
 * del paciente (D-05): solo sirve para que Admisión sepa que tiene una incidencia nueva y la abra en su bandeja.
 *
 * @param idIncidencia incidencia comunicada
 * @param tipo         tipo de incidencia
 * @param comunicadaEn momento en que se comunicó
 */
public record AvisoIncidenciaAdmision(String idIncidencia, TipoIncidenciaPaciente tipo, LocalDateTime comunicadaEn) {

    public AvisoIncidenciaAdmision {
        Objects.requireNonNull(idIncidencia, "La incidencia es obligatoria");
        Objects.requireNonNull(tipo, "El tipo es obligatorio");
        Objects.requireNonNull(comunicadaEn, "El momento de la comunicación es obligatorio");
    }
}
