package es.uclm.esi.iso2.servidor.integracion;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;

/**
 * Lleva el resultado de la última comunicación con cada sistema del hospital y las alertas de fallo (CU36, CA3,
 * D-50). Lo comparten el servicio del administrador (al comprobar las conexiones) y los adaptadores que usan los
 * demás casos de uso (el del RIS/PACS del CU19): un fallo detectado en cualquiera de ellos queda como alerta y
 * como evento {@link TipoEventoSistema#FALLO_INTEGRACION} en la auditoría del sistema (CU34).
 */
public class MonitorIntegraciones {

    /** Caso de uso con el que se registran los fallos en la auditoría del sistema. */
    public static final String CASO_DE_USO = "CU36";

    private final IRegistroActividad registro;
    private final Clock reloj;
    private final Map<SistemaHospitalario, EstadoConexion> ultimoResultado = new EnumMap<>(SistemaHospitalario.class);
    private final List<AlertaIntegracion> alertas = new ArrayList<>();
    private final AtomicLong siguienteAlerta = new AtomicLong(1);

    public MonitorIntegraciones(IRegistroActividad registro, Clock reloj) {
        this.registro = Objects.requireNonNull(registro);
        this.reloj = Objects.requireNonNull(reloj);
    }

    /** El sistema ha respondido: pasa a {@link EstadoConexion#CONECTADA}. */
    public synchronized void registrarConexion(SistemaHospitalario sistema) {
        ultimoResultado.put(Objects.requireNonNull(sistema), EstadoConexion.CONECTADA);
    }

    /**
     * El sistema no ha respondido: pasa a {@link EstadoConexion#SIN_CONEXION}, se crea una alerta para el
     * administrador y se registra el fallo en la auditoría del sistema.
     *
     * @param usuario usuario cuya acción encontró el fallo; null si fue el propio sistema
     * @return la alerta creada
     */
    public synchronized AlertaIntegracion registrarFallo(SistemaHospitalario sistema, String usuario, String detalle) {
        Objects.requireNonNull(sistema, "El sistema no puede ser nulo");
        String mensaje = "No se puede conectar con " + sistema.nombre()
                + (detalle == null || detalle.isBlank() ? "" : ": " + detalle.strip());
        AlertaIntegracion alerta = new AlertaIntegracion("ALR-" + siguienteAlerta.getAndIncrement(),
                LocalDateTime.now(reloj), sistema, mensaje);
        ultimoResultado.put(sistema, EstadoConexion.SIN_CONEXION);
        alertas.add(alerta);
        registro.registrar(CASO_DE_USO, usuario, TipoEventoSistema.FALLO_INTEGRACION, mensaje, ResultadoEvento.FALLIDO);
        return alerta;
    }

    /** La configuración del sistema ha cambiado: el último resultado ya no vale. */
    public synchronized void olvidarResultado(SistemaHospitalario sistema) {
        ultimoResultado.remove(sistema);
    }

    /** Resultado de la última comunicación con el sistema, si la hubo desde que se configuró. */
    public synchronized Optional<EstadoConexion> ultimoResultado(SistemaHospitalario sistema) {
        return Optional.ofNullable(ultimoResultado.get(sistema));
    }

    /** Alertas de fallo, de la más reciente a la más antigua; la lista no se puede modificar. */
    public synchronized List<AlertaIntegracion> alertas() {
        return List.copyOf(alertas.reversed());
    }
}
