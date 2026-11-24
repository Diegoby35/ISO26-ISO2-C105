package es.uclm.esi.iso2.servidor.administracion.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.administracion.citas.IControlAccesoAdministrativo;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedico;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;

/**
 * Implementación del servicio de gestión de agenda diaria de los médicos (CU27).
 */
public class GestionAgendaDiariaServiceImpl implements IGestionAgendaDiariaService {

    private final IControlAccesoAdministrativo controlAcceso;
    private final IEventoAgendaMedicoRepository repositorioEventos;
    private final Clock reloj;

    public GestionAgendaDiariaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IEventoAgendaMedicoRepository repositorioEventos,
                                         Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.repositorioEventos = Objects.requireNonNull(repositorioEventos, "El repositorio de eventos es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    public GestionAgendaDiariaServiceImpl(IControlAccesoAdministrativo controlAcceso,
                                         IEventoAgendaMedicoRepository repositorioEventos) {
        this(controlAcceso, repositorioEventos, Clock.systemDefaultZone());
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
}
