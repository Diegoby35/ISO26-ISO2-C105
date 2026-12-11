package es.uclm.esi.iso2.servidor.integracion;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Sistemas del hospital simulados (D-04, D-13, D-50): todos responden salvo los que se marquen como caídos,
 * para poder probar el aviso de pérdida de conexión (CA3) sin sistemas reales.
 */
public class SistemasHospitalariosSimulados implements IComprobadorConexion {

    private final Set<SistemaHospitalario> caidos = EnumSet.noneOf(SistemaHospitalario.class);

    /** Simula que el sistema deja de responder (false) o vuelve a responder (true). */
    public synchronized void setDisponible(SistemaHospitalario sistema, boolean disponible) {
        Objects.requireNonNull(sistema, "El sistema no puede ser nulo");
        if (disponible) {
            caidos.remove(sistema);
        } else {
            caidos.add(sistema);
        }
    }

    @Override
    public synchronized boolean responde(ConexionSistema conexion) {
        return conexion != null && !caidos.contains(conexion.sistema());
    }
}
