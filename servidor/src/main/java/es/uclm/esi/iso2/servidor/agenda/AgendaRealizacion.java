package es.uclm.esi.iso2.servidor.agenda;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Agenda de realización de pruebas de una sala o equipo para una jornada (D-14).
 * La jornada se divide en huecos de duración fija entre la hora de inicio y la de fin. El médico
 * responsable de la agenda puede bloquear y desbloquear huecos mientras la agenda no esté realizada.
 * Que un hueco esté ocupado por una cita no lo decide la agenda, sino el repositorio de citas (CU25).
 */
public class AgendaRealizacion {

    private final String id;
    private final String idSalaOEquipo;
    private final Modalidad modalidad;
    private final String idMedicoResponsable;
    private final LocalDate fecha;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;
    private final int minutosPorHueco;
    private final Map<LocalTime, String> bloqueos = new LinkedHashMap<>();
    private EstadoAgenda estado = EstadoAgenda.DISPONIBLE;

    public AgendaRealizacion(String id, String idSalaOEquipo, Modalidad modalidad, String idMedicoResponsable,
                             LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, int minutosPorHueco) {
        this.id = obligatorio(id, "identificador de la agenda");
        this.idSalaOEquipo = obligatorio(idSalaOEquipo, "sala o equipo");
        this.idMedicoResponsable = obligatorio(idMedicoResponsable, "médico responsable");
        this.modalidad = Objects.requireNonNull(modalidad, "La modalidad es obligatoria");
        this.fecha = Objects.requireNonNull(fecha, "La fecha es obligatoria");
        this.horaInicio = Objects.requireNonNull(horaInicio, "La hora de inicio es obligatoria");
        this.horaFin = Objects.requireNonNull(horaFin, "La hora de fin es obligatoria");
        if (minutosPorHueco <= 0) {
            throw new IllegalArgumentException("La duración de cada hueco debe ser mayor que cero");
        }
        if (!horaInicio.plusMinutes(minutosPorHueco).isAfter(horaInicio)
                || horaInicio.plusMinutes(minutosPorHueco).isAfter(horaFin)) {
            throw new IllegalArgumentException("La jornada debe tener al menos un hueco completo");
        }
        this.minutosPorHueco = minutosPorHueco;
    }

    /** Horas de inicio de todos los huecos de la jornada, en orden. */
    public List<LocalTime> horasDeHueco() {
        List<LocalTime> horas = new ArrayList<>();
        LocalTime hora = horaInicio;
        while (!hora.plusMinutes(minutosPorHueco).isAfter(horaFin) && !hora.isBefore(horaInicio)) {
            horas.add(hora);
            LocalTime siguiente = hora.plusMinutes(minutosPorHueco);
            if (!siguiente.isAfter(hora)) {
                break; // la jornada llega a medianoche
            }
            hora = siguiente;
        }
        return horas;
    }

    public boolean esHoraDeHueco(LocalTime hora) {
        return hora != null && horasDeHueco().contains(hora);
    }

    public boolean estaBloqueado(LocalTime hora) {
        return bloqueos.containsKey(hora);
    }

    /** Motivo del bloqueo del hueco, o null si no está bloqueado. */
    public String motivoBloqueo(LocalTime hora) {
        return bloqueos.get(hora);
    }

    public Map<LocalTime, String> bloqueos() {
        return Collections.unmodifiableMap(bloqueos);
    }

    public void bloquear(LocalTime hora, String motivo) {
        comprobarModificable();
        comprobarHueco(hora);
        String motivoLimpio = obligatorio(motivo, "motivo del bloqueo");
        if (estaBloqueado(hora)) {
            throw new IllegalStateException("El hueco de las " + hora + " ya está bloqueado");
        }
        bloqueos.put(hora, motivoLimpio);
    }

    public void desbloquear(LocalTime hora) {
        comprobarModificable();
        comprobarHueco(hora);
        if (!estaBloqueado(hora)) {
            throw new IllegalStateException("El hueco de las " + hora + " no está bloqueado");
        }
        bloqueos.remove(hora);
    }

    /** Cierra la agenda cuando la jornada se ha llevado a cabo. Desde entonces no admite cambios. */
    public void marcarRealizada() {
        if (estado == EstadoAgenda.REALIZADA) {
            throw new IllegalStateException("La agenda ya está marcada como realizada");
        }
        estado = EstadoAgenda.REALIZADA;
    }

    public boolean estaRealizada() {
        return estado == EstadoAgenda.REALIZADA;
    }

    public LocalDateTime fechaHora(LocalTime hora) {
        return LocalDateTime.of(fecha, hora);
    }

    private void comprobarModificable() {
        if (estaRealizada()) {
            throw new IllegalStateException("La agenda ya se ha realizado y no se puede modificar");
        }
    }

    private void comprobarHueco(LocalTime hora) {
        if (!esHoraDeHueco(hora)) {
            throw new IllegalArgumentException("La hora indicada no corresponde a ningún hueco de la agenda");
        }
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio");
        }
        return valor.strip();
    }

    public String getId() {
        return id;
    }

    public String getIdSalaOEquipo() {
        return idSalaOEquipo;
    }

    public Modalidad getModalidad() {
        return modalidad;
    }

    public String getIdMedicoResponsable() {
        return idMedicoResponsable;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public int getMinutosPorHueco() {
        return minutosPorHueco;
    }

    public EstadoAgenda getEstado() {
        return estado;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        return id.equals(((AgendaRealizacion) o).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
