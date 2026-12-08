package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;
import es.uclm.esi.iso2.servidor.seguimiento.EstadoPrescripcion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;

/**
 * Implementación del CU10 sobre el modelo compartido de prescripciones de seguimiento (CU12, D-28) y el catálogo
 * de pruebas (D-25). Solo lee: nunca guarda la prescripción ni crea citas (D-44).
 *
 * <p>Las revisiones se numeran desde 1 y la revisión n cae en {@code inicio + (n - 1) · intervalo}, la misma regla
 * que usan el CU12 y el CU13. Son pendientes las de hoy en adelante, según el {@link Clock}. Si el seguimiento tiene
 * un número de revisiones fijado se devuelven todas las pendientes; si no, solo las
 * {@value #PROXIMAS_REVISIONES_SIN_FIN} siguientes. Un seguimiento finalizado no tiene revisiones pendientes.</p>
 */
public class PlanSeguimientoServiceImpl implements IPlanSeguimientoService {

    /** Cuántas próximas revisiones se muestran de un seguimiento sin número de revisiones fijado. */
    public static final int PROXIMAS_REVISIONES_SIN_FIN = 4;
    /** Nombre que se muestra si el tipo de prueba ya no está en el catálogo. */
    static final String PRUEBA_SIN_TIPO = "Prueba de seguimiento";
    static final String CON_CONTRASTE = "La prueba se hace con contraste.";
    static final String CON_CONSENTIMIENTO = "Antes de la prueba tendrá que firmar el consentimiento informado.";

    /** Activos primero; dentro de cada grupo, el más reciente primero y, a igualdad, por identificador. */
    private static final Comparator<PrescripcionSeguimiento> ORDEN_DEL_PLAN = Comparator
            .comparing((PrescripcionSeguimiento p) -> p.estado() != EstadoPrescripcion.ACTIVA)
            .thenComparing(PrescripcionSeguimiento::fechaPrescripcion, Comparator.reverseOrder())
            .thenComparing(PrescripcionSeguimiento::idPrescripcion);

    private final IControlAccesoPaciente controlAcceso;
    private final IPrescripcionSeguimientoRepository prescripciones;
    private final ICatalogoPruebas catalogo;
    private final Clock reloj;

    public PlanSeguimientoServiceImpl(IControlAccesoPaciente controlAcceso,
                                      IPrescripcionSeguimientoRepository prescripciones,
                                      ICatalogoPruebas catalogo, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.prescripciones = Objects.requireNonNull(prescripciones, "El repositorio de prescripciones es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoPlanSeguimiento consultarPlan(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar su plan de seguimiento.");
        }
        LocalDate hoy = LocalDate.now(reloj);
        List<ResultadoSeguimiento> seguimientos = prescripciones.buscarPorPaciente(idPaciente).stream()
                .sorted(ORDEN_DEL_PLAN)
                .map(prescripcion -> aResultado(prescripcion, hoy))
                .toList();
        return new ResultadoPlanSeguimiento(idPaciente, seguimientos);
    }

    private ResultadoSeguimiento aResultado(PrescripcionSeguimiento p, LocalDate hoy) {
        Optional<TipoPrueba> tipo = catalogo.buscarPorCodigo(p.codigoTipoPrueba());
        List<RevisionPrevista> proximas = p.estado() == EstadoPrescripcion.ACTIVA
                ? revisionesPendientes(p.periodicidad(), p.fechaInicio(), hoy)
                : List.of();
        return new ResultadoSeguimiento(p.idPrescripcion(),
                tipo.map(TipoPrueba::nombre).orElse(PRUEBA_SIN_TIPO),
                tipo.map(TipoPrueba::modalidad).map(Enum::name).orElse(null),
                p.motivo(), p.observaciones(), p.periodicidad(), p.fechaInicio(), p.estado(),
                tipo.map(TipoPrueba::requisitos).map(PlanSeguimientoServiceImpl::indicaciones).orElse(List.of()),
                proximas);
    }

    /** Revisiones de hoy en adelante, numeradas desde 1 en el conjunto del seguimiento. */
    static List<RevisionPrevista> revisionesPendientes(Periodicidad periodicidad, LocalDate inicio, LocalDate hoy) {
        int maximo = periodicidad.esIndefinida() ? PROXIMAS_REVISIONES_SIN_FIN : periodicidad.numeroRevisiones();
        List<RevisionPrevista> revisiones = new ArrayList<>();
        long k = 0;
        while (revisiones.size() < maximo && (periodicidad.esIndefinida() || k < periodicidad.numeroRevisiones())) {
            LocalDate fecha = periodicidad.unidad().sumar(inicio, k * periodicidad.intervalo());
            if (!fecha.isBefore(hoy)) {
                revisiones.add(new RevisionPrevista((int) k + 1, fecha));
            }
            k++;
        }
        return List.copyOf(revisiones);
    }

    /** Indicaciones claras para el paciente a partir de los requisitos del catálogo, sin repetir vacíos. */
    static List<String> indicaciones(RequisitosPrueba requisitos) {
        List<String> lista = new ArrayList<>();
        if (!requisitos.preparacionPrevia().isBlank()) {
            lista.add(requisitos.preparacionPrevia().strip());
        }
        if (requisitos.requiereContraste()) {
            lista.add(CON_CONTRASTE);
        }
        if (requisitos.requiereConsentimiento()) {
            lista.add(CON_CONSENTIMIENTO);
        }
        if (!requisitos.requisitosSeguridad().isBlank()) {
            lista.add(requisitos.requisitosSeguridad().strip());
        }
        return List.copyOf(lista);
    }
}
