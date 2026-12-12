package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/**
 * Implementación del servicio de gestión de huecos libres en la agenda (CU30).
 */
public class GestionHuecosAgendaServiceImpl implements IGestionHuecosAgendaService {

    private final IControlAccesoAdministrativo controlAcceso;
    private final IAgendaRepository agendaRepository;
    private final ICitaRepository citaRepository;
    private final IListaEsperaRepository listaEsperaRepository;
    private final ISolicitudRepository solicitudRepository;
    private final ICatalogoPruebas catalogoPruebas;
    private final Clock reloj;

    public GestionHuecosAgendaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                          IAgendaRepository agendaRepository,
                                          ICitaRepository citaRepository,
                                          IListaEsperaRepository listaEsperaRepository,
                                          ISolicitudRepository solicitudRepository,
                                          ICatalogoPruebas catalogoPruebas,
                                          Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.agendaRepository = Objects.requireNonNull(agendaRepository, "El repositorio de agendas es obligatorio");
        this.citaRepository = Objects.requireNonNull(citaRepository, "El repositorio de citas es obligatorio");
        this.listaEsperaRepository = Objects.requireNonNull(listaEsperaRepository, "El repositorio de lista de espera es obligatorio");
        this.solicitudRepository = Objects.requireNonNull(solicitudRepository, "El repositorio de solicitudes es obligatorio");
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas, "El catálogo de pruebas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    public GestionHuecosAgendaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                          IAgendaRepository agendaRepository,
                                          ICitaRepository citaRepository,
                                          IListaEsperaRepository listaEsperaRepository,
                                          ISolicitudRepository solicitudRepository,
                                          ICatalogoPruebas catalogoPruebas) {
        this(controlAcceso, agendaRepository, citaRepository, listaEsperaRepository,
                solicitudRepository, catalogoPruebas, Clock.systemDefaultZone());
    }

    @Override
    public ResultadoHuecosAgenda consultarHuecosDisponibles(String idAdministrativo, Modalidad modalidadFiltro) {
        validarPermisosAdministrativo(idAdministrativo);
        LocalDateTime ahora = LocalDateTime.now(reloj);

        List<EntradaEsperandoHueco> entradas = new ArrayList<>();
        for (EntradaListaEspera e : listaEsperaRepository.buscarActivas()) {
            Modalidad modalidad = catalogoPruebas.buscarPorCodigo(e.codigoTipoPrueba())
                    .map(TipoPrueba::modalidad)
                    .orElse(null);
            if (modalidadFiltro != null && modalidad != modalidadFiltro) {
                continue;
            }
            entradas.add(new EntradaEsperandoHueco(
                    e.idEntrada(),
                    e.idPaciente(),
                    e.idSolicitud(),
                    e.codigoTipoPrueba(),
                    modalidad,
                    e.prioridad(),
                    e.fechaInclusion(),
                    e.observaciones()));
        }
        List<EntradaEsperandoHueco> entradasPendientes = entradas.stream()
                .filter(e -> solicitudRepository.buscarPorId(e.idSolicitud())
                        .map(s -> s.estado() == EstadoSolicitud.PENDIENTE)
                        .orElse(false))
                .toList();

        List<HuecoDisponible> huecos = new ArrayList<>();
        for (AgendaRealizacion agenda : agendaRepository.buscarNoRealizadas()) {
            if (modalidadFiltro != null && agenda.getModalidad() != modalidadFiltro) {
                continue;
            }
            List<Cita> citasSala = citaRepository.buscarPorSalaOEquipo(agenda.getIdSalaOEquipo());
            for (LocalTime hora : agenda.horasDeHueco()) {
                LocalDateTime fechaHora = agenda.fechaHora(hora);
                if (!fechaHora.isAfter(ahora) || agenda.estaBloqueado(hora)) {
                    continue;
                }
                if (citaRepository.existeConflictoSala(agenda.getIdSalaOEquipo(), fechaHora, agenda.getMinutosPorHueco(), null)) {
                    continue;
                }
                boolean liberadoPorCancelacion = citasSala.stream()
                        .anyMatch(c -> c.getEstado() == EstadoCita.CANCELADA && c.getFechaHora().equals(fechaHora));
                List<EntradaEsperandoHueco> entradasSugeridas = entradasPendientes.stream()
                        .filter(e -> e.modalidad() == agenda.getModalidad())
                        .filter(e -> !citaRepository.existeConflictoPaciente(
                                e.idPaciente(), fechaHora, agenda.getMinutosPorHueco(), null))
                        .toList();
                huecos.add(new HuecoDisponible(
                        agenda.getId(),
                        agenda.getIdSalaOEquipo(),
                        agenda.getModalidad(),
                        agenda.getFecha(),
                        hora,
                        agenda.getMinutosPorHueco(),
                        liberadoPorCancelacion,
                        entradasSugeridas));
            }
        }

        return new ResultadoHuecosAgenda(huecos, entradas);
    }

    @Override
    public ResultadoAsignacionHueco asignarHueco(String idAdministrativo, DatosAsignarHueco datos) {
        validarPermisosAdministrativo(idAdministrativo);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de asignación del hueco son obligatorios");
        }
        String idAgenda = obligatorio(datos.idAgenda(), "El identificador de la agenda es obligatorio");
        if (datos.hora() == null) {
            throw new IllegalArgumentException("La hora del hueco es obligatoria");
        }
        String idEntrada = obligatorio(datos.idEntrada(), "El identificador de la entrada en lista de espera es obligatorio");

        synchronized (citaRepository) {
            AgendaRealizacion agenda = agendaRepository.buscarPorId(idAgenda)
                    .orElseThrow(() -> new IllegalArgumentException("No existe ninguna agenda con identificador: " + idAgenda));
            if (!agenda.esHoraDeHueco(datos.hora())) {
                throw new IllegalArgumentException("La hora indicada no corresponde a un hueco de la agenda");
            }
            EntradaListaEspera entrada = listaEsperaRepository.buscarPorId(idEntrada)
                    .orElseThrow(() -> new IllegalArgumentException("No existe ninguna entrada en lista de espera con identificador: " + idEntrada));
            SolicitudPruebaDiagnostica solicitud = solicitudRepository.buscarPorId(entrada.idSolicitud())
                    .orElseThrow(() -> new IllegalArgumentException("No existe la solicitud asociada a la entrada: " + entrada.idSolicitud()));
            TipoPrueba tipoPrueba = catalogoPruebas.buscarPorCodigo(entrada.codigoTipoPrueba())
                    .orElseThrow(() -> new IllegalArgumentException("No existe en el catálogo el tipo de prueba: " + entrada.codigoTipoPrueba()));

            if (agenda.estaRealizada()) {
                throw new IllegalStateException("La agenda ya está marcada como realizada");
            }
            LocalDateTime fechaHora = agenda.fechaHora(datos.hora());
            if (!fechaHora.isAfter(LocalDateTime.now(reloj))) {
                throw new IllegalStateException("No se puede asignar un hueco cuya hora ya ha pasado");
            }
            if (agenda.estaBloqueado(datos.hora())) {
                throw new IllegalStateException("El hueco seleccionado está bloqueado");
            }
            if (citaRepository.existeConflictoSala(agenda.getIdSalaOEquipo(), fechaHora, agenda.getMinutosPorHueco(), null)) {
                throw new IllegalStateException("El hueco seleccionado ya está ocupado por otra cita activa");
            }
            if (!entrada.estaActiva()) {
                throw new IllegalStateException("La entrada de lista de espera ya ha sido retirada");
            }
            if (tipoPrueba.modalidad() != agenda.getModalidad()) {
                throw new IllegalStateException("La modalidad de la prueba (" + tipoPrueba.modalidad()
                        + ") no es compatible con la de la agenda (" + agenda.getModalidad() + ")");
            }
            if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
                throw new IllegalStateException("La solicitud no está pendiente de citación (estado: " + solicitud.estado() + ")");
            }
            if (citaRepository.existeConflictoPaciente(entrada.idPaciente(), fechaHora, agenda.getMinutosPorHueco(), null)) {
                throw new IllegalStateException("El paciente ya tiene otra cita activa en ese horario");
            }

            String idCita = "CITA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            Cita nuevaCita = new Cita(
                    idCita,
                    entrada.idPaciente(),
                    TipoCita.PRUEBA_DIAGNOSTICA,
                    null,
                    agenda.getIdSalaOEquipo(),
                    fechaHora,
                    EstadoCita.PROGRAMADA,
                    entrada.idSolicitud());

            citaRepository.guardar(nuevaCita);
            solicitudRepository.guardar(solicitud.conEstado(EstadoSolicitud.CITADA));
            listaEsperaRepository.guardar(entrada.retirar());

            return new ResultadoAsignacionHueco(
                    idCita,
                    agenda.getId(),
                    agenda.getIdSalaOEquipo(),
                    fechaHora,
                    entrada.idEntrada(),
                    entrada.idPaciente(),
                    entrada.idSolicitud(),
                    "Hueco asignado correctamente: cita " + idCita + " creada para " + entrada.idPaciente());
        }
    }

    private void validarPermisosAdministrativo(String idAdministrativo) {
        if (idAdministrativo == null || idAdministrativo.isBlank() || !controlAcceso.esAdministrativo(idAdministrativo.strip())) {
            throw new SecurityException("Acceso denegado: se requieren credenciales de personal administrativo");
        }
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
