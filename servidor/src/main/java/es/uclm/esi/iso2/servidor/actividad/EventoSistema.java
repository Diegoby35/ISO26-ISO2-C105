package es.uclm.esi.iso2.servidor.actividad;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Registro inmutable de una actividad del sistema: una acción administrativa o un evento de sesión de un
 * usuario (CU34, D-36). Es un {@code record}: una vez creado no se puede modificar, y el repositorio no
 * ofrece forma de borrarlo.
 *
 * @param id        identificador del registro
 * @param fechaHora momento del evento
 * @param idUsuario usuario que lo provocó; "(desconocido)" si no se indicó
 * @param tipo      tipo de evento
 * @param casoDeUso caso de uso desde el que se produjo (por ejemplo, "CU33"); "SSO" para la sesión
 * @param detalle   descripción breve de lo que pasó, sin datos clínicos; "" si no hay
 * @param resultado si la acción se hizo, se denegó o falló
 */
public record EventoSistema(
        String id,
        LocalDateTime fechaHora,
        String idUsuario,
        TipoEventoSistema tipo,
        String casoDeUso,
        String detalle,
        ResultadoEvento resultado) {

    /** Texto que se guarda cuando el evento no indicaba usuario. */
    public static final String USUARIO_DESCONOCIDO = "(desconocido)";

    public EventoSistema {
        Objects.requireNonNull(id, "El identificador del evento es obligatorio");
        Objects.requireNonNull(fechaHora, "La fecha y hora del evento es obligatoria");
        Objects.requireNonNull(tipo, "El tipo de evento es obligatorio");
        Objects.requireNonNull(casoDeUso, "El caso de uso del evento es obligatorio");
        Objects.requireNonNull(resultado, "El resultado del evento es obligatorio");
        idUsuario = (idUsuario == null || idUsuario.isBlank()) ? USUARIO_DESCONOCIDO : idUsuario.strip();
        detalle = detalle == null ? "" : detalle.strip();
    }

    public CategoriaEvento categoria() {
        return tipo.categoria();
    }

    /** Si el evento indica una posible anomalía: se denegó o falló. */
    public boolean anomalo() {
        return resultado != ResultadoEvento.CORRECTO;
    }
}
