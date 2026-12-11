package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import java.util.Map;

/**
 * Lo que el administrativo ha escrito para cerrar una incidencia (CU08), tal cual, para volver a mostrarlo si hay un
 * error.
 *
 * @param idIncidencia incidencia que quiere cerrar
 * @param respuesta    respuesta escrita para el paciente
 */
public record FormularioCierre(String idIncidencia, String respuesta) {

    /** Ningún formulario rellenado. */
    public static final FormularioCierre VACIO = new FormularioCierre("", "");

    public FormularioCierre {
        idIncidencia = idIncidencia == null ? "" : idIncidencia;
        respuesta = respuesta == null ? "" : respuesta;
    }

    /** Lee los campos {@code idIncidencia} y {@code respuesta} de la petición. */
    public static FormularioCierre desde(Map<String, String> campos) {
        return new FormularioCierre(campos.get("idIncidencia"), campos.get("respuesta"));
    }
}
