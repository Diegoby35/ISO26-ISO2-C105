package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registro de solicitudes de cambio en memoria, de solo añadir. Seguro ante peticiones web concurrentes.
 */
public class SolicitudCambioRepositoryEnMemoria implements ISolicitudCambioRepository {

    private final List<SolicitudCambioCita> solicitudes = new CopyOnWriteArrayList<>();

    @Override
    public synchronized SolicitudCambioCita anadir(SolicitudCambioCita solicitud) {
        Objects.requireNonNull(solicitud, "La solicitud es obligatoria");
        if (solicitud.estado() == EstadoSolicitudCambio.PENDIENTE
                && buscarPendientePorCita(solicitud.idCita()).isPresent()) {
            throw new IllegalStateException("La cita " + solicitud.idCita() + " ya tiene una solicitud de cambio pendiente");
        }
        solicitudes.add(solicitud);
        return solicitud;
    }

    @Override
    public Optional<SolicitudCambioCita> buscarPendientePorCita(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            return Optional.empty();
        }
        String buscada = idCita.strip();
        return solicitudes.stream()
                .filter(s -> s.idCita().equals(buscada) && s.estado() == EstadoSolicitudCambio.PENDIENTE)
                .findFirst();
    }

    @Override
    public List<SolicitudCambioCita> buscarPorPaciente(String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            return List.of();
        }
        String buscado = idPaciente.strip();
        return solicitudes.stream()
                .filter(s -> s.idPaciente().equals(buscado))
                .sorted(Comparator.comparing(SolicitudCambioCita::registradaEn).reversed()
                        .thenComparing(SolicitudCambioCita::id))
                .toList();
    }

    @Override
    public List<SolicitudCambioCita> buscarPendientes() {
        return solicitudes.stream()
                .filter(s -> s.estado() == EstadoSolicitudCambio.PENDIENTE)
                .sorted(Comparator.comparing(SolicitudCambioCita::registradaEn).thenComparing(SolicitudCambioCita::id))
                .toList();
    }
}
