package es.uclm.esi.iso2.servidor.administracion.informes;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.CargaMedico;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.IncidenciaOperativa;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.OcupacionAgenda;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenCancelaciones;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenCitas;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenEsperas;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaRepository;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Implementación del CU31 (D-46). Solo lee: agrega los modelos compartidos de citas (CU25, CU26, CU04), agendas
 * (CU16), realizaciones (CU20), cancelaciones (CU26, CU04), lista de espera (CU28), solicitudes (CU11) e
 * incidencias (CU21), como pide la ficha del CU ("agrupando los datos del módulo de agendas y citas").
 *
 * <p>Filtros: el periodo se aplica por la fecha de la cita, de la agenda o de la incidencia; el médico, a las
 * consultas que atiende, a las pruebas que realiza, a las agendas de las que es responsable y a las esperas de
 * las solicitudes que prescribió; el tipo de prueba, a las pruebas, agendas de su modalidad y esperas de ese
 * tipo (con ese filtro las consultas no cuentan). Las esperas son la situación actual y no dependen del
 * periodo.</p>
 */
public class InformesOperativosServiceImpl implements IInformesOperativosService {

    /** Periodo máximo del informe: un año (366 días contando los dos extremos en un año bisiesto). */
    public static final int MAX_DIAS_PERIODO = 366;

    private final IControlAccesoAdministrativo controlAcceso;
    private final ICitaRepository citas;
    private final IAgendaRepository agendas;
    private final IRealizacionRepository realizaciones;
    private final ICancelacionRepository cancelaciones;
    private final IListaEsperaRepository listaEspera;
    private final ISolicitudRepository solicitudes;
    private final IIncidenciaRepository incidencias;
    private final ICatalogoPruebas catalogo;
    private final Clock reloj;

    public InformesOperativosServiceImpl(IControlAccesoAdministrativo controlAcceso, ICitaRepository citas,
                                         IAgendaRepository agendas, IRealizacionRepository realizaciones,
                                         ICancelacionRepository cancelaciones, IListaEsperaRepository listaEspera,
                                         ISolicitudRepository solicitudes, IIncidenciaRepository incidencias,
                                         ICatalogoPruebas catalogo, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.agendas = Objects.requireNonNull(agendas, "El repositorio de agendas es obligatorio");
        this.realizaciones = Objects.requireNonNull(realizaciones, "El repositorio de realizaciones es obligatorio");
        this.cancelaciones = Objects.requireNonNull(cancelaciones, "El registro de cancelaciones es obligatorio");
        this.listaEspera = Objects.requireNonNull(listaEspera, "La lista de espera es obligatoria");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.incidencias = Objects.requireNonNull(incidencias, "El repositorio de incidencias es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoInformeOperativo generarInforme(String idAdministrativo, DatosInformeOperativo datos) {
        if (!controlAcceso.esAdministrativo(idAdministrativo)) {
            throw new SecurityException("Solo el personal administrativo puede consultar los informes operativos.");
        }
        Filtros filtros = validar(datos);
        LocalDateTime ahora = LocalDateTime.now(reloj);

        // Citas del médico y del tipo de prueba pedidos; las del periodo, por la fecha de la cita
        List<Cita> filtradas = citas.obtenerTodas().stream()
                .filter(this.filtroDeCitas(filtros))
                .toList();
        List<Cita> delPeriodo = filtradas.stream()
                .filter(cita -> filtros.enPeriodo(cita.getFechaHora().toLocalDate()))
                .toList();

        return new ResultadoInformeOperativo(filtros.desde(), filtros.hasta(), filtros.idMedico(),
                filtros.tipo().map(TipoPrueba::codigo).orElse(null), ahora, resumenCitas(delPeriodo),
                cargaMedicos(delPeriodo, filtros), ocupacion(filtros), resumenCancelaciones(delPeriodo),
                esperas(filtros, ahora), incidencias(filtradas, filtros));
    }

    private Filtros validar(DatosInformeOperativo datos) {
        if (datos == null || datos.desde() == null || datos.hasta() == null) {
            throw new IllegalArgumentException("Indique el periodo del informe (desde y hasta).");
        }
        if (datos.desde().isAfter(datos.hasta())) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la de fin.");
        }
        if (ChronoUnit.DAYS.between(datos.desde(), datos.hasta()) + 1 > MAX_DIAS_PERIODO) {
            throw new IllegalArgumentException("El periodo puede ser como mucho de un año.");
        }
        String idMedico = vacioANull(datos.idMedico());
        String codigo = vacioANull(datos.codigoTipoPrueba());
        Optional<TipoPrueba> tipo = Optional.empty();
        if (codigo != null) {
            tipo = Optional.of(catalogo.buscarPorCodigo(codigo)
                    .orElseThrow(() -> new IllegalArgumentException("El tipo de prueba indicado no existe en el catálogo.")));
        }
        return new Filtros(datos.desde(), datos.hasta(), idMedico, tipo);
    }

    /** Médico: atiende la consulta o realizó la prueba. Tipo: prueba de ese tipo (las consultas quedan fuera). */
    private Predicate<Cita> filtroDeCitas(Filtros filtros) {
        return cita -> {
            if (filtros.tipo().isPresent()) {
                if (cita.getTipo() != TipoCita.PRUEBA_DIAGNOSTICA || !filtros.tipo().get().codigo()
                        .equals(codigoTipoPrueba(cita).orElse(null))) {
                    return false;
                }
            }
            if (filtros.idMedico() != null) {
                String medico = cita.getTipo() == TipoCita.CONSULTA ? cita.getIdDoctor()
                        : realizaciones.buscarPorCita(cita.getId()).map(RegistroRealizacion::idMedico).orElse(null);
                return filtros.idMedico().equals(medico);
            }
            return true;
        };
    }

    private static ResumenCitas resumenCitas(List<Cita> delPeriodo) {
        int pendientes = 0;
        int atendidas = 0;
        int canceladas = 0;
        for (Cita cita : delPeriodo) {
            switch (cita.getEstado()) {
                case PROGRAMADA, REPROGRAMADA -> pendientes++;
                case REALIZADA -> atendidas++;
                case CANCELADA -> canceladas++;
            }
        }
        return new ResumenCitas(pendientes, atendidas, canceladas);
    }

    private List<CargaMedico> cargaMedicos(List<Cita> delPeriodo, Filtros filtros) {
        Map<String, int[]> porMedico = new TreeMap<>();
        if (filtros.idMedico() != null) {
            porMedico.put(filtros.idMedico(), new int[4]);
        }
        for (Cita cita : delPeriodo) {
            if (cita.getTipo() == TipoCita.CONSULTA && cita.getIdDoctor() != null) {
                int[] carga = porMedico.computeIfAbsent(cita.getIdDoctor(), id -> new int[4]);
                switch (cita.getEstado()) {
                    case PROGRAMADA, REPROGRAMADA -> carga[0]++;
                    case REALIZADA -> carga[1]++;
                    case CANCELADA -> carga[2]++;
                }
            } else if (cita.getTipo() == TipoCita.PRUEBA_DIAGNOSTICA && cita.getEstado() == EstadoCita.REALIZADA) {
                realizaciones.buscarPorCita(cita.getId()).ifPresent(registro ->
                        porMedico.computeIfAbsent(registro.idMedico(), id -> new int[4])[3]++);
            }
        }
        List<CargaMedico> resultado = new ArrayList<>();
        porMedico.forEach((id, c) -> resultado.add(new CargaMedico(id, c[0], c[1], c[2], c[3])));
        resultado.sort(Comparator.comparingInt(CargaMedico::carga).reversed().thenComparing(CargaMedico::idMedico));
        return resultado;
    }

    private List<OcupacionAgenda> ocupacion(Filtros filtros) {
        List<OcupacionAgenda> resultado = new ArrayList<>();
        for (AgendaRealizacion agenda : agendas.obtenerTodas()) {
            if (!filtros.enPeriodo(agenda.getFecha())
                    || (filtros.idMedico() != null && !filtros.idMedico().equals(agenda.getIdMedicoResponsable()))
                    || (filtros.tipo().isPresent() && filtros.tipo().get().modalidad() != agenda.getModalidad())) {
                continue;
            }
            List<Cita> enSala = citas.buscarPorSalaOEquipo(agenda.getIdSalaOEquipo()).stream()
                    .filter(cita -> cita.getEstado() != EstadoCita.CANCELADA)
                    .toList();
            int bloqueados = 0;
            int ocupados = 0;
            List<LocalTime> horas = agenda.horasDeHueco();
            for (LocalTime hora : horas) {
                if (agenda.estaBloqueado(hora)) {
                    bloqueados++;
                } else if (ocupado(enSala, agenda.fechaHora(hora), agenda.getMinutosPorHueco())) {
                    ocupados++;
                }
            }
            resultado.add(new OcupacionAgenda(agenda.getId(), agenda.getIdSalaOEquipo(), agenda.getModalidad(),
                    agenda.getIdMedicoResponsable(), agenda.getFecha(), horas.size(), bloqueados, ocupados));
        }
        resultado.sort(Comparator.comparing(OcupacionAgenda::fecha).thenComparing(OcupacionAgenda::idSalaOEquipo)
                .thenComparing(OcupacionAgenda::idAgenda));
        return resultado;
    }

    /** Un hueco está ocupado si alguna cita no cancelada de la sala empieza dentro de él. */
    private static boolean ocupado(List<Cita> enSala, LocalDateTime inicio, int minutos) {
        LocalDateTime fin = inicio.plus(Duration.ofMinutes(minutos));
        return enSala.stream().anyMatch(c -> !c.getFechaHora().isBefore(inicio) && c.getFechaHora().isBefore(fin));
    }

    private ResumenCancelaciones resumenCancelaciones(List<Cita> delPeriodo) {
        int paciente = 0;
        int administrativo = 0;
        int sinRegistro = 0;
        for (Cita cita : delPeriodo) {
            if (cita.getEstado() != EstadoCita.CANCELADA) {
                continue;
            }
            Optional<CancelacionCita> cancelacion = cancelaciones.buscarPorCita(cita.getId());
            if (cancelacion.isEmpty()) {
                sinRegistro++;
            } else {
                switch (cancelacion.get().origen()) {
                    case PACIENTE -> paciente++;
                    case ADMINISTRATIVO -> administrativo++;
                }
            }
        }
        return new ResumenCancelaciones(paciente, administrativo, sinRegistro);
    }

    private ResumenEsperas esperas(Filtros filtros, LocalDateTime ahora) {
        List<EntradaListaEspera> enLista = listaEspera.buscarActivas().stream()
                .filter(entrada -> filtros.tipo().map(t -> t.codigo().equals(entrada.codigoTipoPrueba())).orElse(true))
                .filter(entrada -> filtros.idMedico() == null || filtros.idMedico().equals(
                        solicitudes.buscarPorId(entrada.idSolicitud())
                                .map(SolicitudPruebaDiagnostica::idMedicoPrescriptor).orElse(null)))
                .toList();
        Map<Prioridad, Integer> porPrioridad = new EnumMap<>(Prioridad.class);
        long totalDias = 0;
        long maxDias = 0;
        for (EntradaListaEspera entrada : enLista) {
            porPrioridad.merge(entrada.prioridad(), 1, Integer::sum);
            long dias = Math.max(0, ChronoUnit.DAYS.between(entrada.fechaInclusion(), ahora));
            totalDias += dias;
            maxDias = Math.max(maxDias, dias);
        }
        List<SolicitudPruebaDiagnostica> sinCitar = solicitudes.buscarPendientes().stream()
                .filter(s -> filtros.tipo().map(t -> t.codigo().equals(s.codigoTipoPrueba())).orElse(true))
                .filter(s -> filtros.idMedico() == null || filtros.idMedico().equals(s.idMedicoPrescriptor()))
                .toList();
        long diasSinCitar = sinCitar.stream()
                .mapToLong(s -> Math.max(0, ChronoUnit.DAYS.between(s.fechaSolicitud(), ahora))).sum();
        return new ResumenEsperas(enLista.size(), media(totalDias, enLista.size()), maxDias, porPrioridad,
                sinCitar.size(), media(diasSinCitar, sinCitar.size()));
    }

    /**
     * Incidencias registradas en el periodo (por su fecha de registro, no por la de la cita: una prueba del día 1
     * con la incidencia registrada el día 3 sale en el informe del día 3), de las pruebas que cumplen los filtros
     * de médico y tipo de prueba.
     */
    private List<IncidenciaOperativa> incidencias(List<Cita> filtradas, Filtros filtros) {
        return filtradas.stream()
                .filter(cita -> cita.getTipo() == TipoCita.PRUEBA_DIAGNOSTICA)
                .flatMap(cita -> incidencias.buscarPorCita(cita.getId()).stream()
                        .filter(i -> filtros.enPeriodo(i.fechaRegistro().toLocalDate()))
                        .map(i -> new IncidenciaOperativa(i.fechaRegistro(), cita.getIdSalaOEquipo(), i.tipo(),
                                i.gravedad())))
                .sorted(Comparator.comparing(IncidenciaOperativa::fechaRegistro).reversed())
                .toList();
    }

    private Optional<String> codigoTipoPrueba(Cita cita) {
        return Optional.ofNullable(cita.getIdSolicitud()).flatMap(solicitudes::buscarPorId)
                .map(SolicitudPruebaDiagnostica::codigoTipoPrueba);
    }

    private static double media(long total, int cuantos) {
        return cuantos == 0 ? 0.0 : Math.round(total * 10.0 / cuantos) / 10.0;
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private record Filtros(LocalDate desde, LocalDate hasta, String idMedico, Optional<TipoPrueba> tipo) {

        boolean enPeriodo(LocalDate dia) {
            return !dia.isBefore(desde) && !dia.isAfter(hasta);
        }
    }
}
