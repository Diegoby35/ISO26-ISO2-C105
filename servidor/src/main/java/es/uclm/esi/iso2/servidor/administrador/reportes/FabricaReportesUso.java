package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.time.Clock;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;

/**
 * Crea el servicio del CU38. No tiene registros propios: lee los mismos que el CU34 (eventos del sistema) y el
 * CU35 (accesos a datos clínicos), así que el cliente web le pasa los repositorios compartidos.
 */
public final class FabricaReportesUso {

    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    /**
     * Roles de los usuarios ficticios que usan los casos de uso de ejemplo (los del CU33 y los pacientes y
     * médicos de los datos de prueba, D-08).
     */
    static final Map<String, Rol> ROLES_DE_EJEMPLO = Map.of(
            ADMINISTRADOR_EJEMPLO, Rol.ADMINISTRADOR,
            "ADMVO-1", Rol.ADMINISTRATIVO,
            "MED-1", Rol.MEDICO,
            "MED-2", Rol.MEDICO,
            "PAC-1", Rol.PACIENTE,
            "PAC-2", Rol.PACIENTE,
            "PAC-3", Rol.PACIENTE);

    private FabricaReportesUso() {
    }

    /**
     * Usuarios ficticios de ejemplo y su rol, para otros casos de uso que necesitan contarlos (el CU37, D-56) mientras
     * no haya un registro compartido de usuarios. Devuelve un mapa inmutable: nadie puede cambiar los datos del CU38.
     */
    public static Map<String, Rol> rolesDeEjemplo() {
        return ROLES_DE_EJEMPLO;
    }

    public static IReportesUsoService crear(IControlAccesoAdministrador controlAcceso, IEventoSistemaRepository eventos,
                                            IAccesoClinicoRepository accesos, IDirectorioRoles directorio,
                                            IRegistroActividad registro, Clock reloj) {
        return new ReportesUsoServiceImpl(controlAcceso, eventos, accesos, directorio, registro, reloj);
    }

    /** Con los registros compartidos del cliente web y los usuarios de ejemplo. */
    public static IReportesUsoService crearConDatosDeEjemplo(IEventoSistemaRepository eventos,
                                                             IAccesoClinicoRepository accesos,
                                                             IRegistroActividad registro, Clock reloj) {
        return crear(new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO)), eventos, accesos,
                new DirectorioRolesEnMemoria(ROLES_DE_EJEMPLO), registro, reloj);
    }

    /** Con registros nuevos y vacíos, para probarlo aparte. */
    public static IReportesUsoService crearConDatosDeEjemplo() {
        IEventoSistemaRepository eventos = new EventoSistemaRepositoryEnMemoria();
        Clock reloj = Clock.systemDefaultZone();
        return crearConDatosDeEjemplo(eventos, new AccesoClinicoRepositoryEnMemoria(),
                new RegistroActividad(eventos, reloj), reloj);
    }
}
