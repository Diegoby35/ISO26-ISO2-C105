package es.uclm.esi.iso2.servidor.medico.estadisticas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.EsperaPorPrioridad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenAdherencia;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.Periodicidad;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Implementación del CU22 (D-51). Solo lee los modelos compartidos: las solicitudes del médico (CU11), sus citas
 * (CU25), las realizaciones (CU20), las prescripciones de seguimiento (CU12) y el catálogo (CU32). No guarda nada
 * en ningún repositorio.
 *
 * <ul>
 *   <li>El periodo y los filtros de tipo y prioridad se aplican a la fecha y a los datos de la solicitud.</li>
 *   <li>La cita de una solicitud es la primera no cancelada que la lleva; la realización es la registrada en el
 *       CU20 o, si no hay registro, la fecha de la cita realizada.</li>
 *   <li>Adherencia: una revisión prevista de una prescripción activa del médico, que vence en el periodo y no
 *       después de hoy, está cumplida si el paciente tiene una prueba realizada del mismo tipo entre su fecha
 *       prevista y la de la revisión siguiente. La prioridad no se aplica al seguimiento.</li>
 * </ul>
 */
public class EstadisticasSolicitudesServiceImpl implements IEstadisticasSolicitudesService {

    /** Periodo máximo: un año (366 días contando los dos extremos en un año bisiesto), como en el CU31. */
    public static final int MAX_DIAS_PERIODO = 366;

    private final IControlAccesoMedico controlAcceso;
    private final ISolicitudRepository solicitudes;
    private final ICitaRepository citas;
    private final IRealizacionRepository realizaciones;
    private final IPrescripcionSeguimientoRepository prescripciones;
    private final ICatalogoPruebas catalogo;
    private final Clock reloj;

    public EstadisticasSolicitudesServiceImpl(IControlAccesoMedico controlAcceso, ISolicitudRepository solicitudes,
                                              ICitaRepository citas, IRealizacionRepository realizaciones,
                                              IPrescripcionSeguimientoRepository prescripciones,
                                              ICatalogoPruebas catalogo, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.realizaciones = Objects.requireNonNull(realizaciones, "El repositorio de realizaciones es obligatorio");
        this.prescripciones = Objects.requireNonNull(prescripciones,
                "El repositorio de prescripciones es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoEstadisticasSolicitudes consultarEstadisticas(String idMedico, DatosFiltroEstadisticas filtro) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico.strip())) {
            throw new SecurityException("Solo un médico autorizado puede consultar sus estadísticas.");
        }
        String medico = idMedico.strip();
        Filtros filtros = validar(filtro);
        LocalDateTime ahora = LocalDateTime.now(reloj);

        List<Solicitud> delPeriodo = solicitudes.buscarPorMedico(medico).stream()
                .filter(s -> medico.equals(s.idMedicoPrescriptor()))
                .filter(filtros::admite)
                .sorted(Comparator.comparing(SolicitudPruebaDiagnostica::fechaSolicitud)
                        .thenComparing(SolicitudPruebaDiagnostica::idSolicitud))
                .map(this::conSuCita)
                .toList();

        return new ResultadoEstadisticasSolicitudes(filtros.desde(), filtros.hasta(), filtros.codigoTipo(),
                filtros.prioridad(), ahora, resumen(delPeriodo), esperas(delPeriodo, ahora.toLocalDate()),
                usoRecursos(delPeriodo), adherencia(medico, filtros, ahora.toLocalDate()));
    }

    @Override
    public List<TipoPrueba> tiposDePrueba() {
        return catalogo.listarTipos();
    }

    private Filtros validar(DatosFiltroEstadisticas filtro) {
        if (filtro == null || filtro.desde() == null || filtro.hasta() == null) {
            throw new IllegalArgumentException("Indique el periodo de las estadísticas (desde y hasta).");
        }
        if (filtro.desde().isAfter(filtro.hasta())) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la de fin.");
        }
        if (ChronoUnit.DAYS.between(filtro.desde(), filtro.hasta()) + 1 > MAX_DIAS_PERIODO) {
            throw new IllegalArgumentException("El periodo puede ser como mucho de un año.");
        }
        String codigo = filtro.codigoTipoPrueba() == null || filtro.codigoTipoPrueba().isBlank()
                ? null : filtro.codigoTipoPrueba().strip();
        if (codigo != null && catalogo.buscarPorCodigo(codigo).isEmpty()) {
            throw new IllegalArgumentException("El tipo de prueba indicado no existe en el catálogo.");
        }
        return new Filtros(filtro.desde(), filtro.hasta(), codigo, filtro.prioridad());
    }

    /** Une la solicitud con su cita (la primera no cancelada) y la fecha en que se realizó la prueba. */
    private Solicitud conSuCita(SolicitudPruebaDiagnostica solicitud) {
        Optional<Cita> cita = citas.buscarPorPaciente(solicitud.idPaciente()).stream()
                .filter(c -> solicitud.idSolicitud().equals(c.getIdSolicitud()))
                .filter(c -> c.getEstado() != EstadoCita.CANCELADA)
                .min(Comparator.comparing(Cita::getFechaHora).thenComparing(Cita::getId));
        LocalDateTime realizada = cita.filter(c -> c.getEstado() == EstadoCita.REALIZADA)
                .map(this::fechaRealizacion).orElse(null);
        return new Solicitud(solicitud, cita.map(Cita::getFechaHora).orElse(null), realizada);
    }

    private LocalDateTime fechaRealizacion(Cita cita) {
        return realizaciones.buscarPorCita(cita.getId()).map(RegistroRealizacion::fechaHora)
                .orElse(cita.getFechaHora());
    }

    private static ResumenSolicitudes resumen(List<Solicitud> delPeriodo) {
        Map<EstadoSolicitud, Integer> cuenta = new LinkedHashMap<>();
        for (Solicitud s : delPeriodo) {
            cuenta.merge(s.datos().estado(), 1, Integer::sum);
        }
        return new ResumenSolicitudes(cuenta.getOrDefault(EstadoSolicitud.PENDIENTE, 0),
                cuenta.getOrDefault(EstadoSolicitud.CITADA, 0), cuenta.getOrDefault(EstadoSolicitud.REALIZADA, 0),
                cuenta.getOrDefault(EstadoSolicitud.INFORMADA, 0), cuenta.getOrDefault(EstadoSolicitud.CANCELADA, 0));
    }

    private static List<EsperaPorPrioridad> esperas(List<Solicitud> delPeriodo, LocalDate hoy) {
        List<EsperaPorPrioridad> esperas = new ArrayList<>();
        for (Prioridad prioridad : Prioridad.values()) {
            List<Solicitud> deEsta = delPeriodo.stream().filter(s -> s.datos().prioridad() == prioridad).toList();
            List<Long> hastaCita = new ArrayList<>();
            List<Long> hastaRealizacion = new ArrayList<>();
            List<Long> sinCitar = new ArrayList<>();
            for (Solicitud s : deEsta) {
                LocalDate pedida = s.datos().fechaSolicitud().toLocalDate();
                if (s.fechaCita() != null) {
                    hastaCita.add(dias(pedida, s.fechaCita().toLocalDate()));
                } else if (s.datos().estado() == EstadoSolicitud.PENDIENTE) {
                    sinCitar.add(dias(pedida, hoy));
                }
                if (s.fechaRealizacion() != null) {
                    hastaRealizacion.add(dias(pedida, s.fechaRealizacion().toLocalDate()));
                }
            }
            esperas.add(new EsperaPorPrioridad(prioridad, deEsta.size(), hastaCita.size(), media(hastaCita),
                    hastaRealizacion.size(), media(hastaRealizacion), sinCitar.size(), media(sinCitar),
                    sinCitar.stream().mapToLong(Long::longValue).max().orElse(0)));
        }
        return esperas;
    }

    private List<UsoTipoPrueba> usoRecursos(List<Solicitud> delPeriodo) {
        Map<String, int[]> porTipo = new LinkedHashMap<>();
        for (Solicitud s : delPeriodo) {
            int[] cuenta = porTipo.computeIfAbsent(s.datos().codigoTipoPrueba(), codigo -> new int[3]);
            cuenta[0]++;
            EstadoSolicitud estado = s.datos().estado();
            if (estado == EstadoSolicitud.REALIZADA || estado == EstadoSolicitud.INFORMADA) {
                cuenta[1]++;
            } else if (estado == EstadoSolicitud.CANCELADA) {
                cuenta[2]++;
            }
        }
        List<UsoTipoPrueba> uso = new ArrayList<>();
        porTipo.forEach((codigo, cuenta) -> {
            Optional<TipoPrueba> tipo = catalogo.buscarPorCodigo(codigo);
            uso.add(new UsoTipoPrueba(codigo, tipo.map(TipoPrueba::nombre).orElse(codigo),
                    tipo.map(TipoPrueba::modalidad).orElse(null), cuenta[0], cuenta[1], cuenta[2]));
        });
        uso.sort(Comparator.comparingInt(UsoTipoPrueba::solicitadas).reversed()
                .thenComparing(UsoTipoPrueba::codigoTipoPrueba));
        return uso;
    }

    private ResumenAdherencia adherencia(String medico, Filtros filtros, LocalDate hoy) {
        List<PrescripcionSeguimiento> suyas = prescripciones.buscarActivas().stream()
                .filter(p -> medico.equals(p.idMedicoPrescriptor()))
                .filter(p -> filtros.codigoTipo() == null || filtros.codigoTipo().equals(p.codigoTipoPrueba()))
                .toList();
        LocalDate limite = filtros.hasta().isBefore(hoy) ? filtros.hasta() : hoy;
        int vencidas = 0;
        int cumplidas = 0;
        for (PrescripcionSeguimiento prescripcion : suyas) {
            List<LocalDate> pruebasHechas = pruebasRealizadas(prescripcion.idPaciente(),
                    prescripcion.codigoTipoPrueba());
            List<LocalDate> previstas = revisionesHasta(prescripcion, limite);
            for (int k = 0; k < previstas.size(); k++) {
                LocalDate prevista = previstas.get(k);
                if (prevista.isBefore(filtros.desde()) || prevista.isAfter(limite)) {
                    continue;
                }
                vencidas++;
                LocalDate siguiente = siguienteRevision(prescripcion, k);
                if (pruebasHechas.stream().anyMatch(dia -> !dia.isBefore(prevista)
                        && (siguiente == null || dia.isBefore(siguiente)))) {
                    cumplidas++;
                }
            }
        }
        return new ResumenAdherencia(suyas.size(), vencidas, cumplidas);
    }

    /** Fechas previstas de las revisiones (la k-ésima, desde 0, en inicio + k · intervalo) hasta el límite. */
    private static List<LocalDate> revisionesHasta(PrescripcionSeguimiento prescripcion, LocalDate limite) {
        Periodicidad periodicidad = prescripcion.periodicidad();
        List<LocalDate> fechas = new ArrayList<>();
        for (long k = 0; periodicidad.esIndefinida() || k < periodicidad.numeroRevisiones(); k++) {
            LocalDate fecha = periodicidad.unidad().sumar(prescripcion.fechaInicio(), k * periodicidad.intervalo());
            if (fecha.isAfter(limite)) {
                break;
            }
            fechas.add(fecha);
        }
        return fechas;
    }

    /** Fecha prevista de la revisión k + 1, o null si la k es la última. */
    private static LocalDate siguienteRevision(PrescripcionSeguimiento prescripcion, int k) {
        Periodicidad periodicidad = prescripcion.periodicidad();
        if (!periodicidad.esIndefinida() && k + 1 >= periodicidad.numeroRevisiones()) {
            return null;
        }
        return periodicidad.unidad().sumar(prescripcion.fechaInicio(), (k + 1L) * periodicidad.intervalo());
    }

    /** Días en que el paciente tuvo una prueba realizada del tipo indicado, pidiera quien la pidiera. */
    private List<LocalDate> pruebasRealizadas(String idPaciente, String codigoTipoPrueba) {
        return citas.buscarPorPaciente(idPaciente).stream()
                .filter(c -> c.getTipo() == TipoCita.PRUEBA_DIAGNOSTICA && c.getEstado() == EstadoCita.REALIZADA)
                .filter(c -> c.getIdSolicitud() != null && solicitudes.buscarPorId(c.getIdSolicitud())
                        .map(s -> codigoTipoPrueba.equals(s.codigoTipoPrueba())).orElse(false))
                .map(c -> fechaRealizacion(c).toLocalDate())
                .toList();
    }

    private static long dias(LocalDate desde, LocalDate hasta) {
        return Math.max(0, ChronoUnit.DAYS.between(desde, hasta));
    }

    private static double media(List<Long> valores) {
        return valores.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private record Filtros(LocalDate desde, LocalDate hasta, String codigoTipo, Prioridad prioridad) {

        boolean admite(SolicitudPruebaDiagnostica s) {
            LocalDate dia = s.fechaSolicitud().toLocalDate();
            return !dia.isBefore(desde) && !dia.isAfter(hasta)
                    && (codigoTipo == null || codigoTipo.equals(s.codigoTipoPrueba()))
                    && (prioridad == null || prioridad == s.prioridad());
        }
    }

    /** Solicitud con la fecha de su cita y de su realización, si las tiene. */
    private record Solicitud(SolicitudPruebaDiagnostica datos, LocalDateTime fechaCita,
                             LocalDateTime fechaRealizacion) {
    }
}
