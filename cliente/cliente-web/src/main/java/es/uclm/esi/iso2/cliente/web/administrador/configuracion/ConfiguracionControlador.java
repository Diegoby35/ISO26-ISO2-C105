package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administrador.configuracion.RespuestaConfiguracion.TipoError;
import es.uclm.esi.iso2.servidor.administrador.configuracion.DatosHorarioCitacion;
import es.uclm.esi.iso2.servidor.administrador.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.servidor.administrador.configuracion.IConfiguracionSistemaService;
import es.uclm.esi.iso2.servidor.administrador.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Controlador del CU32 en el cliente web. Convierte el texto de los formularios a los DTO del contrato,
 * llama al servidor y traduce el resultado o el error a una {@link RespuestaConfiguracion} para la vista.
 * No valida nada: si un dato no se entiende, lo envía como null y lo rechaza el servidor (D-13).
 */
public class ConfiguracionControlador {

    private final IConfiguracionSistemaService servicio;

    public ConfiguracionControlador(IConfiguracionSistemaService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Configuración vigente: catálogo de tipos de prueba y horario de citación. */
    public RespuestaConfiguracion consultar(String idAdministrador) {
        return llamar(() -> servicio.consultarConfiguracion(idAdministrador));
    }

    /** Da de alta o modifica un tipo de prueba. */
    public RespuestaConfiguracion guardarTipoPrueba(String idAdministrador, FormularioTipoPrueba formulario) {
        return llamar(() -> servicio.guardarTipoPrueba(idAdministrador, new DatosTipoPrueba(
                formulario.codigo(), formulario.nombre(), aModalidad(formulario.modalidad()),
                formulario.preparacion(), marcada(formulario.contraste()), marcada(formulario.consentimiento()),
                formulario.seguridad())));
    }

    /** Sustituye el horario de citación. */
    public RespuestaConfiguracion guardarHorario(String idAdministrador, FormularioHorario formulario) {
        return llamar(() -> servicio.guardarHorarioCitacion(idAdministrador, new DatosHorarioCitacion(
                aDias(formulario), aHora(formulario.apertura()), aHora(formulario.cierre()))));
    }

    /** Llama al servidor y traduce siempre igual las tres excepciones estándar, para que ninguna rompa la página. */
    private static RespuestaConfiguracion llamar(Supplier<ResultadoConfiguracion> operacion) {
        try {
            return RespuestaConfiguracion.correcta(operacion.get());
        } catch (SecurityException e) {
            return RespuestaConfiguracion.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaConfiguracion.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaConfiguracion.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Modalidad por su nombre; null si no se reconoce. */
    private static Modalidad aModalidad(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Modalidad.valueOf(texto.strip());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Hora en formato HH:mm (el de un input type="time"); null si no se reconoce. */
    private static LocalTime aHora(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Días marcados que se reconocen; si no queda ninguno, el conjunto va vacío y lo rechaza el servidor. */
    private static Set<DayOfWeek> aDias(FormularioHorario formulario) {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (String dia : formulario.dias()) {
            for (DayOfWeek candidato : DayOfWeek.values()) {
                if (candidato.name().equals(dia)) {
                    dias.add(candidato);
                }
            }
        }
        return dias;
    }

    /** Una casilla marcada envía un valor; si no está marcada, el campo no llega o llega vacío. */
    private static boolean marcada(String valor) {
        return valor != null && !valor.isBlank();
    }
}
