package es.uclm.esi.iso2.servidor.administrador.auditoria;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinico;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;
import es.uclm.esi.iso2.servidor.auditoria.OperacionClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;

/**
 * Monta el servicio del CU35 con las implementaciones en memoria y trazas de ejemplo ficticias (D-08).
 * Es el punto de entrada que usan los clientes mientras la comunicación sea simulada (D-13).
 *
 * <p>El cliente web pasa el mismo registro a los decoradores de {@code auditoria.integracion}, así que a
 * estas trazas de ejemplo se suman las de lo que se haga en la aplicación (crear una solicitud, una cita…).
 */
public final class FabricaAuditoriaAccesos {

    /** El mismo administrador de ejemplo que en la gestión de roles (CU33). */
    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    private FabricaAuditoriaAccesos() {
    }

    public static IAuditoriaAccesosService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(new AccesoClinicoRepositoryEnMemoria(), Clock.systemDefaultZone());
    }

    /**
     * Variante que recibe el registro de accesos y el reloj, para compartir el registro con los casos de
     * uso auditados y para poder probarla con una fecha fija.
     */
    public static IAuditoriaAccesosService crearConDatosDeEjemplo(IAccesoClinicoRepository registro, Clock reloj) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        // Historial ficticio del paciente PAC-1: su médico crea y consulta una solicitud, una administrativa
        // le da cita, y otro médico que no lo tiene a cargo intenta ver una solicitud y se le deniega.
        registro.anadir(new AccesoClinico("ACC-EJ-1", ahora.minusDays(3).withHour(9).withMinute(15), "CU11",
                "MED-1", "PAC-1", TipoRecursoClinico.SOLICITUD_PRUEBA, "SOL-EJ-1",
                OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO));
        registro.anadir(new AccesoClinico("ACC-EJ-2", ahora.minusDays(2).withHour(11).withMinute(0), "CU25",
                "ADMVO-1", "PAC-1", TipoRecursoClinico.CITA, "CITA-EJ-2",
                OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO));
        registro.anadir(new AccesoClinico("ACC-EJ-3", ahora.minusDays(1).withHour(16).withMinute(40), "CU14",
                "MED-2", "PAC-1", TipoRecursoClinico.SOLICITUD_PRUEBA, "SOL-EJ-1",
                OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO));
        registro.anadir(new AccesoClinico("ACC-EJ-4", ahora.minusHours(1).withSecond(0).withNano(0), "CU14",
                "MED-1", "PAC-1", TipoRecursoClinico.SOLICITUD_PRUEBA, "SOL-EJ-1",
                OperacionClinica.CONSULTAR, ResultadoAcceso.PERMITIDO));
        // Otro paciente, para comprobar que la consulta filtra por paciente
        registro.anadir(new AccesoClinico("ACC-EJ-5", ahora.minusDays(1).withHour(10).withMinute(5), "CU11",
                "MED-2", "PAC-2", TipoRecursoClinico.SOLICITUD_PRUEBA, "SOL-EJ-4",
                OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO));
        return new AuditoriaAccesosServiceImpl(
                new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO)), registro);
    }
}
