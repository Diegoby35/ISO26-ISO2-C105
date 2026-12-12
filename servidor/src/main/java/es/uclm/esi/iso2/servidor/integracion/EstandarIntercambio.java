package es.uclm.esi.iso2.servidor.integracion;

import java.util.Objects;

/**
 * Estándar con el que la aplicación intercambia información con un sistema del hospital (CU36, D-04, D-50).
 * Los tres de información médica son los que pide el criterio de aceptación (DICOM, HL7 y FHIR); el inicio de
 * sesión único no intercambia información médica y usa los suyos (SAML u OpenID Connect).
 */
public enum EstandarIntercambio {
    DICOM("DICOM (imágenes médicas)"),
    HL7("HL7 v2 (mensajería clínica)"),
    FHIR("HL7 FHIR (recursos clínicos por API REST)"),
    SAML("SAML 2.0 (inicio de sesión único)"),
    OPENID_CONNECT("OpenID Connect (inicio de sesión único)");

    private final String descripcion;

    EstandarIntercambio(String descripcion) {
        this.descripcion = Objects.requireNonNull(descripcion);
    }

    /** Nombre legible del estándar, para mostrarlo al administrador. */
    public String descripcion() {
        return descripcion;
    }
}
