package es.uclm.esi.iso2.servidor;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientesAdmin;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaGestionAgendas;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Monta los servicios de la aplicación con repositorios de ejemplo compartidos (D-17). */
public final class FabricaAplicacion {

    private FabricaAplicacion() {
    }

    public static ServiciosAplicacion crearConDatosDeEjemplo() {
        var pacientes = FabricaGestionPacientesAdmin.crearRepositorioConDatosDeEjemplo();
        return new ServiciosAplicacion(
                FabricaSolicitudPruebas.crearConDatosDeEjemplo(new SolicitudRepositoryEnMemoria(), pacientes),
                FabricaGestionAgendas.crearConDatosDeEjemplo(),
                FabricaGestionPacientesAdmin.crear(pacientes));
    }
}
