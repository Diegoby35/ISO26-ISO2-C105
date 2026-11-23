package es.uclm.esi.iso2.servidor.auditoria;

import java.util.List;

/**
 * Almacén de trazas de acceso a datos clínicos (CU35, D-20). Solo permite <strong>añadir</strong> y
 * consultar: a propósito no tiene métodos para modificar ni borrar trazas, para que nadie pueda borrar los
 * accesos a los datos médicos (trazabilidad estricta).
 */
public interface IAccesoClinicoRepository {

    /** Añade una traza al final del registro. */
    void anadir(AccesoClinico acceso);

    /** Trazas de un paciente, en el orden en que se registraron. Lista no modificable. */
    List<AccesoClinico> buscarPorPaciente(String idPaciente);

    /** Todas las trazas, en el orden en que se registraron. Lista no modificable. */
    List<AccesoClinico> obtenerTodas();
}
