package es.uclm.esi.iso2.servidor.notificacion;

import java.util.List;
import java.util.Optional;

/** Repositorio de los avisos de informes disponibles (CU06, D-49). */
public interface IAvisoInformeRepository {

    /**
     * Guarda el aviso solo si no había otro con el mismo identificador. Comprobar y guardar es una unidad, así que
     * dos pasadas del temporizador a la vez no duplican avisos.
     *
     * @return true si se ha guardado; false si ya existía
     */
    boolean guardarSiNuevo(AvisoInforme aviso);

    /** Sustituye el aviso con el mismo identificador (por ejemplo, al marcarlo como leído). */
    void guardar(AvisoInforme aviso);

    Optional<AvisoInforme> buscarPorId(String idAviso);

    /** Avisos del paciente, el más reciente primero. */
    List<AvisoInforme> buscarPorPaciente(String idPaciente);
}
