package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.io.IOException;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import es.uclm.esi.iso2.cliente.web.comun.UtilidadesHttp;
import es.uclm.esi.iso2.servidor.administracion.agendas.ResultadoEventoAgenda;

/**
 * Atiende las peticiones HTTP del CU27 - Gestión de agenda diaria de los médicos.
 */
public final class AgendaDiariaHttp {

    public static final String RUTA_AGENDA_DIARIA = "/agenda-diaria";
    public static final String RUTA_CREAR = "/agenda-diaria/crear";
    public static final String RUTA_MODIFICAR = "/agenda-diaria/modificar";

    private AgendaDiariaHttp() {
    }

    public static void atender(HttpExchange intercambio, AgendaDiariaControlador controlador) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        Map<String, String> campos = UtilidadesHttp.leerCampos(intercambio);
        String idAdmin = campos.getOrDefault("idAdministrativo", "");

        if (ruta.equals(RUTA_MODIFICAR)) {
            atenderModificar(intercambio, controlador, idAdmin, campos);
        } else if (ruta.equals(RUTA_CREAR)) {
            atenderCrear(intercambio, controlador, idAdmin, campos);
        } else {
            atenderConsulta(intercambio, controlador, idAdmin, campos);
        }
    }

    private static void atenderConsulta(HttpExchange intercambio, AgendaDiariaControlador controlador,
                                        String idAdmin, Map<String, String> campos) throws IOException {
        String idDoctor = campos.getOrDefault("idDoctor", "");
        String fecha = campos.getOrDefault("fecha", "");

        if (UtilidadesHttp.estaVacio(idDoctor) || UtilidadesHttp.estaVacio(fecha)) {
            // Mostrar formulario de búsqueda vacío o inicial
            UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaConsulta(idAdmin, idDoctor, fecha, null, null));
            return;
        }

        RespuestaAgendaDiaria respuesta = controlador.consultar(idAdmin, idDoctor, fecha);
        UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaConsulta(idAdmin, idDoctor, fecha, respuesta, null));
    }

    private static void atenderCrear(HttpExchange intercambio, AgendaDiariaControlador controlador,
                                     String idAdmin, Map<String, String> campos) throws IOException {
        if (UtilidadesHttp.esPost(intercambio)) {
            FormularioEvento form = new FormularioEvento(
                    campos.get("idDoctor"),
                    campos.get("fecha"),
                    campos.get("horaInicio"),
                    campos.get("horaFin"),
                    campos.get("tipo"),
                    campos.get("descripcion")
            );
            RespuestaAgendaDiaria res = controlador.crear(idAdmin, form);
            if (res.esCorrecta()) {
                // Redirigir a la consulta diaria con mensaje de éxito
                RespuestaAgendaDiaria lista = controlador.consultar(idAdmin, form.idDoctor(), form.fecha());
                String aviso = "Evento programado correctamente con ID: " + res.evento().id();
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaConsulta(idAdmin, form.idDoctor(), form.fecha(), lista, aviso));
            } else {
                // Volver a mostrar formulario de creación con error y campos escritos
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaCrear(idAdmin, form, res));
            }
        } else {
            // GET /agenda-diaria/crear
            String idDoc = campos.getOrDefault("idDoctor", "");
            String fecha = campos.getOrDefault("fecha", "");
            FormularioEvento form = FormularioEvento.vacio(idDoc, fecha);
            UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaCrear(idAdmin, form, null));
        }
    }

    private static void atenderModificar(HttpExchange intercambio, AgendaDiariaControlador controlador,
                                         String idAdmin, Map<String, String> campos) throws IOException {
        String idEvento = campos.getOrDefault("idEvento", "");

        if (UtilidadesHttp.esPost(intercambio)) {
            FormularioEvento form = new FormularioEvento(
                    campos.get("idDoctor"),
                    campos.get("fecha"),
                    campos.get("horaInicio"),
                    campos.get("horaFin"),
                    campos.get("tipo"),
                    campos.get("descripcion")
            );
            RespuestaAgendaDiaria res = controlador.modificar(idAdmin, idEvento, form);
            if (res.esCorrecta()) {
                RespuestaAgendaDiaria lista = controlador.consultar(idAdmin, form.idDoctor(), form.fecha());
                String aviso = "Evento " + idEvento + " modificado correctamente.";
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaConsulta(idAdmin, form.idDoctor(), form.fecha(), lista, aviso));
            } else {
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaModificar(idAdmin, idEvento, form, res));
            }
        } else {
            // GET /agenda-diaria/modificar
            RespuestaAgendaDiaria detalle = controlador.consultarEvento(idAdmin, idEvento);
            if (detalle.esCorrecta()) {
                ResultadoEventoAgenda ev = detalle.evento();
                FormularioEvento form = new FormularioEvento(
                        ev.idDoctor(),
                        ev.fecha().toString(),
                        ev.horaInicio().toString(),
                        ev.horaFin().toString(),
                        ev.tipo().name(),
                        ev.descripcion()
                );
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaModificar(idAdmin, idEvento, form, null));
            } else {
                UtilidadesHttp.responder(intercambio, VistaAgendaDiariaHtml.pantallaError(idAdmin, detalle));
            }
        }
    }
}
