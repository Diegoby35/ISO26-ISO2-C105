package es.uclm.esi.iso2.servidor.paciente;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * Ficha administrativa de un paciente, compartida por los casos de uso (CU23, D-21). Es inmutable: para
 * modificarla se guarda una ficha nueva con el mismo identificador. No contiene datos clínicos.
 *
 * @param idPaciente      identificador interno; lo genera el servidor en el alta y no cambia nunca
 * @param documento       DNI o NIE, único entre las fichas
 * @param nombre          nombre
 * @param apellidos       apellidos
 * @param fechaNacimiento fecha de nacimiento
 * @param telefono        teléfono; vacío si no se indicó
 * @param correo          correo electrónico; vacío si no se indicó
 */
public record FichaPaciente(
        String idPaciente,
        DocumentoIdentidad documento,
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo) {

    public FichaPaciente {
        Objects.requireNonNull(idPaciente, "El identificador del paciente es obligatorio");
        Objects.requireNonNull(documento, "El documento del paciente es obligatorio");
        Objects.requireNonNull(nombre, "El nombre del paciente es obligatorio");
        Objects.requireNonNull(apellidos, "Los apellidos del paciente son obligatorios");
        Objects.requireNonNull(fechaNacimiento, "La fecha de nacimiento del paciente es obligatoria");
        telefono = telefono == null ? "" : telefono;
        correo = correo == null ? "" : correo;
    }

    /**
     * Indica si la ficha cumple el filtro de búsqueda de los listados de pacientes (CU23, CU24): el texto está
     * en el identificador, en el nombre y apellidos (sin distinguir mayúsculas) o en el documento, escrito de
     * cualquier forma.
     *
     * @param filtro texto buscado; null o vacío lo cumple cualquier ficha
     */
    public boolean coincideCon(String filtro) {
        String limpio = filtro == null ? "" : filtro.strip();
        String texto = limpio.toLowerCase(Locale.ROOT);
        String documentoBuscado = DocumentoIdentidad.normalizar(limpio);
        return idPaciente.toLowerCase(Locale.ROOT).contains(texto)
                || (nombre + " " + apellidos).toLowerCase(Locale.ROOT).contains(texto)
                || (!documentoBuscado.isEmpty() && documento.valor().contains(documentoBuscado));
    }
}
