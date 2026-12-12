package es.uclm.esi.iso2.servidor.integracion.pacs;

import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.IConexionesRepository;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Adaptador del CU36 para el RIS/PACS (D-42, D-50). Implementa el mismo contrato {@link IRisPacs} que usa el
 * CU19, así que se inyecta en su fábrica sin cambiar el CU19.
 *
 * <ul>
 *   <li>Solo llama al sistema si el administrador ha configurado y activado la conexión con el RIS/PACS; si no,
 *       lanza {@link PacsNoDisponibleException} y el CU19 muestra su aviso.</li>
 *   <li>Si el sistema no responde, registra el fallo en el {@link MonitorIntegraciones} (alerta para el
 *       administrador y evento en la auditoría del sistema) y relanza la excepción, para que el CU19 siga
 *       mostrando el informe con el aviso de que las imágenes no están disponibles.</li>
 * </ul>
 */
public class RisPacsIntegrado implements IRisPacs {

    static final String CONEXION_NO_ACTIVA =
            "La conexión con el RIS/PACS no está activa. El administrador la configura en la integración con los "
                    + "sistemas hospitalarios (CU36).";

    private final IRisPacs sistema;
    private final IConexionesRepository conexiones;
    private final MonitorIntegraciones monitor;

    /**
     * @param sistema    el RIS/PACS del hospital (mientras no haya uno real, {@link RisPacsSimulado})
     * @param conexiones configuración de las conexiones que guarda el administrador
     * @param monitor    donde se registran los fallos
     */
    public RisPacsIntegrado(IRisPacs sistema, IConexionesRepository conexiones, MonitorIntegraciones monitor) {
        this.sistema = Objects.requireNonNull(sistema);
        this.conexiones = Objects.requireNonNull(conexiones);
        this.monitor = Objects.requireNonNull(monitor);
    }

    @Override
    public Optional<EstudioImagen> buscarEstudioDePrueba(String idCita) {
        boolean activa = conexiones.buscar(SistemaHospitalario.RIS_PACS).map(ConexionSistema::activa).orElse(false);
        if (!activa) {
            throw new PacsNoDisponibleException(CONEXION_NO_ACTIVA);
        }
        try {
            Optional<EstudioImagen> estudio = sistema.buscarEstudioDePrueba(idCita);
            monitor.registrarConexion(SistemaHospitalario.RIS_PACS);
            return estudio;
        } catch (PacsNoDisponibleException e) {
            monitor.registrarFallo(SistemaHospitalario.RIS_PACS, null, e.getMessage());
            throw e;
        }
    }
}
