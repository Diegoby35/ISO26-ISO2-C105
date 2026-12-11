package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.servidor.administrador.integraciones.DatosConexion;
import es.uclm.esi.iso2.servidor.administrador.integraciones.IIntegracionesService;
import es.uclm.esi.iso2.servidor.administrador.integraciones.ResultadoIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;

/**
 * Controlador del CU36 en el cliente web. Convierte el texto del formulario a los DTO del contrato, llama al
 * servidor y traduce el resultado o el error a una {@link RespuestaIntegraciones} para la vista. No valida nada:
 * si un dato no se entiende, lo envía como null (o 0) y lo rechaza el servidor (D-13).
 */
public class IntegracionesControlador {

    private final IIntegracionesService servicio;

    public IntegracionesControlador(IIntegracionesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Estado de los sistemas del hospital y alertas de fallo. */
    public RespuestaIntegraciones consultar(String idAdministrador) {
        return llamar(() -> servicio.consultarIntegraciones(idAdministrador));
    }

    /** Guarda la conexión con un sistema. */
    public RespuestaIntegraciones guardarConexion(String idAdministrador, FormularioConexion formulario) {
        return llamar(() -> servicio.guardarConexion(idAdministrador, new DatosConexion(
                aEnum(SistemaHospitalario.class, formulario.sistema()), formulario.direccion(),
                aEnum(EstandarIntercambio.class, formulario.estandar()), marcada(formulario.activa()),
                aEntero(formulario.tiempoEspera()))));
    }

    /** Comprueba ahora las conexiones activas. */
    public RespuestaIntegraciones comprobar(String idAdministrador) {
        return llamar(() -> servicio.comprobarConexiones(idAdministrador));
    }

    /** Llama al servidor y traduce siempre igual las excepciones estándar, para que ninguna rompa la página. */
    private static RespuestaIntegraciones llamar(Supplier<ResultadoIntegraciones> operacion) {
        try {
            return RespuestaIntegraciones.correcta(operacion.get());
        } catch (SecurityException e) {
            return RespuestaIntegraciones.error(RespuestaIntegraciones.TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaIntegraciones.error(RespuestaIntegraciones.TipoError.VALIDACION, e.getMessage());
        }
    }

    /** Valor del enumerado por su nombre; null si no se reconoce. */
    private static <E extends Enum<E>> E aEnum(Class<E> tipo, String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, texto.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Número entero; 0 si no se reconoce (el servidor lo rechaza por estar fuera de rango). */
    private static int aEntero(String texto) {
        if (texto == null || texto.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Una casilla marcada envía un valor; si no está marcada, el campo no llega o llega vacío. */
    private static boolean marcada(String valor) {
        return valor != null && !valor.isBlank();
    }
}
