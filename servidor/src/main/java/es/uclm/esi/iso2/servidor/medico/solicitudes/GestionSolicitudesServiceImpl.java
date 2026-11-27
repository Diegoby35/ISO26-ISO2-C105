package es.uclm.esi.iso2.servidor.medico.solicitudes;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Lógica del CU14 (D-19): el médico consulta sus solicitudes y modifica o elimina las pendientes.
 * El orden de las comprobaciones es siempre permisos, datos y estado, y solo se guarda al final, para
 * que una operación rechazada no altere nada.
 */
public class GestionSolicitudesServiceImpl implements IGestionSolicitudesService {

    /** De la más reciente a la más antigua; a igual fecha, por identificador, para que el orden sea estable. */
    private static final Comparator<SolicitudPruebaDiagnostica> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(SolicitudPruebaDiagnostica::fechaSolicitud).reversed()
                    .thenComparing(SolicitudPruebaDiagnostica::idSolicitud);

    private final IControlAccesoMedico controlAcceso;
    private final ICatalogoPruebas catalogoPruebas;
    private final ISolicitudRepository repositorio;

    public GestionSolicitudesServiceImpl(IControlAccesoMedico controlAcceso,
                                         ICatalogoPruebas catalogoPruebas,
                                         ISolicitudRepository repositorio) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas);
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    @Override
    public List<ResultadoGestionSolicitud> consultarSolicitudes(String idMedico) {
        comprobarMedico(idMedico);
        return repositorio.buscarPorMedico(idMedico).stream()
                .sorted(MAS_RECIENTE_PRIMERO)
                .map(this::aResultado)
                .toList();
    }

    @Override
    public ResultadoGestionSolicitud consultarSolicitud(String idMedico, String idSolicitud) {
        comprobarMedico(idMedico);
        return aResultado(solicitudDelMedico(idMedico, idSolicitud));
    }

    @Override
    public ResultadoGestionSolicitud modificarSolicitud(String idMedico, DatosModificacionSolicitud datos) {
        comprobarMedico(idMedico);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la modificación son obligatorios.");
        }
        SolicitudPruebaDiagnostica actual = solicitudDelMedico(idMedico, datos.idSolicitud());
        exigir(datos.codigoTipoPrueba(), "tipo de prueba");
        exigir(datos.indicacionClinica(), "indicación clínica");
        exigir(datos.justificacion(), "justificación");
        if (datos.prioridad() == null) {
            throw new IllegalArgumentException("La prioridad es obligatoria (urgente, preferente u ordinaria).");
        }
        TipoPrueba tipo = catalogoPruebas.buscarPorCodigo(datos.codigoTipoPrueba())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El tipo de prueba " + datos.codigoTipoPrueba() + " no está en el catálogo."));
        comprobarPendiente(actual, "modificar");

        SolicitudPruebaDiagnostica modificada = new SolicitudPruebaDiagnostica(
                actual.idSolicitud(),
                actual.idPaciente(),
                actual.idMedicoPrescriptor(),
                tipo.codigo(),
                datos.indicacionClinica().strip(),
                datos.justificacion().strip(),
                datos.prioridad(),
                actual.fechaSolicitud(),
                actual.estado());
        repositorio.guardar(modificada);
        return aResultado(modificada);
    }

    @Override
    public ResultadoGestionSolicitud eliminarSolicitud(String idMedico, String idSolicitud) {
        comprobarMedico(idMedico);
        SolicitudPruebaDiagnostica actual = solicitudDelMedico(idMedico, idSolicitud);
        comprobarPendiente(actual, "eliminar");

        SolicitudPruebaDiagnostica cancelada = actual.conEstado(EstadoSolicitud.CANCELADA);
        repositorio.guardar(cancelada);
        return aResultado(cancelada);
    }

    @Override
    public List<TipoPrueba> consultarCatalogo() {
        return catalogoPruebas.listarTipos();
    }

    /** Lo primero de cada operación: no se procesa nada de quien no es médico. */
    private void comprobarMedico(String idMedico) {
        if (estaVacio(idMedico) || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException("Solo un médico autorizado puede gestionar solicitudes de pruebas.");
        }
    }

    /**
     * La solicitud debe existir y haberla prescrito este médico. Se da el mismo error en los dos casos
     * para no revelar qué solicitudes existen (como el paciente en la D-11).
     */
    private SolicitudPruebaDiagnostica solicitudDelMedico(String idMedico, String idSolicitud) {
        return repositorio.buscarPorId(idSolicitud)
                .filter(s -> s.idMedicoPrescriptor().equals(idMedico))
                .orElseThrow(() -> new SecurityException("La solicitud indicada no existe o no es suya."));
    }

    /** Solo las solicitudes pendientes se pueden modificar o eliminar (D-19). */
    private static void comprobarPendiente(SolicitudPruebaDiagnostica solicitud, String operacion) {
        if (!esGestionable(solicitud)) {
            throw new IllegalStateException("No se puede " + operacion + " la solicitud " + solicitud.idSolicitud()
                    + " porque está " + solicitud.estado() + "; solo se gestionan las solicitudes PENDIENTE.");
        }
    }

    private static boolean esGestionable(SolicitudPruebaDiagnostica solicitud) {
        return solicitud.estado() == EstadoSolicitud.PENDIENTE;
    }

    private ResultadoGestionSolicitud aResultado(SolicitudPruebaDiagnostica s) {
        String nombreTipo = catalogoPruebas.buscarPorCodigo(s.codigoTipoPrueba())
                .map(TipoPrueba::nombre)
                .orElse(s.codigoTipoPrueba());
        return new ResultadoGestionSolicitud(s.idSolicitud(), s.idPaciente(), s.codigoTipoPrueba(), nombreTipo,
                s.indicacionClinica(), s.justificacion(), s.prioridad(), s.fechaSolicitud(), s.estado(),
                esGestionable(s));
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
