package es.uclm.esi.iso2.servidor.paciente;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/** Ficha de identidad y contacto del paciente, compartida por los casos de uso. */
public record FichaPaciente(
        String idPaciente,
        String documentoIdentidad,
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo) {

    public FichaPaciente {
        idPaciente = Objects.requireNonNull(idPaciente).strip();
        documentoIdentidad = Objects.requireNonNull(documentoIdentidad).strip().toUpperCase(Locale.ROOT);
        nombre = Objects.requireNonNull(nombre).strip();
        apellidos = Objects.requireNonNull(apellidos).strip();
        Objects.requireNonNull(fechaNacimiento);
        telefono = telefono == null ? "" : telefono.strip();
        correo = correo == null ? "" : correo.strip();
    }
}
