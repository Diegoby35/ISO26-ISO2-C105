package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;

/**
 * Lógica del CU02 (D-45). Lee el modelo compartido de citas sin cambiarlo y guarda las confirmaciones en su
 * propio registro, para no añadir un estado a {@code EstadoCita} que obligaría a cambiar todos los casos de uso
 * que cuentan las citas programadas o reprogramadas como ocupadas.
 *
 * <p>Una cita se puede confirmar si es del paciente, está programada o reprogramada, todavía no ha llegado y no
 * tiene ya una confirmación vigente. Orden de las comprobaciones: paciente autorizado, selección no vacía,
 * citas del paciente y citas confirmables. Se comprueba todo antes de guardar nada (todas o ninguna), bloqueando
 * el repositorio de citas compartido como el CU04, el CU20 y el CU21.</p>
 */
public class ConfirmacionCitasServiceImpl implements IConfirmacionCitasService {

    /** Lugar que se muestra si una prueba todavía no tiene sala ni equipo. */
    static final String SIN_LUGAR = "Por asignar";

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final IConfirmacionCitaRepository confirmaciones;
    private final Clock reloj;

    public ConfirmacionCitasServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                        IConfirmacionCitaRepository confirmaciones, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.confirmaciones = Objects.requireNonNull(confirmaciones, "El registro de confirmaciones es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoAgendaConfirmaciones consultarAgenda(String idPaciente) {
        autorizar(idPaciente);
        return agenda(idPaciente, LocalDateTime.now(reloj));
    }

    @Override
    public ResultadoConfirmacion confirmar(String idPaciente, List<String> idsCitas) {
        // 1. Solo un paciente identificado
        autorizar(idPaciente);
        // 2. Al menos una cita
        Set<String> elegidas = new LinkedHashSet<>();
        if (idsCitas != null) {
            idsCitas.stream().filter(id -> id != null && !id.isBlank()).map(String::strip).forEach(elegidas::add);
        }
        if (elegidas.isEmpty()) {
            throw new IllegalArgumentException("Seleccione al menos una cita para confirmar.");
        }
        synchronized (citas) {
            LocalDateTime ahora = LocalDateTime.now(reloj);
            // 3. Todas son suyas: una cita que no existe y una de otro paciente dan el mismo error (D-39)
            List<Cita> aConfirmar = new ArrayList<>();
            for (String idCita : elegidas) {
                aConfirmar.add(citas.buscarPorId(idCita)
                        .filter(cita -> idPaciente.equals(cita.getIdPaciente()))
                        .orElseThrow(() -> new SecurityException(
                                "Alguna de las citas elegidas no existe o no es suya. No se ha confirmado ninguna.")));
            }
            // 4. Todas se pueden confirmar; si alguna no, no se confirma ninguna
            for (Cita cita : aConfirmar) {
                comprobarConfirmable(cita, ahora);
            }
            List<CitaConfirmable> confirmadas = aConfirmar.stream()
                    .map(cita -> resumen(cita, confirmaciones.guardar(
                            new ConfirmacionCita(cita.getId(), idPaciente, cita.getFechaHora(), ahora))))
                    .sorted(Comparator.comparing(CitaConfirmable::fechaHora).thenComparing(CitaConfirmable::idCita))
                    .toList();
            String aviso = confirmadas.size() == 1
                    ? "Ha confirmado su cita del " + confirmadas.get(0).fechaHora().format(FORMATO) + "."
                    : "Ha confirmado " + confirmadas.size() + " citas.";
            return new ResultadoConfirmacion(confirmadas, agenda(idPaciente, ahora), aviso);
        }
    }

    private void comprobarConfirmable(Cita cita, LocalDateTime ahora) {
        String cuando = cita.getFechaHora().format(FORMATO);
        if (cita.getEstado() == EstadoCita.CANCELADA) {
            throw new IllegalStateException("La cita del " + cuando + " está cancelada y no se puede confirmar. "
                    + "No se ha confirmado ninguna.");
        }
        if (cita.getEstado() == EstadoCita.REALIZADA) {
            throw new IllegalStateException("La cita del " + cuando + " ya se ha realizado. "
                    + "No se ha confirmado ninguna.");
        }
        if (!cita.getFechaHora().isAfter(ahora)) {
            throw new IllegalStateException("La cita del " + cuando + " ya ha pasado; solo se pueden confirmar "
                    + "citas futuras. No se ha confirmado ninguna.");
        }
        if (confirmacionVigente(cita).isPresent()) {
            throw new IllegalStateException("La cita del " + cuando + " ya estaba confirmada. "
                    + "No se ha confirmado ninguna.");
        }
    }

    private ResultadoAgendaConfirmaciones agenda(String idPaciente, LocalDateTime ahora) {
        List<CitaConfirmable> pendientes = citas.buscarPorPaciente(idPaciente).stream()
                .filter(cita -> esPendiente(cita) && cita.getFechaHora().isAfter(ahora))
                .map(cita -> resumen(cita, confirmacionVigente(cita).orElse(null)))
                .sorted(Comparator.comparing(CitaConfirmable::fechaHora).thenComparing(CitaConfirmable::idCita))
                .toList();
        return new ResultadoAgendaConfirmaciones(idPaciente, pendientes);
    }

    private Optional<ConfirmacionCita> confirmacionVigente(Cita cita) {
        return confirmaciones.buscarPorCita(cita.getId()).filter(confirmacion -> confirmacion.vigentePara(cita));
    }

    private static CitaConfirmable resumen(Cita cita, ConfirmacionCita confirmacion) {
        return new CitaConfirmable(cita.getId(), cita.getFechaHora(), cita.getTipo(), lugar(cita), cita.getEstado(),
                confirmacion == null ? null : confirmacion.confirmadaEn());
    }

    /** Igual que en el CU01: una consulta siempre tiene médico ({@link Cita} lo exige); una prueba puede no tener sala. */
    private static String lugar(Cita cita) {
        if (cita.getTipo() == TipoCita.CONSULTA) {
            return "Consulta del médico " + cita.getIdDoctor();
        }
        return cita.getIdSalaOEquipo() == null ? SIN_LUGAR : "Sala o equipo " + cita.getIdSalaOEquipo();
    }

    private static boolean esPendiente(Cita cita) {
        return cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.REPROGRAMADA;
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede consultar y confirmar sus citas.");
        }
    }
}
