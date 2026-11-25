package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.time.Clock;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU11 con las implementaciones en memoria y datos de ejemplo ficticios (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación cliente-servidor sea
 * simulada (D-13).
 */
public final class FabricaSolicitudPruebas {

    public static final String MEDICO_EJEMPLO = "MED-1";
    public static final String OTRO_MEDICO_EJEMPLO = "MED-2";

    private FabricaSolicitudPruebas() {
    }

    public static ISolicitudPruebasService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new SolicitudRepositoryEnMemoria());
    }

    /** Variante que recibe el repositorio, para que otros casos de uso compartan las mismas solicitudes. */
    public static ISolicitudPruebasService crearConDatosDeEjemplo(ISolicitudRepository repositorio) {
        return crearConDatosDeEjemplo(repositorio, CatalogoPruebasEnMemoria.conDatosDeEjemplo());
    }

    /** Variante que además recibe el catálogo que configura el administrador (CU32, D-25). */
    public static ISolicitudPruebasService crearConDatosDeEjemplo(ISolicitudRepository repositorio,
                                                                  ICatalogoPruebas catalogo) {
        return crearConDatosDeEjemplo(repositorio, catalogo, new RegistroPacientesEnMemoria(Map.of(
                "PAC-1", Set.of(MEDICO_EJEMPLO),
                "PAC-2", Set.of(OTRO_MEDICO_EJEMPLO),
                "PAC-3", Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO))));
    }

    /** Variante que además recibe el registro de pacientes que gestiona el administrativo (CU23, D-21). */
    public static ISolicitudPruebasService crearConDatosDeEjemplo(ISolicitudRepository repositorio,
                                                                  ICatalogoPruebas catalogo,
                                                                  IRegistroPacientes registroPacientes) {
        return new SolicitudPruebasServiceImpl(
                new ControlAccesoMedicoEnMemoria(Set.of(MEDICO_EJEMPLO, OTRO_MEDICO_EJEMPLO)),
                registroPacientes,
                catalogo,
                repositorio,
                Clock.systemDefaultZone());
    }
}
