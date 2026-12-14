package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.actividad.CategoriaEvento;
import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.Resumen;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorCasoDeUso;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorDia;
import es.uclm.esi.iso2.servidor.administrador.reportes.ReporteUso.UsoPorTipoUsuario;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;

/**
 * Lógica del CU38 (D-55). Lee los registros de solo añadir del CU34 (eventos de sesión y de administración) y
 * del CU35 (accesos a datos clínicos) sin cambiarlos, los agrega por tipo de usuario, caso de uso y día, y
 * deja en el registro de actividad cada generación del reporte, también las rechazadas.
 *
 * <p>Los fallos de integración (CU36) no cuentan: son del funcionamiento de los sistemas del hospital, no del
 * uso que hacen las personas.</p>
 */
public class ReportesUsoServiceImpl implements IReportesUsoService {

    static final String CASO_DE_USO = "CU38";
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final IControlAccesoAdministrador controlAcceso;
    private final IEventoSistemaRepository eventos;
    private final IAccesoClinicoRepository accesos;
    private final IDirectorioRoles directorio;
    private final IRegistroActividad registro;
    private final Clock reloj;

    public ReportesUsoServiceImpl(IControlAccesoAdministrador controlAcceso, IEventoSistemaRepository eventos,
                                  IAccesoClinicoRepository accesos, IDirectorioRoles directorio,
                                  IRegistroActividad registro, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.eventos = Objects.requireNonNull(eventos, "El registro de eventos es obligatorio");
        this.accesos = Objects.requireNonNull(accesos, "El registro de accesos clínicos es obligatorio");
        this.directorio = Objects.requireNonNull(directorio, "El directorio de roles es obligatorio");
        this.registro = Objects.requireNonNull(registro, "El registro de actividad es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ReporteUso generarReporte(String idAdministrador, DatosReporteUso datos) {
        ReporteUso reporte = calcular(idAdministrador, datos);
        registrar(idAdministrador, "Reporte de uso " + periodo(reporte) + " consultado", ResultadoEvento.CORRECTO);
        return reporte;
    }

    @Override
    public ArchivoReporte exportarReporte(String idAdministrador, DatosReporteUso datos, FormatoReporte formato) {
        ReporteUso reporte = calcular(idAdministrador, datos);
        if (formato == null) {
            registrar(idAdministrador, "Descarga sin formato", ResultadoEvento.FALLIDO);
            throw new IllegalArgumentException("Hay que elegir el formato del fichero (CSV o PDF).");
        }
        byte[] contenido = formato == FormatoReporte.CSV
                ? ExportadorCsvReporteUso.exportar(reporte) : ExportadorPdfReporteUso.exportar(reporte);
        registrar(idAdministrador, "Reporte de uso " + periodo(reporte) + " descargado en " + formato,
                ResultadoEvento.CORRECTO);
        return new ArchivoReporte(nombreFichero(reporte, formato), formato, contenido);
    }

    /** Nombre del fichero: reporte-uso_AAAA-MM-DD_AAAA-MM-DD[_rol].extensión, sin espacios ni tildes. */
    static String nombreFichero(ReporteUso reporte, FormatoReporte formato) {
        return "reporte-uso_" + reporte.desde() + "_" + reporte.hasta()
                + (reporte.tipoUsuario() == null ? "" : "_" + reporte.tipoUsuario().name().toLowerCase())
                + "." + formato.extension();
    }

    private ReporteUso calcular(String idAdministrador, DatosReporteUso datos) {
        // 1. Permiso antes que los datos
        if (!controlAcceso.esAdministrador(idAdministrador == null ? null : idAdministrador.strip())) {
            registrar(idAdministrador, "Reporte de uso rechazado por permisos", ResultadoEvento.DENEGADO);
            throw new SecurityException("Solo un administrador del sistema puede generar reportes de uso.");
        }
        // 2. Periodo cerrado, en orden y de como mucho un año
        try {
            validar(datos);
        } catch (IllegalArgumentException e) {
            registrar(idAdministrador, "Reporte de uso con filtros no válidos", ResultadoEvento.FALLIDO);
            throw e;
        }
        LocalDate desde = datos.desde();
        LocalDate hasta = datos.hasta();
        Rol filtro = datos.tipoUsuario();

        // 3. Registros del periodo y del tipo de usuario pedido (no se modifican)
        List<EventoSistema> eventosPeriodo = eventos.obtenerTodos().stream()
                .filter(e -> e.categoria() != CategoriaEvento.INTEGRACION)
                .filter(e -> enPeriodo(e.fechaHora(), desde, hasta))
                .filter(e -> deTipo(e.idUsuario(), filtro))
                .toList();
        List<AccesoClinico> accesosPeriodo = accesos.obtenerTodas().stream()
                .filter(a -> enPeriodo(a.fechaHora(), desde, hasta))
                .filter(a -> deTipo(a.idUsuario(), filtro))
                .toList();

        // 4. Agregados
        return new ReporteUso(desde, hasta, filtro, LocalDateTime.now(reloj),
                resumen(eventosPeriodo, accesosPeriodo),
                porTipoUsuario(eventosPeriodo, accesosPeriodo, filtro),
                porCasoDeUso(eventosPeriodo, accesosPeriodo),
                porDia(eventosPeriodo, accesosPeriodo));
    }

    private void validar(DatosReporteUso datos) {
        if (datos == null || datos.desde() == null || datos.hasta() == null) {
            throw new IllegalArgumentException("El periodo es obligatorio: indica la fecha inicial y la final.");
        }
        if (datos.desde().isAfter(datos.hasta())) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        }
        if (!datos.hasta().isBefore(LocalDate.now(reloj))) {
            throw new IllegalArgumentException("El reporte de uso es histórico: el periodo tiene que terminar como "
                    + "muy tarde ayer. La actividad de hoy se consulta en la auditoría del sistema (CU34).");
        }
        if (ChronoUnit.DAYS.between(datos.desde(), datos.hasta()) + 1 > MAX_DIAS_PERIODO) {
            throw new IllegalArgumentException("El periodo no puede pasar de " + MAX_DIAS_PERIODO + " días.");
        }
    }

    private static boolean enPeriodo(LocalDateTime fechaHora, LocalDate desde, LocalDate hasta) {
        LocalDate dia = fechaHora.toLocalDate();
        return !dia.isBefore(desde) && !dia.isAfter(hasta);
    }

    private boolean deTipo(String idUsuario, Rol filtro) {
        return filtro == null || directorio.rolDe(idUsuario).filter(filtro::equals).isPresent();
    }

    private static boolean esInicioSesion(EventoSistema e) {
        return e.tipo() == TipoEventoSistema.INICIO_SESION;
    }

    private static boolean esOperacion(EventoSistema e) {
        return e.categoria() == CategoriaEvento.ADMINISTRACION;
    }

    private static Resumen resumen(List<EventoSistema> eventos, List<AccesoClinico> accesos) {
        int inicios = 0;
        int iniciosRechazados = 0;
        int acciones = 0;
        int denegadas = 0;
        for (EventoSistema e : eventos) {
            if (esInicioSesion(e)) {
                if (e.anomalo()) {
                    iniciosRechazados++;
                } else {
                    inicios++;
                }
            } else if (esOperacion(e)) {
                acciones++;
                if (e.anomalo()) {
                    denegadas++;
                }
            }
        }
        for (AccesoClinico a : accesos) {
            if (a.denegado()) {
                denegadas++;
            }
        }
        return new Resumen(usuariosActivos(eventos, accesos).size(), inicios, iniciosRechazados, acciones,
                accesos.size(), denegadas);
    }

    /** Usuarios conocidos con al menos una acción que salió bien (un intento rechazado no es uso). */
    private static Set<String> usuariosActivos(List<EventoSistema> eventos, List<AccesoClinico> accesos) {
        Set<String> usuarios = new HashSet<>();
        eventos.stream().filter(e -> !e.anomalo()).map(EventoSistema::idUsuario)
                .filter(u -> !EventoSistema.USUARIO_DESCONOCIDO.equals(u)).forEach(usuarios::add);
        accesos.stream().filter(a -> !a.denegado()).map(AccesoClinico::idUsuario)
                .filter(u -> !AccesoClinico.USUARIO_DESCONOCIDO.equals(u)).forEach(usuarios::add);
        return usuarios;
    }

    private List<UsoPorTipoUsuario> porTipoUsuario(List<EventoSistema> eventos, List<AccesoClinico> accesos,
                                                   Rol filtro) {
        Map<String, List<EventoSistema>> eventosPorTipo = new LinkedHashMap<>();
        Map<String, List<AccesoClinico>> accesosPorTipo = new LinkedHashMap<>();
        for (Rol rol : Rol.values()) {
            if (filtro == null || filtro == rol) {
                eventosPorTipo.put(rol.name(), new ArrayList<>());
                accesosPorTipo.put(rol.name(), new ArrayList<>());
            }
        }
        for (EventoSistema e : eventos) {
            String tipo = tipoDe(e.idUsuario());
            eventosPorTipo.computeIfAbsent(tipo, t -> new ArrayList<>()).add(e);
            accesosPorTipo.computeIfAbsent(tipo, t -> new ArrayList<>());
        }
        for (AccesoClinico a : accesos) {
            String tipo = tipoDe(a.idUsuario());
            accesosPorTipo.computeIfAbsent(tipo, t -> new ArrayList<>()).add(a);
            eventosPorTipo.computeIfAbsent(tipo, t -> new ArrayList<>());
        }
        List<UsoPorTipoUsuario> uso = new ArrayList<>();
        for (String tipo : eventosPorTipo.keySet()) {
            Resumen r = resumen(eventosPorTipo.get(tipo), accesosPorTipo.get(tipo));
            uso.add(new UsoPorTipoUsuario(tipo, r.usuariosActivos(), r.iniciosSesion(), r.operaciones(),
                    r.operacionesDenegadas()));
        }
        return uso;
    }

    private String tipoDe(String idUsuario) {
        Optional<Rol> rol = directorio.rolDe(idUsuario);
        return rol.map(Rol::name).orElse(ReporteUso.SIN_ROL_CONOCIDO);
    }

    private static List<UsoPorCasoDeUso> porCasoDeUso(List<EventoSistema> eventos, List<AccesoClinico> accesos) {
        Map<String, int[]> cuentas = new TreeMap<>();
        for (EventoSistema e : eventos) {
            if (esOperacion(e)) {
                int[] c = cuentas.computeIfAbsent(e.casoDeUso(), k -> new int[2]);
                c[0]++;
                if (e.anomalo()) {
                    c[1]++;
                }
            }
        }
        for (AccesoClinico a : accesos) {
            int[] c = cuentas.computeIfAbsent(a.casoDeUso(), k -> new int[2]);
            c[0]++;
            if (a.denegado()) {
                c[1]++;
            }
        }
        return cuentas.entrySet().stream()
                .map(en -> new UsoPorCasoDeUso(en.getKey(), en.getValue()[0], en.getValue()[1]))
                .sorted(Comparator.comparingInt(UsoPorCasoDeUso::operaciones).reversed()
                        .thenComparing(UsoPorCasoDeUso::casoDeUso))
                .toList();
    }

    private static List<UsoPorDia> porDia(List<EventoSistema> eventos, List<AccesoClinico> accesos) {
        Map<LocalDate, int[]> cuentas = new TreeMap<>();
        for (EventoSistema e : eventos) {
            int[] c = cuentas.computeIfAbsent(e.fechaHora().toLocalDate(), k -> new int[2]);
            if (esInicioSesion(e) && !e.anomalo()) {
                c[0]++;
            } else if (esOperacion(e)) {
                c[1]++;
            }
        }
        for (AccesoClinico a : accesos) {
            cuentas.computeIfAbsent(a.fechaHora().toLocalDate(), k -> new int[2])[1]++;
        }
        return cuentas.entrySet().stream()
                .filter(en -> en.getValue()[0] + en.getValue()[1] > 0)
                .map(en -> new UsoPorDia(en.getKey(), en.getValue()[0], en.getValue()[1]))
                .toList();
    }

    private static String periodo(ReporteUso reporte) {
        return "del " + reporte.desde().format(DIA) + " al " + reporte.hasta().format(DIA)
                + (reporte.tipoUsuario() == null ? "" : " (" + reporte.tipoUsuario() + ")");
    }

    /**
     * Deja la generación en el registro de actividad (CU34). Como el periodo termina como muy tarde ayer, estos
     * eventos de hoy no cambian el reporte que se está generando.
     */
    private void registrar(String idUsuario, String detalle, ResultadoEvento resultado) {
        registro.registrar(CASO_DE_USO, idUsuario, TipoEventoSistema.GENERACION_REPORTE, detalle, resultado);
    }
}
