package es.uclm.esi.iso2.servidor.administrador.estadisticas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.CitasPorEstado;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.SolicitudesPorEstado;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.TendenciaMensual;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales.UsuariosPorRol;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

/** Calcula las estadísticas globales del CU37 a demanda sobre los repositorios compartidos. */
public final class EstadisticasGlobalesServiceImpl implements IEstadisticasGlobalesService {

    private static final int MESES_TENDENCIA = 12;

    private final IControlAccesoAdministrador controlAcceso;
    private final ISolicitudRepository solicitudes;
    private final ICitaRepository citas;
    private final ICatalogoPruebas catalogo;
    private final Map<String, Rol> usuarios;
    private final Clock reloj;

    public EstadisticasGlobalesServiceImpl(IControlAccesoAdministrador controlAcceso,
                                           ISolicitudRepository solicitudes, ICitaRepository citas,
                                           ICatalogoPruebas catalogo, Map<String, Rol> usuarios, Clock reloj) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso, "El control de acceso es obligatorio");
        this.solicitudes = Objects.requireNonNull(solicitudes, "El repositorio de solicitudes es obligatorio");
        this.citas = Objects.requireNonNull(citas, "El repositorio de citas es obligatorio");
        this.catalogo = Objects.requireNonNull(catalogo, "El catálogo de pruebas es obligatorio");
        this.usuarios = Map.copyOf(Objects.requireNonNull(usuarios, "El directorio de usuarios es obligatorio"));
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public ResultadoEstadisticasGlobales consultarEstadisticas(String idAdministrador) {
        if (idAdministrador == null || idAdministrador.isBlank()
                || !controlAcceso.esAdministrador(idAdministrador.strip())) {
            throw new SecurityException("Solo un administrador puede consultar las estadísticas globales.");
        }

        LocalDate hoy = LocalDate.now(reloj);
        LocalDate desde = hoy.withDayOfMonth(1).minusMonths(MESES_TENDENCIA - 1);
        List<SolicitudPruebaDiagnostica> todasLasSolicitudes = solicitudes.obtenerTodas();
        List<Cita> todasLasCitas = citas.obtenerTodas();
        List<UsuariosPorRol> recuentoUsuarios = usuariosPorRol();
        List<SolicitudesPorEstado> recuentoSolicitudes = solicitudesPorEstado(todasLasSolicitudes);
        List<CitasPorEstado> recuentoCitas = citasPorEstado(todasLasCitas);
        List<TendenciaMensual> tendencia = tendencia(todasLasSolicitudes, todasLasCitas, desde, hoy);
        List<UsoTipoPrueba> usoPorTipo = usoPorTipo(todasLasSolicitudes, desde, hoy);

        return new ResultadoEstadisticasGlobales(hoy, desde, recuentoUsuarios, recuentoSolicitudes, recuentoCitas,
                tendencia, usoPorTipo);
    }

    private List<UsuariosPorRol> usuariosPorRol() {
        EnumMap<Rol, Integer> cantidades = new EnumMap<>(Rol.class);
        for (Rol rol : Rol.values()) {
            cantidades.put(rol, 0);
        }
        usuarios.values().forEach(rol -> cantidades.merge(rol, 1, Integer::sum));
        int maximo = cantidades.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return cantidades.entrySet().stream()
                .map(entrada -> new UsuariosPorRol(entrada.getKey(), entrada.getValue(),
                        porcentaje(entrada.getValue(), maximo)))
                .toList();
    }

    private static List<SolicitudesPorEstado> solicitudesPorEstado(List<SolicitudPruebaDiagnostica> todas) {
        Map<EstadoSolicitud, Long> recuentos = todas.stream()
                .collect(Collectors.groupingBy(SolicitudPruebaDiagnostica::estado, () -> new EnumMap<>(
                        EstadoSolicitud.class), Collectors.counting()));
        return java.util.Arrays.stream(EstadoSolicitud.values())
                .map(estado -> new SolicitudesPorEstado(estado, Math.toIntExact(recuentos.getOrDefault(estado, 0L))))
                .toList();
    }

    private static List<CitasPorEstado> citasPorEstado(List<Cita> todas) {
        Map<EstadoCita, Long> recuentos = todas.stream()
                .collect(Collectors.groupingBy(Cita::getEstado,
                        () -> new EnumMap<>(EstadoCita.class), Collectors.counting()));
        return java.util.Arrays.stream(EstadoCita.values())
                .map(estado -> new CitasPorEstado(estado, Math.toIntExact(recuentos.getOrDefault(estado, 0L))))
                .toList();
    }

    private static List<TendenciaMensual> tendencia(List<SolicitudPruebaDiagnostica> todasLasSolicitudes,
                                                    List<Cita> todasLasCitas, LocalDate desde, LocalDate hoy) {
        TreeMap<LocalDate, int[]> cantidades = new TreeMap<>();
        for (int indice = 0; indice < MESES_TENDENCIA; indice++) {
            cantidades.put(desde.plusMonths(indice), new int[2]);
        }
        todasLasSolicitudes.stream()
                .filter(solicitud -> dentroDelPeriodo(solicitud.fechaSolicitud().toLocalDate(), desde, hoy))
                .forEach(solicitud -> cantidades.get(solicitud.fechaSolicitud().toLocalDate().withDayOfMonth(1))[0]++);
        todasLasCitas.stream()
                .filter(cita -> dentroDelPeriodo(cita.getFechaHora().toLocalDate(), desde, hoy))
                .forEach(cita -> cantidades.get(cita.getFechaHora().toLocalDate().withDayOfMonth(1))[1]++);

        int maximo = cantidades.values().stream().flatMapToInt(java.util.Arrays::stream).max().orElse(0);
        return cantidades.entrySet().stream()
                .map(entrada -> new TendenciaMensual(entrada.getKey(), entrada.getValue()[0], entrada.getValue()[1],
                        porcentaje(entrada.getValue()[0], maximo), porcentaje(entrada.getValue()[1], maximo)))
                .toList();
    }

    private List<UsoTipoPrueba> usoPorTipo(List<SolicitudPruebaDiagnostica> todas, LocalDate desde, LocalDate hoy) {
        Map<String, Integer> cantidades = new TreeMap<>();
        todas.stream()
                .filter(solicitud -> dentroDelPeriodo(solicitud.fechaSolicitud().toLocalDate(), desde, hoy))
                .filter(solicitud -> solicitud.codigoTipoPrueba() != null
                        && !solicitud.codigoTipoPrueba().isBlank())
                .forEach(solicitud -> cantidades.merge(solicitud.codigoTipoPrueba().strip(), 1, Integer::sum));
        int maximo = cantidades.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<UsoTipoPrueba> resultado = new ArrayList<>();
        cantidades.forEach((codigo, cantidad) -> {
            TipoPrueba tipo = catalogo.buscarPorCodigo(codigo).orElse(null);
            resultado.add(new UsoTipoPrueba(codigo, tipo == null ? codigo : tipo.nombre(),
                    tipo == null ? null : tipo.modalidad(), cantidad, porcentaje(cantidad, maximo)));
        });
        resultado.sort(Comparator.comparingInt(UsoTipoPrueba::solicitudes).reversed()
                .thenComparing(UsoTipoPrueba::nombre));
        return List.copyOf(resultado);
    }

    private static boolean dentroDelPeriodo(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        return !fecha.isBefore(desde) && !fecha.isAfter(hasta);
    }

    private static int porcentaje(int cantidad, int maximo) {
        return maximo == 0 ? 0 : cantidad == 0 ? 0 : Math.max(1, Math.round(100.0f * cantidad / maximo));
    }
}
