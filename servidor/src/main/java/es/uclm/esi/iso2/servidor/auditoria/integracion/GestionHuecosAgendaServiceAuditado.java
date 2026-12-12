package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.huecos.DatosAsignarHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.EntradaEsperandoHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.IGestionHuecosAgendaService;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoAsignacionHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;

/**
 * Decorador del CU30 que audita la consulta de entradas compatibles y la asignación de huecos (CU35, D-22).
 */
public class GestionHuecosAgendaServiceAuditado implements IGestionHuecosAgendaService {

    static final String CASO_DE_USO = "CU30";

    private final IGestionHuecosAgendaService servicio;
    private final IAuditoriaClinica auditoria;
    private final IListaEsperaRepository listaEsperaRepository;

    public GestionHuecosAgendaServiceAuditado(IGestionHuecosAgendaService servicio,
                                              IAuditoriaClinica auditoria,
                                              IListaEsperaRepository listaEsperaRepository) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
        this.auditoria = Objects.requireNonNull(auditoria, "La auditoría es obligatoria");
        this.listaEsperaRepository = Objects.requireNonNull(listaEsperaRepository, "El repositorio es obligatorio");
    }

    @Override
    public ResultadoHuecosAgenda consultarHuecosDisponibles(String idAdministrativo, Modalidad modalidadFiltro) {
        ResultadoHuecosAgenda resultado;
        try {
            resultado = servicio.consultarHuecosDisponibles(idAdministrativo, modalidadFiltro);
        } catch (SecurityException e) {
            registrar(idAdministrativo, null, TipoRecursoClinico.LISTA_ESPERA, null,
                    OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (EntradaEsperandoHueco entrada : resultado.entradasCompatibles()) {
            registrar(idAdministrativo, entrada.idPaciente(), TipoRecursoClinico.LISTA_ESPERA,
                    entrada.idEntrada(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoAsignacionHueco asignarHueco(String idAdministrativo, DatosAsignarHueco datos) {
        try {
            ResultadoAsignacionHueco res = servicio.asignarHueco(idAdministrativo, datos);
            registrar(idAdministrativo, res.idPaciente(), TipoRecursoClinico.CITA,
                    res.idCita(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
            registrar(idAdministrativo, res.idPaciente(), TipoRecursoClinico.LISTA_ESPERA,
                    res.idEntrada(), OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException e) {
            String idEntrada = datos == null ? null : datos.idEntrada();
            String paciente = idEntrada == null ? null
                    : listaEsperaRepository.buscarPorId(idEntrada).map(eEntrada -> eEntrada.idPaciente()).orElse(null);
            registrar(idAdministrativo, paciente, TipoRecursoClinico.LISTA_ESPERA,
                    idEntrada, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    private void registrar(String idUsuario, String idPaciente, TipoRecursoClinico recurso,
                           String idRecurso, OperacionClinica operacion, ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idUsuario, idPaciente, recurso, idRecurso, operacion, resultado);
    }
}
