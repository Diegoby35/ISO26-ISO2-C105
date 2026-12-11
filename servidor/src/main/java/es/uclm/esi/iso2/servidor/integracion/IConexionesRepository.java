package es.uclm.esi.iso2.servidor.integracion;

import java.util.List;
import java.util.Optional;

/** Configuración guardada de las conexiones con los sistemas del hospital (CU36, D-50): una por sistema. */
public interface IConexionesRepository {

    /** Guarda la conexión de su sistema; si ya había una, la sustituye. */
    void guardar(ConexionSistema conexion);

    Optional<ConexionSistema> buscar(SistemaHospitalario sistema);

    /** Conexiones guardadas, en el orden de {@link SistemaHospitalario}; la lista no se puede modificar. */
    List<ConexionSistema> listar();
}
