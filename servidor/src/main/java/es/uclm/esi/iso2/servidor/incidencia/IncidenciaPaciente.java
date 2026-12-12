package es.uclm.esi.iso2.servidor.incidencia;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Incidencia que un paciente comunica sobre una de sus citas (CU08, D-53). Se guarda aparte de las incidencias que
 * registra el médico durante la prueba ({@link IncidenciaPrueba}, CU21, D-35), porque esta tiene estado y la
 * gestiona Admisión.
 *
 * <p>Solo guarda el identificador de la cita: la fecha, el tipo y el lugar se leen de la {@code Cita} (D-10). Al
 * cerrarla no se borra nada (D-12): se guarda quién la cerró, cuándo y su respuesta.</p>
 *
 * @param id               identificador de la incidencia
 * @param idPaciente       paciente que la comunica (el dueño de la cita)
 * @param idCita           cita a la que se refiere
 * @param tipo             tipo de incidencia
 * @param descripcion      lo que cuenta el paciente
 * @param comunicadaEn     momento en que la comunicó (reloj del servidor)
 * @param estado           abierta o cerrada
 * @param idAdministrativo quien la cerró, o null si está abierta
 * @param respuesta        respuesta de Admisión al cerrarla, o null si está abierta
 * @param cerradaEn        momento en que se cerró, o null si está abierta
 */
public record IncidenciaPaciente(
        String id,
        String idPaciente,
        String idCita,
        TipoIncidenciaPaciente tipo,
        String descripcion,
        LocalDateTime comunicadaEn,
        EstadoIncidencia estado,
        String idAdministrativo,
        String respuesta,
        LocalDateTime cerradaEn) {

    public IncidenciaPaciente {
        Objects.requireNonNull(id, "El identificador es obligatorio");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo es obligatorio");
        Objects.requireNonNull(descripcion, "La descripción es obligatoria");
        Objects.requireNonNull(comunicadaEn, "El momento de la comunicación es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
        boolean datosDeCierre = idAdministrativo != null || respuesta != null || cerradaEn != null;
        if (estado == EstadoIncidencia.ABIERTA && datosDeCierre) {
            throw new IllegalArgumentException("Una incidencia abierta no tiene datos de cierre");
        }
        if (estado == EstadoIncidencia.CERRADA && (idAdministrativo == null || respuesta == null || cerradaEn == null)) {
            throw new IllegalArgumentException("Una incidencia cerrada necesita quién la cerró, su respuesta y cuándo");
        }
    }

    /** Incidencia recién comunicada, abierta y sin datos de cierre. */
    public static IncidenciaPaciente abierta(String id, String idPaciente, String idCita, TipoIncidenciaPaciente tipo,
                                             String descripcion, LocalDateTime comunicadaEn) {
        return new IncidenciaPaciente(id, idPaciente, idCita, tipo, descripcion, comunicadaEn,
                EstadoIncidencia.ABIERTA, null, null, null);
    }

    /**
     * La misma incidencia, cerrada.
     *
     * @throws IllegalStateException si ya estaba cerrada
     */
    public IncidenciaPaciente cerrar(String idAdministrativo, String respuesta, LocalDateTime cerradaEn) {
        if (estado != EstadoIncidencia.ABIERTA) {
            throw new IllegalStateException("La incidencia ya está cerrada.");
        }
        return new IncidenciaPaciente(id, idPaciente, idCita, tipo, descripcion, comunicadaEn,
                EstadoIncidencia.CERRADA, idAdministrativo, respuesta, cerradaEn);
    }
}
