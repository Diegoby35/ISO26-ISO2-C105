package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.paciente.historial.IHistorialPruebasService;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoDetallePrueba;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.historial.ResultadoPruebaRealizada;

/**
 * Decorador del CU07 que audita las consultas del paciente a su historial de pruebas (CU35, D-22, D-38).
 *
 * <p>Que el paciente lea sus propios datos clínicos también es un acceso y queda trazado:</p>
 * <ul>
 *   <li>consultar el historial deja un CONSULTAR de la CITA por cada prueba mostrada;</li>
 *   <li>abrir una prueba con informe deja un CONSULTAR del INFORME vigente, y sin informe, de la CITA;</li>
 *   <li>los accesos rechazados por permisos quedan como DENEGADO. Al abrir una prueba, el paciente de la traza
 *       es el dueño de la cita (se lee del repositorio de citas, solo lectura), para que el CU35 muestre a quién
 *       se intentó acceder.</li>
 * </ul>
 * <p>Los errores de datos o de estado no son accesos y no se trazan.</p>
 */
public class HistorialPruebasServiceAuditado implements IHistorialPruebasService {

    static final String CASO_DE_USO = "CU07";

    private final IHistorialPruebasService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;

    public HistorialPruebasServiceAuditado(IHistorialPruebasService servicio, IAuditoriaClinica auditoria,
                                           ICitaRepository citas) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
    }

    @Override
    public ResultadoHistorialPruebas consultarHistorial(String idPaciente) {
        ResultadoHistorialPruebas resultado;
        try {
            resultado = servicio.consultarHistorial(idPaciente);
        } catch (SecurityException e) {
            auditoria.registrar(CASO_DE_USO, idPaciente, idPaciente, TipoRecursoClinico.CITA, null,
                    OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        for (ResultadoPruebaRealizada prueba : resultado.pruebas()) {
            auditoria.registrar(CASO_DE_USO, idPaciente, resultado.idPaciente(), TipoRecursoClinico.CITA,
                    prueba.idCita(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return resultado;
    }

    @Override
    public ResultadoDetallePrueba consultarPrueba(String idPaciente, String idCita) {
        ResultadoDetallePrueba detalle;
        try {
            detalle = servicio.consultarPrueba(idPaciente, idCita);
        } catch (SecurityException e) {
            String cita = idCita == null || idCita.isBlank() ? null : idCita.strip();
            String duenio = cita == null ? idPaciente
                    : citas.buscarPorId(cita).map(Cita::getIdPaciente).orElse(idPaciente);
            auditoria.registrar(CASO_DE_USO, idPaciente, duenio, TipoRecursoClinico.CITA, cita,
                    OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            throw e;
        }
        if (detalle.informeDisponible()) {
            auditoria.registrar(CASO_DE_USO, idPaciente, detalle.idPaciente(), TipoRecursoClinico.INFORME,
                    detalle.idInforme(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        } else {
            auditoria.registrar(CASO_DE_USO, idPaciente, detalle.idPaciente(), TipoRecursoClinico.CITA,
                    detalle.idCita(), OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO);
        }
        return detalle;
    }
}
