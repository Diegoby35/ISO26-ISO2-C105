package es.uclm.esi.iso2.servidor.paciente.incidencias;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;
import es.uclm.esi.iso2.servidor.notificacion.AvisoIncidenciaAdmision;
import es.uclm.esi.iso2.servidor.notificacion.IAvisoAdmision;
import es.uclm.esi.iso2.servidor.paciente.IControlAccesoPaciente;

/**
 * Lógica del CU08, parte del paciente (D-53). Lee el modelo compartido de citas sin cambiarlo y guarda las
 * incidencias en su propio registro, aparte de las del médico (CU21, D-35).
 *
 * <p>Orden de las comprobaciones: paciente autorizado ({@code SecurityException}), datos
 * ({@code IllegalArgumentException}), la cita es suya ({@code SecurityException}, el mismo error para una ajena y una
 * que no existe, D-39) y el formulario no se había enviado ya ({@code IllegalStateException}). Se puede comunicar una
 * incidencia de cualquier cita suya, sea cual sea su estado: una queja puede ser justo por un retraso en una cita ya
 * hecha o por una cancelación.</p>
 *
 * <p>Primero se avisa a Admisión y después se guarda, bloqueando el registro de incidencias. Si el aviso falla, la
 * incidencia no se guarda y el identificador de envío se libera para que el paciente pueda reintentar (como el
 * CU06, D-49).</p>
 */
public class ComunicacionIncidenciasServiceImpl implements IComunicacionIncidenciasService {

    /** Longitud máxima de la descripción, igual que en el CU21. */
    public static final int MAX_DESCRIPCION = 1000;
    /** Lugar que se muestra si una prueba todavía no tiene sala ni equipo. */
    static final String SIN_LUGAR = "Por asignar";
    static final String AVISO_COMUNICADA = "Su incidencia se ha comunicado a Admisión. Aquí podrá ver si sigue "
            + "abierta y, cuando la cierren, su respuesta.";

    private final IControlAccesoPaciente controlAcceso;
    private final ICitaRepository citas;
    private final IIncidenciaPacienteRepository incidencias;
    private final IAvisoAdmision avisoAdmision;
    private final Clock reloj;

    public ComunicacionIncidenciasServiceImpl(IControlAccesoPaciente controlAcceso, ICitaRepository citas,
                                              IIncidenciaPacienteRepository incidencias, IAvisoAdmision avisoAdmision,
                                              Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.incidencias = Objects.requireNonNull(incidencias, "El registro de incidencias es obligatorio");
        this.avisoAdmision = Objects.requireNonNull(avisoAdmision, "El aviso a Admisión es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoIncidenciasPaciente consultarIncidencias(String idPaciente) {
        autorizar(idPaciente);
        List<CitaIncidencia> suyas = citas.buscarPorPaciente(idPaciente).stream()
                .sorted(Comparator.comparing(Cita::getFechaHora).reversed().thenComparing(Cita::getId))
                .map(cita -> new CitaIncidencia(cita.getId(), cita.getFechaHora(), cita.getTipo(), lugar(cita),
                        cita.getEstado()))
                .toList();
        List<ResultadoIncidenciaPaciente> comunicadas = incidencias.buscarPorPaciente(idPaciente).stream()
                .map(incidencia -> ResultadoIncidenciaPaciente.desde(incidencia, fechaCita(incidencia.idCita()), null))
                .toList();
        return new ResultadoIncidenciasPaciente(idPaciente, suyas, comunicadas, UUID.randomUUID().toString());
    }

    @Override
    public ResultadoIncidenciaPaciente comunicarIncidencia(String idPaciente, DatosIncidenciaPaciente datos) {
        // 1. Solo un paciente identificado
        autorizar(idPaciente);
        // 2. Datos completos y válidos
        if (datos == null) {
            throw new IllegalArgumentException("Indique la cita, el tipo de incidencia y qué ha pasado.");
        }
        String idCita = obligatorio(datos.idCita(), "Indique la cita a la que se refiere la incidencia.");
        if (datos.tipo() == null) {
            throw new IllegalArgumentException("Indique el tipo de incidencia.");
        }
        String descripcion = obligatorio(datos.descripcion(), "Cuente qué ha pasado en la descripción.");
        if (descripcion.length() > MAX_DESCRIPCION) {
            throw new IllegalArgumentException("La descripción no puede superar los " + MAX_DESCRIPCION
                    + " caracteres.");
        }
        String claveEnvio = obligatorio(datos.claveEnvio(), "Falta el identificador de envío del formulario; "
                + "vuelva a abrir la página.");
        synchronized (incidencias) {
            // 3. La cita es suya: una que no existe y una de otro paciente dan el mismo error (D-39)
            Cita cita = citas.buscarPorId(idCita)
                    .filter(c -> idPaciente.equals(c.getIdPaciente()))
                    .orElseThrow(() -> new SecurityException("La cita no existe o no es suya."));
            // 4. El mismo formulario solo se acepta una vez (doble clic)
            if (!incidencias.reservarClaveEnvio(claveEnvio)) {
                throw new IllegalStateException("El formulario se envió dos veces; la incidencia ya estaba "
                        + "comunicada.");
            }
            IncidenciaPaciente nueva = IncidenciaPaciente.abierta(
                    "INCP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT), idPaciente,
                    cita.getId(), datos.tipo(), descripcion, LocalDateTime.now(reloj));
            try {
                avisoAdmision.avisar(new AvisoIncidenciaAdmision(nueva.id(), nueva.tipo(), nueva.comunicadaEn()));
            } catch (RuntimeException e) {
                incidencias.liberarClaveEnvio(claveEnvio);
                throw new IllegalStateException("No se ha podido avisar a Admisión y la incidencia no se ha "
                        + "guardado. Inténtelo de nuevo.", e);
            }
            try {
                incidencias.anadir(nueva);
            } catch (RuntimeException e) {
                incidencias.liberarClaveEnvio(claveEnvio);
                throw e;
            }
            return ResultadoIncidenciaPaciente.desde(nueva, cita.getFechaHora(), AVISO_COMUNICADA);
        }
    }

    private LocalDateTime fechaCita(String idCita) {
        return citas.buscarPorId(idCita).map(Cita::getFechaHora).orElse(null);
    }

    /** Igual que en el CU03: una consulta siempre tiene médico; una prueba puede no tener sala. */
    private static String lugar(Cita cita) {
        if (cita.getTipo() == TipoCita.CONSULTA) {
            return "Consulta del médico " + cita.getIdDoctor();
        }
        return cita.getIdSalaOEquipo() == null ? SIN_LUGAR : "Sala o equipo " + cita.getIdSalaOEquipo();
    }

    private void autorizar(String idPaciente) {
        if (!controlAcceso.esPaciente(idPaciente)) {
            throw new SecurityException("Solo un paciente identificado puede comunicar incidencias.");
        }
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
