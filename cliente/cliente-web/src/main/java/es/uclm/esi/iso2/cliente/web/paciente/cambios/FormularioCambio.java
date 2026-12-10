package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lo que el paciente ha escrito en el formulario de cambio, tal cual, para volver a mostrarlo si hay un error.
 *
 * @param idCita cita elegida
 * @param motivo motivo escrito
 * @param fechas día de cada opción preferida (texto del campo, quizá vacío), una por fila
 * @param franjas franja de cada opción preferida (texto del desplegable, quizá vacío), una por fila
 */
public record FormularioCambio(String idCita, String motivo, List<String> fechas, List<String> franjas) {

    /** Número de filas de opciones preferidas del formulario (las mismas que admite el servidor). */
    static final int OPCIONES = 3;

    public FormularioCambio {
        fechas = completar(fechas);
        franjas = completar(franjas);
    }

    /** Formulario en blanco para una cita. */
    public static FormularioCambio vacio(String idCita) {
        return new FormularioCambio(idCita, "", List.of(), List.of());
    }

    /** Lee los campos {@code idCita}, {@code motivo}, {@code fecha1..3} y {@code franja1..3} de la petición. */
    public static FormularioCambio desde(Map<String, String> campos) {
        List<String> fechas = new ArrayList<>();
        List<String> franjas = new ArrayList<>();
        for (int i = 1; i <= OPCIONES; i++) {
            fechas.add(campos.get("fecha" + i));
            franjas.add(campos.get("franja" + i));
        }
        return new FormularioCambio(campos.get("idCita"), campos.get("motivo"), fechas, franjas);
    }

    /** Deja exactamente {@link #OPCIONES} valores, sin nulos. */
    private static List<String> completar(List<String> valores) {
        List<String> completos = new ArrayList<>();
        for (int i = 0; i < OPCIONES; i++) {
            String valor = valores != null && i < valores.size() ? valores.get(i) : null;
            completos.add(valor == null ? "" : valor);
        }
        return List.copyOf(completos);
    }
}
