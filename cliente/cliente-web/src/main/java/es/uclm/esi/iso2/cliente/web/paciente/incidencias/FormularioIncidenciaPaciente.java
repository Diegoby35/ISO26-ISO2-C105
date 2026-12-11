package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import java.util.Map;

/**
 * Lo que el paciente ha escrito en el formulario del CU08, tal cual, para volver a mostrarlo si hay un error.
 *
 * @param idCita      cita elegida (texto del desplegable, quizá vacío)
 * @param tipo        tipo elegido (texto del desplegable, quizá vacío)
 * @param descripcion descripción escrita
 * @param claveEnvio  identificador de envío del formulario (campo oculto)
 */
public record FormularioIncidenciaPaciente(String idCita, String tipo, String descripcion, String claveEnvio) {

    public FormularioIncidenciaPaciente {
        idCita = idCita == null ? "" : idCita;
        tipo = tipo == null ? "" : tipo;
        descripcion = descripcion == null ? "" : descripcion;
        claveEnvio = claveEnvio == null ? "" : claveEnvio;
    }

    /** Formulario en blanco, con la cita ya elegida si viene del enlace de una cita. */
    public static FormularioIncidenciaPaciente vacio(String idCita) {
        return new FormularioIncidenciaPaciente(idCita, "", "", "");
    }

    /** Lee los campos {@code idCita}, {@code tipo}, {@code descripcion} y {@code claveEnvio} de la petición. */
    public static FormularioIncidenciaPaciente desde(Map<String, String> campos) {
        return new FormularioIncidenciaPaciente(campos.get("idCita"), campos.get("tipo"), campos.get("descripcion"),
                campos.get("claveEnvio"));
    }
}
