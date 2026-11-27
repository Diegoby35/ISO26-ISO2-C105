package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;

/**
 * Lógica del CU16: comprueba permisos, valida el estado de la agenda y los conflictos con las citas
 * ya programadas, y solo guarda los cambios válidos. El listado con filtros lo hace el CU17 (D-16).
 */
public class GestionAgendasServiceImpl implements IGestionAgendasService {

    private final IControlAccesoMedico controlAcceso;
    private final IAgendaRepository agendas;
    private final ICitaRepository citas;
    private final Clock reloj;

    public GestionAgendasServiceImpl(IControlAccesoMedico controlAcceso,
                                     IAgendaRepository agendas,
                                     ICitaRepository citas,
                                     Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.agendas = Objects.requireNonNull(agendas);
        this.citas = Objects.requireNonNull(citas);
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override
    public ResultadoAgenda consultarAgenda(String idMedico, String idAgenda) {
        comprobarMedico(idMedico);
        AgendaRealizacion agenda = buscarAgenda(idAgenda);
        if (agenda.estaRealizada()) {
            throw new IllegalStateException("La agenda ya se ha realizado y no está disponible.");
        }
        return aVista(agenda, idMedico);
    }

    @Override
    public ResultadoAgenda bloquearHueco(String idMedico, DatosHueco datos) {
        AgendaRealizacion agenda = agendaModificablePor(idMedico, datos);
        LocalTime inicioHueco = datos.inicioHueco();
        // Conflicto de planificación: no se bloquea un hueco que ya tiene una cita activa (CU25).
        if (estaOcupado(agenda, inicioHueco)) {
            throw new IllegalStateException(
                    "El hueco de las " + inicioHueco + " ya tiene una cita programada; no se puede bloquear.");
        }
        agenda.bloquear(inicioHueco, datos.motivo());
        agendas.guardar(agenda);
        return aVista(agenda, idMedico);
    }

    @Override
    public ResultadoAgenda desbloquearHueco(String idMedico, DatosHueco datos) {
        AgendaRealizacion agenda = agendaModificablePor(idMedico, datos);
        agenda.desbloquear(datos.inicioHueco());
        agendas.guardar(agenda);
        return aVista(agenda, idMedico);
    }

    /** Comprobaciones comunes a las operaciones que cambian la agenda, en el orden en que se aplican. */
    private AgendaRealizacion agendaModificablePor(String idMedico, DatosHueco datos) {
        // 1. Identidad y permisos de médico, antes de procesar nada
        comprobarMedico(idMedico);
        // 2. Datos obligatorios
        if (datos == null) {
            throw new IllegalArgumentException("Los datos del hueco son obligatorios.");
        }
        LocalTime inicioHueco = datos.inicioHueco();
        if (inicioHueco == null) {
            throw new IllegalArgumentException("La hora del hueco es obligatoria.");
        }
        // 3. La agenda debe existir
        AgendaRealizacion agenda = buscarAgenda(datos.idAgenda());
        // 4. Solo su responsable puede cambiarla: un médico no altera la planificación de agendas ajenas
        if (!agenda.getIdMedicoResponsable().equals(idMedico)) {
            throw new SecurityException("Solo el médico responsable de la agenda puede modificar su disponibilidad.");
        }
        // 5. Solo agendas aún no realizadas (ciclo de vida) y de hoy en adelante (fecha pasada)
        if (agenda.estaRealizada()) {
            throw new IllegalStateException("La agenda ya se ha realizado y no se puede modificar.");
        }
        if (agenda.getFecha().isBefore(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("No se pueden modificar agendas de días pasados.");
        }
        // 6. La hora debe ser la de un hueco de la agenda
        if (!agenda.esHoraDeHueco(inicioHueco)) {
            throw new IllegalArgumentException("La hora indicada no corresponde a ningún hueco de la agenda.");
        }
        return agenda;
    }

    private AgendaRealizacion buscarAgenda(String idAgenda) {
        if (idAgenda == null || idAgenda.isBlank()) {
            throw new IllegalArgumentException("El campo 'agenda' es obligatorio.");
        }
        return agendas.buscarPorId(idAgenda)
                .orElseThrow(() -> new IllegalArgumentException("La agenda " + idAgenda.strip() + " no existe."));
    }

    private void comprobarMedico(String idMedico) {
        if (idMedico == null || idMedico.isBlank() || !controlAcceso.esMedicoAutorizado(idMedico)) {
            throw new SecurityException("Solo un médico autorizado puede consultar y gestionar las agendas.");
        }
    }

    private boolean estaOcupado(AgendaRealizacion agenda, LocalTime hora) {
        return citas.existeConflictoSala(agenda.getIdSalaOEquipo(), agenda.fechaHora(hora), null);
    }

    private ResultadoAgenda aVista(AgendaRealizacion agenda, String idMedico) {
        List<HuecoAgenda> huecos = new ArrayList<>();
        for (LocalTime hora : agenda.horasDeHueco()) {
            EstadoHueco estado;
            if (estaOcupado(agenda, hora)) {
                estado = EstadoHueco.OCUPADO;
            } else if (agenda.estaBloqueado(hora)) {
                estado = EstadoHueco.BLOQUEADO;
            } else {
                estado = EstadoHueco.LIBRE;
            }
            huecos.add(new HuecoAgenda(hora, hora.plusMinutes(agenda.getMinutosPorHueco()), estado,
                    agenda.motivoBloqueo(hora)));
        }
        boolean gestionable = agenda.getIdMedicoResponsable().equals(idMedico)
                && !agenda.getFecha().isBefore(LocalDate.now(reloj));
        return new ResultadoAgenda(agenda.getId(), agenda.getIdSalaOEquipo(), agenda.getModalidad(),
                agenda.getIdMedicoResponsable(), agenda.getFecha(), huecos, gestionable);
    }
}
