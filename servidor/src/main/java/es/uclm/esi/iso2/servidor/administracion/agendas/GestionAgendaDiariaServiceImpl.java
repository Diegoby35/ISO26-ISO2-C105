package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedico;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;


import java.time.LocalTime;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;

/**
 * Implementación del servicio de gestión de agenda diaria de los médicos (CU27).
 */
public class GestionAgendaDiariaServiceImpl implements IGestionAgendaDiariaService {

private final IControlAccesoAdministrativo controlAcceso;

    private final IEventoAgendaMedicoRepository repositorioEventos;
    private final Clock reloj;
    private final ICitaRepository repositorioCitas;
    private final IParametrosCitacion parametrosCitacion;

    public GestionAgendaDiariaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IEventoAgendaMedicoRepository repositorioEventos,
                                         Clock reloj) {
        this(controlAcceso, repositorioEventos, reloj, new CitaRepositoryEnMemoria(), HorarioCitacion::sinRestricciones);
    }

    public GestionAgendaDiariaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IEventoAgendaMedicoRepository repositorioEventos,
                                         Clock reloj,
                                         ICitaRepository repositorioCitas,
                                         IParametrosCitacion parametrosCitacion) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.repositorioEventos = Objects.requireNonNull(repositorioEventos, "El repositorio de eventos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
        this.repositorioCitas = Objects.requireNonNull(repositorioCitas, "El repositorio de citas es obligatorio");
        this.parametrosCitacion = Objects.requireNonNull(parametrosCitacion, "Los parámetros de citación son obligatorios");
    }

    @Override
    public List<ResultadoEventoAgenda> consultarAgendaDiaria(String idAdministrativo, String idDoctor, LocalDate fecha) {
        validarPermisosAdministrativo(idAdministrativo);
        if (idDoctor == null || idDoctor.isBlank()) {
            throw new IllegalArgumentException("El identificador del doctor es obligatorio");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        return repositorioEventos.buscarPorDoctorYFecha(idDoctor, fecha).stream()
                .map(ResultadoEventoAgenda::desde)
                .toList();
    }

    @Override
    public ResultadoEventoAgenda crearEvento(String idAdministrativo, DatosCrearEvento datos) {
        validarPermisosAdministrativo(idAdministrativo);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos para crear el evento son obligatorios");
        }
        if (datos.idDoctor() == null || datos.idDoctor().isBlank()) {
            throw new IllegalArgumentException("El identificador del doctor es obligatorio");
        }
        if (datos.fecha() == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        if (datos.horaInicio() == null) {
            throw new IllegalArgumentException("La hora de inicio es obligatoria");
        }
        if (datos.horaFin() == null) {
            throw new IllegalArgumentException("La hora de fin es obligatoria");
        }
        if (!datos.horaFin().isAfter(datos.horaInicio())) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
        if (datos.tipo() == null) {
            throw new IllegalArgumentException("El tipo de evento es obligatorio");
        }

        // Comprobar solapamientos con otros eventos del mismo doctor en el mismo día (CA2)
        List<EventoAgendaMedico> existentes = repositorioEventos.buscarPorDoctorYFecha(datos.idDoctor(), datos.fecha());
        boolean solapa = existentes.stream().anyMatch(e -> e.solapaCon(datos.horaInicio(), datos.horaFin()));
        if (solapa) {
            throw new IllegalStateException("Conflicto: ya existe un evento programado para el doctor en esa franja horaria");
        }
        comprobarSinCitasActivas(datos.idDoctor(), datos.fecha(), datos.horaInicio(), datos.horaFin(), datos.tipo());

        String idEvento = "EV-" + UUID.randomUUID().toString().substring(0, 8);
        EventoAgendaMedico nuevo = new EventoAgendaMedico(
                idEvento,
                datos.idDoctor().strip(),
                datos.fecha(),
                datos.horaInicio(),
                datos.horaFin(),
                datos.tipo(),
                datos.descripcion()
        );
        repositorioEventos.guardar(nuevo);
        return ResultadoEventoAgenda.desde(nuevo);
    }

    @Override
    public ResultadoEventoAgenda modificarEvento(String idAdministrativo, DatosModificarEvento datos) {
        validarPermisosAdministrativo(idAdministrativo);
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de modificación son obligatorios");
        }
        if (datos.idEvento() == null || datos.idEvento().isBlank()) {
            throw new IllegalArgumentException("El identificador del evento es obligatorio");
        }
        if (datos.nuevaHoraInicio() == null) {
            throw new IllegalArgumentException("La nueva hora de inicio es obligatoria");
        }
        if (datos.nuevaHoraFin() == null) {
            throw new IllegalArgumentException("La nueva hora de fin es obligatoria");
        }
        if (!datos.nuevaHoraFin().isAfter(datos.nuevaHoraInicio())) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
        if (datos.nuevoTipo() == null) {
            throw new IllegalArgumentException("El tipo de evento es obligatorio");
        }

        EventoAgendaMedico evento = repositorioEventos.buscarPorId(datos.idEvento().strip())
                .orElseThrow(() -> new IllegalArgumentException("No existe el evento con id: " + datos.idEvento()));

        // Comprobar solapamientos con otros eventos del mismo doctor y fecha (excluyendo el que se modifica)
        List<EventoAgendaMedico> existentes = repositorioEventos.buscarPorDoctorYFecha(evento.getIdDoctor(), evento.getFecha());
        boolean solapa = existentes.stream()
                .filter(e -> !e.getId().equals(evento.getId()))
                .anyMatch(e -> e.solapaCon(datos.nuevaHoraInicio(), datos.nuevaHoraFin()));
        if (solapa) {
            throw new IllegalStateException("Conflicto: la nueva franja horaria solapa con otro evento existente del doctor");
        }
        comprobarSinCitasActivas(evento.getIdDoctor(), evento.getFecha(), datos.nuevaHoraInicio(), datos.nuevaHoraFin(), datos.nuevoTipo());

        evento.modificar(datos.nuevaHoraInicio(), datos.nuevaHoraFin(), datos.nuevoTipo(), datos.nuevaDescripcion());
        repositorioEventos.guardar(evento);
        return ResultadoEventoAgenda.desde(evento);
    }

    @Override
    public ResultadoEventoAgenda consultarEvento(String idAdministrativo, String idEvento) {
        validarPermisosAdministrativo(idAdministrativo);
        if (idEvento == null || idEvento.isBlank()) {
            throw new IllegalArgumentException("El identificador del evento es obligatorio");
        }
        EventoAgendaMedico evento = repositorioEventos.buscarPorId(idEvento.strip())
                .orElseThrow(() -> new IllegalArgumentException("No existe el evento con id: " + idEvento));
        return ResultadoEventoAgenda.desde(evento);
    }

    private void validarPermisosAdministrativo(String idAdministrativo) {
        if (!controlAcceso.esAdministrativo(idAdministrativo)) {
            throw new SecurityException("Acceso denegado: se requieren credenciales de personal administrativo");
        }
    }

    private void comprobarSinCitasActivas(String idDoctor, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, TipoEvento tipo) {
        if (tipo == TipoEvento.CONSULTA) {
            return;
        }
        int duracion = parametrosCitacion.duracionCitaMinutos();
        boolean tieneCita = repositorioCitas.buscarPorDoctor(idDoctor.strip()).stream()
                .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.REPROGRAMADA)
                .filter(c -> c.getFechaHora().toLocalDate().equals(fecha))
                .anyMatch(c -> {
                    LocalTime inicioCita = c.getFechaHora().toLocalTime();
                    LocalTime finCita = inicioCita.plusMinutes(duracion);
                    return inicioCita.isBefore(horaFin) && finCita.isAfter(horaInicio);
                });
        if (tieneCita) {
            throw new IllegalStateException("Conflicto: el doctor ya tiene citas de pacientes programadas en esa franja horaria");
        }
    }
}
