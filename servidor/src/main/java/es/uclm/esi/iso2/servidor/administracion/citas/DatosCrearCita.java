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
    private final String idSolicitud;

    public DatosCrearCita(String idPaciente, TipoCita tipoCita, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora) {
        this(idPaciente, tipoCita, idDoctor, idSalaOEquipo, fechaHora, null);
    }

    /**
     * Datos de una cita que procede de una solicitud de prueba (D-20); el identificador de la solicitud es
     * opcional y se guarda en la cita para que el CU20 pueda registrar su realización.
     */
    public DatosCrearCita(String idPaciente, TipoCita tipoCita, String idDoctor, String idSalaOEquipo, LocalDateTime fechaHora,
                          String idSolicitud) {
        this.idSolicitud = idSolicitud;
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

    public String getIdSolicitud() {
        return idSolicitud;
    }
}
