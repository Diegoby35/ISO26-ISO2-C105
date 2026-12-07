package es.uclm.esi.iso2.cliente.web.administracion.bajas;

import java.util.Objects;
import java.util.function.Supplier;

import es.uclm.esi.iso2.cliente.web.administracion.bajas.RespuestaBajas.TipoError;
import es.uclm.esi.iso2.servidor.administracion.bajas.DatosBaja;
import es.uclm.esi.iso2.servidor.administracion.bajas.IBajaPacientesService;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoBajaPaciente;
import es.uclm.esi.iso2.servidor.administracion.bajas.ResultadoPacientesActivos;

/**
 * Controlador del CU24 en el cliente web. Pasa lo escrito al DTO del contrato, llama al servidor y traduce el
 * resultado o el error a una {@link RespuestaBajas} para la vista. No valida nada: las reglas y los permisos
 * los comprueba el servidor (D-13).
 */
public class BajasControlador {

    private final IBajaPacientesService servicio;

    public BajasControlador(IBajaPacientesService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /** Pacientes activos que cumplen el filtro. */
    public RespuestaBajas<ResultadoPacientesActivos> listar(String idAdministrativo, String filtro) {
        return llamar(() -> servicio.consultarPacientesActivos(idAdministrativo, filtro));
    }

    /** Paciente que se va a dar de baja, para pedir la confirmación. */
    public RespuestaBajas<ResultadoBajaPaciente> consultar(String idAdministrativo, String idPaciente) {
        return llamar(() -> servicio.consultarPaciente(idAdministrativo, idPaciente));
    }

    /** Da de baja al paciente con el motivo escrito. */
    public RespuestaBajas<ResultadoBajaPaciente> darDeBaja(String idAdministrativo, String idPaciente, String motivo) {
        return llamar(() -> servicio.darDeBaja(idAdministrativo, new DatosBaja(idPaciente, motivo)));
    }

    /** Llama al servidor y traduce siempre igual las tres excepciones estándar, para que ninguna rompa la página. */
    private static <T> RespuestaBajas<T> llamar(Supplier<T> operacion) {
        try {
            return RespuestaBajas.correcta(operacion.get());
        } catch (SecurityException e) {
            return RespuestaBajas.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaBajas.error(TipoError.VALIDACION, e.getMessage());
        } catch (IllegalStateException e) {
            return RespuestaBajas.error(TipoError.CONFLICTO, e.getMessage());
        }
    }
}
