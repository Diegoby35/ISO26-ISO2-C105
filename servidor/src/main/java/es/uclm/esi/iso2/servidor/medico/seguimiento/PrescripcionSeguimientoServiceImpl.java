package es.uclm.esi.iso2.servidor.medico.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.paciente.IRegistroPacientes;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.MotivoSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;

/**
 * Lógica del CU12 (D-28): comprueba permisos, valida los datos y la periodicidad y registra la
 * prescripción. El orden de las comprobaciones es médico autorizado, datos, paciente a su cargo y catálogo;
 * solo se guarda al final.
 */
public class PrescripcionSeguimientoServiceImpl implements IPrescripcionSeguimientoService {

    /** Longitud máxima de las observaciones. */
    public static final int MAX_OBSERVACIONES = 1000;
    /** Cuántas próximas fechas previstas se devuelven al cliente. */
    public static final int PROXIMAS_FECHAS = 3;

    private static final String SIN_PERMISOS = "Solo un médico autorizado puede prescribir pruebas de seguimiento.";
    private static final String PACIENTE_AJENO = "El paciente indicado no existe o no está a cargo de este médico.";

    private final IControlAccesoMedico controlAcceso;
    private final IRegistroPacientes registroPacientes;
    private final ICatalogoPruebas catalogoPruebas;
    private final IPrescripcionSeguimientoRepository repositorio;
    private final Clock reloj;

    public PrescripcionSeguimientoServiceImpl(IControlAccesoMedico controlAcceso,
                                              IRegistroPacientes registroPacientes,
                                              ICatalogoPruebas catalogoPruebas,
                                              IPrescripcionSeguimientoRepository repositorio,
                                              Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.registroPacientes = Objects.requireNonNull(registroPacientes);
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoPrescripcion prescribir(String idMedico, DatosPrescripcion datos) {
        // 1. Permisos: lo primero, para no procesar nada de quien no es médico (CA4)
        comprobarMedico(idMedico);
        // 2. Datos y periodicidad explícita (D-07)
        Periodicidad periodicidad = validarDatos(datos);
        // 3. Paciente a cargo del médico (D-11), con el mismo error si no existe
        comprobarPacienteACargo(datos.idPaciente(), idMedico);
        // 4. Tipo de prueba del catálogo
        TipoPrueba tipo = catalogoPruebas.buscarPorCodigo(datos.codigoTipoPrueba().strip())
                .orElseThrow(() -> new IllegalArgumentException("El tipo de prueba indicado no está en el catálogo."));
        // 5. Registro vinculado al paciente y al médico responsable, ACTIVA para alimentar futuras citas (CA2, CA3)
        PrescripcionSeguimiento prescripcion = new PrescripcionSeguimiento(
                "PSG-" + UUID.randomUUID(),
                datos.idPaciente(),
                idMedico,
                tipo.codigo(),
                datos.motivo(),
                datos.observaciones() == null ? "" : datos.observaciones().strip(),
                periodicidad,
                datos.fechaInicio(),
                LocalDateTime.now(reloj),
                EstadoPrescripcion.ACTIVA);
        repositorio.guardar(prescripcion);
        return aResultado(prescripcion);
    }

    @Override
    public List<ResultadoPrescripcion> consultarPorPaciente(String idMedico, String idPaciente) {
        comprobarMedico(idMedico);
        if (estaVacio(idPaciente)) {
            throw new IllegalArgumentException("El campo 'paciente' es obligatorio.");
        }
        comprobarPacienteACargo(idPaciente, idMedico);
        return repositorio.buscarPorPaciente(idPaciente).stream()
                .sorted(Comparator.comparing(PrescripcionSeguimiento::fechaPrescripcion).reversed()
                        .thenComparing(PrescripcionSeguimiento::idPrescripcion))
                .map(this::aResultado)
                .toList();
    }

    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return catalogoPruebas.listarTipos();
    }

    private void comprobarMedico(String idMedico) {
        if (estaVacio(idMedico) || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException(SIN_PERMISOS);
        }
    }

    private void comprobarPacienteACargo(String idPaciente, String idMedico) {
        if (!registroPacientes.existePaciente(idPaciente)
                || !registroPacientes.esPacienteDelMedico(idPaciente, idMedico)) {
            throw new SecurityException(PACIENTE_AJENO);
        }
    }

    private Periodicidad validarDatos(DatosPrescripcion datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la prescripción son obligatorios.");
        }
        exigir(datos.idPaciente(), "paciente");
        exigir(datos.codigoTipoPrueba(), "tipo de prueba");
        if (datos.motivo() == null) {
            throw new IllegalArgumentException("El motivo del seguimiento es obligatorio.");
        }
        if (datos.motivo() == MotivoSeguimiento.OTRO && estaVacio(datos.observaciones())) {
            throw new IllegalArgumentException("Con el motivo OTRO hay que explicar el seguimiento en las observaciones.");
        }
        if (datos.observaciones() != null && datos.observaciones().strip().length() > MAX_OBSERVACIONES) {
            throw new IllegalArgumentException(
                    "Las observaciones no pueden superar " + MAX_OBSERVACIONES + " caracteres.");
        }
        if (datos.intervalo() == null) {
            throw new IllegalArgumentException("El intervalo de la periodicidad es obligatorio.");
        }
        Periodicidad periodicidad = new Periodicidad(datos.intervalo(), datos.unidad(), datos.numeroRevisiones());
        if (datos.fechaInicio() == null) {
            throw new IllegalArgumentException("La fecha de la primera revisión es obligatoria.");
        }
        if (datos.fechaInicio().isBefore(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("La fecha de la primera revisión no puede ser pasada.");
        }
        return periodicidad;
    }

    private ResultadoPrescripcion aResultado(PrescripcionSeguimiento p) {
        String nombre = catalogoPruebas.buscarPorCodigo(p.codigoTipoPrueba())
                .map(TipoPrueba::nombre).orElse(p.codigoTipoPrueba());
        List<LocalDate> proximas = p.estado() == EstadoPrescripcion.ACTIVA
                ? p.periodicidad().fechasPrevistas(p.fechaInicio(), LocalDate.now(reloj), PROXIMAS_FECHAS)
                : List.of();
        return new ResultadoPrescripcion(p.idPrescripcion(), p.idPaciente(), p.idMedicoPrescriptor(),
                p.codigoTipoPrueba(), nombre, p.motivo(), p.observaciones(), p.periodicidad(), p.fechaInicio(),
                p.fechaPrescripcion(), p.estado(), proximas);
    }

    private static void exigir(String valor, String campo) {
        if (estaVacio(valor)) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio.");
        }
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
