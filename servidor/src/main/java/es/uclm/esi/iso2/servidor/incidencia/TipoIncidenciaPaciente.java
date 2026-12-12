package es.uclm.esi.iso2.servidor.incidencia;

/**
 * Tipos de incidencia que puede comunicar un paciente sobre una de sus citas (CU08, D-53). Son distintos de los del
 * médico ({@link TipoIncidencia}, CU21): el paciente no comunica incidencias técnicas ni clínicas de la prueba, sino
 * problemas con la atención que ha recibido.
 */
public enum TipoIncidenciaPaciente {
    RETRASO("Retraso o espera"),
    ATENCION("Atención recibida"),
    INFORMACION("Información o preparación"),
    INSTALACIONES("Instalaciones o accesibilidad"),
    OTRA("Otra");

    private final String etiqueta;

    TipoIncidenciaPaciente(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Texto para mostrar en pantalla. */
    public String etiqueta() {
        return etiqueta;
    }
}
