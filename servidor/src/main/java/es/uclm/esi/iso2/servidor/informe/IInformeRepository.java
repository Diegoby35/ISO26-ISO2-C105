package es.uclm.esi.iso2.servidor.informe;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a los informes de las pruebas. Lo escribe el CU18 y lo leerán el CU19 y el CU06, que solo deben
 * tener en cuenta las versiones firmadas (D-23).
 */
public interface IInformeRepository {

    /** Guarda una versión del informe; si ya había una con el mismo identificador, la sustituye. */
    void guardar(Informe informe);

    Optional<Informe> buscarPorId(String idInforme);

    /** Todas las versiones del informe de una cita, de la más antigua a la más reciente. */
    List<Informe> buscarPorCita(String idCita);

    /** Todas las versiones de todos los informes, en cualquier orden (consulta de informes, CU19). */
    List<Informe> buscarTodos();
}
