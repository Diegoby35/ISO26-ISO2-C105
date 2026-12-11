package es.uclm.esi.iso2.servidor.integracion;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Sistemas centrales del hospital con los que se conecta la aplicación (CU36, D-04, D-50). Cada uno admite
 * solo los estándares que tienen sentido para él: el RIS/PACS habla DICOM (imágenes) y HL7 (órdenes), la
 * Historia Clínica Electrónica y Admisión HL7 o FHIR, y el inicio de sesión único SAML u OpenID Connect.
 */
public enum SistemaHospitalario {
    SSO("Inicio de sesión único (SSO)", EnumSet.of(EstandarIntercambio.SAML, EstandarIntercambio.OPENID_CONNECT)),
    HCE("Historia Clínica Electrónica (HCE)", EnumSet.of(EstandarIntercambio.HL7, EstandarIntercambio.FHIR)),
    ADMISION("Admisión", EnumSet.of(EstandarIntercambio.HL7, EstandarIntercambio.FHIR)),
    RIS_PACS("RIS/PACS", EnumSet.of(EstandarIntercambio.DICOM, EstandarIntercambio.HL7));

    private final String nombre;
    private final Set<EstandarIntercambio> estandares;

    SistemaHospitalario(String nombre, Set<EstandarIntercambio> estandares) {
        this.nombre = Objects.requireNonNull(nombre);
        this.estandares = Set.copyOf(estandares);
    }

    /** Nombre legible del sistema, para mostrarlo al administrador. */
    public String nombre() {
        return nombre;
    }

    /** Estándares que admite el sistema; no se puede modificar. */
    public Set<EstandarIntercambio> estandares() {
        return estandares;
    }

    public boolean admite(EstandarIntercambio estandar) {
        return estandar != null && estandares.contains(estandar);
    }
}
