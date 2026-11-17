package es.uclm.esi.iso2.servidor;

import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesAdminService;
import es.uclm.esi.iso2.servidor.medico.agendas.IGestionAgendasService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;

/** Servicios de aplicación montados sobre los mismos repositorios compartidos. */
public record ServiciosAplicacion(
        ISolicitudPruebasService solicitudes,
        IGestionAgendasService agendas,
        IGestionPacientesAdminService pacientes) {
}
