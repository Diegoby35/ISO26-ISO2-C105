package es.uclm.esi.iso2.cliente.web.administracion.listaespera;

import java.util.Map;

/**
 * Campos del formulario web para añadir una solicitud diagnóstica a la lista de espera (CU28).
 */
public record FormularioListaEspera(
        String idPaciente,
        String idSolicitud,
        String prioridad,
        String observaciones) {

    public static FormularioListaEspera vacio() {
        return new FormularioListaEspera("", "", "ORDINARIA", "");
    }

    public static FormularioListaEspera desdeCampos(Map<String, String> campos) {
        return new FormularioListaEspera(
                campos.getOrDefault("idPaciente", ""),
                campos.getOrDefault("idSolicitud", ""),
                campos.getOrDefault("prioridad", ""),
                campos.getOrDefault("observaciones", ""));
    }
}
