package es.uclm.esi.iso2.servidor.integracion;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Aviso de que se ha perdido la conexión con un sistema del hospital (CU36, CA3). Es inmutable: queda como
 * constancia del fallo aunque el sistema vuelva a responder.
 *
 * @param id        identificador de la alerta
 * @param fechaHora momento en que se detectó el fallo
 * @param sistema   sistema que no respondió
 * @param mensaje   qué pasó, sin datos clínicos
 */
public record AlertaIntegracion(String id, LocalDateTime fechaHora, SistemaHospitalario sistema, String mensaje) {

    public AlertaIntegracion {
        Objects.requireNonNull(id, "El identificador de la alerta es obligatorio");
        Objects.requireNonNull(fechaHora, "La fecha y hora de la alerta es obligatoria");
        Objects.requireNonNull(sistema, "El sistema de la alerta es obligatorio");
        mensaje = mensaje == null ? "" : mensaje.strip();
    }
}
