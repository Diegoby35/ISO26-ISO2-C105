package es.uclm.esi.iso2.servidor.administrador.configuracion;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebasEditable;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacionEditables;

/**
 * Lógica del CU32: comprueba que es administrador, valida los parámetros y los guarda en el catálogo y
 * en los parámetros de citación compartidos, de modo que el resto del sistema los usa al momento (D-25).
 */
public class ConfiguracionSistemaServiceImpl implements IConfiguracionSistemaService {

    /** Letras mayúsculas y números, en bloques separados por guiones (RX-TORAX, TAC-ABD, MAMO). */
    private static final Pattern FORMATO_CODIGO = Pattern.compile("[A-Z0-9]+(-[A-Z0-9]+)*");
    static final int MAX_CODIGO = 20;
    static final int MAX_NOMBRE = 100;
    static final int MAX_TEXTO = 500;

    private final IControlAccesoAdministrador controlAcceso;
    private final ICatalogoPruebasEditable catalogo;
    private final IParametrosCitacionEditables parametrosCitacion;

    public ConfiguracionSistemaServiceImpl(IControlAccesoAdministrador controlAcceso,
                                           ICatalogoPruebasEditable catalogo,
                                           IParametrosCitacionEditables parametrosCitacion) {
        this.controlAcceso = Objects.requireNonNull(controlAcceso);
        this.catalogo = Objects.requireNonNull(catalogo);
        this.parametrosCitacion = Objects.requireNonNull(parametrosCitacion);
    }

    @Override
    public ResultadoConfiguracion consultarConfiguracion(String idAdministrador) {
        comprobarAdministrador(idAdministrador);
        return configuracionActual(null);
    }

    @Override
    public ResultadoConfiguracion guardarTipoPrueba(String idAdministrador, DatosTipoPrueba datos) {
        // 1. Permisos antes que los datos (CA4)
        comprobarAdministrador(idAdministrador);
        // 2. Datos completos y correctos antes de guardar (CA2)
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del tipo de prueba.");
        }
        String codigo = obligatorio(datos.codigo(), "código").toUpperCase(Locale.ROOT);
        if (codigo.length() > MAX_CODIGO || !FORMATO_CODIGO.matcher(codigo).matches()) {
            throw new IllegalArgumentException("El código debe tener como mucho " + MAX_CODIGO
                    + " caracteres: letras, números y guiones entre ellos (por ejemplo, RX-TORAX).");
        }
        String nombre = obligatorio(datos.nombre(), "nombre");
        comprobarLongitud(nombre, MAX_NOMBRE, "nombre");
        if (datos.modalidad() == null) {
            throw new IllegalArgumentException("El campo 'modalidad' es obligatorio.");
        }
        String preparacion = opcional(datos.preparacionPrevia());
        comprobarLongitud(preparacion, MAX_TEXTO, "preparación previa");
        String seguridad = opcional(datos.requisitosSeguridad());
        comprobarLongitud(seguridad, MAX_TEXTO, "requisitos de seguridad");
        // 3. Guardar: el resto de casos de uso comparten el catálogo y lo ven al momento (CA3)
        boolean nuevo = catalogo.guardar(new TipoPrueba(codigo, nombre, datos.modalidad(),
                new RequisitosPrueba(preparacion, datos.requiereContraste(), datos.requiereConsentimiento(), seguridad)));
        return configuracionActual(nuevo
                ? "Tipo de prueba " + codigo + " dado de alta."
                : "Tipo de prueba " + codigo + " modificado.");
    }

    @Override
    public ResultadoConfiguracion guardarHorarioCitacion(String idAdministrador, DatosHorarioCitacion datos) {
        comprobarAdministrador(idAdministrador);
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del horario de citación.");
        }
        // El propio horario comprueba días, horas y que la apertura sea anterior al cierre
        parametrosCitacion.guardarHorario(new HorarioCitacion(datos.diasLaborables(), datos.apertura(), datos.cierre()));
        return configuracionActual("Horario de citación guardado. Se aplica a las citas que se den a partir de ahora.");
    }

    private void comprobarAdministrador(String idAdministrador) {
        if (idAdministrador == null || idAdministrador.isBlank() || !controlAcceso.esAdministrador(idAdministrador.strip())) {
            throw new SecurityException("Solo un administrador del sistema puede configurar los parámetros del sistema.");
        }
    }

    private ResultadoConfiguracion configuracionActual(String aviso) {
        return new ResultadoConfiguracion(catalogo.listarTipos(), parametrosCitacion.horario(), aviso);
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio.");
        }
        return valor.strip();
    }

    private static String opcional(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static void comprobarLongitud(String valor, int maximo, String campo) {
        if (valor.length() > maximo) {
            throw new IllegalArgumentException("El campo '" + campo + "' admite como mucho " + maximo + " caracteres.");
        }
    }
}
