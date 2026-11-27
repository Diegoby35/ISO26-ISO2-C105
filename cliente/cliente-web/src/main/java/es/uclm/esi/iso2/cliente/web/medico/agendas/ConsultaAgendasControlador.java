package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.agendas.DatosConsultaAgendas;
import es.uclm.esi.iso2.servidor.medico.agendas.IConsultaAgendasService;

/**
 * Controlador del CU17 en el cliente web. Convierte los filtros que escribe el médico, llama al contrato
 * del servidor y traduce el resultado o el error a una {@link RespuestaConsultaAgendas} para la vista.
 * No sustituye las validaciones ni los permisos del servidor (D-13).
 */
public class ConsultaAgendasControlador {

    private final IConsultaAgendasService servicio;

    public ConsultaAgendasControlador(IConsultaAgendasService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaConsultaAgendas consultar(FormularioConsultaAgendas formulario) {
        DatosConsultaAgendas datos = new DatosConsultaAgendas(aFecha(formulario.desde()), aFecha(formulario.hasta()),
                aModalidad(formulario.modalidad()), formulario.codigoTipoPrueba(), formulario.idSalaOEquipo());
        try {
            return RespuestaConsultaAgendas.correcta(servicio.consultarAgendas(formulario.idMedico(), datos));
        } catch (SecurityException e) {
            return RespuestaConsultaAgendas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaConsultaAgendas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaConsultaAgendas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Fecha en formato aaaa-mm-dd; si no se reconoce se envía null y decide el servidor. */
    private static LocalDate aFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Modalidad por su nombre, sin distinguir mayúsculas; si no se reconoce se envía null (sin filtro). */
    private static Modalidad aModalidad(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Modalidad.valueOf(texto.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
