package es.uclm.esi.iso2.servidor.paciente;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de fichas de paciente (CU23, D-21). Es también el {@link IRegistroPacientes} del sistema, para
 * que los casos de uso que comprueban pacientes (CU11, CU18) usen las mismas fichas sin cambiar su código.
 *
 * <p>La baja de un paciente es lógica (CU24): su ficha se conserva, sigue existiendo para
 * {@link #existePaciente(String)} y {@link #buscarPorId(String)}, y solo deja de salir en
 * {@link #buscarActivas()}.
 */
public interface IPacienteRepository extends IRegistroPacientes {

    Optional<FichaPaciente> buscarPorId(String idPaciente);

    /** Todas las fichas, también las de baja, ordenadas por apellidos y nombre. La lista no se puede modificar. */
    List<FichaPaciente> buscarTodas();

    /** Las fichas de los pacientes que no están de baja, ordenadas por apellidos y nombre. No se puede modificar. */
    List<FichaPaciente> buscarActivas();

    /** La baja del paciente, si está dado de baja. */
    Optional<BajaPaciente> buscarBaja(String idPaciente);

    /**
     * Guarda una ficha nueva.
     *
     * @throws IllegalStateException si ya hay una ficha con ese identificador o con ese documento, también si
     *                               esa ficha está de baja
     */
    void darDeAlta(FichaPaciente ficha);

    /**
     * Sustituye la ficha que tiene el mismo identificador.
     *
     * @throws IllegalArgumentException si no hay ninguna ficha con ese identificador
     * @throws IllegalStateException    si el paciente está de baja o si otra ficha tiene ya ese documento
     */
    void modificar(FichaPaciente ficha);

    /**
     * Da de baja al paciente sin borrar su ficha (CU24). Comprobar y guardar se hace como una unidad.
     *
     * @throws IllegalArgumentException si no hay ninguna ficha con ese identificador
     * @throws IllegalStateException    si el paciente ya estaba de baja
     */
    void darDeBaja(BajaPaciente baja);
}
