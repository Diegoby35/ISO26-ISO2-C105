package es.uclm.esi.iso2.servidor.catalogo;

import java.util.List;
import java.util.Optional;

/** Consulta del catálogo de tipos de prueba. Lo configura el administrador del sistema. */
public interface ICatalogoPruebas {

    Optional<TipoPrueba> buscarPorCodigo(String codigoTipoPrueba);

    /** Todos los tipos de prueba, para que el cliente los muestre en el formulario de solicitud. */
    List<TipoPrueba> listarTipos();
}
