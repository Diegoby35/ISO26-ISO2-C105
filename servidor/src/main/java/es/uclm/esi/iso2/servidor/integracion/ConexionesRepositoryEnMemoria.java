package es.uclm.esi.iso2.servidor.integracion;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Conexiones en memoria (D-08), mientras no haya base de datos. */
public class ConexionesRepositoryEnMemoria implements IConexionesRepository {

    private final Map<SistemaHospitalario, ConexionSistema> conexiones = new EnumMap<>(SistemaHospitalario.class);

    @Override
    public synchronized void guardar(ConexionSistema conexion) {
        Objects.requireNonNull(conexion, "La conexión no puede ser nula");
        conexiones.put(conexion.sistema(), conexion);
    }

    @Override
    public synchronized Optional<ConexionSistema> buscar(SistemaHospitalario sistema) {
        return Optional.ofNullable(sistema).map(conexiones::get);
    }

    @Override
    public synchronized List<ConexionSistema> listar() {
        return List.copyOf(conexiones.values());
    }
}
