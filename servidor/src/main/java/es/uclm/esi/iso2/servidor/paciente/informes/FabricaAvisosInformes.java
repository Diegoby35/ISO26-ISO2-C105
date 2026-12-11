package es.uclm.esi.iso2.servidor.paciente.informes;

import java.time.Clock;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.AvisoInformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EnvioAvisosInformeSimulado;
import es.uclm.esi.iso2.servidor.notificacion.IAvisoInformeRepository;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioAvisosInforme;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU06 (D-49). Es el punto de entrada de los clientes mientras la comunicación sea simulada
 * (D-13). El envío es el simulado ({@link EnvioAvisosInformeSimulado}); el real se cambia aquí sin tocar el servicio.
 */
public final class FabricaAvisosInformes {

    /** Paciente de ejemplo: el mismo que el del CU07 (PAC-3), que tiene un informe firmado y corregido. */
    public static final String PACIENTE_EJEMPLO = FabricaHistorialPruebas.PACIENTE_EJEMPLO;

    private FabricaAvisosInformes() {
    }

    /**
     * Servicio sobre los informes, solicitudes, catálogo y fichas compartidos, con su propio repositorio de avisos y
     * el envío simulado. Es la variante que usa {@code AplicacionClienteWeb}.
     */
    public static IAvisosInformesService crear(IInformeRepository informes, ISolicitudRepository solicitudes,
                                               ICatalogoPruebas catalogo, IPacienteRepository pacientes,
                                               Clock reloj) {
        return crear(informes, solicitudes, catalogo, pacientes, new AvisoInformeRepositoryEnMemoria(),
                new EnvioAvisosInformeSimulado(), reloj);
    }

    /** Variante que recibe también el repositorio de avisos y el envío (para los tests). */
    public static IAvisosInformesService crear(IInformeRepository informes, ISolicitudRepository solicitudes,
                                               ICatalogoPruebas catalogo, IPacienteRepository pacientes,
                                               IAvisoInformeRepository avisos, IEnvioAvisosInforme envio,
                                               Clock reloj) {
        return new AvisosInformesServiceImpl(new ControlAccesoPacienteRegistrado(pacientes), informes, solicitudes,
                catalogo, pacientes, avisos, envio, reloj);
    }

    /**
     * Servicio independiente con los datos de ejemplo del CU07 (D-08) y con los avisos ya enviados por la app móvil:
     * PAC-3 tiene el aviso de su radiografía de tórax (informe corregido, versión 2) y no tiene aviso de la ecografía,
     * cuyo informe sigue en borrador.
     */
    public static IAvisosInformesService crearConDatosDeEjemplo() {
        Clock reloj = Clock.systemDefaultZone();
        IInformeRepository informes = new InformeRepositoryEnMemoria();
        ISolicitudRepository solicitudes = new SolicitudRepositoryEnMemoria();
        ICatalogoPruebas catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        IPacienteRepository pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        FabricaHistorialPruebas.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(), solicitudes,
                new RealizacionRepositoryEnMemoria(), informes, pacientes, catalogo, reloj);
        IAvisosInformesService servicio = crear(informes, solicitudes, catalogo, pacientes, reloj);
        servicio.procesarInformesDisponibles(CanalNotificacion.APP_MOVIL);
        return servicio;
    }
}
