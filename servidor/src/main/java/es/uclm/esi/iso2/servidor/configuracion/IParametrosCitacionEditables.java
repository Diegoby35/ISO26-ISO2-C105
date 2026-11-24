package es.uclm.esi.iso2.servidor.configuracion;

/** Parámetros de citación que se pueden modificar. Solo los usa la configuración del administrador (CU32, D-25). */
public interface IParametrosCitacionEditables extends IParametrosCitacion {

    /** Sustituye el horario vigente por el nuevo. */
    void guardarHorario(HorarioCitacion horario);
}
