package es.uclm.esi.iso2.servidor.agenda.medico;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Evento de la agenda diaria de un médico (D-24, CU27).
 * Representa una franja horaria ocupada por una actividad programada.
 */
public class EventoAgendaMedico {

    private final String id;
    private final String idDoctor;
    private final LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private TipoEvento tipo;
    private String descripcion;

    public EventoAgendaMedico(String id, String idDoctor, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                              TipoEvento tipo, String descripcion) {
        this.id = validarObligatorio(id, "El identificador del evento es obligatorio");
        this.idDoctor = validarObligatorio(idDoctor, "El identificador del doctor es obligatorio");
        this.fecha = Objects.requireNonNull(fecha, "La fecha es obligatoria");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de evento es obligatorio");
        validarHoras(horaInicio, horaFin);
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.descripcion = limpiarDescripcion(descripcion);
    }

    public String getId() {
        return id;
    }

    public String getIdDoctor() {
        return idDoctor;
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

    public TipoEvento getTipo() {
        return tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Modifica los datos del evento manteniendo inmutables el id, el doctor y la fecha.
     */
    public void modificar(LocalTime nuevaHoraInicio, LocalTime nuevaHoraFin, TipoEvento nuevoTipo, String nuevaDescripcion) {
        validarHoras(nuevaHoraInicio, nuevaHoraFin);
        this.tipo = Objects.requireNonNull(nuevoTipo, "El tipo de evento es obligatorio");
        this.horaInicio = nuevaHoraInicio;
        this.horaFin = nuevaHoraFin;
        this.descripcion = limpiarDescripcion(nuevaDescripcion);
    }

    /**
     * Comprueba si este evento solapa temporalmente con una franja horaria en la misma fecha.
     * Dos intervalos [I1, F1) e [I2, F2) solapan si y solo si I1 < F2 && F1 > I2.
     */
    public boolean solapaCon(LocalTime inicio, LocalTime fin) {
        Objects.requireNonNull(inicio, "La hora de inicio es obligatoria");
        Objects.requireNonNull(fin, "La hora de fin es obligatoria");
        return this.horaInicio.isBefore(fin) && this.horaFin.isAfter(inicio);
    }

    private static void validarHoras(LocalTime inicio, LocalTime fin) {
        Objects.requireNonNull(inicio, "La hora de inicio es obligatoria");
        Objects.requireNonNull(fin, "La hora de fin es obligatoria");
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
    }

    private static String validarObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }

    private static String limpiarDescripcion(String texto) {
        return texto == null || texto.isBlank() ? "" : texto.strip();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EventoAgendaMedico that = (EventoAgendaMedico) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "EventoAgendaMedico{" +
                "id='" + id + '\'' +
                ", idDoctor='" + idDoctor + '\'' +
                ", fecha=" + fecha +
                ", horaInicio=" + horaInicio +
                ", horaFin=" + horaFin +
                ", tipo=" + tipo +
                ", descripcion='" + descripcion + '\'' +
                '}';
    }
}
