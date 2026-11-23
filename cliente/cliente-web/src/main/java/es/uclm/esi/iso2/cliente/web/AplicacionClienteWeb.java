package es.uclm.esi.iso2.cliente.web;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Clock;

import com.sun.net.httpserver.HttpServer;

import es.uclm.esi.iso2.cliente.web.administracion.citas.CitasControlador;
import es.uclm.esi.iso2.cliente.web.administracion.citas.CitasHttp;
import es.uclm.esi.iso2.cliente.web.administrador.roles.RolesControlador;
import es.uclm.esi.iso2.cliente.web.administrador.roles.RolesHttp;
import es.uclm.esi.iso2.cliente.web.comun.AtencionHttp;
import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.inicio.InicioHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasControlador;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.ConsultaAgendasControlador;
import es.uclm.esi.iso2.cliente.web.medico.agendas.ConsultaAgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.RealizacionControlador;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.RealizacionHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.GestionSolicitudesControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.GestionSolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudPruebaControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudesHttp;
import es.uclm.esi.iso2.servidor.FabricaGestionRoles;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaConsultaAgendas;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaGestionAgendas;
import es.uclm.esi.iso2.servidor.medico.realizacion.FabricaRegistroRealizacion;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaGestionSolicitudes;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Arranca el cliente web con el servidor HTTP que trae el JDK (sin dependencias) y registra la ruta de
 * cada caso de uso. Los servicios se obtienen de las fábricas del servidor: la comunicación es simulada (D-13).
 *
 * <p>Uso: {@code mvn -pl cliente/cliente-web -am install} y después ejecutar esta clase (opcionalmente con
 * el puerto como primer argumento); abrir http://localhost:8080/ para ver el menú por actor.
 */
public final class AplicacionClienteWeb {

    static final int PUERTO_POR_DEFECTO = 8080;

    private static HttpServer servidorEnMarcha;

    private AplicacionClienteWeb() {
    }

    public static void main(String[] args) throws IOException {
        servidorEnMarcha = iniciar(puerto(args), Clock.systemDefaultZone());
        System.out.println("Cliente web en http://localhost:" + servidorEnMarcha.getAddress().getPort()
                + PaginaHtml.RUTA_INICIO);
    }

    /** Para el servidor arrancado por {@link #main(String[])}, si lo hay. */
    static void detener() {
        if (servidorEnMarcha != null) {
            servidorEnMarcha.stop(0);
            servidorEnMarcha = null;
        }
    }

    /** Puerto indicado en el primer argumento o, si no hay, el puerto por defecto. */
    static int puerto(String[] args) {
        return args.length > 0 ? Integer.parseInt(args[0]) : PUERTO_POR_DEFECTO;
    }

    /**
     * Crea el servidor HTTP en localhost, registra todas las rutas y lo arranca. Con el puerto 0 el
     * sistema elige uno libre; el reloj fija el "hoy" de los datos de ejemplo.
     */
    static HttpServer iniciar(int puerto, Clock reloj) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", puerto), 0);
        registrarRutas(servidor, reloj);
        servidor.start();
        return servidor;
    }

    /**
     * Registra la ruta de cada caso de uso: una línea por caso de uso (D-17). Las citas se comparten entre
     * el CU16 y el CU25, para que una cita programada por el administrativo ocupe el hueco de la agenda, y
     * las agendas entre el CU16 y el CU17, para que la consulta muestre los huecos que bloquea el médico, y
     * las solicitudes entre el CU11 y el CU14, para que el médico pueda gestionar las que acaba de crear. El
     * CU20 usa las mismas citas y solicitudes, así que una prueba que registra el médico aparece realizada
     * en el CU25 y en el CU14.
     */
    static void registrarRutas(HttpServer servidor, Clock reloj) {
        ICitaRepository citas = new CitaRepositoryEnMemoria();
        IAgendaRepository agendas = new AgendaRepositoryEnMemoria();
        ISolicitudRepository solicitudes = new SolicitudRepositoryEnMemoria();
        servidor.createContext(PaginaHtml.RUTA_INICIO, InicioHttp::atender);
        // CU11 - Solicitud de pruebas diagnósticas
        registrar(servidor, SolicitudesHttp.RUTA_SOLICITUDES, new SolicitudPruebaControlador(
                FabricaSolicitudPruebas.crearConDatosDeEjemplo(solicitudes)), SolicitudesHttp::atender);
        // CU14 - Gestión de solicitudes de pruebas
        registrar(servidor, GestionSolicitudesHttp.RUTA_MIS_SOLICITUDES, new GestionSolicitudesControlador(
                FabricaGestionSolicitudes.crearConDatosDeEjemplo(solicitudes, reloj)), GestionSolicitudesHttp::atender);
        // CU16 - Gestión de agendas de realización disponibles
        registrar(servidor, AgendasHttp.RUTA_AGENDAS, new AgendasControlador(FabricaGestionAgendas
                .crearConDatosDeEjemplo(agendas, citas, reloj)), AgendasHttp::atender);
        // CU17 - Consulta de agendas de realización disponibles
        registrar(servidor, ConsultaAgendasHttp.RUTA_CONSULTA_AGENDAS, new ConsultaAgendasControlador(
                FabricaConsultaAgendas.crearConDatosDeEjemplo(agendas, citas, reloj)), ConsultaAgendasHttp::atender);
        // CU20 - Registro de realización de la prueba
        registrar(servidor, RealizacionHttp.RUTA_REALIZACION, new RealizacionControlador(FabricaRegistroRealizacion
                .crearConDatosDeEjemplo(citas, solicitudes, new RealizacionRepositoryEnMemoria(), reloj)),
                RealizacionHttp::atender);
        // CU25 - Creación y reprogramación de citas por el administrativo
        registrar(servidor, CitasHttp.RUTA_CITAS, new CitasControlador(FabricaGestionCitasAdmin
                .crearConDatosDeEjemplo(citas, reloj)), CitasHttp::atender);
        // CU33 - Gestión de roles y permisos
        registrar(servidor, RolesHttp.RUTA_ROLES,
                new RolesControlador(FabricaGestionRoles.crearConDatosDeEjemplo()), RolesHttp::atender);
    }

    private static <C> void registrar(HttpServer servidor, String ruta, C controlador, AtencionHttp<C> atencion) {
        servidor.createContext(ruta, intercambio -> atencion.atender(intercambio, controlador));
    }
}
