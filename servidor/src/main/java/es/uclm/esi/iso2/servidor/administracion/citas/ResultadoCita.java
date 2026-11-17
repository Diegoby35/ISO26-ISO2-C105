package es.uclm.esi.iso2.servidor.administracion.citas;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

import java.time.LocalDateTime;

/**
 * DTO inmutable que devuelve el estado de una cita tras una operación del servicio.
 */
public class ResultadoCita {

    private final String idCita;
    private final String idPaciente;
    private final TipoCita tipoCita;
    private final String idDoctor;
    private final String idSalaOEquipo;
    private final LocalDateTime fechaHora;
    private final EstadoCita estado;
    private final String mensaje;

    public ResultadoCita(String idCita, String idPaciente, TipoCita tipoCita, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora, EstadoCita estado, String mensaje) {
        this.idCita = idCita;
        this.idPaciente = idPaciente;
        this.tipoCita = tipoCita;
        this.idDoctor = idDoctor;
        this.idSalaOEquipo = idSalaOEquipo;
        this.fechaHora = fechaHora;
        this.estado = estado;
        this.mensaje = mensaje;
    }

    public static ResultadoCita fromCita(Cita cita, String mensaje) {
        if (cita == null) {
            return null;
        }
        return new ResultadoCita(
                cita.getId(),
                cita.getIdPaciente(),
                cita.getTipo(),
                cita.getIdDoctor(),
                cita.getIdSalaOEquipo(),
                cita.getFechaHora(),
                cita.getEstado(),
                mensaje
        );
    }

    public String getIdCita() {
        return idCita;
    }

    public String getIdPaciente() {
        return idPaciente;
    }

    public TipoCita getTipoCita() {
        return tipoCita;
    }

    public String getIdDoctor() {
        return idDoctor;
    }

    public String getIdSalaOEquipo() {
        return idSalaOEquipo;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public String getMensaje() {
        return mensaje;
    }
}
