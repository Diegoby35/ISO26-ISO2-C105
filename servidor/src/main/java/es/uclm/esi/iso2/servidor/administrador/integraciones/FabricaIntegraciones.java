package es.uclm.esi.iso2.servidor.administrador.integraciones;

import java.time.Clock;
import java.util.Set;

import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.ConexionSistema;
import es.uclm.esi.iso2.servidor.integracion.ConexionesRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.EstandarIntercambio;
import es.uclm.esi.iso2.servidor.integracion.IConexionesRepository;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemaHospitalario;
import es.uclm.esi.iso2.servidor.integracion.SistemasHospitalariosSimulados;

/**
 * Monta el servicio del CU36 con las implementaciones en memoria, los sistemas del hospital simulados y una
 * configuración de ejemplo ficticia (D-04, D-08, D-50). Es el punto de entrada que usan los clientes mientras
 * la comunicación sea simulada (D-13).
 */
public final class FabricaIntegraciones {

    /** El mismo administrador de ejemplo que en el CU32, el CU33, el CU34 y el CU35. */
    public static final String ADMINISTRADOR_EJEMPLO = "ADMIN-1";

    /** Tiempo de espera de las conexiones de ejemplo, en segundos. */
    static final int TIEMPO_ESPERA_EJEMPLO = 10;

    private FabricaIntegraciones() {
    }

    public static IIntegracionesService crearConDatosDeEjemplo() {
        IRegistroActividad registro = new RegistroActividad(new EventoSistemaRepositoryEnMemoria(),
                Clock.systemDefaultZone());
        return crearConDatosDeEjemplo(new ConexionesRepositoryEnMemoria(), new SistemasHospitalariosSimulados(),
                new MonitorIntegraciones(registro, Clock.systemDefaultZone()), registro);
    }

    /**
     * Variante que recibe la configuración, los sistemas simulados, el monitor y el registro de actividad, para
     * compartirlos con el adaptador del RIS/PACS que usa el CU19 y con la auditoría del sistema del CU34.
     *
     * <p>Configura de ejemplo los cuatro sistemas, activos, y deja Admisión sin responder: al comprobar las
     * conexiones se ve el aviso de pérdida de conexión (CA3).</p>
     */
    public static IIntegracionesService crearConDatosDeEjemplo(IConexionesRepository conexiones,
                                                               SistemasHospitalariosSimulados sistemas,
                                                               MonitorIntegraciones monitor,
                                                               IRegistroActividad registro) {
        conexionesDeEjemplo(conexiones);
        sistemas.setDisponible(SistemaHospitalario.ADMISION, false);
        return new IntegracionesServiceImpl(new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO)),
                conexiones, sistemas, monitor, registro);
    }

    /** Conexiones ficticias con los cuatro sistemas, activas y con el estándar habitual de cada uno. */
    static void conexionesDeEjemplo(IConexionesRepository conexiones) {
        conexiones.guardar(new ConexionSistema(SistemaHospitalario.SSO,
                "https://sso.hospital-ejemplo.es/oidc", EstandarIntercambio.OPENID_CONNECT, true, TIEMPO_ESPERA_EJEMPLO));
        conexiones.guardar(new ConexionSistema(SistemaHospitalario.HCE,
                "https://hce.hospital-ejemplo.es/fhir", EstandarIntercambio.FHIR, true, TIEMPO_ESPERA_EJEMPLO));
        conexiones.guardar(new ConexionSistema(SistemaHospitalario.ADMISION,
                "https://admision.hospital-ejemplo.es/hl7", EstandarIntercambio.HL7, true, TIEMPO_ESPERA_EJEMPLO));
        conexiones.guardar(new ConexionSistema(SistemaHospitalario.RIS_PACS,
                "https://pacs.hospital-ejemplo.es/dicomweb", EstandarIntercambio.DICOM, true, TIEMPO_ESPERA_EJEMPLO));
    }
}
