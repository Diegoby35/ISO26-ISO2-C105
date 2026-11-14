package es.uclm.esi.iso2.servidor.administracion.citas;

import es.uclm.esi.iso2.servidor.cita.TipoCita;
import java.time.LocalDateTime;

/**
 * DTO que encapsula los datos requeridos para solicitar la creación de una cita.
 * Permite reflejar la variación de campos requeridos según el tipo de cita (CA1).
 */
public class DatosCrearCita {

    private final String idPaciente;
    private final TipoCita tipoCita;
    private final String idDoctor;
    private final String idSalaOEquipo;
    private final LocalDateTime fechaHora;

    public DatosCrearCita(String idPaciente, TipoCita tipoCita, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora) {
        this.idPaciente = idPaciente;
        this.tipoCita = tipoCita;
        this.idDoctor = idDoctor;
        this.idSalaOEquipo = idSalaOEquipo;
        this.fechaHora = fechaHora;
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
}
