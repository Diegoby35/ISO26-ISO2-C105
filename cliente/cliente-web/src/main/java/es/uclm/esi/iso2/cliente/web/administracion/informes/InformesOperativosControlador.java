package es.uclm.esi.iso2.cliente.web.administracion.informes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.administracion.informes.RespuestaInformeOperativo.TipoError;
import es.uclm.esi.iso2.servidor.administracion.informes.DatosInformeOperativo;
import es.uclm.esi.iso2.servidor.administracion.informes.IInformesOperativosService;

/**
 * Controlador del CU31 en el cliente web. Solo depende de {@link IInformesOperativosService} (D-13): convierte
 * los campos del formulario, pasa los filtros al servidor y traduce sus excepciones a {@link TipoError}. Las
 * reglas (periodo obligatorio, máximo un año, tipo de prueba existente) las comprueba el servidor.
 */
public class InformesOperativosControlador {

    private final IInformesOperativosService servicio;

    public InformesOperativosControlador(IInformesOperativosService servicio) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio de informes operativos es obligatorio");
    }

    /** Genera el informe. Las fechas vacías o con un formato no reconocido llegan al servidor como null. */
    public RespuestaInformeOperativo generar(String idAdministrativo, String desde, String hasta, String idMedico,
                                             String codigoTipoPrueba) {
        try {
            return RespuestaInformeOperativo.correcta(servicio.generarInforme(vacioANull(idAdministrativo),
                    new DatosInformeOperativo(aFecha(desde), aFecha(hasta), vacioANull(idMedico),
                            vacioANull(codigoTipoPrueba))));
        } catch (SecurityException e) {
            return RespuestaInformeOperativo.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaInformeOperativo.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaInformeOperativo.error(TipoError.CONFLICTO, e.getMessage());
        }
    }

    /** Fecha en formato AAAA-MM-DD (el de un input type="date"); null si no se reconoce. */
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

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
