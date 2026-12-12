package es.uclm.esi.iso2.servidor.administrador.integraciones;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.EstadoConexion;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.IComprobadorConexion;
import es.uclm.esi.iso2.servidor.integracion.IConexionesRepository;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Lógica del CU36: comprueba que es administrador, valida la configuración de cada conexión antes de guardarla,
 * comprueba si los sistemas responden y deja constancia de los cambios y de los fallos en la auditoría del
 * sistema (CU34, D-38, D-50).
 */
public class IntegracionesServiceImpl implements IIntegracionesService {

    static final String CASO_DE_USO = MonitorIntegraciones.CASO_DE_USO;
    static final String ACCESO_DENEGADO =
            "Solo un administrador del sistema puede gestionar la integración con los sistemas hospitalarios.";
    static final int MAX_DIRECCION = 200;
    static final int MIN_TIEMPO_ESPERA = 1;
    static final int MAX_TIEMPO_ESPERA = 60;

    private final IControlAccesoAdministrador controlAcceso;
    private final IConexionesRepository conexiones;
    private final IComprobadorConexion comprobador;
    private final MonitorIntegraciones monitor;
    private final IRegistroActividad registro;

    public IntegracionesServiceImpl(IControlAccesoAdministrador controlAcceso, IConexionesRepository conexiones,
                                    IComprobadorConexion comprobador, MonitorIntegraciones monitor,
                                    IRegistroActividad registro) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.conexiones = Objects.requireNonNull(conexiones);
        this.comprobador = Objects.requireNonNull(comprobador);
        this.monitor = Objects.requireNonNull(monitor);
        this.registro = Objects.requireNonNull(registro);
    }

    @Override
    public ResultadoIntegraciones consultarIntegraciones(String idAdministrador) {
        comprobarAdministrador(idAdministrador);
        return situacionActual(null);
    }

    @Override
    public ResultadoIntegraciones guardarConexion(String idAdministrador, DatosConexion datos) {
        // 1. Permisos antes que los datos (CA4): el intento queda en la auditoría
        if (!esAdministrador(idAdministrador)) {
            registrarCambio(idAdministrador, "Intento de cambiar una conexión sin permisos", ResultadoEvento.DENEGADO);
            throw new SecurityException(ACCESO_DENEGADO);
        }
        // 2. Configuración válida antes de guardar (CA1, CA2)
        ConexionSistema conexion;
        try {
            conexion = validar(datos);
        } catch (IllegalArgumentException e) {
            registrarCambio(idAdministrador, "Configuración no válida: " + e.getMessage(), ResultadoEvento.FALLIDO);
            throw e;
        }
        // 3. Guardar: el último resultado ya no vale porque la configuración es otra
        conexiones.guardar(conexion);
        monitor.olvidarResultado(conexion.sistema());
        String descripcion = "Conexión con " + conexion.sistema().nombre() + " guardada (" + conexion.estandar()
                + ", " + (conexion.activa() ? "activa" : "desactivada") + ")";
        registrarCambio(idAdministrador, descripcion, ResultadoEvento.CORRECTO);
        return situacionActual(descripcion + "."
                + (conexion.activa() ? " Compruebe las conexiones para ver si el sistema responde." : ""));
    }

    @Override
    public ResultadoIntegraciones comprobarConexiones(String idAdministrador) {
        comprobarAdministrador(idAdministrador);
        int comprobadas = 0;
        List<String> caidos = new ArrayList<>();
        for (ConexionSistema conexion : conexiones.listar()) {
            if (!conexion.activa()) {
                continue;
            }
            comprobadas++;
            if (comprobador.responde(conexion)) {
                monitor.registrarConexion(conexion.sistema());
            } else {
                monitor.registrarFallo(conexion.sistema(), idAdministrador.strip(),
                        "no responde en " + conexion.tiempoEsperaSegundos() + " s (" + conexion.direccion() + ")");
                caidos.add(conexion.sistema().nombre());
            }
        }
        String aviso;
        if (comprobadas == 0) {
            aviso = "No hay ninguna conexión activa que comprobar.";
        } else if (caidos.isEmpty()) {
            aviso = "Comprobadas " + comprobadas + " conexiones: todos los sistemas responden.";
        } else {
            aviso = "Comprobadas " + comprobadas + " conexiones. Sin conexión: " + String.join(", ", caidos)
                    + ". El fallo queda registrado.";
        }
        return situacionActual(aviso);
    }

    private ConexionSistema validar(DatosConexion datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos de la conexión.");
        }
        SistemaHospitalario sistema = datos.sistema();
        if (sistema == null) {
            throw new IllegalArgumentException("El campo 'sistema' es obligatorio.");
        }
        String direccion = validarDireccion(datos.direccion());
        EstandarIntercambio estandar = datos.estandar();
        if (estandar == null) {
            throw new IllegalArgumentException("El campo 'estándar' es obligatorio.");
        }
        if (!sistema.admite(estandar)) {
            throw new IllegalArgumentException(sistema.nombre() + " solo admite estos estándares: "
                    + nombres(sistema) + ".");
        }
        int tiempo = datos.tiempoEsperaSegundos();
        if (tiempo < MIN_TIEMPO_ESPERA || tiempo > MAX_TIEMPO_ESPERA) {
            throw new IllegalArgumentException("El tiempo de espera debe estar entre " + MIN_TIEMPO_ESPERA + " y "
                    + MAX_TIEMPO_ESPERA + " segundos.");
        }
        return new ConexionSistema(sistema, direccion, estandar, datos.activa(), tiempo);
    }

    /** URL https completa, sin usuario ni contraseña dentro (las credenciales no se guardan aquí, D-04). */
    private static String validarDireccion(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El campo 'dirección' es obligatorio.");
        }
        String direccion = texto.strip();
        if (direccion.length() > MAX_DIRECCION) {
            throw new IllegalArgumentException("La dirección no puede tener más de " + MAX_DIRECCION + " caracteres.");
        }
        URI uri;
        try {
            uri = new URI(direccion);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(errorDireccion());
        }
        if (uri.getScheme() == null || !"https".equals(uri.getScheme().toLowerCase(Locale.ROOT))
                || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException(errorDireccion());
        }
        return direccion;
    }

    private static String errorDireccion() {
        return "La dirección debe ser una URL https completa y sin usuario ni contraseña "
                + "(por ejemplo, https://hce.hospital.es/fhir).";
    }

    private static String nombres(SistemaHospitalario sistema) {
        return Arrays.stream(EstandarIntercambio.values())
                .filter(sistema::admite)
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }

    private ResultadoIntegraciones situacionActual(String aviso) {
        List<EstadoIntegracion> sistemas = Arrays.stream(SistemaHospitalario.values())
                .map(this::estado)
                .toList();
        return new ResultadoIntegraciones(sistemas, monitor.alertas(), aviso);
    }

    private EstadoIntegracion estado(SistemaHospitalario sistema) {
        ConexionSistema conexion = conexiones.buscar(sistema).orElse(null);
        EstadoConexion estado;
        if (conexion == null) {
            estado = EstadoConexion.SIN_CONFIGURAR;
        } else if (!conexion.activa()) {
            estado = EstadoConexion.DESACTIVADA;
        } else {
            estado = monitor.ultimoResultado(sistema).orElse(EstadoConexion.SIN_COMPROBAR);
        }
        return new EstadoIntegracion(sistema, conexion, estado);
    }

    private boolean esAdministrador(String idAdministrador) {
        return idAdministrador != null && !idAdministrador.isBlank() && controlAcceso.esAdministrador(idAdministrador.strip());
    }

    private void comprobarAdministrador(String idAdministrador) {
        if (!esAdministrador(idAdministrador)) {
            throw new SecurityException(ACCESO_DENEGADO);
        }
    }

    private void registrarCambio(String idUsuario, String detalle, ResultadoEvento resultado) {
        registro.registrar(CASO_DE_USO, idUsuario, TipoEventoSistema.CAMBIO_CONFIGURACION, detalle, resultado);
    }
}
