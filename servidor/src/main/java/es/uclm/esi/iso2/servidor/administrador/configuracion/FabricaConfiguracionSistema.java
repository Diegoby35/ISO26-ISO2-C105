package es.uclm.esi.iso2.servidor.administrador.configuracion;

import java.util.Set;

import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebasEditable;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacionEditables;
import es.uclm.esi.iso2.servidor.configuracion.ParametrosCitacionEnMemoria;

/**
 * Monta el servicio del CU32 con las implementaciones en memoria y datos de ejemplo ficticios (D-08). Es el
 * punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 */
public final class FabricaConfiguracionSistema {

    /** El mismo administrador de ejemplo que en el CU33 y el CU35. */
    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    private FabricaConfiguracionSistema() {
    }

    /** Catálogo de ejemplo y horario de lunes a viernes, de 8:00 a 20:00. */
    public static IConfiguracionSistemaService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                new ParametrosCitacionEnMemoria(HorarioCitacion.deEjemplo()));
    }

    /**
     * Variante que recibe el catálogo y los parámetros de citación, para que sean los mismos que usan los
     * demás casos de uso (CU11, CU14, CU17, CU18, CU20 y CU25) y los cambios se apliquen al momento (D-25).
     */
    public static IConfiguracionSistemaService crearConDatosDeEjemplo(ICatalogoPruebasEditable catalogo,
                                                                      IParametrosCitacionEditables parametrosCitacion) {
        return new ConfiguracionSistemaServiceImpl(
                new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO)), catalogo, parametrosCitacion);
    }
}
