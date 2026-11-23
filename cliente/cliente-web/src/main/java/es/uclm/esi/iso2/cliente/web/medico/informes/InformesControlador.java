package es.uclm.esi.iso2.cliente.web.medico.informes;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.medico.informes.RespuestaInforme.TipoError;
import es.uclm.esi.iso2.servidor.medico.informes.DatosInforme;
import es.uclm.esi.iso2.servidor.medico.informes.ICreacionInformesService;

/**
 * Controlador del CU18 en el cliente web. Pasa lo que escribe el médico al contrato del servidor y traduce
 * el resultado o el error a una {@link RespuestaInforme} para la vista. No sustituye las validaciones ni los
 * permisos del servidor (D-13): ni siquiera comprueba si el informe está completo antes de firmarlo.
 */
public class InformesControlador {

    private final ICreacionInformesService servicio;

    public InformesControlador(ICreacionInformesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    public RespuestaInforme verPrueba(String idMedico, String idCita) {
        return llamar(() -> RespuestaInforme.correcta(servicio.consultarPrueba(idMedico, idCita)));
    }

    public RespuestaInforme guardarBorrador(FormularioInforme formulario) {
        DatosInforme datos = new DatosInforme(formulario.idCita(), formulario.hallazgos(), formulario.conclusion(),
                formulario.recomendaciones());
        return llamar(() -> RespuestaInforme.correcta(servicio.guardarBorrador(formulario.idMedico(), datos)));
    }

    public RespuestaInforme firmar(String idMedico, String idCita) {
        return llamar(() -> RespuestaInforme.correcta(servicio.firmarInforme(idMedico, idCita)));
    }

    public RespuestaInforme nuevaVersion(String idMedico, String idCita) {
        return llamar(() -> RespuestaInforme.correcta(servicio.crearNuevaVersion(idMedico, idCita)));
    }

    /** Ninguna excepción del servidor llega a la vista: se traduce a su tipo de error. */
    private static RespuestaInforme llamar(Supplier<RespuestaInforme> llamada) {
        try {
            return llamada.get();
        } catch (SecurityException e) {
            return RespuestaInforme.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaInforme.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaInforme.error(TipoError.CONFLICTO, e.getMessage());
        }
    }
}
