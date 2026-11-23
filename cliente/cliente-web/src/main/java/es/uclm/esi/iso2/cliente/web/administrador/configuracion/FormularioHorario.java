package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;

/**
 * Horario de citación tal y como lo escribe el administrador en el formulario del CU32 (texto sin convertir).
 * Cada día es una casilla con el nombre {@code dia_<DIA>} (dia_MONDAY...), porque los campos de la petición
 * no admiten un mismo nombre repetido.
 *
 * @param dias     días marcados, con el nombre del enumerado {@link DayOfWeek}
 * @param apertura hora de apertura (HH:mm)
 * @param cierre   hora de cierre (HH:mm)
 */
public record FormularioHorario(List<String> dias, String apertura, String cierre) {

    static final String PREFIJO_DIA = "dia_";

    public FormularioHorario {
        dias = List.copyOf(dias);
    }

    /** Formulario con los campos de una petición: un día por cada casilla marcada. */
    public static FormularioHorario desdeCampos(Map<String, String> campos) {
        List<String> marcados = Arrays.stream(DayOfWeek.values())
                .map(DayOfWeek::name)
                .filter(dia -> !UtilidadesHttp.estaVacio(campos.get(PREFIJO_DIA + dia)))
                .toList();
        return new FormularioHorario(marcados, campos.get("apertura"), campos.get("cierre"));
    }

    /** Formulario relleno con el horario vigente. */
    public static FormularioHorario desdeHorario(HorarioCitacion horario) {
        List<String> dias = Arrays.stream(DayOfWeek.values())
                .filter(horario.diasLaborables()::contains)
                .map(DayOfWeek::name)
                .toList();
        return new FormularioHorario(dias, horario.apertura().toString(), horario.cierre().toString());
    }
}
