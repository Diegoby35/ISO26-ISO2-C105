package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.DatosSolicitud;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ISolicitudPruebasService;
import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;

/**
 * Decorador del CU11 que audita cada solicitud de prueba (CU35, D-22). Implementa el mismo contrato y
 * delega en el servicio real, así que el CU11 no cambia: solo se monta este en su lugar.
 *
 * <p>Registra la creación como PERMITIDA si el servicio la acepta y como DENEGADA si la rechaza por
 * permisos. Los errores de datos no se registran, porque no llegan a tocar datos clínicos.
 */
public class SolicitudPruebasServiceAuditado implements ISolicitudPruebasService {

    static final String CASO_DE_USO = "CU11";

    private final ISolicitudPruebasService servicio;
    private final IAuditoriaClinica auditoria;

    public SolicitudPruebasServiceAuditado(ISolicitudPruebasService servicio, IAuditoriaClinica auditoria) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoSolicitud solicitarPrueba(String idMedico, DatosSolicitud datos) {
        String idPaciente = datos == null ? null : datos.idPaciente();
        try {
            ResultadoSolicitud resultado = servicio.solicitarPrueba(idMedico, datos);
            auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA,
                    resultado.idSolicitud(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA,
                    null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    /** El catálogo no son datos de pacientes: no se audita. */
    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return servicio.consultarCatalogo();
    }
}
