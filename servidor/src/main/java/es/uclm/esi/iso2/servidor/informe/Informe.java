package es.uclm.esi.iso2.servidor.informe;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Una versión del informe de una prueba realizada (CU18, D-23). Es inmutable: guardar un borrador, firmarlo
 * o crear una nueva versión devuelve otra instancia, y las reglas del ciclo de vida están aquí para que
 * ningún caso de uso pueda saltárselas:
 * <ul>
 * <li>un informe firmado no se modifica ni se vuelve a firmar ({@link IllegalStateException});</li>
 * <li>solo se firma con hallazgos, conclusión y recomendaciones ({@link IllegalArgumentException});</li>
 * <li>una nueva versión solo sale de un informe firmado, que no cambia.</li>
 * </ul>
 * Está en un paquete compartido porque el CU19 (consulta de informes) y el CU06 (aviso al paciente) lo
 * leerán, y para ellos solo cuentan las versiones firmadas.
 *
 * @param idInforme          identificador de esta versión
 * @param idCita             cita de la prueba informada
 * @param idSolicitud        solicitud de la prueba
 * @param idPaciente         paciente de la prueba
 * @param version            número de versión, desde 1
 * @param idInformeAnterior  versión firmada de la que procede; null en la versión 1
 * @param estado             borrador o firmado
 * @param hallazgos          hallazgos de la prueba; null si todavía no se han escrito
 * @param conclusion         conclusión; null si todavía no se ha escrito
 * @param recomendaciones    recomendaciones; null si todavía no se han escrito
 * @param idMedico           médico que redactó por última vez esta versión (o la firmó)
 * @param fechaActualizacion última vez que se guardó o firmó esta versión
 * @param fechaFirma         momento de la firma; null mientras es borrador
 */
public record Informe(
        String idInforme,
        String idCita,
        String idSolicitud,
        String idPaciente,
        int version,
        String idInformeAnterior,
        EstadoInforme estado,
        String hallazgos,
        String conclusion,
        String recomendaciones,
        String idMedico,
        LocalDateTime fechaActualizacion,
        LocalDateTime fechaFirma) {

    public Informe {
        Objects.requireNonNull(idInforme, "El identificador del informe es obligatorio");
        Objects.requireNonNull(idCita, "La cita del informe es obligatoria");
        Objects.requireNonNull(estado, "El estado del informe es obligatorio");
        Objects.requireNonNull(fechaActualizacion, "La fecha de actualización es obligatoria");
        if (version < 1) {
            throw new IllegalArgumentException("La versión de un informe empieza en 1");
        }
        if ((estado == EstadoInforme.FIRMADO) != (fechaFirma != null)) {
            throw new IllegalArgumentException("Solo un informe firmado tiene fecha de firma, y debe tenerla");
        }
    }

    /** Primera versión del informe de una prueba, en borrador. */
    public static Informe primerBorrador(String idInforme, String idCita, String idSolicitud, String idPaciente,
                                         String hallazgos, String conclusion, String recomendaciones,
                                         String idMedico, LocalDateTime fecha) {
        return new Informe(idInforme, idCita, idSolicitud, idPaciente, 1, null, EstadoInforme.BORRADOR,
                hallazgos, conclusion, recomendaciones, idMedico, fecha, null);
    }

    public boolean firmado() {
        return estado == EstadoInforme.FIRMADO;
    }

    /** Si tiene los tres apartados que exige la firma. */
    public boolean completo() {
        return conTexto(hallazgos) && conTexto(conclusion) && conTexto(recomendaciones);
    }

    /** El mismo borrador con otro contenido. */
    public Informe conContenido(String nuevosHallazgos, String nuevaConclusion, String nuevasRecomendaciones,
                                String medico, LocalDateTime fecha) {
        exigirBorrador();
        return new Informe(idInforme, idCita, idSolicitud, idPaciente, version, idInformeAnterior, estado,
                nuevosHallazgos, nuevaConclusion, nuevasRecomendaciones, medico, fecha, null);
    }

    /** El borrador firmado: queda cerrado. */
    public Informe firmar(String medico, LocalDateTime fecha) {
        if (firmado()) {
            throw new IllegalStateException("El informe ya está firmado");
        }
        if (!completo()) {
            throw new IllegalArgumentException(
                    "Para firmar, el informe debe tener hallazgos, conclusión y recomendaciones");
        }
        return new Informe(idInforme, idCita, idSolicitud, idPaciente, version, idInformeAnterior,
                EstadoInforme.FIRMADO, hallazgos, conclusion, recomendaciones, medico, fecha, fecha);
    }

    /** Siguiente versión, en borrador, con el contenido de esta para corregirlo. Esta no cambia. */
    public Informe nuevaVersion(String idNuevaVersion, String medico, LocalDateTime fecha) {
        if (!firmado()) {
            throw new IllegalStateException("Solo se puede crear una nueva versión de un informe firmado");
        }
        return new Informe(idNuevaVersion, idCita, idSolicitud, idPaciente, version + 1, idInforme,
                EstadoInforme.BORRADOR, hallazgos, conclusion, recomendaciones, medico, fecha, null);
    }

    private void exigirBorrador() {
        if (firmado()) {
            throw new IllegalStateException("Un informe firmado no se modifica; cree una nueva versión");
        }
    }

    private static boolean conTexto(String texto) {
        return texto != null && !texto.isBlank();
    }
}
