package es.uclm.esi.iso2.servidor.paciente;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de fichas de paciente (CU23, D-21). Es también el {@link IRegistroPacientes} del sistema, para
 * que los casos de uso que comprueban pacientes (CU11, CU18) usen las mismas fichas sin cambiar su código.
 */
public interface IPacienteRepository extends IRegistroPacientes {

    Optional<FichaPaciente> buscarPorId(String idPaciente);

    /** Todas las fichas, ordenadas por apellidos y nombre. La lista no se puede modificar. */
    List<FichaPaciente> buscarTodas();

    /**
     * Guarda una ficha nueva.
     *
     * @throws IllegalStateException si ya hay una ficha con ese identificador o con ese documento
     */
    void darDeAlta(FichaPaciente ficha);

    /**
     * Sustituye la ficha que tiene el mismo identificador.
     *
     * @throws IllegalArgumentException si no hay ninguna ficha con ese identificador
     * @throws IllegalStateException    si otra ficha tiene ya ese documento
     */
    void modificar(FichaPaciente ficha);
}
