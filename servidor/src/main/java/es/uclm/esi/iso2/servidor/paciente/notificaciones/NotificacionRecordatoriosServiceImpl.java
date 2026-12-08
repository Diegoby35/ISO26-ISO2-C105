package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioNotificaciones;
import es.uclm.esi.iso2.servidor.notificacion.INotificacionCitaRepository;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCita;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementación del servicio de notificaciones y recordatorios de citas (CU05, D-43). El envío por cada canal
 * lo hace un {@link IEnvioNotificaciones} (D-04), así que el servicio no depende de ningún sistema externo.
 */
public class NotificacionRecordatoriosServiceImpl implements INotificacionRecordatoriosService {

    public static final int ANTELACION_HORAS_POR_DEFECTO = 24;
    /** Mismo error para una cita que no existe y para una de otro paciente: no revela qué citas existen. */
    public static final String CITA_NO_ENCONTRADA = "No tiene ninguna cita con ese identificador.";
    /** Mismo error para un recordatorio que no existe, uno de otro paciente o uno que aún no se ha enviado. */
    public static final String NOTIFICACION_NO_ENCONTRADA = "No tiene ningún recordatorio con ese identificador.";
    public static final String ACCESO_DENEGADO = "Acceso denegado: solo el propio paciente puede consultar sus recordatorios";
    public static final String CITA_CANCELADA = "La cita asociada ha sido cancelada; notificación anulada";
    public static final String CITA_REPROGRAMADA =
            "La cita se ha reprogramado; el recordatorio de la fecha anterior se anula";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");
    private static final DateTimeFormatter FORMATO_ID = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final ICitaRepository citaRepository;
    private final IPacienteRepository pacienteRepository;
    private final ISolicitudRepository solicitudRepository;
    private final ICatalogoPruebas catalogoPruebas;
    private final INotificacionCitaRepository notificacionRepository;
    private final IEnvioNotificaciones envio;
    private final Clock clock;

    public NotificacionRecordatoriosServiceImpl(
            ICitaRepository citaRepository,
            IPacienteRepository pacienteRepository,
            ISolicitudRepository solicitudRepository,
            ICatalogoPruebas catalogoPruebas,
            INotificacionCitaRepository notificacionRepository,
            IEnvioNotificaciones envio,
            Clock clock) {
        this.citaRepository = Objects.requireNonNull(citaRepository);
        this.pacienteRepository = Objects.requireNonNull(pacienteRepository);
        this.solicitudRepository = Objects.requireNonNull(solicitudRepository);
        this.catalogoPruebas = Objects.requireNonNull(catalogoPruebas);
        this.notificacionRepository = Objects.requireNonNull(notificacionRepository);
        this.envio = Objects.requireNonNull(envio);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public ResultadoNotificacionCita programarRecordatorioSegunAntelacion(
            String idCita, int antelacionHoras, CanalNotificacion canal) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }
        if (antelacionHoras <= 0) {
            throw new IllegalArgumentException("La antelación configurada debe ser mayor que 0 horas");
        }
        CanalNotificacion canalEfectivo = canal == null ? CanalNotificacion.APP_MOVIL : canal;

        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .orElseThrow(() -> new IllegalArgumentException("No existe la cita indicada: " + idCita));

        if (cita.getEstado() == EstadoCita.CANCELADA || cita.getEstado() == EstadoCita.REALIZADA) {
            throw new IllegalStateException("No se puede programar recordatorio para una cita en estado " + cita.getEstado());
        }

        FichaPaciente paciente = pacienteRepository.buscarPorId(cita.getIdPaciente())
                .orElseThrow(() -> new IllegalArgumentException("No existe el paciente asociado a la cita: " + cita.getIdPaciente()));

        validarContactoParaCanal(paciente, canalEfectivo);

        ResultadoInstruccionesPreparacion instrucciones = obtenerInstruccionesAsociadas(cita.getId());
        LocalDateTime fechaProgramada = cita.getFechaHora().minusHours(antelacionHoras);
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (fechaProgramada.isBefore(ahora)) {
            fechaProgramada = ahora;
        }

        String idNotificacion = identificador(cita.getId(), cita.getFechaHora(), antelacionHoras, canalEfectivo);
        Optional<NotificacionCita> existente = notificacionRepository.buscarPorId(idNotificacion);
        if (existente.isPresent()) {
            return ResultadoNotificacionCita.desde(existente.get());
        }

        String titulo = "Recordatorio de cita: " + instrucciones.nombrePruebaOConsulta();
        String mensaje = construirMensajeRecordatorio(paciente, cita, instrucciones);

        NotificacionCita nueva = new NotificacionCita(
                idNotificacion,
                cita.getId(),
                paciente.idPaciente(),
                canalEfectivo,
                cita.getFechaHora(),
                fechaProgramada,
                null,
                titulo,
                mensaje,
                instrucciones.resumenFormateado(),
                EstadoNotificacion.PROGRAMADA);

        notificacionRepository.guardarSiNueva(nueva);
        return ResultadoNotificacionCita.desde(notificacionRepository.buscarPorId(idNotificacion).orElse(nueva));
    }

    @Override
    public ResultadoInstruccionesPreparacion obtenerInstruccionesAsociadas(String idCita) {
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }
        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .orElseThrow(() -> new IllegalArgumentException("No existe la cita indicada: " + idCita));

        String nombreActividad = cita.getTipo() == TipoCita.CONSULTA
                ? "Consulta de Radiodiagnóstico"
                : "Prueba Diagnóstica";
        RequisitosPrueba req = RequisitosPrueba.ninguno();

        if (cita.getIdSolicitud() != null) {
            Optional<SolicitudPruebaDiagnostica> solicitudOpt = solicitudRepository.buscarPorId(cita.getIdSolicitud());
            if (solicitudOpt.isPresent()) {
                SolicitudPruebaDiagnostica solicitud = solicitudOpt.get();
                Optional<TipoPrueba> tipoOpt = catalogoPruebas.buscarPorCodigo(solicitud.codigoTipoPrueba());
                if (tipoOpt.isPresent()) {
                    TipoPrueba tipo = tipoOpt.get();
                    nombreActividad = tipo.nombre();
                    if (tipo.requisitos() != null) {
                        req = tipo.requisitos();
                    }
                }
            }
        }

        String resumen = formatearInstrucciones(cita.getTipo(), req);
        return new ResultadoInstruccionesPreparacion(
                cita.getId(),
                cita.getIdPaciente(),
                nombreActividad,
                cita.getFechaHora(),
                req.preparacionPrevia(),
                req.requiereContraste(),
                req.requiereConsentimiento(),
                req.requisitosSeguridad(),
                resumen);
    }

    @Override
    public ResultadoNotificacionCita remitirNotificacionAlCanal(String idNotificacion) {
        if (idNotificacion == null || idNotificacion.isBlank()) {
            throw new IllegalArgumentException("El identificador de la notificación es obligatorio");
        }
        NotificacionCita notificacion = notificacionRepository.buscarPorId(idNotificacion.trim())
                .orElseThrow(() -> new IllegalArgumentException("No existe la notificación: " + idNotificacion));

        if (notificacion.estado() == EstadoNotificacion.CANCELADA) {
            throw new IllegalStateException("No se puede remitir una notificación cancelada");
        }
        if (notificacion.estado() == EstadoNotificacion.ENVIADA || notificacion.estado() == EstadoNotificacion.LEIDA) {
            return ResultadoNotificacionCita.desde(notificacion);
        }

        Optional<Cita> citaOpt = citaRepository.buscarPorId(notificacion.idCita());
        if (citaOpt.isPresent() && citaOpt.get().getEstado() == EstadoCita.CANCELADA) {
            NotificacionCita cancelada = notificacion.marcarCancelada();
            notificacionRepository.guardar(cancelada);
            throw new IllegalStateException(CITA_CANCELADA);
        }
        if (citaOpt.isPresent() && !citaOpt.get().getFechaHora().equals(notificacion.fechaHoraCita())) {
            notificacionRepository.guardar(notificacion.marcarCancelada());
            throw new IllegalStateException(CITA_REPROGRAMADA);
        }

        FichaPaciente paciente = pacienteRepository.buscarPorId(notificacion.idPaciente())
                .orElseThrow(() -> new IllegalArgumentException("No existe el paciente destinatario"));
        validarContactoParaCanal(paciente, notificacion.canal());

        envio.enviar(notificacion, paciente);
        NotificacionCita enviada = notificacion.marcarEnviada(LocalDateTime.now(clock));
        notificacionRepository.guardar(enviada);
        return ResultadoNotificacionCita.desde(enviada);
    }

    @Override
    public ResultadoProgramacionRecordatorios procesarRecordatoriosPendientes(
            int antelacionHorasPorDefecto, CanalNotificacion canalPorDefecto) {
        int antelacion = antelacionHorasPorDefecto > 0 ? antelacionHorasPorDefecto : ANTELACION_HORAS_POR_DEFECTO;
        CanalNotificacion canal = canalPorDefecto == null ? CanalNotificacion.APP_MOVIL : canalPorDefecto;
        LocalDateTime ahora = LocalDateTime.now(clock);

        int programados = 0;
        int remitidos = 0;
        int omitidas = 0;
        List<ResultadoNotificacionCita> procesadas = new ArrayList<>();

        for (Cita cita : citaRepository.obtenerTodas()) {
            anularObsoletos(cita);
            if (cita.getEstado() != EstadoCita.PROGRAMADA && cita.getEstado() != EstadoCita.REPROGRAMADA) {
                continue;
            }
            if (cita.getFechaHora().isBefore(ahora)) {
                omitidas++;
                continue;
            }
            LocalDateTime limiteRecordatorio = cita.getFechaHora().minusHours(antelacion);
            if (!limiteRecordatorio.isAfter(ahora)) {
                try {
                    String idDet = identificador(cita.getId(), cita.getFechaHora(), antelacion, canal);
                    boolean eraNueva = notificacionRepository.buscarPorId(idDet).isEmpty();
                    ResultadoNotificacionCita prog = programarRecordatorioSegunAntelacion(cita.getId(), antelacion, canal);
                    if (eraNueva) {
                        programados++;
                    }
                    if (prog.estado() == EstadoNotificacion.PROGRAMADA) {
                        ResultadoNotificacionCita env = remitirNotificacionAlCanal(prog.idNotificacion());
                        remitidos++;
                        procesadas.add(env);
                    }
                } catch (RuntimeException ex) {
                    omitidas++;
                }
            }
        }

        return new ResultadoProgramacionRecordatorios(programados, remitidos, omitidas, List.copyOf(procesadas));
    }

    @Override
    public List<ResultadoNotificacionCita> recibirRecordatorios(String idSolicitante, String idPaciente) {
        verificarAccesoPaciente(idSolicitante, idPaciente);
        // Solo lee: consultar el buzón no cambia el estado de los recordatorios (eso es marcarComoLeida).
        return notificacionRepository.buscarPorPaciente(idPaciente.trim()).stream()
                .filter(NotificacionRecordatoriosServiceImpl::visibleParaElPaciente)
                .map(ResultadoNotificacionCita::desde)
                .toList();
    }

    @Override
    public ResultadoNotificacionCita marcarComoLeida(String idSolicitante, String idNotificacion) {
        if (idSolicitante == null || idSolicitante.isBlank()) {
            throw new SecurityException(ACCESO_DENEGADO);
        }
        if (idNotificacion == null || idNotificacion.isBlank()) {
            throw new IllegalArgumentException("El identificador del recordatorio es obligatorio");
        }
        String paciente = idSolicitante.trim();
        NotificacionCita notificacion = notificacionRepository.buscarPorId(idNotificacion.trim())
                .filter(n -> n.idPaciente().equals(paciente) && visibleParaElPaciente(n))
                .orElseThrow(() -> new IllegalArgumentException(NOTIFICACION_NO_ENCONTRADA));
        if (notificacion.estado() == EstadoNotificacion.LEIDA) {
            return ResultadoNotificacionCita.desde(notificacion);
        }
        NotificacionCita leida = notificacion.marcarLeida();
        notificacionRepository.guardar(leida);
        return ResultadoNotificacionCita.desde(leida);
    }

    @Override
    public ResultadoInstruccionesPreparacion consultarInstruccionesPreparacion(
            String idSolicitante, String idPaciente, String idCita) {
        verificarAccesoPaciente(idSolicitante, idPaciente);
        if (idCita == null || idCita.isBlank()) {
            throw new IllegalArgumentException("El identificador de la cita es obligatorio");
        }
        // Primero la titularidad: una cita que no existe y una de otro paciente dan el mismo error.
        String paciente = idPaciente.trim();
        Cita cita = citaRepository.buscarPorId(idCita.trim())
                .filter(c -> paciente.equals(c.getIdPaciente()))
                .orElseThrow(() -> new IllegalArgumentException(CITA_NO_ENCONTRADA));
        return obtenerInstruccionesAsociadas(cita.getId());
    }

    /**
     * Anula los recordatorios todavía sin enviar que ya no valen: todos los de una cita cancelada (por el paciente,
     * CU04, o por admisión, CU26) y, si la cita sigue en pie, los que se programaron para otra fecha porque el CU25 la
     * reprogramó. Los ya enviados no se tocan: se quedan en el buzón como historial.
     */
    private void anularObsoletos(Cita cita) {
        boolean cancelada = cita.getEstado() == EstadoCita.CANCELADA;
        for (NotificacionCita notificacion : notificacionRepository.buscarPorCita(cita.getId())) {
            if (notificacion.estado() == EstadoNotificacion.PROGRAMADA
                    && (cancelada || !notificacion.fechaHoraCita().equals(cita.getFechaHora()))) {
                notificacionRepository.guardar(notificacion.marcarCancelada());
            }
        }
    }

    /** El paciente solo ve los recordatorios que ya se le han enviado (los programados y anulados no). */
    private static boolean visibleParaElPaciente(NotificacionCita notificacion) {
        return notificacion.estado() == EstadoNotificacion.ENVIADA || notificacion.estado() == EstadoNotificacion.LEIDA;
    }

    private void verificarAccesoPaciente(String idSolicitante, String idPaciente) {
        if (idPaciente == null || idPaciente.isBlank()) {
            throw new IllegalArgumentException("El identificador del paciente es obligatorio");
        }
        if (idSolicitante == null || idSolicitante.isBlank() || !idSolicitante.trim().equals(idPaciente.trim())) {
            throw new SecurityException(ACCESO_DENEGADO);
        }
        if (pacienteRepository.buscarPorId(idPaciente.trim()).isEmpty()) {
            throw new IllegalArgumentException("No existe el paciente indicado: " + idPaciente);
        }
    }

    private void validarContactoParaCanal(FichaPaciente paciente, CanalNotificacion canal) {
        if (canal == CanalNotificacion.CORREO_ELECTRONICO && paciente.correo().isBlank()) {
            throw new IllegalArgumentException("El paciente no dispone de correo electrónico configurado");
        }
        if (canal == CanalNotificacion.SMS && paciente.telefono().isBlank()) {
            throw new IllegalArgumentException("El paciente no dispone de teléfono móvil configurado");
        }
    }

    /**
     * Identificador determinista del recordatorio: {@code NOTIF-idCita-aaaaMMddHHmm-antelaciónH-CANAL}. Lleva la fecha
     * y hora de la cita para que, si el CU25 la reprograma (mismo identificador de cita, D-12), el recordatorio de la
     * nueva fecha sea otro distinto y no se reutilice el de la fecha anterior.
     */
    static String identificador(String idCita, LocalDateTime fechaHoraCita, int antelacionHoras, CanalNotificacion canal) {
        return "NOTIF-" + idCita + "-" + fechaHoraCita.format(FORMATO_ID) + "-" + antelacionHoras + "H-" + canal.name();
    }

    private String construirMensajeRecordatorio(
            FichaPaciente paciente, Cita cita, ResultadoInstruccionesPreparacion instrucciones) {
        StringBuilder sb = new StringBuilder();
        sb.append("Estimado/a ").append(paciente.nombre()).append(" ").append(paciente.apellidos())
          .append(", le recordamos su cita de ").append(instrucciones.nombrePruebaOConsulta())
          .append(" el día ").append(cita.getFechaHora().format(FORMATO_FECHA));
        if (cita.getIdSalaOEquipo() != null) {
            sb.append(" (Sala/Equipo: ").append(cita.getIdSalaOEquipo()).append(")");
        }
        sb.append(". ").append(instrucciones.resumenFormateado());
        return sb.toString();
    }

    private String formatearInstrucciones(TipoCita tipoCita, RequisitosPrueba req) {
        List<String> partes = new ArrayList<>();
        if (!req.preparacionPrevia().isBlank()) {
            partes.add("Preparación previa: " + req.preparacionPrevia());
        }
        if (req.requiereContraste()) {
            partes.add("Requiere administración de contraste");
        }
        if (req.requiereConsentimiento()) {
            partes.add("Acudir con consentimiento informado firmado");
        }
        if (!req.requisitosSeguridad().isBlank()) {
            partes.add("Seguridad: " + req.requisitosSeguridad());
        }
        if (partes.isEmpty()) {
            return tipoCita == TipoCita.CONSULTA
                    ? "Acuda 10 minutos antes con su tarjeta sanitaria y documentación clínica previa."
                    : "No requiere preparación previa especial. Acuda 15 minutos antes con su tarjeta sanitaria.";
        }
        return String.join(". ", partes) + ".";
    }
}