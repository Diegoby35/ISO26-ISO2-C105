package es.uclm.esi.iso2.servidor.integracion.pacs;

/**
 * El RIS/PACS no responde. Quien lo usa debe tratarlo como un aviso para el usuario («las imágenes no están
 * disponibles ahora») y no como un error del caso de uso (D-40). El CU36 registrará y avisará de estos fallos.
 */
public class PacsNoDisponibleException extends RuntimeException {

    public PacsNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
