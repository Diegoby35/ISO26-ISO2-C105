package es.uclm.esi.iso2.servidor.paciente;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * DNI o NIE de un paciente (CU23, D-21). Se guarda siempre igual, sin espacios ni guiones y en mayúsculas,
 * para que el mismo documento escrito de dos formas no dé lugar a dos fichas. Solo existe si su letra de
 * control es correcta.
 *
 * @param valor documento normalizado (12345678Z, X1234567L)
 */
public record DocumentoIdentidad(String valor) {

    private static final String LETRAS_CONTROL = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final String PREFIJOS_NIE = "XYZ";
    private static final Pattern FORMATO = Pattern.compile("[0-9XYZ][0-9]{7}[A-Z]");

    public DocumentoIdentidad {
        valor = normalizar(valor);
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("El campo 'DNI/NIE' es obligatorio.");
        }
        if (!FORMATO.matcher(valor).matches() || valor.charAt(8) != letraDeControl(valor)) {
            throw new IllegalArgumentException("El DNI/NIE no es válido: revise los números y la letra.");
        }
    }

    /** Quita espacios y guiones y pasa a mayúsculas; null se trata como texto vacío. */
    public static String normalizar(String texto) {
        return texto == null ? "" : texto.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /** En un NIE, la X, Y o Z inicial cuenta como 0, 1 o 2. */
    private static char letraDeControl(String documento) {
        int prefijo = PREFIJOS_NIE.indexOf(documento.charAt(0));
        String numero = (prefijo < 0 ? documento.substring(0, 1) : String.valueOf(prefijo)) + documento.substring(1, 8);
        return LETRAS_CONTROL.charAt(Integer.parseInt(numero) % LETRAS_CONTROL.length());
    }
}
