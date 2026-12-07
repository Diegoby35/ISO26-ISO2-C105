package es.uclm.esi.iso2.servidor.administrador.actividad;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;

/**
 * Lógica del CU34: comprueba que es administrador, valida los filtros, devuelve los eventos sin alterarlos
 * y deja constancia de la propia consulta (auditoría de la auditoría, D-38).
 */
public class AuditoriaSistemaServiceImpl implements IAuditoriaSistemaService {

    static final String CASO_DE_USO = "CU34";

    private static final Comparator<EventoSistema> MAS_RECIENTE_PRIMERO =
            Comparator.comparing(EventoSistema::fechaHora).reversed();

    private final IControlAccesoAdministrador controlAcceso;
    private final IEventoSistemaRepository eventos;
    private final IRegistroActividad registro;

    public AuditoriaSistemaServiceImpl(IControlAccesoAdministrador controlAcceso, IEventoSistemaRepository eventos,
                                       IRegistroActividad registro) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.eventos = Objects.requireNonNull(eventos);
        this.registro = Objects.requireNonNull(registro);
    }

    @Override
    public ResultadoActividad consultarEventos(String idAdministrador, DatosConsultaActividad datos) {
        // 1. Identidad y permisos: solo el administrador del sistema ve la auditoría
        if (idAdministrador == null || idAdministrador.isBlank() || !controlAcceso.esAdministrador(idAdministrador)) {
            registrarConsulta(idAdministrador, "Consulta rechazada por permisos", ResultadoEvento.DENEGADO);
            throw new SecurityException("Solo un administrador del sistema puede consultar la auditoría del sistema.");
        }
        DatosConsultaActividad filtros = datos == null ? new DatosConsultaActividad(null, null, null, null) : datos;
        // 2. Filtros coherentes
        LocalDate desde = filtros.desde();
        LocalDate hasta = filtros.hasta();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            registrarConsulta(idAdministrador, "Consulta con fechas no válidas", ResultadoEvento.FALLIDO);
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        }
        String idUsuario = filtros.idUsuario() == null || filtros.idUsuario().isBlank()
                ? null : filtros.idUsuario().strip();
        TipoEventoSistema tipo = filtros.tipo();
        // 3. Eventos que cumplen los filtros, del más reciente al más antiguo (antes de registrar esta consulta)
        List<EventoSistema> encontrados = eventos.obtenerTodos().stream()
                .filter(e -> idUsuario == null || idUsuario.equalsIgnoreCase(e.idUsuario()))
                .filter(e -> desde == null || !e.fechaHora().toLocalDate().isBefore(desde))
                .filter(e -> hasta == null || !e.fechaHora().toLocalDate().isAfter(hasta))
                .filter(e -> tipo == null || e.tipo() == tipo)
                .sorted(MAS_RECIENTE_PRIMERO)
                .toList();
        registrarConsulta(idAdministrador, "Consulta de " + encontrados.size() + " eventos", ResultadoEvento.CORRECTO);
        return new ResultadoActividad(idUsuario, desde, hasta, tipo, encontrados);
    }

    private void registrarConsulta(String idUsuario, String detalle, ResultadoEvento resultado) {
        registro.registrar(CASO_DE_USO, idUsuario, TipoEventoSistema.CONSULTA_AUDITORIA, detalle, resultado);
    }
}
