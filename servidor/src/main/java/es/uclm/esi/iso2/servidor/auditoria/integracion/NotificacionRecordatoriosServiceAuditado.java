package es.uclm.esi.iso2.servidor.auditoria.integracion;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoProgramacionRecordatorios;

import java.util.List;
import java.util.Objects;

/** Decorador de auditoría clínica (D-22) para el CU05 - Notificaciones y recordatorios de citas. */
public class NotificacionRecordatoriosServiceAuditado implements INotificacionRecordatoriosService {

    private static final String CU = "CU05";
    private static final String USUARIO_SISTEMA = "SISTEMA";

    private final INotificacionRecordatoriosService delegado;
    private final IAuditoriaClinica auditoria;

    public NotificacionRecordatoriosServiceAuditado(
            INotificacionRecordatoriosService delegado, IAuditoriaClinica auditoria) {
        this.delegado = Objects.requireNonNull(delegado);
        this.auditoria = Objects.requireNonNull(auditoria);
    }

    @Override
    public ResultadoNotificacionCita programarRecordatorioSegunAntelacion(
            String idCita, int antelacionHoras, CanalNotificacion canal) {
        ResultadoNotificacionCita res = delegado.programarRecordatorioSegunAntelacion(idCita, antelacionHoras, canal);
        auditoria.registrar(CU, USUARIO_SISTEMA, res.idPaciente(), TipoRecursoClinico.NOTIFICACION_CITA,
                res.idNotificacion(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
        return res;
    }

    @Override
    public ResultadoInstruccionesPreparacion obtenerInstruccionesAsociadas(String idCita) {
        ResultadoInstruccionesPreparacion res = delegado.obtenerInstruccionesAsociadas(idCita);
        auditoria.registrar(CU, USUARIO_SISTEMA, res.idPaciente(), TipoRecursoClinico.CITA,
                res.idCita(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        return res;
    }

    @Override
    public ResultadoNotificacionCita remitirNotificacionAlCanal(String idNotificacion) {
        ResultadoNotificacionCita res = delegado.remitirNotificacionAlCanal(idNotificacion);
        auditoria.registrar(CU, USUARIO_SISTEMA, res.idPaciente(), TipoRecursoClinico.NOTIFICACION_CITA,
                res.idNotificacion(), OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
        return res;
    }

    @Override
    public ResultadoProgramacionRecordatorios procesarRecordatoriosPendientes(
            int antelacionHorasPorDefecto, CanalNotificacion canalPorDefecto) {
        ResultadoProgramacionRecordatorios res =
                delegado.procesarRecordatoriosPendientes(antelacionHorasPorDefecto, canalPorDefecto);
        for (ResultadoNotificacionCita notif : res.notificacionesProcesadas()) {
            auditoria.registrar(CU, USUARIO_SISTEMA, notif.idPaciente(), TipoRecursoClinico.NOTIFICACION_CITA,
                    notif.idNotificacion(), OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO);
        }
        return res;
    }

    @Override
    public List<ResultadoNotificacionCita> recibirRecordatorios(String idSolicitante, String idPaciente) {
        try {
            List<ResultadoNotificacionCita> lista = delegado.recibirRecordatorios(idSolicitante, idPaciente);
            if (lista.isEmpty()) {
                auditoria.registrar(CU, idSolicitante, idPaciente, TipoRecursoClinico.NOTIFICACION_CITA,
                        null, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
            } else {
                for (ResultadoNotificacionCita notif : lista) {
                    auditoria.registrar(CU, idSolicitante, idPaciente, TipoRecursoClinico.NOTIFICACION_CITA,
                            notif.idNotificacion(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
                }
            }
            return lista;
        } catch (SecurityException ex) {
            auditoria.registrar(CU, idSolicitante, idPaciente, TipoRecursoClinico.NOTIFICACION_CITA,
                    null, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw ex;
        }
    }

    @Override
    public ResultadoNotificacionCita marcarComoLeida(String idSolicitante, String idNotificacion) {
        try {
            ResultadoNotificacionCita res = delegado.marcarComoLeida(idSolicitante, idNotificacion);
            auditoria.registrar(CU, idSolicitante, res.idPaciente(), TipoRecursoClinico.NOTIFICACION_CITA,
                    res.idNotificacion(), OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException ex) {
            auditoria.registrar(CU, idSolicitante, null, TipoRecursoClinico.NOTIFICACION_CITA,
                    idNotificacion, OperacionClinica.MODIFICAR, ResultadoAcceso.DENEGADO);
            throw ex;
        }
    }

    @Override
    public ResultadoInstruccionesPreparacion consultarInstruccionesPreparacion(
            String idSolicitante, String idPaciente, String idCita) {
        try {
            ResultadoInstruccionesPreparacion res =
                    delegado.consultarInstruccionesPreparacion(idSolicitante, idPaciente, idCita);
            auditoria.registrar(CU, idSolicitante, idPaciente, TipoRecursoClinico.CITA,
                    idCita, OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
            return res;
        } catch (SecurityException ex) {
            auditoria.registrar(CU, idSolicitante, idPaciente, TipoRecursoClinico.CITA,
                    idCita, OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw ex;
        }
    }
}