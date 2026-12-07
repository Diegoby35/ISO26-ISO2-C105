package es.uclm.esi.iso2.servidor.integracion.pacs;

import java.util.Optional;

/**
 * Contrato propio con el RIS/PACS del hospital para recuperar los estudios de imagen de una prueba (D-04, D-40).
 *
 * <p>Lo usa el CU19 (consulta de informes e imágenes) y lo crea con una implementación simulada,
 * {@link RisPacsSimulado}, porque todavía no hay acceso a un PACS real. El CU36 (integración con los sistemas
 * hospitalarios) debe conectar aquí su adaptador real o configurable, sin crear otro contrato para el RIS/PACS.</p>
 *
 * <p>El número de acceso del estudio es el identificador de la cita de la prueba, que es lo que el RIS envía al
 * PACS al citar la prueba.</p>
 */
public interface IRisPacs {

    /**
     * Busca el estudio de imagen de una prueba.
     *
     * @param idCita cita de la prueba (número de acceso del estudio)
     * @return el estudio con sus series, o vacío si el PACS no tiene imágenes de esa prueba
     * @throws PacsNoDisponibleException si no se puede conectar con el RIS/PACS
     */
    Optional<EstudioImagen> buscarEstudioDePrueba(String idCita);
}
