package es.uclm.esi.iso2.servidor.auditoria.integracion;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.medico.informes.DatosInforme;
import es.uclm.esi.iso2.servidor.medico.informes.ICreacionInformesService;
import es.uclm.esi.iso2.servidor.medico.informes.ResultadoInforme;

/**
 * Decorador del CU18 que audita cada acceso del médico al informe de una prueba (CU35 D-22, CU18 D-23).
 * Implementa el mismo contrato y delega en el servicio real, así que el CU18 no depende de la auditoría.
 *
 * <p>Abrir la prueba es CONSULTAR: del INFORME si ya tiene alguno y, si no, de la CITA (solo se leen la cita
 * y su realización). Guardar el primer borrador o crear una nueva versión es CREAR; guardar un borrador que
 * ya existía o firmarlo es MODIFICAR, siempre del INFORME afectado. Para distinguir el primer borrador de una
 * actualización usa el resultado del servicio ({@code versionCreada}): el decorador nunca lee el informe antes
 * de que el servicio autorice la operación. La traza nunca copia el contenido clínico del informe. Si se
 * rechaza por permisos se registra como DENEGADO; solo entonces, y ya denegada, consulta (solo lectura) la
 * cita y la versión actual para saber de qué paciente e informe era, como los decoradores de la D-22. Los
 * errores de datos o de estado no se trazan.
 */
public class CreacionInformesServiceAuditado implements ICreacionInformesService {

    static final String CASO_DE_USO = "CU18";

    private final ICreacionInformesService servicio;
    private final IAuditoriaClinica auditoria;
    private final ICitaRepository citas;
    private final IInformeRepository informes;

    public CreacionInformesServiceAuditado(ICreacionInformesService servicio, IAuditoriaClinica auditoria,
                                           ICitaRepository citas, IInformeRepository informes) {
        this.servicio = Objects.requireNonNull(servicio);
        this.auditoria = Objects.requireNonNull(auditoria);
        this.citas = Objects.requireNonNull(citas);
        this.informes = Objects.requireNonNull(informes);
    }

    /**
     * Abrir una prueba que ya tiene informe es leer el informe (INFORME, con su versión más reciente); si
     * todavía no tiene, solo se leen la cita y su realización (CITA, con el identificador de la cita).
     */
    @Override
    public ResultadoInforme consultarPrueba(String idMedico, String idCita) {
        try {
            ResultadoInforme resultado = servicio.consultarPrueba(idMedico, idCita);
            registrarConsulta(idMedico, resultado.idPaciente(), resultado.idCita(), resultado.actual(),
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            registrarConsulta(idMedico, pacienteDe(idCita), idCita, actual(idCita), ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    /**
     * CREAR o MODIFICAR lo dice el propio resultado del servicio ({@code versionCreada}), que lo decide dentro de
     * su bloqueo y después de autorizar. El decorador no lee el informe antes de que el servicio autorice; solo
     * si la operación se deniega, consulta después qué había para dejar la traza completa (D-23).
     */
    @Override
    public ResultadoInforme guardarBorrador(String idMedico, DatosInforme datos) {
        String idCita = datos == null ? null : datos.idCita();
        try {
            ResultadoInforme resultado = servicio.guardarBorrador(idMedico, datos);
            registrar(idMedico, resultado.idPaciente(), resultado.actual().idInforme(),
                    resultado.versionCreada() ? OperacionClinica.CREAR : OperacionClinica.MODIFICAR,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            Informe actual = actual(idCita);
            OperacionClinica intento = actual == null || actual.firmado()
                    ? OperacionClinica.CREAR : OperacionClinica.MODIFICAR;
            registrar(idMedico, pacienteDe(idCita), actual == null ? null : actual.idInforme(), intento,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    @Override
    public ResultadoInforme firmarInforme(String idMedico, String idCita) {
        return auditar(idMedico, idCita, OperacionClinica.MODIFICAR, () -> servicio.firmarInforme(idMedico, idCita));
    }

    @Override
    public ResultadoInforme crearNuevaVersion(String idMedico, String idCita) {
        return auditar(idMedico, idCita, OperacionClinica.CREAR, () -> servicio.crearNuevaVersion(idMedico, idCita));
    }

    private ResultadoInforme auditar(String idMedico, String idCita, OperacionClinica operacion,
                                     Supplier<ResultadoInforme> llamada) {
        try {
            ResultadoInforme resultado = llamada.get();
            Informe actual = resultado.actual();
            registrar(idMedico, resultado.idPaciente(), actual == null ? null : actual.idInforme(), operacion,
                    ResultadoAcceso.PERMITIDO);
            return resultado;
        } catch (SecurityException e) {
            Informe actual = actual(idCita);
            registrar(idMedico, pacienteDe(idCita), actual == null ? null : actual.idInforme(), operacion,
                    ResultadoAcceso.DENEGADO);
            throw e;
        }
    }

    /** Versión más reciente del informe de la cita (solo lectura); null si no hay. */
    private Informe actual(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            return null;
        }
        List<Informe> versiones = informes.buscarPorCita(idCita.strip());
        return versiones.isEmpty() ? null : versiones.get(versiones.size() - 1);
    }

    private String pacienteDe(String idCita) {
        return idCita == null || idCita.isBlank() ? null
                : citas.buscarPorId(idCita.strip()).map(Cita::getIdPaciente).orElse(null);
    }

    private void registrarConsulta(String idMedico, String idPaciente, String idCita, Informe informe,
                                   ResultadoAcceso resultado) {
        if (informe == null) {
            auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.CITA, idCita,
                    OperacionClinica.CONSULTAR, resultado);
        } else {
            registrar(idMedico, idPaciente, informe.idInforme(), OperacionClinica.CONSULTAR, resultado);
        }
    }

    private void registrar(String idMedico, String idPaciente, String idInforme, OperacionClinica operacion,
                           ResultadoAcceso resultado) {
        auditoria.registrar(CASO_DE_USO, idMedico, idPaciente, TipoRecursoClinico.INFORME, idInforme, operacion,
                resultado);
    }
}
