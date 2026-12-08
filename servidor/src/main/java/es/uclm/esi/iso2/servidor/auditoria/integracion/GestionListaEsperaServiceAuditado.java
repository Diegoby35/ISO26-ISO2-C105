package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosAltaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.DatosFiltroListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.IGestionListaEsperaService;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.administracion.listaespera.ResultadoListaEspera;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Decorador del CU28 y CU29 que audita las consultas, altas, retiradas y cambios de prioridad en lista de espera (CU35, D-22, D-29).
 */
public class GestionListaEsperaServiceAuditado implements IGestionListaEsperaService {

    static final String CASO_DE_USO = "CU28";
    static final String CASO_DE_USO_PRIORIDAD = "CU29";

    private final IGestionListaEsperaService servicio;
    private final IAuditoriaClinica auditoria;
    private final IListaEsperaRepository listaEsperaRepository;

    public GestionListaEsperaServiceAuditado(IGestionListaEsperaService servicio,
                                             IAuditoriaClinica auditoria,
                                             IListaEsperaRepository listaEsperaRepository) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
        this.auditoria = Objects.requireNonNull(auditoria, "La auditoría es obligatoria");
        this.listaEsperaRepository = Objects.requireNonNull(listaEsperaRepository, "El repositorio es obligatorio");
    }

    @Override
    public ResultadoListaEspera consultarListaEspera(String idAdministrativo, DatosFiltroListaEspera filtro) {
        ResultadoListaEspera resultado;
        try {
            resultado = servicio.consultarListaEspera(idAdministrativo, filtro);
        } catch (SecurityException e) {
            String pacienteFiltro = filtro == null ? null : filtro.idPaciente();
            registrar(idAdministrativo, pacienteFiltro, null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoEntradaListaEspera entrada : resultado.entradas()) {
            registrar(idAdministrativo, entrada.idPaciente(), entrada.idEntrada(),
                    OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoEntradaListaEspera anadirEntrada(String idAdministrativo, DatosAltaListaEspera datos) {
        try {
            ResultadoEntradaListaEspera res = servicio.anadirEntrada(idAdministrativo, datos);
            registrar(idAdministrativo, res.idPaciente(), res.idEntrada(),
                    OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException e) {
            String paciente = datos == null ? null : datos.idPaciente();
            registrar(idAdministrativo, paciente, null, OperacionClinica.CREAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    @Override
    public ResultadoEntradaListaEspera retirarEntrada(String idAdministrativo, String idEntrada) {
        try {
            ResultadoEntradaListaEspera res = servicio.retirarEntrada(idAdministrativo, idEntrada);
            registrar(idAdministrativo, res.idPaciente(), res.idEntrada(),
                    OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException e) {
            String paciente = listaEsperaRepository.buscarPorId(idEntrada)
                    .map(entrada -> entrada.idPaciente())
                    .orElse(null);
            registrar(idAdministrativo, paciente, idEntrada, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    @Override
    public ResultadoEntradaListaEspera modificarPrioridad(String idAdministrativo, String idEntrada,
                                                          Prioridad nuevaPrioridad, String motivoCambio) {
        try {
            ResultadoEntradaListaEspera res = servicio.modificarPrioridad(
                    idAdministrativo, idEntrada, nuevaPrioridad, motivoCambio);
            registrar(CASO_DE_USO_PRIORIDAD, idAdministrativo, res.idPaciente(), res.idEntrada(),
                    OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException e) {
            String paciente = listaEsperaRepository.buscarPorId(idEntrada)
                    .map(entrada -> entrada.idPaciente())
                    .orElse(null);
            registrar(CASO_DE_USO_PRIORIDAD, idAdministrativo, paciente, idEntrada,
                    OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, String idRecurso,
                           OperacionClinica operacion, ResultadoAcceso resultado) {
        registrar(CASO_DE_USO, idUsuario, idPaciente, idRecurso, operacion, resultado);
    }

    private void registrar(String casoDeUso, String idUsuario, String idPaciente, String idRecurso,
                           OperacionClinica operacion, ResultadoAcceso resultado) {
        auditoria.registrar(casoDeUso, idUsuario, idPaciente, TipoRecursoClinico.LISTA_ESPERA,
                idRecurso, operacion, resultado);
    }
}
