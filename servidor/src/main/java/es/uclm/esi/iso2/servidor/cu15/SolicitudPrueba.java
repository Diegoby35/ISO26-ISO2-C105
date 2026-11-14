package es.uclm.esi.iso2.servidor.cu15;

import java.time.LocalDate;

public class SolicitudPrueba {
    private final String idSolicitud;
    private final String idMedico;
    private final String idPaciente;
    private final String nombrePaciente;
    private final String tipoPrueba;
    private final LocalDate fechaSolicitud;
    private final EstadoSolicitud estado;

    public SolicitudPrueba(String idSolicitud, String idMedico, String idPaciente,
                           String nombrePaciente, String tipoPrueba,
                           LocalDate fechaSolicitud, EstadoSolicitud estado) {
        this.idSolicitud = idSolicitud;
        this.idMedico = idMedico;
        this.idPaciente = idPaciente;
        this.nombrePaciente = nombrePaciente;
        this.tipoPrueba = tipoPrueba;
        this.fechaSolicitud = fechaSolicitud;
        this.estado = estado;
    }

    public String getIdSolicitud() { return idSolicitud; }
    public String getIdMedico() { return idMedico; }
    public String getIdPaciente() { return idPaciente; }
    public String getNombrePaciente() { return nombrePaciente; }
    public String getTipoPrueba() { return tipoPrueba; }
    public LocalDate getFechaSolicitud() { return fechaSolicitud; }
    public EstadoSolicitud getEstado() { return estado; }
}
