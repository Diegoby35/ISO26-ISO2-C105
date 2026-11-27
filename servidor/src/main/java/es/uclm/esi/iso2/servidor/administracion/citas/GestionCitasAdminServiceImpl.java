package es.uclm.esi.iso2.servidor.administracion.citas;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedico;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;
import es.uclm.esi.iso2.servidor.agenda.medico.TipoEvento;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;

/**
 * Implementación de la lógica de negocio para la gestión de citas por parte del personal administrativo (CU25).
 * Implementa el contrato IGestionCitasAdminService asegurando:
 * - CA1: Validación de campos según tipo de cita (CONSULTA requiere doctor; PRUEBA requiere sala/equipo).
 * - CA2: Preservación en el repositorio de las citas REALIZADA para el historial. Las marca como
 *   realizadas el médico en el CU20 (D-20), no el administrativo.
 * - CA3: Restricción de reprogramación exclusivamente a fecha y hora (otros datos inmutables).
 * - CA4: Autorización obligatoria para rol ADMINISTRATIVO.
 */
public class GestionCitasAdminServiceImpl implements IGestionCitasAdminService {

    private final ICitaRepository citaRepository;
    private final IControlAccesoAdministrativo controlAcceso;
    private final Clock clock;
    private final IParametrosCitacion parametrosCitacion;
    private final IEventoAgendaMedicoRepository repositorioEventos;

    public GestionCitasAdminServiceImpl(ICitaRepository citaRepository, IControlAccesoAdministrativo controlAcceso) {
        this(citaRepository, controlAcceso, Clock.systemDefaultZone());
    }

    public GestionCitasAdminServiceImpl(ICitaRepository citaRepository, IControlAccesoAdministrativo controlAcceso, Clock clock) {
        this(citaRepository, controlAcceso, clock, HorarioCitacion::sinRestricciones);
    }

    /**
     * Con los parámetros de citación que configura el administrador (CU32, D-25). Se leen en cada
     * operación, así que un cambio de horario se aplica a la siguiente cita sin reiniciar nada.
     */
    public GestionCitasAdminServiceImpl(ICitaRepository citaRepository, IControlAccesoAdministrativo controlAcceso,
                                        Clock clock, IParametrosCitacion parametrosCitacion) {
        this(citaRepository, controlAcceso, clock, parametrosCitacion, new EventoAgendaMedicoRepositoryEnMemoria());
    }

    public GestionCitasAdminServiceImpl(ICitaRepository citaRepository, IControlAccesoAdministrativo controlAcceso,
                                        Clock clock, IParametrosCitacion parametrosCitacion,
                                        IEventoAgendaMedicoRepository repositorioEventos) {
        this.citaRepository = Objects.requireNonNull(citaRepository, "El repositorio de citas no puede ser nulo");
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso no puede ser nulo");
        this.clock = Objects.requireNonNull(clock, "El reloj no puede ser nulo");
        this.parametrosCitacion = Objects.requireNonNull(parametrosCitacion, "Los parámetros de citación no pueden ser nulos");
        this.repositorioEventos = Objects.requireNonNull(repositorioEventos, "El repositorio de eventos de agenda no puede ser nulo");
    }

    @Override
    public ResultadoCita programarCita(String idUsuarioAdmin, DatosCrearCita datos) {
        validarPermisosAdministrativo(idUsuarioAdmin);
        validarDatosCreacion(datos);

        // Comprobación de conflictos de agenda y disponibilidad del médico
        int duracion = parametrosCitacion.duracionCitaMinutos();
        if (citaRepository.existeConflictoPaciente(datos.getIdPaciente(), datos.getFechaHora(), duracion, null)) {
            throw new IllegalStateException("El paciente ya tiene una cita activa asignada en ese horario");
        }
        if (datos.getIdDoctor() != null && citaRepository.existeConflictoDoctor(datos.getIdDoctor(), datos.getFechaHora(), duracion, null)) {
            throw new IllegalStateException("El doctor ya tiene una cita activa asignada en ese horario");
        }
        if (datos.getIdSalaOEquipo() != null && citaRepository.existeConflictoSala(datos.getIdSalaOEquipo(), datos.getFechaHora(), duracion, null)) {
            throw new IllegalStateException("La sala o equipo ya se encuentra ocupada en ese horario");
        }
        comprobarDisponibilidadAgendaMedico(datos.getIdDoctor(), datos.getFechaHora(), duracion);

        String idCita = "CITA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Cita nuevaCita = new Cita(
                idCita,
                datos.getIdPaciente(),
                datos.getTipoCita(),
                datos.getIdDoctor(),
                datos.getIdSalaOEquipo(),
                datos.getFechaHora(),
                EstadoCita.PROGRAMADA,
                datos.getIdSolicitud()
        );

        citaRepository.guardar(nuevaCita);
        return ResultadoCita.fromCita(nuevaCita, "Cita programada correctamente");
    }

    @Override
    public ResultadoCita reprogramarCita(String idUsuarioAdmin, String idCita, LocalDateTime nuevaFechaHora) {
        validarPermisosAdministrativo(idUsuarioAdmin);

        if (idCita == null || idCita.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }
        if (nuevaFechaHora == null) {
            throw new IllegalArgumentException("La nueva fecha y hora no puede ser nula");
        }
        if (nuevaFechaHora.isBefore(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("La nueva fecha y hora no puede pertenecer al pasado");
        }
        comprobarHorarioCitacion(nuevaFechaHora);

        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada con identificador: " + idCita));

        // Validar que no existan conflictos en el nuevo horario para el mismo paciente, doctor, sala o agenda médica
        int duracion = parametrosCitacion.duracionCitaMinutos();
        if (citaRepository.existeConflictoPaciente(cita.getIdPaciente(), nuevaFechaHora, duracion, cita.getId())) {
            throw new IllegalStateException("El paciente ya tiene otra cita en el nuevo horario seleccionado");
        }
        if (cita.getIdDoctor() != null && citaRepository.existeConflictoDoctor(cita.getIdDoctor(), nuevaFechaHora, duracion, cita.getId())) {
            throw new IllegalStateException("El doctor ya tiene otra cita en el nuevo horario seleccionado");
        }
        if (cita.getIdSalaOEquipo() != null && citaRepository.existeConflictoSala(cita.getIdSalaOEquipo(), nuevaFechaHora, duracion, cita.getId())) {
            throw new IllegalStateException("La sala o equipo ya se encuentra ocupada en el nuevo horario seleccionado");
        }
        comprobarDisponibilidadAgendaMedico(cita.getIdDoctor(), nuevaFechaHora, duracion);

        // Modifica solo fecha y hora; si la cita ya estaba REALIZADA o CANCELADA, el modelo lanza IllegalStateException (CA3)
        cita.reprogramar(nuevaFechaHora);
        citaRepository.guardar(cita);

        return ResultadoCita.fromCita(cita, "Cita reprogramada correctamente");
    }

    @Override
    public ResultadoCita cancelarCita(String idUsuarioAdmin, String idCita) {
        validarPermisosAdministrativo(idUsuarioAdmin);

        if (idCita == null || idCita.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }

        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada con identificador: " + idCita));

        cita.cancelar();
        citaRepository.guardar(cita);

        return ResultadoCita.fromCita(cita, "Cita cancelada correctamente");
    }

    @Override
    public ResultadoCita consultarCita(String idUsuarioAdmin, String idCita) {
        validarPermisosAdministrativo(idUsuarioAdmin);

        if (idCita == null || idCita.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }

        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada con identificador: " + idCita));

        return ResultadoCita.fromCita(cita, "Consulta realizada con éxito");
    }

    @Override
    public List<ResultadoCita> consultarHistorialPaciente(String idUsuarioAdmin, String idPaciente) {
        validarPermisosAdministrativo(idUsuarioAdmin);

        if (idPaciente == null || idPaciente.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del paciente es obligatorio");
        }

        // D-12: Devuelve todas las citas (incluyendo REALIZADA) para preservar el historial clínico
        return citaRepository.buscarPorPaciente(idPaciente.trim()).stream()
                .map(c -> ResultadoCita.fromCita(c, "Historial de citas"))
                .collect(Collectors.toList());
    }

    private void validarPermisosAdministrativo(String idUsuarioAdmin) {
        if (idUsuarioAdmin == null || idUsuarioAdmin.trim().isEmpty() || !controlAcceso.esAdministrativo(idUsuarioAdmin.trim())) {
            throw new SecurityException("Acceso denegado: solo personal con rol administrativo puede realizar esta operación");
        }
    }

    /** La cita debe caer en un día y una franja del horario de citación vigente (CU32, D-25). */
    private void comprobarHorarioCitacion(LocalDateTime fechaHora) {
        HorarioCitacion horario = parametrosCitacion.horario();
        if (!horario.permite(fechaHora)) {
            throw new IllegalArgumentException("La fecha y hora está fuera del horario de citación ("
                    + horario.apertura() + " a " + horario.cierre() + ", días laborables configurados)");
        }
    }

    private void validarDatosCreacion(DatosCrearCita datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Los datos de la cita no pueden ser nulos");
        }
        if (datos.getIdPaciente() == null || datos.getIdPaciente().trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del paciente es obligatorio");
        }
        if (datos.getTipoCita() == null) {
            throw new IllegalArgumentException("El tipo de cita es obligatorio");
        }
        if (datos.getFechaHora() == null) {
            throw new IllegalArgumentException("La fecha y hora de la cita es obligatoria");
        }
        if (datos.getFechaHora().isBefore(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("La fecha y hora de la cita no puede pertenecer al pasado");
        }
        comprobarHorarioCitacion(datos.getFechaHora());

        // Criterio CA1: Variación según el tipo de cita
        if (datos.getTipoCita() == TipoCita.CONSULTA) {
            if (datos.getIdDoctor() == null || datos.getIdDoctor().trim().isEmpty()) {
                throw new IllegalArgumentException("Las citas de tipo CONSULTA requieren asignar obligatoriamente un doctor");
            }
        } else if (datos.getTipoCita() == TipoCita.PRUEBA_DIAGNOSTICA) {
            if (datos.getIdSalaOEquipo() == null || datos.getIdSalaOEquipo().trim().isEmpty()) {
                throw new IllegalArgumentException("Las citas de tipo PRUEBA_DIAGNOSTICA requieren asignar obligatoriamente sala o equipo");
            }
        }
    }

    private void comprobarDisponibilidadAgendaMedico(String idDoctor, LocalDateTime fechaHora, int duracionMinutos) {
        if (idDoctor == null || idDoctor.isBlank()) {
            return;
        }
        LocalTime inicio = fechaHora.toLocalTime();
        LocalTime fin = inicio.plusMinutes(duracionMinutos);
        List<EventoAgendaMedico> eventos = repositorioEventos.buscarPorDoctorYFecha(idDoctor.trim(), fechaHora.toLocalDate());
        boolean ocupadoEnAgenda = eventos.stream()
                .filter(e -> e.getTipo() != TipoEvento.CONSULTA)
                .anyMatch(e -> e.solapaCon(inicio, fin));
        if (ocupadoEnAgenda) {
            throw new IllegalStateException("El doctor tiene un evento incompatible en su agenda diaria en ese horario");
        }
    }
}
