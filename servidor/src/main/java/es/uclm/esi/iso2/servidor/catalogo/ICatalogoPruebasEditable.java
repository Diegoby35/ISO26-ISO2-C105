package es.uclm.esi.iso2.servidor.catalogo;

/**
 * Catálogo de tipos de prueba que se puede modificar. Solo lo usa la configuración del administrador
 * (CU32, D-25); el resto de casos de uso dependen de {@link ICatalogoPruebas}, que es de solo lectura, y
 * ven los cambios en cuanto se guardan porque comparten la misma instancia.
 */
public interface ICatalogoPruebasEditable extends ICatalogoPruebas {

    /**
     * Da de alta el tipo de prueba o, si ya hay uno con el mismo código, lo sustituye.
     *
     * @return true si el tipo es nuevo; false si ya existía y se ha modificado
     */
    boolean guardar(TipoPrueba tipo);
}
