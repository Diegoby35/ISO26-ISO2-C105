package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.util.Objects;
import java.util.Set;

import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Crea el servicio del CU15; los datos los carga el CU11/CU14 en el repositorio compartido (D-10). */
public final class FabricaConsultaSolicitudes {

    private FabricaConsultaSolicitudes() {
    }

    public static IConsultaSolicitudesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new SolicitudRepositoryEnMemoria());
    }

    public static IConsultaSolicitudesService crearConDatosDeEjemplo(ISolicitudRepository repositorio) {
        return new ConsultaSolicitudesServiceImpl(
                new ControlAccesoMedicoEnMemoria(
                        Set.of(FabricaSolicitudPruebas.MEDICO_EJEMPLO, FabricaSolicitudPruebas.OTRO_MEDICO_EJEMPLO)),
                Objects.requireNonNull(repositorio));
    }
}
