package es.uclm.esi.iso2.servidor.listaespera;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Entrada inmutable en la lista de espera de pruebas diagnósticas (CU28, D-29).
 * Almacena la marca temporal de inclusión, prioridad y estado para permitir la consulta
 * ordenada y la trazabilidad sin borrado físico.
 */
public record EntradaListaEspera(
        String idEntrada,
        String idPaciente,
        String idSolicitud,
        String codigoTipoPrueba,
        Prioridad prioridad,
        String observaciones,
        LocalDateTime fechaInclusion,
        EstadoEntradaListaEspera estado) {

    public EntradaListaEspera {
        idEntrada = obligatorio(idEntrada, "El identificador de la entrada es obligatorio");
        idPaciente = obligatorio(idPaciente, "El identificador del paciente es obligatorio");
        idSolicitud = obligatorio(idSolicitud, "El identificador de la solicitud es obligatorio");
        codigoTipoPrueba = obligatorio(codigoTipoPrueba, "El código del tipo de prueba es obligatorio");
        Objects.requireNonNull(prioridad, "La prioridad es obligatoria");
        Objects.requireNonNull(fechaInclusion, "La fecha de inclusión es obligatoria");
        Objects.requireNonNull(estado, "El estado de la entrada es obligatorio");
        observaciones = observaciones == null ? "" : observaciones.strip();
    }

    /**
     * Devuelve una copia de la entrada marcada como {@link EstadoEntradaListaEspera#RETIRADA}.
     *
     * @throws IllegalStateException si la entrada ya estaba retirada
     */
    public EntradaListaEspera retirar() {
        if (estado != EstadoEntradaListaEspera.ACTIVA) {
            throw new IllegalStateException("La entrada de lista de espera ya ha sido retirada");
        }
        return new EntradaListaEspera(
                idEntrada, idPaciente, idSolicitud, codigoTipoPrueba,
                prioridad, observaciones, fechaInclusion, EstadoEntradaListaEspera.RETIRADA);
    }

    /**
     * Devuelve una copia de la entrada con la nueva prioridad y observaciones actualizadas,
     * conservando intacta la {@code fechaInclusion} original (CU29).
     *
     * @throws IllegalStateException si la entrada está retirada o ya tiene esa prioridad
     */
    public EntradaListaEspera conPrioridad(Prioridad nuevaPrioridad, String nuevasObservaciones) {
        if (!estaActiva()) {
            throw new IllegalStateException("No se puede modificar la prioridad de una entrada retirada");
        }
        Objects.requireNonNull(nuevaPrioridad, "La prioridad es obligatoria");
        if (this.prioridad == nuevaPrioridad) {
            throw new IllegalStateException("La entrada ya tiene asignada la prioridad " + nuevaPrioridad);
        }
        return new EntradaListaEspera(
                idEntrada, idPaciente, idSolicitud, codigoTipoPrueba,
                nuevaPrioridad, nuevasObservaciones, fechaInclusion, estado);
    }

    public boolean estaActiva() {
        return estado == EstadoEntradaListaEspera.ACTIVA;
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
