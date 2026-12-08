package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FiltroInformes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.IConsultaInformesService;
import es.uclm.esi.iso2.servidor.medico.consultainformes.InformeConsultado;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResultadoImagenes;
import es.uclm.esi.iso2.servidor.medico.consultainformes.ResumenInforme;

/**
 * Decorador del CU19 que audita los accesos del médico a informes e imágenes (CU35 D-22, CU19 D-42). Implementa
 * el mismo contrato y delega en el servicio real, así que el CU19 no depende de la auditoría.
 *
 * <p>Todo es CONSULTAR. Buscar deja una traza PERMITIDO por cada informe devuelto (como la consulta de
 * solicitudes del CU15); abrir un informe, una sobre el INFORME vigente; ver las imágenes, una sobre el
 * ESTUDIO_IMAGEN (con su UID) si el PACS lo devuelve. Si el PACS no responde o no tiene el estudio, no se ha visto
 * ningún dato clínico y no se traza. Si se rechaza por permisos se registra DENEGADO: sobre el paciente del filtro
 * al buscar y, al abrir una prueba, sobre su cita, cuyo paciente solo se consulta después de denegar. Los errores
 * de datos o de estado no se trazan.</p>
 */
public class ConsultaInformesServiceAuditado implements IConsultaInformesService {

    static final String CASO_DE_USO = "CU19";

    private final IConsultaInformesService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public ConsultaInformesServiceAuditado(IConsultaInformesService servicio, IAuditoriaClinica auditoria,
                                           ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public List<ResumenInforme> buscarInformes(String idMedico, FiltroInformes filtro) {
        List<ResumenInforme> resultado;
        try {
            resultado = servicio.buscarInformes(idMedico, filtro);
        } catch (SecurityException e) {
            registrar(idMedico, filtro == null ? null : filtro.idPaciente(), TipoRecursoClinico.INFORME, null,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResumenInforme informe : resultado) {
            registrar(idMedico, informe.idPaciente(), TipoRecursoClinico.INFORME, informe.idInforme(),
                    ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public InformeConsultado consultarInforme(String idMedico, String idCita) {
        try {
            InformeConsultado consultado = servicio.consultarInforme(idMedico, idCita);
            registrar(idMedico, consultado.resumen().idPaciente(), TipoRecursoClinico.INFORME,
                    consultado.resumen().idInforme(), ResultadoAcceso.PERMITIDO);
            return consultado;
        } catch (SecurityException e) {
            registrarDenegado(idMedico, idCita);
            throw e;
        }
    }

    @Override
    public ResultadoImagenes consultarImagenes(String idMedico, String idCita) {
        try {
            ResultadoImagenes resultado = servicio.consultarImagenes(idMedico, idCita);
            if (resultado.hayEstudio()) {
                registrar(idMedico, resultado.resumen().idPaciente(), TipoRecursoClinico.ESTUDIO_IMAGEN,
                        resultado.estudio().uidEstudio(), ResultadoAcceso.PERMITIDO);
            }
            return resultado;
        } catch (SecurityException e) {
            registrarDenegado(idMedico, idCita);
            throw e;
        }
    }

    /** El catálogo no es un dato clínico: no se audita. */
    @Override
    public List<TipoPrueba> tiposDePrueba() {
        return servicio.tiposDePrueba();
    }

    /** Ya denegado, consulta (solo lectura) de qué paciente era la cita para dejar la traza completa. */
    private void registrarDenegado(String idMedico, String idCita) {
        String cita = idCita == null || idCita.isBlank() ? null : idCita.strip();
        String paciente = cita == null ? null : citas.buscarPorId(cita).map(Cita::getIdPaciente).orElse(null);
        registrar(idMedico, paciente, TipoRecursoClinico.CITA, cita, ResultadoAcceso.DENEGADO);
    }

    private void registrar(String idMedico, String idPaciente, TipoRecursoClinico recurso, String idRecurso,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, recurso, idRecurso, OperacionClinica.CONSULTAR,
                resultado);
    }
}
