package es.uclm.esi.iso2.servidor.catalogo;

import java.util.Optional;

/** Consulta del catálogo de tipos de prueba. Lo configura el administrador del sistema. */
@FunctionalInterface
public interface ICatalogoPruebas {
    Optional<TipoPrueba> buscarPorCodigo(String codigoTipoPrueba);
}
