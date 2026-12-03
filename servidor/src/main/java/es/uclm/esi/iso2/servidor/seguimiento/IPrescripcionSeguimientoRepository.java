package es.uclm.esi.iso2.servidor.seguimiento;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las prescripciones de seguimiento (CU12, D-28). Es un modelo compartido: lo crea el CU12 y lo
 * leerán la citación y otras consultas para generar las futuras necesidades de cita (D-07, D-15).
 */
public interface IPrescripcionSeguimientoRepository {

    /** Guarda la prescripción; si ya hay una con el mismo id, la sustituye. */
    void guardar(PrescripcionSeguimiento prescripcion);

    Optional<PrescripcionSeguimiento> buscarPorId(String idPrescripcion);

    /** Prescripciones de un paciente, en cualquier estado. */
    List<PrescripcionSeguimiento> buscarPorPaciente(String idPaciente);

    /** Prescripciones activas de todos los pacientes: las que generan necesidades de cita. */
    List<PrescripcionSeguimiento> buscarActivas();
}
