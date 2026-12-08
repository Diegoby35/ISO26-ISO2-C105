package es.uclm.esi.iso2.cliente.web.paciente.citas;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

import es.uclm.esi.iso2.cliente.web.paciente.citas.RespuestaCitasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.citas.FiltroCitas;
import es.uclm.esi.iso2.servidor.paciente.citas.IConsultaCitasPacienteService;

/**
 * Controlador del CU01 en el cliente web. Convierte el texto de los filtros al {@link FiltroCitas} del contrato,
 * llama al servidor y traduce el resultado o el error a una {@link RespuestaCitasPaciente}. No valida nada: un
 * filtro vacío o que no se entiende se envía como null (sin ese filtro) y las reglas las comprueba el servidor
 * (D-13).
 */
public class CitasPacienteControlador {

    private final IConsultaCitasPacienteService servicio;

    public CitasPacienteControlador(IConsultaCitasPacienteService servicio) {
        this.servicio = Objects.requireNonNull(servicio);
    }

    /**
     * Citas del paciente con los filtros escritos.
     *
     * @param desde  fecha en formato AAAA-MM-DD (la de un input type="date"), o vacío
     * @param hasta  fecha en formato AAAA-MM-DD, o vacío
     * @param tipo   nombre de un {@link TipoCita}, o vacío
     * @param estado nombre de un {@link EstadoCita}, o vacío
     */
    public RespuestaCitasPaciente consultar(String idPaciente, String desde, String hasta, String tipo, String estado) {
        FiltroCitas filtro = new FiltroCitas(aFecha(desde), aFecha(hasta), aEnum(TipoCita.class, tipo),
                aEnum(EstadoCita.class, estado));
        try {
            return RespuestaCitasPaciente.correcta(servicio.consultarCitas(idPaciente, filtro));
        } catch (SecurityException e) {
            return RespuestaCitasPaciente.error(TipoError.PERMISOS, e.getMessage());
        } catch (IllegalArgumentException e) {
            return RespuestaCitasPaciente.error(TipoError.VALIDACION, e.getMessage());
        }
    }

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
}
