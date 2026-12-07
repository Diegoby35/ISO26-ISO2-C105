package es.uclm.esi.iso2.servidor.paciente;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Baja lógica de un paciente (CU24). La ficha no se borra nunca (D-12, D-21): la baja solo la oculta de los
 * listados de pacientes activos y conserva su historial.
 *
 * @param idPaciente identificador del paciente dado de baja
 * @param fecha      día en que se dio de baja; lo pone el servidor
 * @param motivo     motivo de la baja, sin espacios al principio ni al final
 */
public record BajaPaciente(String idPaciente, LocalDate fecha, String motivo) {

    /** Longitud máxima del motivo, la misma que en las cancelaciones y la lista de espera (CU26, CU28). */
    public static final int MAX_MOTIVO = 500;

    /**
     * @throws NullPointerException     si falta el paciente, la fecha o el motivo
     * @throws IllegalArgumentException si el motivo está vacío o supera {@link #MAX_MOTIVO} caracteres
     */
    public BajaPaciente {
        Objects.requireNonNull(idPaciente, "El identificador del paciente es obligatorio");
        Objects.requireNonNull(fecha, "La fecha de la baja es obligatoria");
        Objects.requireNonNull(motivo, "El motivo de la baja es obligatorio");
        motivo = motivo.strip();
        if (motivo.isEmpty()) {
            throw new IllegalArgumentException("Indique el motivo de la baja.");
        }
        if (motivo.length() > MAX_MOTIVO) {
            throw new IllegalArgumentException("El motivo de la baja no puede superar los " + MAX_MOTIVO + " caracteres.");
        }
    }
}
