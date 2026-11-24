package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import java.util.Map;

import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;

/**
 * Tipo de prueba tal y como lo escribe el administrador en el formulario del CU32 (texto sin convertir). El
 * cliente no lo valida: eso lo hace el servidor (D-13).
 *
 * @param codigo         código del tipo; si ya existe, se modifica ese tipo
 * @param nombre         nombre del tipo
 * @param modalidad      nombre de la modalidad elegida (RADIOGRAFIA...)
 * @param preparacion    preparación previa
 * @param contraste      valor de la casilla de contraste; vacío o null si no está marcada
 * @param consentimiento valor de la casilla de consentimiento; vacío o null si no está marcada
 * @param seguridad      requisitos de seguridad
 */
public record FormularioTipoPrueba(
        String codigo,
        String nombre,
        String modalidad,
        String preparacion,
        String contraste,
        String consentimiento,
        String seguridad) {

    static final String MARCADA = "si";

    /** Formulario con los campos de una petición; los que no vienen quedan a null. */
    public static FormularioTipoPrueba desdeCampos(Map<String, String> campos) {
        return new FormularioTipoPrueba(campos.get("codigo"), campos.get("nombre"), campos.get("modalidad"),
                campos.get("preparacion"), campos.get("contraste"), campos.get("consentimiento"),
                campos.get("seguridad"));
    }

    /** Formulario relleno con un tipo del catálogo, para modificarlo. */
    public static FormularioTipoPrueba desdeTipo(TipoPrueba tipo) {
        return new FormularioTipoPrueba(tipo.codigo(), tipo.nombre(), tipo.modalidad().name(),
                tipo.requisitos().preparacionPrevia(), tipo.requisitos().requiereContraste() ? MARCADA : null,
                tipo.requisitos().requiereConsentimiento() ? MARCADA : null, tipo.requisitos().requisitosSeguridad());
    }

    /** Formulario vacío, para dar de alta un tipo nuevo. */
    public static FormularioTipoPrueba vacio() {
        return new FormularioTipoPrueba(null, null, null, null, null, null, null);
    }
}
