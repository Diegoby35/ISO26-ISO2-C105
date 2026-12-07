package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

import es.uclm.esi.iso2.servidor.medico.consultainformes.FiltroInformes;

/**
 * Campos del formulario de búsqueda del CU19 tal y como llegan del navegador (texto). Las fechas vienen de un
 * campo de tipo fecha (aaaa-mm-dd).
 *
 * @param idMedico   médico que consulta
 * @param idPaciente paciente (opcional)
 * @param desde      primer día (opcional)
 * @param hasta      último día (opcional)
 * @param tipo       código del tipo de prueba (opcional)
 */
public record FormularioBusqueda(String idMedico, String idPaciente, String desde, String hasta, String tipo) {

    public static FormularioBusqueda desdeCampos(Map<String, String> campos) {
        return new FormularioBusqueda(campos.get("idMedico"), campos.get("idPaciente"), campos.get("desde"),
                campos.get("hasta"), campos.get("tipo"));
    }

    /**
     * Convierte el formulario en el filtro del servidor.
     *
     * @throws IllegalArgumentException si una fecha no tiene el formato aaaa-mm-dd o el intervalo está al revés
     */
    public FiltroInformes filtro() {
        return new FiltroInformes(idPaciente, fecha(desde, "desde"), fecha(hasta, "hasta"), tipo);
    }

    private static LocalDate fecha(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha «" + campo + "» no es válida; use el formato aaaa-mm-dd");
        }
    }
}
