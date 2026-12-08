package es.uclm.esi.iso2.servidor.integracion.pacs;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Estudio de imagen de una prueba tal y como lo devuelve el RIS/PACS (equivale a un estudio DICOM). Solo lleva
 * los datos que muestra el visor del CU19; las imágenes en sí siguen en el PACS (D-42).
 *
 * @param uidEstudio identificador único del estudio en el PACS (Study Instance UID)
 * @param idCita     cita de la prueba (número de acceso)
 * @param idPaciente paciente del estudio
 * @param modalidad  modalidad de imagen
 * @param fechaHora  fecha y hora de adquisición
 * @param descripcion descripción del estudio
 * @param series     series del estudio, en orden
 */
public record EstudioImagen(
        String uidEstudio,
        String idCita,
        String idPaciente,
        Modalidad modalidad,
        LocalDateTime fechaHora,
        String descripcion,
        List<SerieImagen> series) {

    public EstudioImagen {
        Objects.requireNonNull(uidEstudio, "El UID del estudio es obligatorio");
        Objects.requireNonNull(idCita, "La cita del estudio es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente del estudio es obligatorio");
        Objects.requireNonNull(modalidad, "La modalidad del estudio es obligatoria");
        Objects.requireNonNull(fechaHora, "La fecha del estudio es obligatoria");
        series = List.copyOf(Objects.requireNonNull(series, "Las series del estudio son obligatorias"));
    }

    /** Número total de imágenes de todas las series. */
    public int numeroImagenes() {
        return series.stream().mapToInt(SerieImagen::numeroImagenes).sum();
    }
}
